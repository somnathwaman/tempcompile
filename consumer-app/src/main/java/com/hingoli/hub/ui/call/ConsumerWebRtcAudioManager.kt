package com.hingoli.hub.ui.call

import com.hingoli.hub.ui.theme.*

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.webrtc.*
import org.webrtc.audio.JavaAudioDeviceModule

private object ConsumerWebRtcRuntime {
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
 *  - 6s grace window on transient DISCONNECTED before ending call
 *  - API 31+ setCommunicationDevice() + AudioFocusRequest
 */
class ConsumerWebRtcAudioManager(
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
        ConsumerWebRtcRuntime.ensureInitialized(appCtx)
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

        val configuredIce = com.hingoli.core.config.HingoliRemoteConfigStore.current.webrtcIceServers
            .ifEmpty { com.hingoli.core.config.RemoteBootstrapData.defaultIceServers() }
        val iceServers = configuredIce.mapNotNull { srv ->
            val u = srv.urls.trim()
            if (u.isEmpty()) return@mapNotNull null
            val b = PeerConnection.IceServer.builder(u)
            if (!srv.username.isNullOrBlank()) b.setUsername(srv.username)
            if (!srv.credential.isNullOrBlank()) b.setPassword(srv.credential)
            b.createIceServer()
        }
        val config = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
        }
        val pc = factory?.createPeerConnection(config, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) {
                Log.d("ConsumerWebRTC", "signaling=$state")
            }
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                Log.d("ConsumerWebRTC", "ice=$state")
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
                Log.d("ConsumerWebRTC", "Remote audio track received!")
            }
        }) ?: return null

        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
        }
        audioSource = factory?.createAudioSource(constraints)
        localAudioTrack = factory?.createAudioTrack("HC_CONSUMER_AUDIO", audioSource)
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

    private fun sdpAudioConstraints() = MediaConstraints().apply {
        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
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
        val pc = ensurePeerConnection() ?: run {
            mainHandler.post { onError("WebRTC unavailable") }
            return
        }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null) {
                    mainHandler.post { onError("Empty SDP offer") }
                    return
                }
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() { mainHandler.post { if (!disposed) onOfferReady(desc.description) } }
                    override fun onSetFailure(err: String?) { mainHandler.post { if (!disposed) onError(err ?: "Set local offer failed") } }
                }, desc)
            }
            override fun onCreateFailure(err: String?) { mainHandler.post { if (!disposed) onError(err ?: "Create offer failed") } }
        }, sdpAudioConstraints())
    }

    fun answerOffer(remoteOfferSdp: String, onAnswerReady: (String) -> Unit, onError: (String) -> Unit) {
        val pc = ensurePeerConnection() ?: run {
            mainHandler.post { onError("WebRTC unavailable") }
            return
        }
        val offer = SessionDescription(SessionDescription.Type.OFFER, remoteOfferSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescSet = true
                flushPendingRemoteIce()
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(answerDesc: SessionDescription?) {
                        if (answerDesc == null) {
                            mainHandler.post { onError("Empty SDP answer") }
                            return
                        }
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

    fun setRemoteAnswer(sdpAnswer: String) {
        val pc = peerConnection ?: return
        val answer = SessionDescription(SessionDescription.Type.ANSWER, sdpAnswer)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescSet = true
                flushPendingRemoteIce()
            }
        }, answer)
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

@Composable
fun WebRtcOutgoingCallDialog(
    calleeName: String,
    listingId: Long,
    listingTitle: String,
    partnerId: Long,
    superAppViewModel: SuperAppViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusText by remember { mutableStateOf("Starting in-app call...") }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeaker by remember { mutableStateOf(false) }
    var callId by remember { mutableStateOf<Long?>(null) }
    var remoteAnswerApplied by remember { mutableStateOf(false) }
    var lastIceId by remember { mutableStateOf(0L) }
    var remainingSeconds by remember { mutableStateOf(300) }
    val isConnected = remoteAnswerApplied && statusText.contains("Connected", ignoreCase = true)
    val isRinging = !remoteAnswerApplied &&
        (statusText.contains("Ringing", ignoreCase = true) ||
            statusText.contains("Starting", ignoreCase = true) ||
            statusText.contains("Waiting", ignoreCase = true))
    val ringbackPlayer = remember { com.hingoli.core.call.CallRingbackPlayer() }

    // Play authentic phone ringback tone ("trring... trring...") while caller waits for answer
    LaunchedEffect(isRinging) {
        if (isRinging) ringbackPlayer.start() else ringbackPlayer.stop()
    }
    DisposableEffect(Unit) {
        onDispose { ringbackPlayer.stop() }
    }
    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val mgr = remember { mutableStateOf<ConsumerWebRtcAudioManager?>(null) }
    val pendingLocalIce = remember { mutableListOf<Triple<String?, Int, String>>() }

    var showMicRationale by remember { mutableStateOf(!hasMicPerm) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPerm = granted
        if (!granted) statusText = "Microphone permission required"
    }

    if (showMicRationale && !hasMicPerm) {
        com.hingoli.hub.ui.components.MicrophoneRationaleDialog(
            onAllow = {
                showMicRationale = false
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onDismiss = {
                showMicRationale = false
                statusText = "Microphone permission required for voice call"
                onDismiss()
            }
        )
    }

    LaunchedEffect(hasMicPerm) {
        if (!hasMicPerm) {
            return@LaunchedEffect
        }
        superAppViewModel.ensureRtdbSignedIn()
        val engine = ConsumerWebRtcAudioManager(
            context = context,
            onLocalIceCandidate = { mid, idx, sdp ->
                val cid = callId
                if (cid != null) {
                    scope.launch { superAppViewModel.sendWebRtcIce(cid, mid, idx, sdp) }
                } else {
                    synchronized(pendingLocalIce) { pendingLocalIce.add(Triple(mid, idx, sdp)) }
                }
            },
            onConnected = {
                statusText = "Connected (In-App Voice)"
                com.hingoli.core.telemetry.HingoliTelemetry.logEvent(
                    com.hingoli.core.telemetry.HingoliTelemetry.Events.CALL_CONNECTED,
                    mapOf("direction" to "customer_to_partner", "call_id" to (callId ?: 0L))
                )
            },
            onDisconnected = { statusText = "Call ended" }
        )
        mgr.value = engine
        engine.createOffer(
            onOfferReady = { offerSdp ->
                scope.launch {
                    val initRes = superAppViewModel.initiateWebRtcCall(
                        partnerId = partnerId,
                        listingId = listingId,
                        listingTitle = listingTitle,
                        sdpOffer = offerSdp
                    )
                    if (initRes != null) {
                        val createdId = initRes.callId
                        com.hingoli.core.telemetry.HingoliTelemetry.logEvent(
                            com.hingoli.core.telemetry.HingoliTelemetry.Events.CALL_INITIATE,
                            mapOf("direction" to "customer_to_partner", "partner_id" to partnerId, "fcm_pushed" to initRes.fcmPushed)
                        )
                        superAppViewModel.ensureRtdbSignedIn()
                        callId = createdId
                        statusText = if (initRes.fcmPushed) {
                            "Ringing $calleeName..."
                        } else {
                            "Waiting for $calleeName to open app..."
                        }
                        val buffered = synchronized(pendingLocalIce) {
                            val c = pendingLocalIce.toList()
                            pendingLocalIce.clear()
                            c
                        }
                        buffered.forEach { (mid, idx, sdp) ->
                            superAppViewModel.sendWebRtcIce(createdId, mid, idx, sdp)
                        }
                    } else {
                        com.hingoli.core.telemetry.HingoliTelemetry.logEvent(
                            com.hingoli.core.telemetry.HingoliTelemetry.Events.CALL_FAILED,
                            mapOf("reason" to "initiate_failed", "partner_id" to partnerId)
                        )
                        statusText = "Could not reach owner"
                    }
                }
            },
            onError = { err ->
                com.hingoli.core.telemetry.HingoliTelemetry.logEvent(
                    com.hingoli.core.telemetry.HingoliTelemetry.Events.CALL_FAILED,
                    mapOf("reason" to err.take(60), "partner_id" to partnerId)
                )
                statusText = err
            }
        )
    }

    // Instant Firebase RTDB signaling listener (<100ms SDP answer, ICE & hangup!)
    DisposableEffect(callId) {
        val cid = callId ?: return@DisposableEffect onDispose {}
        var detach: () -> Unit = {}
        val job = scope.launch {
            if (superAppViewModel.ensureRtdbSignedIn()) {
                detach = ConsumerRtdbLive.observeCall(
                    callId = cid,
                    mySide = "caller",
                    onAnswer = { ans ->
                        if (!remoteAnswerApplied && ans.isNotBlank()) {
                            mgr.value?.setRemoteAnswer(ans)
                            remoteAnswerApplied = true
                            statusText = "Connecting audio..."
                        }
                    },
                    onRemoteIce = { mid, idx, cand -> mgr.value?.addRemoteIce(mid, idx, cand) },
                    onStatus = { st ->
                        if (st in listOf("ended", "rejected", "missed")) {
                            statusText = "Call $st"
                            mgr.value?.release()
                            onDismiss()
                        }
                    }
                )
            }
        }
        onDispose {
            job.cancel()
            detach()
        }
    }

    // Hard 5-minute (300s) call duration limit with live countdown and auto-disconnect
    LaunchedEffect(callId, isConnected) {
        val cid = callId ?: return@LaunchedEffect
        if (!isConnected) return@LaunchedEffect
        remainingSeconds = 300
        while (remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds--
        }
        statusText = "5-minute limit reached — ending call"
        superAppViewModel.endWebRtcCall(cid)
        mgr.value?.release()
        delay(600L)
        onDismiss()
    }

    DisposableEffect(Unit) {
        onDispose {
            val cid = callId
            mgr.value?.release()
            if (cid != null) {
                superAppViewModel.endWebRtcCall(cid)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0F2942)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(60.dp))
                    Text(statusText, color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp)
                    if (isConnected) {
                        val mm = remainingSeconds / 60
                        val ss = remainingSeconds % 60
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = if (remainingSeconds <= 30) ErrorRed.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = String.format(java.util.Locale.US, "%02d:%02d left • Max 5 min", mm, ss),
                                color = if (remainingSeconds <= 30) Color(0xFFFCA5A5) else Color(0xFF86EFAC),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Box(
                        modifier = Modifier.size(96.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Business, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(calleeName, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(listingTitle, color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp)
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.navigationBarsPadding().padding(bottom = 52.dp)
                ) {
                    FloatingActionButton(
                        onClick = {
                            isMuted = !isMuted
                            mgr.value?.setMuted(isMuted)
                        },
                        containerColor = if (isMuted) WarningOrange else Color.White.copy(alpha = 0.2f)
                    ) {
                        Icon(if (isMuted) Icons.Default.MicOff else Icons.Default.Mic, contentDescription = "Mute", tint = Color.White)
                    }
                    FloatingActionButton(
                        onClick = {
                            isSpeaker = !isSpeaker
                            mgr.value?.setSpeaker(isSpeaker)
                        },
                        containerColor = if (isSpeaker) Primary else Color.White.copy(alpha = 0.2f)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = "Speaker", tint = Color.White)
                    }
                    FloatingActionButton(
                        onClick = {
                            callId?.let { superAppViewModel.endWebRtcCall(it) }
                            mgr.value?.release()
                            onDismiss()
                        },
                        containerColor = ErrorRed
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = "End Call", tint = Color.White)
                    }
                }
            }
        }
    }
}
