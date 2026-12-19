package com.hingoli.hub.ui.call

import android.Manifest
import android.content.pm.PackageManager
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
                scope.launch {
                    runCatching {
                        apiService.sendWebRtcIce(
                            call.callId,
                            mapOf("sender_side" to "callee", "sdp_mid" to mid, "sdp_mline_index" to idx, "candidate_sdp" to sdp)
                        )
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
            val stResp = runCatching { apiService.getWebRtcCallState(call.callId, "callee", 0L) }.getOrNull()
            val offerSdp = stResp?.body()?.data?.sdpOffer
            if (!offerSdp.isNullOrBlank()) {
                engine.answerOffer(
                    remoteOfferSdp = offerSdp,
                    onAnswerReady = { answerSdp ->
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

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMic = granted
        if (granted && pendingAutoAnswer) {
            pendingAutoAnswer = false
            beginAnswering()
        } else if (!granted) {
            statusText = "Allow microphone to answer call"
        }
    }

    fun startAnswer() {
        if (!hasMic) {
            pendingAutoAnswer = true
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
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

    LaunchedEffect(accepted, call.callId) {
        if (!accepted) return@LaunchedEffect
        var attempts = 0
        while (attempts < 80) {
            attempts++
            val pollMs = if (statusText.contains("Connected", ignoreCase = true)) 12_000L else 1_500L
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
            delay(pollMs)
        }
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF0F2942),
                    shadowElevation = 14.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF22C55E).copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(24.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(statusText, color = Color(0xFF86EFAC), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text(call.callerName, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, maxLines = 1)
                                Text(call.contextTitle, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, maxLines = 1)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    ChatMessagingService.cancelIncomingCallNotification(context, call.callId)
                                    scope.launch { runCatching { apiService.endWebRtcCall(call.callId, mapOf("status" to "rejected")) } }
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text("Decline", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            Button(
                                onClick = { startAnswer() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.25f).height(46.dp)
                            ) {
                                Text("Accept", fontWeight = FontWeight.ExtraBold, color = Color.White)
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
                        Text(call.contextTitle, color = Color.White.copy(alpha = 0.78f), fontSize = 13.5.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.padding(bottom = 48.dp)) {
                        FloatingActionButton(
                            onClick = {
                                isMuted = !isMuted
                                mgr.value?.setMuted(isMuted)
                            },
                            containerColor = if (isMuted) Color(0xFFF59E0B) else Color.White.copy(alpha = 0.2f)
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
                                ChatMessagingService.cancelIncomingCallNotification(context, call.callId)
                                scope.launch { runCatching { apiService.endWebRtcCall(call.callId, mapOf("status" to "ended")) } }
                                mgr.value?.release()
                                onDismiss()
                            },
                            containerColor = Color(0xFFEF4444)
                        ) {
                            Icon(Icons.Default.CallEnd, contentDescription = "End", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
