package com.hingoli.delivery.ui.partner

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.hingoli.delivery.data.repository.PartnerRepository
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Partner-side Firebase RTDB live offload helper.
 * Offloads:
 *   - /hc_live/captains/{partnerId}   Live Auto/Cab/Tempo GPS pin writes (no PII!)
 *   - /hc_live/calls/{callId}         Instant WebRTC SDP answer, ICE candidates & hangup
 */
object PartnerRtdbLive {
    private const val ROOT = "hc_live"

    @Volatile
    private var lastAuthMs: Long = 0L

    private fun db() = FirebaseDatabase.getInstance()
    private fun auth() = FirebaseAuth.getInstance()

    suspend fun ensureSignedIn(repo: PartnerRepository): Boolean {
        return try {
            val now = System.currentTimeMillis()
            if (auth().currentUser != null && (now - lastAuthMs) < 45 * 60 * 1000L) {
                return true
            }
            val token = repo.getFirebaseCustomToken() ?: return false
            val ok = suspendCancellableCoroutine<Boolean> { cont ->
                auth().signInWithCustomToken(token)
                    .addOnSuccessListener { if (cont.isActive) cont.resume(true) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(false) }
            }
            if (ok) {
                lastAuthMs = now
            }
            ok
        } catch (_: Exception) {
            false
        }
    }

    fun isSignedIn(): Boolean = runCatching { auth().currentUser != null }.getOrDefault(false)

    fun pushCaptainLocation(
        partnerId: Long,
        role: String,
        vehicleType: String?,
        rating: Double,
        lat: Double,
        lng: Double,
        heading: Float = 0f
    ) {
        if (partnerId <= 0L || !isSignedIn()) return
        runCatching {
            val normHeading = ((heading % 360f) + 360f) % 360f
            val payload = mapOf(
                "partner_id" to partnerId,
                "role" to role,
                "vehicle_type" to (vehicleType ?: ""),
                "rating" to rating,
                "lat" to lat,
                "lng" to lng,
                "heading" to normHeading,
                "updated_at" to System.currentTimeMillis()
            )
            db().getReference("$ROOT/captains/$partnerId").setValue(payload)
        }
    }

