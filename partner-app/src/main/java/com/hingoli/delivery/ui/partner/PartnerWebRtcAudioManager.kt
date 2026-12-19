package com.hingoli.delivery.ui.partner

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.webrtc.*
import org.webrtc.audio.JavaAudioDeviceModule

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

private object PartnerWebRtcRuntime {
    @Volatile
    var initialized = false

    fun ensureInitialized(appContext: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val opts = PeerConnectionFactory.InitializationOptions.builder(appContext)
                .setEnableInternalTracer(false)
                .createInitializationOptions()
            PeerConnectionFactory.initialize(opts)
            initialized = true
        }
    }
}

/**
 * Production-grade 2-way WebRTC voice engine compatible with Android 8 (API 26) through Android 16 (API 36).
 *  - Guarded one-time factory init + JavaAudioDeviceModule
 *  - Google/Cloudflare STUN + OpenRelay TURN (UDP & TCP 443) for Indian Jio/Airtel CGNAT
 *  - Local & remote ICE buffering (zero lost candidates)
 *  - Main-thread callback dispatch (zero Compose/native thread crashes)
 *  - 5s grace window on transient DISCONNECTED before ending call
 *  - API 31+ setCommunicationDevice() + AudioFocusRequest
 */
class PartnerWebRtcAudioManager(
    private val context: Context,
    private val onLocalIceCandidate: (sdpMid: String?, mLineIndex: Int, candidateSdp: String) -> Unit,
    private val onConnected: () -> Unit,
    private val onDisconnected: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var audioDeviceModule: JavaAudioDeviceModule? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    @Volatile private var remoteDescSet = false
    private val pendingRemoteIce = mutableListOf<IceCandidate>()
    @Volatile private var disposed = false
    private var disconnectGraceRunnable: Runnable? = null

    private fun ensurePeerConnection(): PeerConnection? {
        if (disposed) return null
        val appCtx = context.applicationContext
        PartnerWebRtcRuntime.ensureInitialized(appCtx)
        if (factory == null) {
            val adm = runCatching {
                JavaAudioDeviceModule.builder(appCtx)
                    .setUseHardwareAcousticEchoCanceler(true)
                    .setUseHardwareNoiseSuppressor(true)
                    .createAudioDeviceModule()
            }.getOrNull()
            audioDeviceModule = adm
            factory = PeerConnectionFactory.builder()
                .apply { if (adm != null) setAudioDeviceModule(adm) }
                .createPeerConnectionFactory()
        }
        peerConnection?.let { return it }

        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer(),
            PeerConnection.IceServer.builder("turn:openrelay.metered.ca:80")
                .setUsername("openrelayproject")
                .setPassword("openrelayproject")
                .createIceServer(),
            PeerConnection.IceServer.builder("turn:openrelay.metered.ca:443")
                .setUsername("openrelayproject")
                .setPassword("openrelayproject")
                .createIceServer(),
            PeerConnection.IceServer.builder("turn:openrelay.metered.ca:443?transport=tcp")
                .setUsername("openrelayproject")
                .setPassword("openrelayproject")
                .createIceServer()
        )
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
        }
        val pc = factory?.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) {
                Log.d("PartnerWebRTC", "signaling=$state")
            }
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                Log.d("PartnerWebRTC", "ice=$state")
                mainHandler.post {
                    if (disposed) return@post
                    when (state) {
                        PeerConnection.IceConnectionState.CONNECTED,
                        PeerConnection.IceConnectionState.COMPLETED -> {
                            disconnectGraceRunnable?.let { mainHandler.removeCallbacks(it) }
                            disconnectGraceRunnable = null
                            onConnected()
                        }
                        PeerConnection.IceConnectionState.DISCONNECTED -> {
                            if (disconnectGraceRunnable == null) {
                                val r = Runnable {
                                    disconnectGraceRunnable = null
                                    if (!disposed) onDisconnected()
                                }
                                disconnectGraceRunnable = r
                                mainHandler.postDelayed(r, 6_000L)
                            }
                        }
                        PeerConnection.IceConnectionState.FAILED,
                        PeerConnection.IceConnectionState.CLOSED -> {
                            disconnectGraceRunnable?.let { mainHandler.removeCallbacks(it) }
                            disconnectGraceRunnable = null
                            onDisconnected()
                        }
                        else -> Unit
                    }
                }
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidate(candidate: IceCandidate?) {
                candidate ?: return
                mainHandler.post {
                    if (!disposed) onLocalIceCandidate(candidate.sdpMid, candidate.sdpMLineIndex, candidate.sdp)
                }
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
            override fun onAddStream(stream: MediaStream?) {}
            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(dc: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                Log.d("PartnerWebRTC", "Remote audio track received!")
            }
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

        activateVoiceAudioMode(speaker = false)
        peerConnection = pc
        return pc
    }

    private fun activateVoiceAudioMode(speaker: Boolean) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs)
                    .setOnAudioFocusChangeListener {}
                    .build()
                focusRequest = req
                audioManager.requestAudioFocus(req)
            }
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            setSpeaker(speaker)
        }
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

    private fun sdpAudioConstraints() = MediaConstraints().apply {
        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
    }

    fun createOffer(onOfferReady: (String) -> Unit, onError: (String) -> Unit) {
        val pc = ensurePeerConnection() ?: return mainHandler.post { onError("WebRTC unavailable") }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                desc ?: return mainHandler.post { onError("Empty SDP offer") }
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() { mainHandler.post { if (!disposed) onOfferReady(desc.description) } }
                    override fun onSetFailure(err: String?) { mainHandler.post { if (!disposed) onError(err ?: "Set local offer failed") } }
                }, desc)
            }
            override fun onCreateFailure(err: String?) { mainHandler.post { if (!disposed) onError(err ?: "Create offer failed") } }
        }, sdpAudioConstraints())
    }

    fun setRemoteAnswer(sdpAnswer: String, onSet: () -> Unit = {}) {
        val pc = peerConnection ?: return
        val answer = SessionDescription(SessionDescription.Type.ANSWER, sdpAnswer)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescSet = true
                flushPendingRemoteIce()
                mainHandler.post { if (!disposed) onSet() }
            }
            override fun onSetFailure(err: String?) {
                Log.w("PartnerWebRTC", "setRemoteAnswer failed: $err")
            }
        }, answer)
    }

    fun answerOffer(remoteOfferSdp: String, onAnswerReady: (String) -> Unit, onError: (String) -> Unit) {
        val pc = ensurePeerConnection() ?: return mainHandler.post { onError("WebRTC unavailable") }
        val offer = SessionDescription(SessionDescription.Type.OFFER, remoteOfferSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescSet = true
                flushPendingRemoteIce()
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(answerDesc: SessionDescription?) {
                        answerDesc ?: return mainHandler.post { onError("Empty SDP answer") }
                        pc.setLocalDescription(object : SimpleSdpObserver() {
                            override fun onSetSuccess() { mainHandler.post { if (!disposed) onAnswerReady(answerDesc.description) } }
                            override fun onSetFailure(err: String?) { mainHandler.post { if (!disposed) onError(err ?: "Set local answer failed") } }
                        }, answerDesc)
                    }
                    override fun onCreateFailure(err: String?) { mainHandler.post { if (!disposed) onError(err ?: "Create answer failed") } }
                }, sdpAudioConstraints())
            }
            override fun onSetFailure(err: String?) { mainHandler.post { if (!disposed) onError(err ?: "Set remote offer failed") } }
        }, offer)
    }

    fun addRemoteIce(sdpMid: String?, mLineIndex: Int, candidateSdp: String) {
        if (disposed) return
        val candidate = IceCandidate(sdpMid, mLineIndex, candidateSdp)
        val pc = peerConnection
        if (pc != null && remoteDescSet) {
            runCatching { pc.addIceCandidate(candidate) }
        } else {
            synchronized(pendingRemoteIce) { pendingRemoteIce.add(candidate) }
        }
    }

    fun setMuted(muted: Boolean) {
        runCatching { localAudioTrack?.setEnabled(!muted) }
    }

    fun setSpeaker(enabled: Boolean) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val targetType = if (enabled) AudioDeviceInfo.TYPE_BUILTIN_SPEAKER else AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                val dev = audioManager.availableCommunicationDevices.firstOrNull { it.type == targetType }
                if (dev != null) audioManager.setCommunicationDevice(dev)
            } else {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = enabled
            }
        }
    }

    fun release() {
        if (disposed) return
        disposed = true
        remoteDescSet = false
        disconnectGraceRunnable?.let { mainHandler.removeCallbacks(it) }
        disconnectGraceRunnable = null
        synchronized(pendingRemoteIce) { pendingRemoteIce.clear() }
        // Defer dispose slightly off the WebRTC observer callback stack to avoid native deadlock
        val pc = peerConnection
        val track = localAudioTrack
        val src = audioSource
        val adm = audioDeviceModule
        val fac = factory
        val focus = focusRequest
        peerConnection = null
        localAudioTrack = null
        audioSource = null
        audioDeviceModule = null
        factory = null
        focusRequest = null
        mainHandler.post {
            runCatching { pc?.close() }
            runCatching { pc?.dispose() }
            runCatching { track?.dispose() }
            runCatching { src?.dispose() }
            runCatching { adm?.release() }
            runCatching { fac?.dispose() }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    audioManager.clearCommunicationDevice()
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.isSpeakerphoneOn = false
                }
                audioManager.mode = AudioManager.MODE_NORMAL
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focus != null) {
                    audioManager.abandonAudioFocusRequest(focus)
                }
            }
        }
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(err: String?) {}
        override fun onSetFailure(err: String?) {}
    }
}
