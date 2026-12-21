package com.hingoli.hub.ui.call

import com.hingoli.hub.ui.theme.*

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.service.ChatMessagingService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ConsumerIncomingCall(
    val callId: Long,
    val callerName: String,
    val contextTitle: String,
    val autoAccept: Boolean = false
)

object ConsumerCallBus {
    private val _incoming = MutableStateFlow<ConsumerIncomingCall?>(null)
    val incoming: StateFlow<ConsumerIncomingCall?> = _incoming.asStateFlow()

    fun notifyIncoming(callId: Long, callerName: String, contextTitle: String, autoAccept: Boolean = false) {
        if (callId > 0L) {
            _incoming.value = ConsumerIncomingCall(
                callId = callId,
                callerName = callerName.ifBlank { "Hingoli Partner" },
                contextTitle = contextTitle.ifBlank { "In-App Voice Call" },
                autoAccept = autoAccept
            )
        }
    }

    fun clear() {
        _incoming.value = null
    }
}

@Composable
fun ConsumerIncomingCallOverlay(
    call: ConsumerIncomingCall,
    apiService: ApiService,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var accepted by remember(call.callId) { mutableStateOf(false) }
    var pendingAutoAnswer by remember(call.callId) { mutableStateOf(call.autoAccept) }
    var statusText by remember(call.callId) { mutableStateOf("Incoming In-App Call") }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeaker by remember { mutableStateOf(false) }
    var lastIceId by remember(call.callId) { mutableStateOf(0L) }
    var remainingSeconds by remember(call.callId) { mutableStateOf(300) }
    val isConnected = accepted && statusText.contains("Connected", ignoreCase = true)
    val mgr = remember { mutableStateOf<ConsumerWebRtcAudioManager?>(null) }

    var hasMic by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    fun beginAnswering() {
        if (accepted) return
        accepted = true
        ChatMessagingService.cancelIncomingCallNotification(context, call.callId)
        statusText = "Connecting audio..."
        val engine = ConsumerWebRtcAudioManager(
            context = context,
            onLocalIceCandidate = { mid, idx, sdp ->
                val ok = ConsumerRtdbLive.pushIce(call.callId, "callee", mid, idx, sdp)
                if (!ok) {
                    scope.launch {
                        runCatching {
                            apiService.sendWebRtcIce(
                                call.callId,
                                mapOf("sender_side" to "callee", "sdp_mid" to mid, "sdp_mline_index" to idx, "candidate_sdp" to sdp)
                            )
                        }
                    }
                }
            },
            onConnected = { statusText = "Connected (In-App Voice)" },
            onDisconnected = {
                statusText = "Call ended"
                onDismiss()
            }
        )
        mgr.value = engine
        scope.launch {
            ConsumerRtdbLive.ensureSignedIn(apiService)
            val stResp = runCatching { apiService.getWebRtcCallState(call.callId, "callee", 0L) }.getOrNull()
            val offerSdp = stResp?.body()?.data?.sdpOffer
            if (!offerSdp.isNullOrBlank()) {
                engine.answerOffer(
                    remoteOfferSdp = offerSdp,
                    onAnswerReady = { answerSdp ->
                        ConsumerRtdbLive.writeAnswer(call.callId, answerSdp)
                        scope.launch {
                            val ans = runCatching {
                                apiService.answerWebRtcCall(call.callId, mapOf("sdp_answer" to answerSdp))
                            }.getOrNull()
                            if (ans?.isSuccessful != true) {
                                statusText = "Answer failed — retry"
                            }
                        }
                    },
                    onError = { err -> statusText = "Error: $err" }
                )
            } else {
                statusText = "Call ended or unavailable"
                delay(900)
                onDismiss()
            }
        }
    }

    var showIncomingMicRationale by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMic = granted
        if (granted && pendingAutoAnswer) {
            pendingAutoAnswer = false
            beginAnswering()
        } else if (!granted) {
            statusText = "Allow microphone to answer call"
        }
    }

    if (showIncomingMicRationale && !hasMic) {
        com.hingoli.hub.ui.components.MicrophoneRationaleDialog(
            onAllow = {
                showIncomingMicRationale = false
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onDismiss = {
                showIncomingMicRationale = false
                pendingAutoAnswer = false
                statusText = "Allow microphone to answer call"
            }
        )
    }

    fun startAnswer() {
        if (!hasMic) {
            pendingAutoAnswer = true
            showIncomingMicRationale = true
            statusText = "Allow microphone permission..."
            return
        }
        beginAnswering()
    }

    // Automatically answer immediately if opened via the notification "Accept" button
    LaunchedEffect(call.callId, call.autoAccept) {
        if (call.autoAccept && !accepted) {
            startAnswer()
        }
    }

    // Instant Firebase RTDB call signaling listener (<100ms ICE/hangup!) + gentle 10s REST fallback
    DisposableEffect(accepted, call.callId) {
        if (!accepted) return@DisposableEffect onDispose {}
        var detach: () -> Unit = {}
        val job = scope.launch {
            if (ConsumerRtdbLive.ensureSignedIn(apiService)) {
                detach = ConsumerRtdbLive.observeCall(
                    callId = call.callId,
                    mySide = "callee",
                    onAnswer = {},
                    onRemoteIce = { mid, idx, cand -> mgr.value?.addRemoteIce(mid, idx, cand) },
                    onStatus = { st ->
                        if (st in listOf("ended", "rejected", "missed")) {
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

    LaunchedEffect(accepted, call.callId) {
        if (!accepted) return@LaunchedEffect
        var attempts = 0
        while (attempts < 35) {
            attempts++
            delay(10_000L)
            val resp = runCatching { apiService.getWebRtcCallState(call.callId, "callee", lastIceId) }.getOrNull()
            val data = resp?.body()?.data
            if (data != null) {
                data.peerIce.forEach { ice ->
                    mgr.value?.addRemoteIce(ice.sdpMid, ice.sdpMLineIndex, ice.candidateSdp)
                    if (ice.candidateId > lastIceId) lastIceId = ice.candidateId
                }
                if (data.status in listOf("ended", "rejected", "missed")) {
                    mgr.value?.release()
                    onDismiss()
                    break
                }
            }
        }
    }

    // Hard 5-minute (300s) call duration limit with live countdown and auto-disconnect
    LaunchedEffect(call.callId, isConnected) {
        if (!isConnected) return@LaunchedEffect
        remainingSeconds = 300
        while (remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds--
        }
        statusText = "5-minute limit reached — ending call"
        ChatMessagingService.cancelIncomingCallNotification(context, call.callId)
        ConsumerRtdbLive.writeCallStatus(call.callId, "ended")
        scope.launch { runCatching { apiService.endWebRtcCall(call.callId, mapOf("status" to "ended")) } }
        mgr.value?.release()
        delay(600L)
        onDismiss()
    }

    DisposableEffect(call.callId) {
        onDispose {
            ChatMessagingService.cancelIncomingCallNotification(context, call.callId)
            mgr.value?.release()
        }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        if (!accepted) {
            // Play looping ringtone + vibration while the top slide-down incoming call popup is visible
            DisposableEffect(call.callId) {
                val mp = runCatching {
                    val ringUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
                        ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                    android.media.MediaPlayer().apply {
                        setAudioAttributes(
                            android.media.AudioAttributes.Builder()
                                .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        setDataSource(context, ringUri)
                        isLooping = true
                        prepare()
                        start()
                    }
                }.getOrNull()

                @Suppress("DEPRECATION")
                val vibrator = runCatching {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        (context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
                    } else {
                        context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
                    }
                }.getOrNull()
                runCatching {
                    if (vibrator?.hasVibrator() == true) {
                        val pattern = longArrayOf(0, 700, 500, 700, 500)
                        vibrator.vibrate(android.os.VibrationEffect.createWaveform(pattern, 0))
                    }
                }

                onDispose {
                    runCatching { mp?.stop() }
                    runCatching { mp?.release() }
                    runCatching { vibrator?.cancel() }
                }
            }

            var popupVisible by remember(call.callId) { mutableStateOf(false) }
            LaunchedEffect(call.callId) { popupVisible = true }
            val pulseTransition = rememberInfiniteTransition(label = "consumer_call_pulse")
            val pulseScale by pulseTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.45f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1100, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "consumer_pulse_scale"
            )
            val pulseAlpha by pulseTransition.animateFloat(
                initialValue = 0.45f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1100, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "consumer_pulse_alpha"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedVisibility(
                    visible = popupVisible,
                    enter = slideInVertically(
                        initialOffsetY = { -it },
                        animationSpec = tween(durationMillis = 280)
                    ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF0F2942),
                        shadowElevation = 20.dp,
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, SuccessGreen.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(54.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .scale(pulseScale)
                                            .clip(CircleShape)
                                            .background(SuccessGreen.copy(alpha = pulseAlpha))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(SuccessGreen.copy(alpha = 0.24f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(24.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(statusText, color = Color(0xFF86EFAC), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(call.callerName, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, maxLines = 1)
                                    Text(call.contextTitle, color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp, maxLines = 1)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        ChatMessagingService.cancelIncomingCallNotification(context, call.callId)
                                        ConsumerRtdbLive.writeCallStatus(call.callId, "rejected")
                                        scope.launch { runCatching { apiService.endWebRtcCall(call.callId, mapOf("status" to "rejected")) } }
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Decline", fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                                Button(
                                    onClick = { startAnswer() },
                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1.25f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Accept", fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0F2942)) {
                Column(
                    modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp),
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
                            modifier = Modifier.size(92.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(call.callerName, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(call.contextTitle, color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.padding(bottom = 48.dp)) {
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
                                ChatMessagingService.cancelIncomingCallNotification(context, call.callId)
                                ConsumerRtdbLive.writeCallStatus(call.callId, "ended")
        scope.launch { runCatching { apiService.endWebRtcCall(call.callId, mapOf("status" to "ended")) } }
                                mgr.value?.release()
                                onDismiss()
                            },
                            containerColor = ErrorRed
                        ) {
                            Icon(Icons.Default.CallEnd, contentDescription = "End", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
