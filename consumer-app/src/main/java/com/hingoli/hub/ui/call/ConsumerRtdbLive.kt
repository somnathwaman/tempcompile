package com.hingoli.hub.ui.call

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.model.LiveCaptainDto
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Consumer-side Firebase RTDB live offload helper.
 * Offloads:
 *   - /hc_live/captains (read-only live Auto/Cab/Tempo pins; no PII)
 *   - /hc_live/rides/{bookingId} (instant ride status updates)
 *   - /hc_live/calls/{callId} (instant WebRTC SDP answer, ICE candidates & hangup)
 *
 * Every listener returns a cleanup lambda and gracefully falls back to REST if Firebase is unavailable.
 */
object ConsumerRtdbLive {
    private const val ROOT = "hc_live"
    // Rely on explicit OFFLINE removal from /hc_live/captains/{partnerId}; only expire orphaned pins after 24h.
    private const val CAPTAIN_STALE_MS = 24 * 60 * 60 * 1000L

    @Volatile
    private var lastAuthUid: String = ""

    @Volatile
    private var lastAuthMs: Long = 0L

    private fun db() = FirebaseDatabase.getInstance()
    private fun auth() = FirebaseAuth.getInstance()

    suspend fun ensureSignedIn(apiService: ApiService, expectedUid: String? = null): Boolean {
        return try {
            val now = System.currentTimeMillis()
            val cur = auth().currentUser
            if (cur != null && (expectedUid == null || cur.uid == expectedUid) && (now - lastAuthMs) < 45 * 60 * 1000L) {
                return true
            }
            val resp = apiService.getFirebaseCustomToken()
            val token = resp.body()?.data?.get("custom_token") as? String ?: return false
            val uid = resp.body()?.data?.get("uid") as? String ?: ""
            val ok = suspendCancellableCoroutine<Boolean> { cont ->
                auth().signInWithCustomToken(token)
                    .addOnSuccessListener { if (cont.isActive) cont.resume(true) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(false) }
            }
            if (ok) {
                lastAuthUid = uid
                lastAuthMs = now
            }
            ok
        } catch (_: Exception) {
            false
        }
    }

    fun isSignedIn(): Boolean = runCatching { auth().currentUser != null }.getOrDefault(false)

    /**
     * Live <100ms incoming-call watcher (/hc_live/user_incoming_calls/{userId}).
     */
    fun observeIncomingCalls(
        userId: Long,
        onIncoming: (callId: Long, callerName: String, listingTitle: String) -> Unit,
        onRemoved: (Long) -> Unit
    ): () -> Unit {
        val ref = runCatching { db().getReference("$ROOT/user_incoming_calls/$userId") }.getOrNull() ?: return {}
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val callId = (snapshot.child("call_id").value as? Number)?.toLong()
                    ?: snapshot.key?.toLongOrNull() ?: return
                val status = snapshot.child("status").value as? String ?: "ringing"
                if (status != "ringing") return
                val createdMs = (snapshot.child("created_at_ms").value as? Number)?.toLong() ?: 0L
                if (createdMs > 0L && (System.currentTimeMillis() - createdMs) > 90_000L) return
                val caller = snapshot.child("caller_name").value as? String ?: "Hingoli Partner"
                val title = snapshot.child("listing_title").value as? String ?: "In-App Voice Call"
                onIncoming(callId, caller, title)
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                val status = snapshot.child("status").value as? String ?: return
                if (status != "ringing") {
                    val callId = (snapshot.child("call_id").value as? Number)?.toLong()
                        ?: snapshot.key?.toLongOrNull() ?: return
                    onRemoved(callId)
                }
            }

