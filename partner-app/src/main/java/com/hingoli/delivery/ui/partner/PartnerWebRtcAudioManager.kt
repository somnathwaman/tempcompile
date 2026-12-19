package com.hingoli.delivery.ui.partner

import android.content.Context
import android.media.AudioManager
import android.util.Log
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.webrtc.*

data class PartnerOutgoingCallRequest(
    val customerPhone: String,
    val customerName: String,
    val contextLabel: String
)

object PartnerCallBus {
    private val _requests = MutableSharedFlow<PartnerOutgoingCallRequest>(extraBufferCapacity = 4)
    val requests: SharedFlow<PartnerOutgoingCallRequest> = _requests.asSharedFlow()

    fun requestCall(phone: String, name: String, contextLabel: String = "Hingoli Connect Call") {
        val clean = phone.trim()
        if (clean.isNotEmpty()) {
            _requests.tryEmit(PartnerOutgoingCallRequest(clean, name.ifBlank { "Customer" }, contextLabel))
        }
    }
}

/**
 * Clean peer-to-peer WebRTC voice call engine (2-way: caller & callee).
 * Buffers remote ICE candidates until remote SDP is set so zero candidates are lost.
 * Powered by io.getstream:stream-webrtc-android:1.3.10 (16 KB page-size aligned).
 */
class PartnerWebRtcAudioManager(
    private val context: Context,
    private val onLocalIceCandidate: (sdpMid: String?, mLineIndex: Int, candidateSdp: String) -> Unit,
    private val onConnected: () -> Unit,
    private val onDisconnected: () -> Unit
) {
    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var remoteDescSet = false
    private val pendingRemoteIce = mutableListOf<IceCandidate>()
    private var disposed = false

    fun init() {
        if (factory != null) return
        val opts = PeerConnectionFactory.InitializationOptions.builder(context.applicationContext)
            .setEnableInternalTracer(false)
            .createInitializationOptions()
        PeerConnectionFactory.initialize(opts)
        factory = PeerConnectionFactory.builder().createPeerConnectionFactory()
    }

    private fun ensurePeerConnection(): PeerConnection? {
        if (disposed) return null
        init()
        peerConnection?.let { return it }
        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer()
        )
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }
        val pc = factory?.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) {
                Log.d("PartnerWebRTC", "signaling=$state")
            }
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                Log.d("PartnerWebRTC", "ice=$state")
                when (state) {
                    PeerConnection.IceConnectionState.CONNECTED,
                    PeerConnection.IceConnectionState.COMPLETED -> onConnected()
                    PeerConnection.IceConnectionState.DISCONNECTED,
                    PeerConnection.IceConnectionState.FAILED,
                    PeerConnection.IceConnectionState.CLOSED -> onDisconnected()
                    else -> Unit
                }
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidate(candidate: IceCandidate?) {
                candidate?.let { onLocalIceCandidate(it.sdpMid, it.sdpMLineIndex, it.sdp) }
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
            override fun onAddStream(stream: MediaStream?) {}
            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(dc: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {}
        }) ?: return null

        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
        }
        audioSource = factory?.createAudioSource(constraints)
        localAudioTrack = factory?.createAudioTrack("HC_PARTNER_AUDIO", audioSource)
        localAudioTrack?.setEnabled(true)
        localAudioTrack?.let { pc.addTrack(it, listOf("HC_STREAM")) }

        runCatching {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = false
        }
        peerConnection = pc
        return pc
    }

    private fun flushPendingRemoteIce() {
        val pc = peerConnection ?: return
        val copy = synchronized(pendingRemoteIce) {
            val c = pendingRemoteIce.toList()
            pendingRemoteIce.clear()
            c
        }
        copy.forEach { runCatching { pc.addIceCandidate(it) } }
    }

    fun createOffer(onOfferReady: (String) -> Unit, onError: (String) -> Unit) {
        val pc = ensurePeerConnection() ?: return onError("WebRTC unavailable")
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
        }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                desc ?: return onError("Empty SDP offer")
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() = onOfferReady(desc.description)
                    override fun onSetFailure(err: String?) = onError(err ?: "Set local offer failed")
                }, desc)
            }
            override fun onCreateFailure(err: String?) = onError(err ?: "Create offer failed")
        }, constraints)
    }

    fun setRemoteAnswer(sdpAnswer: String, onSet: () -> Unit = {}) {
        val pc = peerConnection ?: return
        val answer = SessionDescription(SessionDescription.Type.ANSWER, sdpAnswer)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescSet = true
                flushPendingRemoteIce()
                onSet()
            }
            override fun onSetFailure(err: String?) {
                Log.w("PartnerWebRTC", "setRemoteAnswer failed: $err")
            }
        }, answer)
    }

    fun answerOffer(remoteOfferSdp: String, onAnswerReady: (String) -> Unit, onError: (String) -> Unit) {
        val pc = ensurePeerConnection() ?: return onError("WebRTC unavailable")
        val offer = SessionDescription(SessionDescription.Type.OFFER, remoteOfferSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescSet = true
                flushPendingRemoteIce()
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(answerDesc: SessionDescription?) {
                        answerDesc ?: return onError("Empty SDP answer")
                        pc.setLocalDescription(object : SimpleSdpObserver() {
                            override fun onSetSuccess() = onAnswerReady(answerDesc.description)
                            override fun onSetFailure(err: String?) = onError(err ?: "Set local answer failed")
                        }, answerDesc)
                    }
                    override fun onCreateFailure(err: String?) = onError(err ?: "Create answer failed")
                }, MediaConstraints())
            }
            override fun onSetFailure(err: String?) = onError(err ?: "Set remote offer failed")
        }, offer)
    }

    fun addRemoteIce(sdpMid: String?, mLineIndex: Int, candidateSdp: String) {
        val candidate = IceCandidate(sdpMid, mLineIndex, candidateSdp)
        val pc = peerConnection
        if (pc != null && remoteDescSet) {
            runCatching { pc.addIceCandidate(candidate) }
        } else {
            synchronized(pendingRemoteIce) { pendingRemoteIce.add(candidate) }
        }
    }

    fun setMuted(muted: Boolean) {
        localAudioTrack?.setEnabled(!muted)
    }

    fun setSpeaker(enabled: Boolean) {
        runCatching { audioManager.isSpeakerphoneOn = enabled }
    }

    fun release() {
        disposed = true
        remoteDescSet = false
        synchronized(pendingRemoteIce) { pendingRemoteIce.clear() }
        runCatching {
            peerConnection?.close()
            peerConnection?.dispose()
            localAudioTrack?.dispose()
            audioSource?.dispose()
            audioManager.mode = AudioManager.MODE_NORMAL
            audioManager.isSpeakerphoneOn = false
        }
        peerConnection = null
        localAudioTrack = null
        audioSource = null
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(err: String?) {}
        override fun onSetFailure(err: String?) {}
    }
}
