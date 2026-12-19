package com.hingoli.delivery.ui.partner

import android.content.Context
import android.media.AudioManager
import org.webrtc.*

/**
 * Clean peer-to-peer WebRTC voice call engine using Google STUN servers.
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

    fun init() {
        if (factory != null) return
        val opts = PeerConnectionFactory.InitializationOptions.builder(context.applicationContext)
            .setEnableInternalTracer(false)
            .createInitializationOptions()
        PeerConnectionFactory.initialize(opts)
        factory = PeerConnectionFactory.builder().createPeerConnectionFactory()
    }

    private fun ensurePeerConnection(): PeerConnection? {
        init()
        peerConnection?.let { return it }
        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()
        )
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
        }
        val pc = factory?.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) {}
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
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

        val constraints = MediaConstraints()
        audioSource = factory?.createAudioSource(constraints)
        localAudioTrack = factory?.createAudioTrack("HC_PARTNER_AUDIO", audioSource)
        localAudioTrack?.setEnabled(true)
        localAudioTrack?.let { pc.addTrack(it, listOf("HC_STREAM")) }

        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.isSpeakerphoneOn = false
        peerConnection = pc
        return pc
    }

    fun answerOffer(remoteOfferSdp: String, onAnswerReady: (String) -> Unit, onError: (String) -> Unit) {
        val pc = ensurePeerConnection() ?: return onError("WebRTC unavailable")
        val offer = SessionDescription(SessionDescription.Type.OFFER, remoteOfferSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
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
        peerConnection?.addIceCandidate(IceCandidate(sdpMid, mLineIndex, candidateSdp))
    }

    fun setMuted(muted: Boolean) {
        localAudioTrack?.setEnabled(!muted)
    }

    fun setSpeaker(enabled: Boolean) {
        audioManager.isSpeakerphoneOn = enabled
    }

    fun release() {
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