    fun removeCaptain(partnerId: Long) {
        if (partnerId <= 0L || !isSignedIn()) return
        runCatching {
            db().getReference("$ROOT/captains/$partnerId").removeValue()
        }
    }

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
        if (!isSignedIn()) return false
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
        if (!isSignedIn()) return
        runCatching {
            val callRef = db().getReference("$ROOT/calls/$callId")
            callRef.child("sdp_answer").setValue(sdpAnswer)
            callRef.child("status").setValue("connected")
            callRef.child("updated_at").setValue(System.currentTimeMillis())
        }
    }

    fun writeCallStatus(callId: Long, status: String) {
        if (!isSignedIn()) return
        runCatching {
            val callRef = db().getReference("$ROOT/calls/$callId")
            callRef.child("status").setValue(status)
            callRef.child("updated_at").setValue(System.currentTimeMillis())
        }
    }

    fun signOut() {
        lastAuthMs = 0L
        runCatching { auth().signOut() }
    }

    fun observeChatMessages(
        threadId: Long,
        onNewMessage: (com.hingoli.delivery.data.model.RtcChatMessage) -> Unit
    ): () -> Unit {
        val ref = runCatching { db().getReference("$ROOT/chats/$threadId/messages") }.getOrNull() ?: return {}
        val seenIds = HashSet<Long>()
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val msgId = (snapshot.child("message_id").value as? Number)?.toLong()
                    ?: snapshot.key?.toLongOrNull() ?: return
                if (!seenIds.add(msgId)) return
                val text = snapshot.child("message_text").value as? String ?: return
                val msg = com.hingoli.delivery.data.model.RtcChatMessage(
                    messageId = msgId,
                    threadId = threadId,
                    senderType = snapshot.child("sender_type").value as? String ?: "customer",
                    senderName = snapshot.child("sender_name").value as? String ?: "",
                    messageText = text,
                    isRead = (snapshot.child("is_read").value as? Number)?.toInt() ?: 0,
                    createdAt = snapshot.child("created_at").value as? String
                )
                onNewMessage(msg)
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onChildRemoved(snapshot: DataSnapshot) = Unit
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onCancelled(error: DatabaseError) = Unit
        }
        runCatching { ref.addChildEventListener(listener) }
        return { runCatching { ref.removeEventListener(listener) } }
    }

    fun observePartnerThreads(
        partnerId: Long,
        onChanged: () -> Unit
    ): () -> Unit {
        val ref = runCatching { db().getReference("$ROOT/partner_threads/$partnerId") }.getOrNull() ?: return {}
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

    /**
     * Live <100ms incoming-call watcher (/hc_live/partner_incoming_calls/{partnerId}).
     * Ensures ringing calls reach open Partner apps instantly even if FCM is dropped/throttled.
     */
    fun observeIncomingCalls(
        partnerId: Long,
        onIncoming: (com.hingoli.delivery.data.model.WebRtcCallInfo) -> Unit,
        onRemoved: (Long) -> Unit
    ): () -> Unit {
        val ref = runCatching { db().getReference("$ROOT/partner_incoming_calls/$partnerId") }.getOrNull() ?: return {}
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val callId = (snapshot.child("call_id").value as? Number)?.toLong()
                    ?: snapshot.key?.toLongOrNull() ?: return
                val status = snapshot.child("status").value as? String ?: "ringing"
                if (status != "ringing") return
                val createdMs = (snapshot.child("created_at_ms").value as? Number)?.toLong() ?: 0L
                if (createdMs > 0L && (System.currentTimeMillis() - createdMs) > 90_000L) return
                onIncoming(
                    com.hingoli.delivery.data.model.WebRtcCallInfo(
                        callId = callId,
                        callerType = snapshot.child("caller_type").value as? String ?: "customer",
                        callerId = (snapshot.child("caller_id").value as? Number)?.toLong() ?: 0L,
                        callerName = snapshot.child("caller_name").value as? String ?: "Hingoli Customer",
                        calleeId = (snapshot.child("callee_id").value as? Number)?.toLong() ?: partnerId,
                        calleeName = snapshot.child("callee_name").value as? String ?: "Partner",
                        listingId = (snapshot.child("listing_id").value as? Number)?.toLong(),
                        listingTitle = snapshot.child("listing_title").value as? String,
                        status = status,
                        sdpOffer = snapshot.child("sdp_offer").value as? String
                    )
                )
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

    fun observeRideOffers(
        vehicleCategory: String,
        onOfferAdded: (Long) -> Unit
    ): () -> Unit {
        val ref = runCatching { db().getReference("$ROOT/ride_offers/$vehicleCategory") }.getOrNull() ?: return {}
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val bid = (snapshot.child("booking_id").value as? Number)?.toLong()
                    ?: snapshot.key?.toLongOrNull() ?: return
                onOfferAdded(bid)
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onChildRemoved(snapshot: DataSnapshot) = Unit
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onCancelled(error: DatabaseError) = Unit
        }
        runCatching { ref.addChildEventListener(listener) }
        return { runCatching { ref.removeEventListener(listener) } }
    }

    fun observeDeliveryOffers(
        onOfferAdded: (Long) -> Unit
    ): () -> Unit {
        val ref = runCatching { db().getReference("$ROOT/delivery_offers") }.getOrNull() ?: return {}
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val oid = (snapshot.child("order_id").value as? Number)?.toLong()
                    ?: snapshot.key?.toLongOrNull() ?: return
                onOfferAdded(oid)
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onChildRemoved(snapshot: DataSnapshot) = Unit
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) = Unit
            override fun onCancelled(error: DatabaseError) = Unit
        }
        runCatching { ref.addChildEventListener(listener) }
        return { runCatching { ref.removeEventListener(listener) } }
    }
}