            override fun onChildRemoved(snapshot: DataSnapshot) {
                val callId = (snapshot.child("call_id").value as? Number)?.toLong()
                    ?: snapshot.key?.toLongOrNull() ?: return
                onRemoved(callId)
            }

            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onCancelled(error: DatabaseError) = Unit
        }
        runCatching { ref.addChildEventListener(listener) }
        return { runCatching { ref.removeEventListener(listener) } }
    }

    /**
     * Public read-only live listener for online captains on the Hingoli Auto/Cab/Tempo map.
     */
    fun observeOnlineCaptains(
        onUpdate: (List<LiveCaptainDto>) -> Unit,
        onError: () -> Unit = {}
    ): () -> Unit {
        val ref = runCatching { db().getReference("$ROOT/captains") }.getOrNull() ?: return {}
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val now = System.currentTimeMillis()
                val out = mutableListOf<LiveCaptainDto>()
                for (child in snapshot.children) {
                    val upd = (child.child("updated_at").value as? Number)?.toLong() ?: 0L
                    if (upd > 0L && (now - upd) > CAPTAIN_STALE_MS) continue
                    val lat = (child.child("lat").value as? Number)?.toDouble() ?: continue
                    val lng = (child.child("lng").value as? Number)?.toDouble() ?: continue
                    if (lat == 0.0 || lng == 0.0) continue
                    val pid = (child.child("partner_id").value as? Number)?.toLong()
                        ?: child.key?.toLongOrNull() ?: continue
                    val role = child.child("role").value as? String ?: "auto_rider"
                    val vehicleType = child.child("vehicle_type").value as? String
                    val rating = (child.child("rating").value as? Number)?.toDouble() ?: 4.8
                    val heading = (child.child("heading").value as? Number)?.toFloat() ?: 0f
                    out.add(
                        LiveCaptainDto(
                            partnerId = pid,
                            name = role.replace('_', ' ').replaceFirstChar { it.uppercase() },
                            role = role,
                            vehicleType = vehicleType,
                            lat = lat,
                            lng = lng,
                            rating = rating,
                            heading = heading
                        )
                    )
                }
                onUpdate(out)
            }

            override fun onCancelled(error: DatabaseError) {
                onError()
            }
        }
        runCatching { ref.addValueEventListener(listener) }.onFailure { onError() }
        return { runCatching { ref.removeEventListener(listener) } }
    }

    /**
     * Live listener for active ride status changes mirrored by PHP backend.
     */
    fun observeRideStatus(
        bookingId: Long,
        onStatusChanged: (String) -> Unit
    ): () -> Unit {
        val ref = runCatching { db().getReference("$ROOT/rides/$bookingId/status") }.getOrNull() ?: return {}
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val status = snapshot.value as? String
                if (!status.isNullOrBlank()) {
                    onStatusChanged(status)
                }
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }
        runCatching { ref.addValueEventListener(listener) }
        return { runCatching { ref.removeEventListener(listener) } }
    }

    /**
     * Live WebRTC signaling listener for a call (status, sdp_answer, peer ICE candidates).
     */
    fun observeCall(
        callId: Long,
        mySide: String,
        onAnswer: (String) -> Unit,
        onRemoteIce: (sdpMid: String?, mLineIndex: Int, candidateSdp: String) -> Unit,
        onStatus: (String) -> Unit
    ): () -> Unit {
        val peerSide = if (mySide == "caller") "callee" else "caller"
        val callRef = runCatching { db().getReference("$ROOT/calls/$callId") }.getOrNull() ?: return {}
        val iceRef = callRef.child("ice_$peerSide")
        val seenKeys = HashSet<String>()

        val stateListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val status = snapshot.child("status").value as? String
                if (!status.isNullOrBlank()) {
                    onStatus(status)
                }
                val answer = snapshot.child("sdp_answer").value as? String
                if (!answer.isNullOrBlank()) {
                    onAnswer(answer)
                }
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }

        val iceListener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val key = snapshot.key ?: return
                if (!seenKeys.add(key)) return
                val cand = snapshot.child("candidate_sdp").value as? String ?: return
                if (cand.isBlank()) return
                val mid = snapshot.child("sdp_mid").value as? String
                val idx = (snapshot.child("sdp_mline_index").value as? Number)?.toInt() ?: 0
                onRemoteIce(mid, idx, cand)
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onChildRemoved(snapshot: DataSnapshot) = Unit
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onCancelled(error: DatabaseError) = Unit
        }

        runCatching {
            callRef.addValueEventListener(stateListener)
            iceRef.addChildEventListener(iceListener)
        }
        return {
            runCatching { callRef.removeEventListener(stateListener) }
            runCatching { iceRef.removeEventListener(iceListener) }
        }
    }

    fun pushIce(callId: Long, mySide: String, sdpMid: String?, mLineIndex: Int, candSdp: String): Boolean {
        return try {
            val payload = mapOf(
                "sdp_mid" to (sdpMid ?: ""),
                "sdp_mline_index" to mLineIndex,
                "candidate_sdp" to candSdp,
                "created_at" to System.currentTimeMillis()
            )
            db().getReference("$ROOT/calls/$callId/ice_$mySide").push().setValue(payload)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun writeAnswer(callId: Long, sdpAnswer: String) {
        runCatching {
            val callRef = db().getReference("$ROOT/calls/$callId")
            callRef.child("sdp_answer").setValue(sdpAnswer)
            callRef.child("status").setValue("connected")
            callRef.child("updated_at").setValue(System.currentTimeMillis())
        }
    }

    fun writeCallStatus(callId: Long, status: String) {
        runCatching {
            val callRef = db().getReference("$ROOT/calls/$callId")
            callRef.child("status").setValue(status)
            callRef.child("updated_at").setValue(System.currentTimeMillis())
        }
    }

    /**
     * Live listener for new messages in an open chat thread (/hc_live/chats/{threadId}/messages).
     */
    fun observeChatMessages(
        threadId: Long,
        onNewMessage: (com.hingoli.hub.data.model.CustomerRtcMessageDto) -> Unit
    ): () -> Unit {
        val ref = runCatching { db().getReference("$ROOT/chats/$threadId/messages") }.getOrNull() ?: return {}
        val seenIds = HashSet<Long>()
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val msgId = (snapshot.child("message_id").value as? Number)?.toLong()
                    ?: snapshot.key?.toLongOrNull() ?: return
                if (!seenIds.add(msgId)) return
                val text = snapshot.child("message_text").value as? String ?: return
                val dto = com.hingoli.hub.data.model.CustomerRtcMessageDto(
                    messageId = msgId,
                    threadId = threadId,
                    senderType = snapshot.child("sender_type").value as? String ?: "customer",
                    senderName = snapshot.child("sender_name").value as? String ?: "",
                    messageText = text,
                    isRead = (snapshot.child("is_read").value as? Number)?.toInt() ?: 0,
                    createdAt = snapshot.child("created_at").value as? String
                )
                onNewMessage(dto)
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onChildRemoved(snapshot: DataSnapshot) = Unit
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onCancelled(error: DatabaseError) = Unit
        }
        runCatching { ref.addChildEventListener(listener) }
        return { runCatching { ref.removeEventListener(listener) } }
    }

    /**
     * Live listener for customer thread list updates (/hc_live/user_threads/{userId}).
     */
    fun observeUserThreads(
        userId: Long,
        onChanged: () -> Unit
    ): () -> Unit {
        val ref = runCatching { db().getReference("$ROOT/user_threads/$userId") }.getOrNull() ?: return {}
        var first = true
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (first) {
                    first = false
                    return
                }
                onChanged()
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }
        runCatching { ref.addValueEventListener(listener) }
        return { runCatching { ref.removeEventListener(listener) } }
    }
}
