package com.hingoli.hub.ui.call

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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

/**
 * Clean peer-to-peer WebRTC voice caller using Google STUN.
 * Uses io.getstream:stream-webrtc-android:1.3.10 (16 KB page-size aligned).
 */
class ConsumerWebRtcAudioManager(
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

    private fun ensurePeerConnection(): PeerConnection? {
        if (disposed) return null
        if (factory == null) {
            val opts = PeerConnectionFactory.InitializationOptions.builder(context.applicationContext)
                .setEnableInternalTracer(false)
                .createInitializationOptions()
            PeerConnectionFactory.initialize(opts)
            factory = PeerConnectionFactory.builder().createPeerConnectionFactory()
        }
        peerConnection?.let { return it }
        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer()
        )
        val config = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }
        val pc = factory?.createPeerConnection(config, object : PeerConnection.Observer {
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

        audioSource = factory?.createAudioSource(MediaConstraints())
        localAudioTrack = factory?.createAudioTrack("HC_CONSUMER_AUDIO", audioSource)
        localAudioTrack?.setEnabled(true)
        localAudioTrack?.let { pc.addTrack(it, listOf("HC_STREAM")) }

        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.isSpeakerphoneOn = false
        peerConnection = pc
        return pc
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

    private fun flushPendingRemoteIce() {
        val pc = peerConnection ?: return
        val copy = synchronized(pendingRemoteIce) {
            val c = pendingRemoteIce.toList()
            pendingRemoteIce.clear()
            c
        }
        copy.forEach { runCatching { pc.addIceCandidate(it) } }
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
    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val mgr = remember {
        mutableStateOf<ConsumerWebRtcAudioManager?>(null)
    }
    val pendingLocalIce = remember { mutableListOf<Triple<String?, Int, String>>() }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPerm = granted
        if (!granted) {
            statusText = "Microphone permission required"
        }
    }

    LaunchedEffect(hasMicPerm) {
        if (!hasMicPerm) {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return@LaunchedEffect
        }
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
            onConnected = { statusText = "Connected (In-App Voice)" },
            onDisconnected = { statusText = "Call ended" }
        )
        mgr.value = engine
        engine.createOffer(
            onOfferReady = { offerSdp ->
                scope.launch {
                    val createdId = superAppViewModel.initiateWebRtcCall(
                        partnerId = partnerId,
                        listingId = listingId,
                        listingTitle = listingTitle,
                        sdpOffer = offerSdp
                    )
                    if (createdId != null) {
                        callId = createdId
                        statusText = "Ringing $calleeName..."
                        // Flush ALL ICE candidates gathered while callId was null!
                        val buffered = synchronized(pendingLocalIce) {
                            val c = pendingLocalIce.toList()
                            pendingLocalIce.clear()
                            c
                        }
                        buffered.forEach { (mid, idx, sdp) ->
                            superAppViewModel.sendWebRtcIce(createdId, mid, idx, sdp)
                        }
                    } else {
                        statusText = "Could not reach owner"
                    }
                }
            },
            onError = { err -> statusText = err }
        )
    }

    LaunchedEffect(callId) {
        val cid = callId ?: return@LaunchedEffect
        var attempts = 0
        while (attempts < 60) {
            attempts++
            // Once SDP answer applied & P2P audio is flowing, relax polling 10x (pure P2P audio!)
            val pollIntervalMs = if (remoteAnswerApplied && statusText.contains("Connected", ignoreCase = true)) {
                15_000L
            } else {
                2_000L
            }
            val st = superAppViewModel.pollWebRtcCallState(cid, lastIceId)
            if (st != null) {
                if (!remoteAnswerApplied && !st.sdpAnswer.isNullOrBlank()) {
                    mgr.value?.setRemoteAnswer(st.sdpAnswer)
                    remoteAnswerApplied = true
                    statusText = "Connecting audio..."
                }
                st.peerIce.forEach { ice ->
                    mgr.value?.addRemoteIce(ice.sdpMid, ice.sdpMLineIndex, ice.candidateSdp)
                    if (ice.candidateId > lastIceId) lastIceId = ice.candidateId
                }
                if (st.status in listOf("ended", "rejected", "missed")) {
                    statusText = "Call ${st.status}"
                    mgr.value?.release()
                    delay(800)
                    onDismiss()
                    break
                }
            }
            delay(pollIntervalMs)
        }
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
                    Text(listingTitle, color = Color.White.copy(alpha = 0.78f), fontSize = 13.5.sp)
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
                        containerColor = if (isMuted) Color(0xFFEA580C) else Color.White.copy(alpha = 0.2f)
                    ) {
                        Icon(if (isMuted) Icons.Default.MicOff else Icons.Default.Mic, contentDescription = "Mute", tint = Color.White)
                    }
                    FloatingActionButton(
                        onClick = {
                            isSpeaker = !isSpeaker
                            mgr.value?.setSpeaker(isSpeaker)
                        },
                        containerColor = if (isSpeaker) Color(0xFF116DB6) else Color.White.copy(alpha = 0.2f)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = "Speaker", tint = Color.White)
                    }
                    FloatingActionButton(
                        onClick = {
                            callId?.let { superAppViewModel.endWebRtcCall(it) }
                            mgr.value?.release()
                            onDismiss()
                        },
                        containerColor = Color(0xFFDC2626)
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = "End Call", tint = Color.White)
                    }
                }
            }
        }
    }
}
