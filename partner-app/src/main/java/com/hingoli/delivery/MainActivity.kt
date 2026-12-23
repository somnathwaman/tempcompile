package com.hingoli.delivery

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import android.os.Looper
import kotlinx.coroutines.delay
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.hingoli.delivery.data.repository.Result
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hingoli.delivery.ui.partner.*
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @javax.inject.Inject
    lateinit var popupAdManager: com.hingoli.delivery.ui.ads.PartnerPopupAdManager

    @javax.inject.Inject
    lateinit var partnerApi: com.hingoli.delivery.data.api.PartnerApiService

    private val pendingAcceptCallId = mutableStateOf<Long?>(null)
    private val pendingDeepLinkUri = mutableStateOf<String?>(null)
    private val pendingChatThreadId = mutableStateOf<Long?>(null)
    private val pendingOpenTab = mutableStateOf<String?>(null)

    @Suppress("DEPRECATION")
    private fun setLockScreenCallMode(enabled: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(enabled)
            setTurnScreenOn(enabled)
        } else {
            if (enabled) {
                window.addFlags(
                    android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                )
            } else {
                window.clearFlags(
                    android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                )
            }
        }
        if (enabled) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun extractCallAction(intent: android.content.Intent?) {
        val action = intent?.getStringExtra(PartnerCallActionReceiver.EXTRA_CALL_ACTION)
        val cid = intent?.getLongExtra(PartnerCallActionReceiver.EXTRA_CALL_ID, 0L) ?: 0L
        if (cid > 0L) {
            setLockScreenCallMode(true)
        }
        if (action == "accept" && cid > 0L) {
            PartnerRideAlertHelper.cancelIncomingCallNotification(this, cid)
            pendingAcceptCallId.value = cid
            intent?.removeExtra(PartnerCallActionReceiver.EXTRA_CALL_ACTION)
        }
        val chatTid = intent?.getLongExtra(PartnerRideAlertHelper.EXTRA_CHAT_THREAD_ID, 0L) ?: 0L
        if (chatTid > 0L) {
            PartnerRideAlertHelper.cancelChatNotification(this, chatTid)
            pendingChatThreadId.value = chatTid
            intent?.removeExtra(PartnerRideAlertHelper.EXTRA_CHAT_THREAD_ID)
        }
        val tabExtra = intent?.getStringExtra(PartnerRideAlertHelper.EXTRA_OPEN_TAB)
        if (!tabExtra.isNullOrBlank()) {
            pendingOpenTab.value = tabExtra
            intent?.removeExtra(PartnerRideAlertHelper.EXTRA_OPEN_TAB)
        }
        val deepUri = intent?.dataString ?: intent?.getStringExtra("deepLink")
        if (!deepUri.isNullOrBlank()) {
            pendingDeepLinkUri.value = deepUri
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractCallAction(intent)
        com.hingoli.core.config.HingoliRemoteConfigStore.hydrateFromPrefs(this)
        popupAdManager.fetchAndPrefetch()
        lifecycleScope.launch {
            runCatching {
                val res = partnerApi.getRemoteConfigBootstrap()
                val data = res.body()?.data
                if (res.isSuccessful && data != null) {
                    com.hingoli.core.config.HingoliRemoteConfigStore.updateAndPersist(applicationContext, data)
                }
            }
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            HingoliPartnerTheme {
                val remoteCfg by com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState()
                val installedVersion = remember {
                    runCatching { packageManager.getPackageInfo(packageName, 0).versionName ?: "2.0.0" }.getOrDefault("2.0.0")
                }
                val partnerVer = remoteCfg.appVersions.partner
                val needsUpdate = partnerVer.forceUpdate || partnerVer.requiresUpdate(installedVersion)
                if (remoteCfg.maintenance.enabled) {
                    androidx.compose.material3.Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = androidx.compose.ui.graphics.Color.White
                    ) {
                        androidx.compose.foundation.layout.Column(
                            modifier = Modifier.fillMaxSize().padding(28.dp),
                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                        ) {
                            androidx.compose.material3.Text(
                                text = "तांत्रिक काम सुरू आहे",
                                fontSize = 20.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(10.dp))
                            androidx.compose.material3.Text(
                                text = remoteCfg.maintenance.messageMr.ifBlank { remoteCfg.maintenance.messageEn },
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = androidx.compose.ui.graphics.Color(0xFF475569)
                            )
                        }
                    }
                } else if (needsUpdate) {
                    androidx.compose.material3.Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = androidx.compose.ui.graphics.Color.White
                    ) {
                        androidx.compose.foundation.layout.Column(
                            modifier = Modifier.fillMaxSize().padding(28.dp),
                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                        ) {
                            androidx.compose.material3.Text(
                                text = "अपडेट आवश्यक आहे",
                                fontSize = 20.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(10.dp))
                            androidx.compose.material3.Text(
                                text = partnerVer.messageMr.ifBlank { partnerVer.messageEn },
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = androidx.compose.ui.graphics.Color(0xFF475569)
                            )
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(20.dp))
                            androidx.compose.material3.Button(
                                onClick = {
                                    val url = partnerVer.playStoreUrl.ifBlank { remoteCfg.support.partnerPlayStoreUrl }
                                    if (url.isNotBlank()) {
                                        runCatching {
                                            startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                                        }
                                    }
                                }
                            ) {
                                androidx.compose.material3.Text("आता अपडेट करा")
                            }
                        }
                    }
                } else {
                HingoliPartnerAppRoot(
                    popupAdManager = popupAdManager,
                    pendingAcceptCallId = pendingAcceptCallId.value,
                    onConsumePendingAcceptCall = { pendingAcceptCallId.value = null },
                    pendingChatThreadId = pendingChatThreadId.value,
                    onConsumePendingChatThread = { pendingChatThreadId.value = null },
                    pendingOpenTab = pendingOpenTab.value,
                    onConsumePendingOpenTab = { pendingOpenTab.value = null },
                    pendingDeepLinkUri = pendingDeepLinkUri.value,
                    onConsumeDeepLink = { pendingDeepLinkUri.value = null },
                    onSetLockScreenCallMode = { enabled -> setLockScreenCallMode(enabled) }
                )
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractCallAction(intent)
    }
}

sealed class PartnerTab(val route: String, val labelEn: String, val labelMr: String, val icon: ImageVector) {
    data object Home : PartnerTab("home", "Home", "होम", Icons.Default.Dashboard)
    data object Requests : PartnerTab("requests", "Orders", "ऑर्डर्स", Icons.Default.Assignment)
    data object Print : PartnerTab("print", "Print", "प्रिंट", Icons.Default.LocalPrintshop)
    data object Manage : PartnerTab("manage", "Manage", "व्यवस्थापन", Icons.Default.Storefront)
    data object Inbox : PartnerTab("inbox", "Chat", "चॅट", Icons.Default.Chat)
    data object Account : PartnerTab("account", "Account", "खाते", Icons.Default.Person)
}

@Composable
fun HingoliPartnerAppRoot(
    viewModel: PartnerViewModel = hiltViewModel(),
    popupAdManager: com.hingoli.delivery.ui.ads.PartnerPopupAdManager,
    pendingAcceptCallId: Long? = null,
    onConsumePendingAcceptCall: () -> Unit = {},
    pendingChatThreadId: Long? = null,
    onConsumePendingChatThread: () -> Unit = {},
    pendingOpenTab: String? = null,
    onConsumePendingOpenTab: () -> Unit = {},
    pendingDeepLinkUri: String? = null,
    onConsumeDeepLink: () -> Unit = {},
    onSetLockScreenCallMode: (Boolean) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val activePopupAd by popupAdManager.activeAd.collectAsState()
    var appOpenPopupTriggered by remember { mutableStateOf(false) }

    LaunchedEffect(state.profile?.partnerId) {
        popupAdManager.setPartnerId(state.profile?.partnerId)
    }

    val openPartnerExternalOrLink: (String) -> Unit = { rawUrl ->
        val parsed = com.hingoli.core.deeplink.HingoliDeepLink.parse(rawUrl)
        when (parsed) {
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PartnerRegister -> {
                if (!state.isLoggedIn) {
                    parsed.role?.let { roleKey ->
                        com.hingoli.delivery.data.model.PartnerRole.entries
                            .firstOrNull { it.code.equals(roleKey, ignoreCase = true) }
                            ?.let { viewModel.selectJoinRole(it) }
                    }
                    viewModel.setAuthMode(PartnerAuthMode.REGISTER)
                }
            }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PartnerLogin -> {
                if (!state.isLoggedIn) viewModel.setAuthMode(PartnerAuthMode.LOGIN)
            }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.ExternalUrl -> {
                runCatching {
                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(parsed.url)))
                }
            }
            else -> {
                if (rawUrl.startsWith("http") && !rawUrl.contains("/partner")) {
                    runCatching {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(rawUrl)))
                    }
                }
            }
        }
    }

    // Track popup ads on auth landing / logged-in launch
    LaunchedEffect(state.isLoggedIn, state.authMode) {
        if (!state.isLoggedIn && !state.isCheckingAuth) {
            val screenKey = if (state.authMode == PartnerAuthMode.LOGIN) "login" else "join_as"
            val isOpen = !appOpenPopupTriggered
            appOpenPopupTriggered = true
            popupAdManager.onScreenVisited(screenKey, isAppOpen = isOpen)
        }
    }

    // Render orientation-aware popup ad overlay globally (also over auth screens)
    activePopupAd?.let { ad ->
        if (!state.isLoggedIn) {
            com.hingoli.delivery.ui.ads.PartnerPopupAdOverlay(
                ad = ad,
                playableVideoUriProvider = popupAdManager::getPlayableVideoUri,
                onDismiss = { popupAdManager.onAdDismissed(ad) },
                onCtaClick = { clickedAd ->
                    popupAdManager.onAdClicked(clickedAd)
                    if (clickedAd.deeplinkUrl.isNotBlank()) openPartnerExternalOrLink(clickedAd.deeplinkUrl)
                }
            )
        }
    }

    val scope = rememberCoroutineScope()
    val rtcManager = remember {
        mutableStateOf<PartnerWebRtcAudioManager?>(null)
    }
    var isOutgoingWebRtcCall by remember { mutableStateOf(false) }
    var outgoingAnswerApplied by remember { mutableStateOf(false) }

    val pendingAnswerCallRef = remember { mutableStateOf<com.hingoli.delivery.data.model.WebRtcCallInfo?>(null) }
    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingAnswerCallRef.value
        if (granted && pending != null) {
            pendingAnswerCallRef.value = null
            isOutgoingWebRtcCall = false
            outgoingAnswerApplied = false
            viewModel.setActiveCall(pending, "कनेक्ट होत आहे...")
            val mgr = PartnerWebRtcAudioManager(
                context = context,
                onLocalIceCandidate = { mid, idx, sdp ->
                    scope.launch { viewModel.sendIce(pending.callId, "callee", mid, idx, sdp) }
                },
                onConnected = { viewModel.updateCallStatus("कनेक्ट झाले (In-App Audio)") },
                onDisconnected = {
                    viewModel.updateCallStatus("कॉल समाप्त")
                    rtcManager.value?.release()
                    rtcManager.value = null
                    viewModel.endCallRemote(pending.callId, "ended")
                }
            )
            rtcManager.value = mgr
            val offer = pending.sdpOffer
            if (!offer.isNullOrBlank()) {
                mgr.answerOffer(
                    remoteOfferSdp = offer,
                    onAnswerReady = { answerSdp ->
                        scope.launch {
                            when (val r = viewModel.answerCallSdp(pending.callId, answerSdp)) {
                                is Result.Success -> viewModel.updateCallStatus("ऑडिओ कनेक्ट होत आहे...")
                                is Result.Error -> viewModel.updateCallStatus("Error: ${r.message}")
                            }
                        }
                    },
                    onError = { err -> viewModel.updateCallStatus("Error: $err") }
                )
            }
        } else if (!granted) {
            pendingAnswerCallRef.value = null
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> /* Permissions evaluated below inside LaunchedEffect */ }

    fun requestCaptainPermissions() {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.RECORD_AUDIO
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permLauncher.launch(missing.toTypedArray())
        }
    }

    // Register FCM token on login & request essential permissions once (Mic + Notifications + Location)
    LaunchedEffect(state.isLoggedIn) {
        if (!state.isLoggedIn) return@LaunchedEffect
        PartnerRideAlertHelper.ensureChannel(context)
        val permPrefs = context.getSharedPreferences("hc_partner_perms", android.content.Context.MODE_PRIVATE)
        if (!permPrefs.getBoolean("initial_perms_requested", false)) {
            permPrefs.edit().putBoolean("initial_perms_requested", true).apply()
            requestCaptainPermissions()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !permPrefs.getBoolean("fsi_prompted", false)) {
            val nm = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            if (!nm.canUseFullScreenIntent()) {
                permPrefs.edit().putBoolean("fsi_prompted", true).apply()
                scope.launch {
                    val res = snackbarHostState.showSnackbar(
                        message = "लॉक स्क्रीनवर कॉल दिसण्यासाठी Full-screen notifications चालू करा.",
                        actionLabel = "सेटिंग्ज",
                        duration = SnackbarDuration.Long
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        runCatching {
                            val i = android.content.Intent(
                                android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                android.net.Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(i)
                        }
                    }
                }
            }
        }
        runCatching {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                .addOnSuccessListener { tok -> if (!tok.isNullOrBlank()) viewModel.registerFcmToken(tok) }
        }
        PartnerPushBus.tokenUpdates.collect { tok -> viewModel.registerFcmToken(tok) }
    }

    // (scope & rtcManager declared above for micPermLauncher)

    DisposableEffect(Unit) {
        onDispose { rtcManager.value?.release() }
    }

    // One-shot incoming-call & FCM refresh whenever Partner app returns to foreground (zero idle polling!)
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, state.isLoggedIn) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && state.isLoggedIn) {
                viewModel.pollIncomingCalls {}
                runCatching {
                    com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                        .addOnSuccessListener { tok -> if (!tok.isNullOrBlank()) viewModel.registerFcmToken(tok) }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Event-driven FCM Push listener (ZERO idle 5s polling!)
    LaunchedEffect(state.isLoggedIn, state.profile?.role) {
        val role = state.profile?.roleEnum ?: return@LaunchedEffect
        if (!state.isLoggedIn) return@LaunchedEffect
        // One-shot initial fetch on login/role load (ALL roles including Riders & Delivery Boys receive in-app calls!)
        viewModel.pollIncomingCalls {}
        if (!role.isRider) {
            viewModel.pollChatThreads {}
        }
        if (role.isDeliveryBoy) {
            viewModel.loadPrintOrders()
        }
        PartnerPushBus.events.collect { ev ->
            when (ev.type) {
                "incoming_call" -> viewModel.pollIncomingCalls {}
                "call_ended" -> {
                    val endedId = ev.data["call_id"]?.toLongOrNull()
                    val curActive = viewModel.uiState.value.activeCall
                    val curIncoming = viewModel.uiState.value.incomingCall
                    if (endedId == null || curActive?.callId == endedId || curIncoming?.callId == endedId) {
                        rtcManager.value?.release()
                        rtcManager.value = null
                        viewModel.setActiveCall(null)
                    }
                }
                "new_chat" -> if (!role.isRider) {
                    viewModel.pollChatThreads {}
                    viewModel.refreshActiveChatMessages()
                }
                "new_print_order" -> if (role.isDeliveryBoy) {
                    viewModel.loadPrintOrders()
                }
                "print_order_taken" -> if (role.isDeliveryBoy) {
                    val oid = ev.data["order_id"]?.toLongOrNull() ?: 0L
                    if (oid > 0L) PartnerRideAlertHelper.cancelPrintOrderNotification(context, oid)
                    viewModel.handlePrintOrderTaken(oid)
                }
                "new_ride" -> if (role.isRider) viewModel.pollNearbyRides {}
                "ride_taken" -> if (role.isRider) {
                    val bid = ev.data["booking_id"]?.toLongOrNull() ?: 0L
                    val reason = ev.data["reason"] ?: "accepted_by_other"
                    if (bid > 0L) PartnerRideAlertHelper.cancelRideNotification(context, bid)
                    viewModel.handleRideTaken(bid, reason)
                }
                "ride_cancelled_by_customer" -> if (role.isRider) {
                    val bid = ev.data["booking_id"]?.toLongOrNull() ?: 0L
                    val reason = ev.data["reason"] ?: ev.data["body"] ?: "Cancelled by customer"
                    if (bid > 0L) PartnerRideAlertHelper.cancelRideNotification(context, bid)
                    viewModel.handleCustomerCancelled(bid, reason)
                }
                "new_delivery" -> if (role.isDeliveryBoy) viewModel.pollNearbyDeliveries {}
            }
        }
    }

    // Open the exact chat thread tapped from notification
    LaunchedEffect(pendingChatThreadId, state.isLoggedIn, state.chatThreads.size) {
        val targetTid = pendingChatThreadId ?: return@LaunchedEffect
        if (!state.isLoggedIn) return@LaunchedEffect
        val match = state.chatThreads.firstOrNull { it.threadId == targetTid }
        if (match != null) {
            PartnerRideAlertHelper.cancelChatNotification(context, targetTid)
            viewModel.openChatThread(match)
            onConsumePendingChatThread()
        } else {
            viewModel.pollChatThreads {}
        }
    }

    // Live Firebase RTDB partner threads & incoming calls listener (zero polling, <100ms call delivery!)
    DisposableEffect(state.isLoggedIn, state.profile?.partnerId) {
        val pid = state.profile?.partnerId ?: 0L
        if (!state.isLoggedIn || pid <= 0L) {
            if (!state.isLoggedIn) com.hingoli.core.telemetry.HingoliTelemetry.clearUser()
            return@DisposableEffect onDispose {}
        }
        com.hingoli.core.telemetry.HingoliTelemetry.setUser("partner", pid, state.profile?.role)
        if (PartnerPushBus.consumePendingIncomingCall() > 0L) {
            viewModel.pollIncomingCalls {}
        }
        var detachThreads: () -> Unit = {}
        var detachIncoming: () -> Unit = {}
        val job = scope.launch {
            if (viewModel.ensureRtdbSignedIn()) {
                detachThreads = PartnerRtdbLive.observePartnerThreads(pid) {
                    viewModel.pollChatThreads {}
                }
                detachIncoming = PartnerRtdbLive.observeIncomingCalls(
                    partnerId = pid,
                    onIncoming = { call ->
                        com.hingoli.core.telemetry.HingoliTelemetry.logEvent(
                            com.hingoli.core.telemetry.HingoliTelemetry.Events.CALL_INCOMING,
                            mapOf("source" to "rtdb", "call_id" to call.callId)
                        )
                        viewModel.onRtdbIncomingCall(call)
                    },
                    onRemoved = { callId ->
                        PartnerRideAlertHelper.cancelIncomingCallNotification(context, callId)
                        viewModel.onRtdbIncomingCallRemoved(callId)
                    }
                )
            }
        }
        onDispose {
            job.cancel()
            detachThreads()
            detachIncoming()
        }
    }

    // Live Firebase RTDB open chat messages listener (zero 8s polling!)
    DisposableEffect(state.activeChatThread?.threadId) {
        val openTid = state.activeChatThread?.threadId ?: return@DisposableEffect onDispose {}
        PartnerRideAlertHelper.cancelChatNotification(context, openTid)
        var detach: () -> Unit = {}
        val job = scope.launch {
            if (viewModel.ensureRtdbSignedIn()) {
                detach = PartnerRtdbLive.observeChatMessages(openTid) { msg ->
                    viewModel.appendPartnerChatMessageFromRtdb(msg)
                }
            }
        }
        onDispose {
            job.cancel()
            detach()
        }
    }

    // Active WebRTC call signaling via Firebase RTDB (<100ms SDP/ICE/hangup!) + gentle 10s REST fallback
    DisposableEffect(state.activeCall?.callId, isOutgoingWebRtcCall) {
        val active = state.activeCall ?: return@DisposableEffect onDispose {}
        if (active.callId <= 0L) return@DisposableEffect onDispose {}
        val forSide = if (isOutgoingWebRtcCall) "caller" else "callee"
        var detach: () -> Unit = {}
        val job = scope.launch {
            if (viewModel.ensureRtdbSignedIn()) {
                detach = PartnerRtdbLive.observeCall(
                    callId = active.callId,
                    mySide = forSide,
                    onAnswer = { ans ->
                        if (isOutgoingWebRtcCall && !outgoingAnswerApplied && ans.isNotBlank()) {
                            outgoingAnswerApplied = true
                            rtcManager.value?.setRemoteAnswer(ans)
                            viewModel.updateCallStatus("कनेक्ट होत आहे...")
                        }
                    },
                    onRemoteIce = { mid, idx, cand -> rtcManager.value?.addRemoteIce(mid, idx, cand) },
                    onStatus = { st ->
                        if (st in listOf("ended", "rejected", "missed")) {
                            rtcManager.value?.release()
                            rtcManager.value = null
                            isOutgoingWebRtcCall = false
                            outgoingAnswerApplied = false
                            viewModel.setActiveCall(null)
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

    // Listen to PartnerCallBus so ALL Call buttons across Partner place IN-APP WebRTC calls first!
    LaunchedEffect(Unit) {
        PartnerCallBus.requests.collect { req ->
            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (!hasMic) {
                permLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                snackbarHostState.showSnackbar("इन-अॅप कॉलसाठी Microphone permission द्या आणि पुन्हा कॉल दाबा.")
                return@collect
            }
            val tempCall = com.hingoli.delivery.data.model.WebRtcCallInfo(
                callId = 0L,
                callerName = req.customerName,
                listingTitle = req.contextLabel,
                status = "initiating"
            )
            isOutgoingWebRtcCall = true
            outgoingAnswerApplied = false
            viewModel.setActiveCall(tempCall, "इन-अॅप कॉल सुरू होत आहे...")
            var createdCallId: Long? = null
            val pendingLocalIce = mutableListOf<Triple<String?, Int, String>>()
            val mgr = PartnerWebRtcAudioManager(
                context = context,
                onLocalIceCandidate = { mid, idx, sdp ->
                    val cid = createdCallId
                    if (cid != null && cid > 0L) {
                        scope.launch { viewModel.sendIce(cid, "caller", mid, idx, sdp) }
                    } else {
                        synchronized(pendingLocalIce) { pendingLocalIce.add(Triple(mid, idx, sdp)) }
                    }
                },
                onConnected = { viewModel.updateCallStatus("कनेक्ट झाले (In-App Audio)") },
                onDisconnected = {
                    viewModel.updateCallStatus("कॉल समाप्त")
                    val cid = createdCallId
                    rtcManager.value?.release()
                    rtcManager.value = null
                    isOutgoingWebRtcCall = false
                    outgoingAnswerApplied = false
                    if (cid != null && cid > 0L) viewModel.endCallRemote(cid, "ended")
                    else viewModel.setActiveCall(null)
                }
            )
            rtcManager.value = mgr
            mgr.createOffer(
                onOfferReady = { offerSdp ->
                    scope.launch {
                        when (val res = viewModel.initiateCustomerCall(req.customerPhone, req.customerName, req.contextLabel, offerSdp)) {
                            is Result.Success -> {
                                val cid = res.data
                                createdCallId = cid
                                viewModel.setActiveCall(tempCall.copy(callId = cid, status = "ringing"), "रिंगिंग (${req.customerName})...")
                                val buffered = synchronized(pendingLocalIce) {
                                    val c = pendingLocalIce.toList()
                                    pendingLocalIce.clear()
                                    c
                                }
                                buffered.forEach { (mid, idx, sdp) ->
                                    viewModel.sendIce(cid, "caller", mid, idx, sdp)
                                }
                            }
                            is Result.Error -> {
                                // Only fall back to phone dialer if customer genuinely isn't reachable on in-app calls
                                rtcManager.value?.release()
                                rtcManager.value = null
                                isOutgoingWebRtcCall = false
                                viewModel.setActiveCall(null)
                                val digits = req.customerPhone.filter { it.isDigit() }.takeLast(10)
                                snackbarHostState.showSnackbar("ग्राहक इन-अॅप कॉलसाठी उपलब्ध नाही — फोन डायलर उघडत आहे.")
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:+91$digits"))
                                    )
                                }
                            }
                        }
                    }
                },
                onError = { err ->
                    rtcManager.value?.release()
                    rtcManager.value = null
                    isOutgoingWebRtcCall = false
                    viewModel.setActiveCall(null)
                    scope.launch { snackbarHostState.showSnackbar("कॉल सुरू झाला नाही: $err") }
                }
            )
        }
    }

    // Persistent Play-safe foreground location service for rider roles (24/7 MySQL sync; public RTDB ONLY when ON)
    val onActiveRide = state.activeRides.isNotEmpty()
    val onActiveTrip = onActiveRide || state.activeDeliveries.isNotEmpty()
    val isRiderLoggedIn = state.isLoggedIn && (state.profile?.roleEnum?.isRider == true)

    fun isDeviceLocationEnabled(): Boolean {
        val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager
            ?: return false
        return runCatching {
            lm.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    var hasRiderLocPerm by remember {
        mutableStateOf(com.hingoli.delivery.service.RiderLocationService.hasLocationPermission(context))
    }
    var isRiderGpsOn by remember { mutableStateOf(isDeviceLocationEnabled()) }

    val riderGpsResolutionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) {
        hasRiderLocPerm = com.hingoli.delivery.service.RiderLocationService.hasLocationPermission(context)
        isRiderGpsOn = isDeviceLocationEnabled()
    }

    val riderLocPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasRiderLocPerm = com.hingoli.delivery.service.RiderLocationService.hasLocationPermission(context)
        isRiderGpsOn = isDeviceLocationEnabled()
    }

    fun requestTurnOnGps() {
        if (!com.hingoli.delivery.service.RiderLocationService.hasLocationPermission(context)) {
            riderLocPermLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            return
        }
        val req = com.google.android.gms.location.LocationSettingsRequest.Builder()
            .addLocationRequest(
                LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 20_000L).build()
            )
            .setAlwaysShow(true)
            .build()
        LocationServices.getSettingsClient(context)
            .checkLocationSettings(req)
            .addOnSuccessListener {
                isRiderGpsOn = true
            }
            .addOnFailureListener { ex ->
                if (ex is com.google.android.gms.common.api.ResolvableApiException) {
                    runCatching {
                        val intentSender = androidx.activity.result.IntentSenderRequest.Builder(ex.resolution).build()
                        riderGpsResolutionLauncher.launch(intentSender)
                    }.onFailure {
                        runCatching {
                            context.startActivity(android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                        }
                    }
                } else {
                    runCatching {
                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                }
            }
    }

    // Re-check GPS + permission on every ON_RESUME & live system GPS provider toggle
    val riderLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(riderLifecycleOwner, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasRiderLocPerm = com.hingoli.delivery.service.RiderLocationService.hasLocationPermission(context)
                isRiderGpsOn = isDeviceLocationEnabled()
            }
        }
        riderLifecycleOwner.lifecycle.addObserver(observer)
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(ctx: android.content.Context?, intent: android.content.Intent?) {
                hasRiderLocPerm = com.hingoli.delivery.service.RiderLocationService.hasLocationPermission(context)
                isRiderGpsOn = isDeviceLocationEnabled()
            }
        }
        val filter = android.content.IntentFilter(android.location.LocationManager.PROVIDERS_CHANGED_ACTION)
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
        }
        onDispose {
            riderLifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    // Sync notification quick-toggle & live GPS fix back into PartnerViewModel
    val fgDutyEvent by com.hingoli.delivery.service.RiderLocationService.dutyEvents.collectAsState()
    LaunchedEffect(fgDutyEvent) {
        fgDutyEvent?.let { ev -> viewModel.applyDutyFromNotification(ev.partnerId, ev.isOnline) }
    }
    val fgFix by com.hingoli.delivery.service.RiderLocationService.lastFix.collectAsState()
    LaunchedEffect(fgFix) {
        fgFix?.let { (lat, lng) -> viewModel.syncLocationFromService(lat, lng) }
    }

    // Start/update RiderLocationService for logged-in riders (stops ONLY on logout or non-rider role)
    LaunchedEffect(
        isRiderLoggedIn,
        state.profile?.partnerId,
        state.profile?.isOnline,
        onActiveRide,
        hasRiderLocPerm,
        isRiderGpsOn,
        state.isMarathi
    ) {
        val prof = state.profile
        if (isRiderLoggedIn && prof != null && hasRiderLocPerm) {
            com.hingoli.delivery.service.RiderLocationService.startOrUpdate(
                context = context,
                partnerId = prof.partnerId,
                role = prof.role,
                vehicleType = prof.vehicleType,
                rating = prof.rating,
                isOnline = prof.isOnline,
                onActiveRide = onActiveRide,
                isMarathi = state.isMarathi
            )
        } else if (!state.isLoggedIn || (prof != null && !prof.roleEnum.isRider)) {
            com.hingoli.delivery.service.RiderLocationService.stop(context)
        }
    }

    // One-tap Battery Optimization Exemption banner for riders (prevents Vivo/Oppo/Redmi killing RiderLocationService)
    var batteryBannerDismissed by remember { mutableStateOf(false) }
    val needsBatteryExempt = remember(isRiderLoggedIn, hasRiderLocPerm, isRiderGpsOn, batteryBannerDismissed) {
        if (!isRiderLoggedIn || batteryBannerDismissed || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M) false
        else {
            val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
            pm != null && !pm.isIgnoringBatteryOptimizations(context.packageName)
        }
    }
    if (needsBatteryExempt) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { batteryBannerDismissed = true }) {
            Surface(shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 10.dp) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (state.isMarathi) "बॅटरी बचत बंद करा (महत्वाचे)" else "Allow Unrestricted Battery",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = if (state.isMarathi) {
                            "फोन लॉक असतानाही राईड्स आणि लोकेशन अखंड चालू राहण्यासाठी 'Allow' वर टॅप करा."
                        } else {
                            "Keep ride alerts & live tracking running smoothly when your screen is locked."
                        },
                        fontSize = 13.sp,
                        color = Color(0xFF475569)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { batteryBannerDismissed = true }, modifier = Modifier.weight(1f)) {
                            Text(if (state.isMarathi) "नंतर" else "Later")
                        }
                        Button(
                            onClick = {
                                batteryBannerDismissed = true
                                runCatching {
                                    val i = android.content.Intent(
                                        android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        android.net.Uri.parse("package:${context.packageName}")
                                    )
                                    context.startActivity(i)
                                }
                            },
                            modifier = Modifier.weight(1.4f),
                            colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen)
                        ) {
                            Text(if (state.isMarathi) "परवानगी द्या" else "Allow")
                        }
                    }
                }
            }
        }
    }

    // Blocking full-screen GPS prompt exclusively for riders whenever GPS or location permission is OFF
    if (isRiderLoggedIn && (!hasRiderLocPerm || !isRiderGpsOn)) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = {},
            properties = androidx.compose.ui.window.DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false
            )
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.White
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFEF3C7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOff,
                            contentDescription = null,
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = if (state.isMarathi) "मोबाईल लोकेशन (GPS) चालू करा" else "Turn On Location (GPS)",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (state.isMarathi) {
                            "राईड्स मिळवण्यासाठी आणि अचूक लोकेशन ट्रॅकिंगसाठी कृपया तुमच्या मोबाईलचे लोकेशन (GPS) चालू करा."
                        } else {
                            "Please turn on your phone's Location (GPS) to continue using Hingoli Connect Partner."
                        },
                        fontSize = 14.sp,
                        color = Color(0xFF475569),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { requestTurnOnGps() },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue)
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.isMarathi) {
                                if (!hasRiderLocPerm) "लोकेशन परवानगी द्या" else "लोकेशन चालू करा"
                            } else {
                                if (!hasRiderLocPerm) "Allow Location Permission" else "Turn On Location"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Pure Firebase RTDB live offer listeners (zero 30s REST polling!)
    DisposableEffect(state.isLoggedIn, state.profile?.isOnline, state.profile?.role, onActiveTrip) {
        val role = state.profile?.roleEnum ?: return@DisposableEffect onDispose {}
        if (!state.isLoggedIn || (!role.isRider && !role.isDeliveryBoy) || state.profile?.isOnline != true || onActiveTrip) {
            return@DisposableEffect onDispose {}
        }
        PartnerRideAlertHelper.ensureChannel(context)
        var detach: () -> Unit = {}
        val job = scope.launch {
            if (viewModel.ensureRtdbSignedIn()) {
                detach = if (role.isRider) {
                    val vehCat = when (role) {
                        com.hingoli.delivery.data.model.PartnerRole.BIKE_RIDER -> "bike"
                        com.hingoli.delivery.data.model.PartnerRole.CAB_RIDER -> "cab"
                        com.hingoli.delivery.data.model.PartnerRole.TEMPO_DRIVER -> "tempo"
                        else -> "auto"
                    }
                    PartnerRtdbLive.observeRideOffers(vehCat) {
                        viewModel.pollNearbyRides { ride ->
                            PartnerRideAlertHelper.showNearbyRideNotification(context, ride)
                        }
                    }
                } else {
                    PartnerRtdbLive.observeDeliveryOffers {
                        viewModel.pollNearbyDeliveries { order ->
                            PartnerRideAlertHelper.showNearbyDeliveryNotification(
                                context = context,
                                orderId = order.orderId,
                                orderNumber = order.orderNumber,
                                shopName = order.shopName,
                                dropAddress = order.deliveryAddress,
                                deliveryFee = order.deliveryEarnings
                            )
                        }
                    }
                }
            }
        }
        onDispose {
            job.cancel()
            detach()
        }
    }

    LaunchedEffect(state.message, state.error) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    if (state.isCheckingAuth) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = PartnerBlue)
        }
        return
    }

    if (!state.isLoggedIn) {
        when (state.authMode) {
            PartnerAuthMode.JOIN_AS -> PartnerJoinAsLandingScreen(
                state = state,
                onSelectRole = viewModel::selectJoinRole,
                onRegisterClick = { viewModel.setAuthMode(PartnerAuthMode.REGISTER) },
                onLoginClick = { viewModel.setAuthMode(PartnerAuthMode.LOGIN) },
                onReviewerLogin = { roleCode -> viewModel.loginAsReviewer(roleCode) },
                onToggleLanguage = viewModel::toggleLanguage
            )
            PartnerAuthMode.REGISTER -> PartnerRegisterKycScreen(
                state = state,
                onBack = { viewModel.setAuthMode(PartnerAuthMode.JOIN_AS) },
                onLoadCategories = viewModel::fetchCategories,
                onSubmit = viewModel::registerPartner
            )
            PartnerAuthMode.KYC_PENDING -> PartnerKycPendingScreen(
                state = state,
                onBackToLogin = { viewModel.setAuthMode(PartnerAuthMode.LOGIN) },
                onBackToHome = { viewModel.setAuthMode(PartnerAuthMode.JOIN_AS) }
            )
            PartnerAuthMode.LOGIN -> PartnerLoginScreen(
                state = state,
                onPhoneChange = viewModel::updatePhone,
                onPasswordChange = viewModel::updatePassword,
                onLogin = viewModel::loginWithPassword,
                onToggleLanguage = viewModel::toggleLanguage,
                onBack = { viewModel.setAuthMode(PartnerAuthMode.JOIN_AS) },
                onReviewerLogin = { viewModel.loginAsReviewer(state.joinRole.code) }
            )
        }
        return
    }

    val role = state.profile?.roleEnum ?: state.selectedRole

    // Full-screen Active Ride Map takes over the whole screen for Riders once accepted!
    if (role.isRider) {
        val cancelAlertReason = state.customerCancelledAlert
        if (cancelAlertReason != null) {
            AlertDialog(
                onDismissRequest = viewModel::dismissCustomerCancelledAlert,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Cancel,
                        contentDescription = null,
                        tint = PartnerRed,
                        modifier = Modifier.size(40.dp)
                    )
                },
                title = {
                    Text(
                        text = if (state.isMarathi) "ग्राहकाने राईड रद्द केली" else "Customer Cancelled Ride",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (state.isMarathi) "कारण: $cancelAlertReason" else "Reason: $cancelAlertReason",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PartnerTextPrimary
                        )
                        Text(
                            text = if (state.isMarathi) {
                                "तुम्ही ऑनलाइन आहात. नवीन राईड येताच सूचना मिळेल."
                            } else {
                                "You are back online and ready for the next ride."
                            },
                            fontSize = 12.5.sp,
                            color = PartnerTextSecondary
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::dismissCustomerCancelledAlert,
                        colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (state.isMarathi) "ठीक आहे (होम)" else "OK, Back to Home", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
        val completedRide = state.completedRideBanner
        if (completedRide != null) {
            RideCompletedOverlay(
                ride = completedRide,
                isMr = state.isMarathi,
                onDone = viewModel::dismissCompletedRideBanner
            )
            return
        }
        val activeRide = state.activeRides.firstOrNull()
        if (activeRide != null) {
            ActiveRideMapScreen(
                ride = activeRide,
                riderLat = state.lastLat ?: state.profile?.lastLat,
                riderLng = state.lastLng ?: state.profile?.lastLng,
                riderBearing = state.lastBearing,
                riderSpeedMps = state.lastSpeedMps,
                pinError = state.pinError,
                onClearPinError = viewModel::clearPinError,
                isMr = state.isMarathi,
                onStartWithPin = viewModel::startRideWithPin,
                onComplete = viewModel::completeRide,
                onCancelRide = viewModel::cancelRide
            )
            return
        }
    }

    // Full-screen Active Delivery takes over for Delivery Boy once accepted!
    if (role.isDeliveryBoy) {
        val activeDelivery = state.activeDeliveries.firstOrNull()
        if (activeDelivery != null) {
            ActiveDeliveryScreen(
                order = activeDelivery,
                isMr = state.isMarathi,
                onPickup = viewModel::pickupDelivery,
                onComplete = viewModel::completeDelivery
            )
            return
        }
    }

    val navController = rememberNavController()
    val navRouteEntry by navController.currentBackStackEntryAsState()
    val currentPartnerRoute = navRouteEntry?.destination?.route

    LaunchedEffect(currentPartnerRoute) {
        if (!currentPartnerRoute.isNullOrBlank()) {
            com.hingoli.core.telemetry.HingoliTelemetry.logScreen("partner_$currentPartnerRoute", mapOf("role" to role.name.lowercase()))
            val isOpen = !appOpenPopupTriggered
            appOpenPopupTriggered = true
            popupAdManager.onScreenVisited(currentPartnerRoute, isAppOpen = isOpen)
        }
    }

    LaunchedEffect(pendingDeepLinkUri) {
        val raw = pendingDeepLinkUri
        if (!raw.isNullOrBlank()) {
            val parsed = com.hingoli.core.deeplink.HingoliDeepLink.parse(raw)
            val destRoute = when (parsed) {
                is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PartnerRequests ->
                    if (role.isRider || role.isDeliveryBoy || role == com.hingoli.delivery.data.model.PartnerRole.SHOP_SELLER)
                        PartnerTab.Requests.route
                    else
                        PartnerTab.Inbox.route
                is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PartnerManage -> PartnerTab.Manage.route
                is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PartnerInbox -> PartnerTab.Inbox.route
                is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PartnerAccount -> PartnerTab.Account.route
                is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PartnerHome -> PartnerTab.Home.route
                else -> null
            }
            if (destRoute != null) {
                runCatching {
                    navController.navigate(destRoute) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            } else {
                openPartnerExternalOrLink(raw)
            }
            onConsumeDeepLink()
        }
    }

    // Strictly isolated bottom tabs per single role!
    // Non-shop, non-captain partners handle bookings directly in Chat (no separate Bookings tab).
    val tabs = remember(role) {
        when {
            role.isRider -> listOf(PartnerTab.Home, PartnerTab.Requests, PartnerTab.Account)
            role.isDeliveryBoy -> listOf(PartnerTab.Home, PartnerTab.Requests, PartnerTab.Print, PartnerTab.Inbox, PartnerTab.Account)
            role == com.hingoli.delivery.data.model.PartnerRole.REAL_ESTATE ||
                role == com.hingoli.delivery.data.model.PartnerRole.SELL_OLD ->
                listOf(PartnerTab.Home, PartnerTab.Manage, PartnerTab.Inbox, PartnerTab.Account)
            role == com.hingoli.delivery.data.model.PartnerRole.SHOP_SELLER ->
                listOf(PartnerTab.Home, PartnerTab.Requests, PartnerTab.Manage, PartnerTab.Inbox, PartnerTab.Account)
            else -> listOf(PartnerTab.Home, PartnerTab.Inbox, PartnerTab.Manage, PartnerTab.Account)
        }
    }
    LaunchedEffect(pendingOpenTab, state.isLoggedIn) {
        val target = pendingOpenTab ?: return@LaunchedEffect
        if (!state.isLoggedIn) return@LaunchedEffect
        if (tabs.any { it.route == target }) {
            runCatching {
                navController.navigate(target) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
        onConsumePendingOpenTab()
    }

    val unreadChatCount = remember(state.chatThreads) {
        state.chatThreads.sumOf { it.unreadPartner }
    }
    val pendingPrintCount = state.availablePrintOrders.size

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDest = navBackStackEntry?.destination
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .windowInsetsPadding(
                            WindowInsets.navigationBars.union(
                                WindowInsets.tappableElement.only(WindowInsetsSides.Bottom)
                            )
                        )
                ) {
                    HorizontalDivider(thickness = 1.dp, color = PartnerBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    tabs.forEach { tab ->
                        val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                        val accent = when {
                            tab == PartnerTab.Home -> PartnerBlue
                            tab == PartnerTab.Requests && role.isRider -> PartnerIndigo
                            tab == PartnerTab.Requests && role.isDeliveryBoy -> PartnerOrange
                            tab == PartnerTab.Requests && role == com.hingoli.delivery.data.model.PartnerRole.SHOP_SELLER -> PartnerOrange
                            tab == PartnerTab.Requests -> PartnerTeal
                            tab == PartnerTab.Print -> Color(0xFF0B63B8)
                            tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.TRAVEL_AGENCY -> PartnerIndigo
                            tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.SHOP_SELLER -> PartnerOrange
                            tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.REAL_ESTATE -> Color(0xFF065F46)
                            tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.SELL_OLD -> Color(0xFFD97706)
                            tab == PartnerTab.Manage -> PartnerTeal
                            tab == PartnerTab.Inbox -> Color(0xFF0284C7)
                            else -> PartnerBlueDark
                        }
                        val drawableRes = when {
                            tab == PartnerTab.Home -> R.drawable.ic_color_home
                            tab == PartnerTab.Requests && role == com.hingoli.delivery.data.model.PartnerRole.BIKE_RIDER -> R.drawable.ic_hc_bike
                            tab == PartnerTab.Requests && role == com.hingoli.delivery.data.model.PartnerRole.AUTO_RIDER -> R.drawable.ic_hc_auto
                            tab == PartnerTab.Requests && role == com.hingoli.delivery.data.model.PartnerRole.CAB_RIDER -> R.drawable.ic_hc_cab
                            tab == PartnerTab.Requests && role.isDeliveryBoy -> R.drawable.ic_partner_delivery_boy
                            tab == PartnerTab.Requests && role == com.hingoli.delivery.data.model.PartnerRole.TEMPO_DRIVER -> R.drawable.ic_hc_parcel
                            tab == PartnerTab.Requests && role == com.hingoli.delivery.data.model.PartnerRole.SHOP_SELLER -> R.drawable.ic_color_bag
                            tab == PartnerTab.Requests -> R.drawable.ic_partner_electrician
                            tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.TRAVEL_AGENCY -> R.drawable.ic_hc_cab
                            tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.SHOP_SELLER -> R.drawable.ic_color_bag
                            tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.BUSINESS_DIRECTORY -> R.drawable.ic_partner_shop
                            tab == PartnerTab.Manage -> R.drawable.ic_partner_electrician
                            tab == PartnerTab.Inbox -> R.drawable.ic_color_message
                            else -> R.drawable.ic_color_account
                        }
                        val label = when {
                            tab == PartnerTab.Requests && role.isRider -> if (state.isMarathi) "राईड्स" else "Rides"
                            tab == PartnerTab.Requests && role.isDeliveryBoy -> if (state.isMarathi) "डिलिव्हरी" else "Deliveries"
                            tab == PartnerTab.Requests && role == com.hingoli.delivery.data.model.PartnerRole.SHOP_SELLER -> if (state.isMarathi) "ऑर्डर्स" else "Orders"
                            tab == PartnerTab.Requests -> if (state.isMarathi) "बुकिंग्ज" else "Bookings"
                            tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.TRAVEL_AGENCY -> if (state.isMarathi) "गाड्या" else "Fleet"
                            tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.SERVICE_PROVIDER -> if (state.isMarathi) "दर पत्रक" else "Rates"
                            tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.SHOP_SELLER -> if (state.isMarathi) "उत्पादने" else "Products"
                            tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.REAL_ESTATE -> if (state.isMarathi) "प्रॉपर्टी" else "Properties"
                            tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.SELL_OLD -> if (state.isMarathi) "वस्तू" else "My Items"
                            tab == PartnerTab.Manage -> if (state.isMarathi) "व्यवसाय" else "Business"
                            else -> if (state.isMarathi) tab.labelMr else tab.labelEn
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Top
                        ) {
                            // Top accent indicator bar matching main Connect app
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(if (selected) accent else Color.Transparent)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .height(30.dp)
                                    .width(46.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(if (selected) accent.copy(alpha = 0.14f) else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    tab == PartnerTab.Print ->
                                        Icon(
                                            imageVector = Icons.Default.LocalPrintshop,
                                            contentDescription = label,
                                            tint = if (selected) accent else Color(0xFF64748B),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.REAL_ESTATE ->
                                        Icon(
                                            imageVector = Icons.Default.HomeWork,
                                            contentDescription = label,
                                            tint = if (selected) accent else Color(0xFF64748B),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    tab == PartnerTab.Manage && role == com.hingoli.delivery.data.model.PartnerRole.SELL_OLD ->
                                        Icon(
                                            imageVector = Icons.Default.Sell,
                                            contentDescription = label,
                                            tint = if (selected) accent else Color(0xFF64748B),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    else -> {
                                        val remoteAssets = com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState().value.assets
                                        val remoteIconUrl = when (drawableRes) {
                                            R.drawable.ic_hc_bike -> remoteAssets.bikeIconUrl
                                            R.drawable.ic_hc_auto -> remoteAssets.autoIconUrl
                                            R.drawable.ic_hc_cab -> remoteAssets.cabIconUrl
                                            R.drawable.ic_hc_parcel -> remoteAssets.parcelIconUrl
                                            R.drawable.ic_partner_delivery_boy -> remoteAssets.partnerDeliveryIconUrl
                                            R.drawable.ic_partner_electrician -> remoteAssets.partnerServiceIconUrl
                                            R.drawable.ic_partner_shop -> remoteAssets.partnerShopIconUrl
                                            else -> null
                                        }
                                        val fallbackPainter = painterResource(id = drawableRes)
                                        val iconSize = if (drawableRes == R.drawable.ic_hc_bike || drawableRes == R.drawable.ic_hc_auto || drawableRes == R.drawable.ic_hc_cab || drawableRes == R.drawable.ic_partner_delivery_boy || drawableRes == R.drawable.ic_partner_shop || drawableRes == R.drawable.ic_partner_electrician) 26.dp else 23.dp
                                        if (!remoteIconUrl.isNullOrBlank()) {
                                            coil.compose.AsyncImage(
                                                model = remoteIconUrl,
                                                placeholder = fallbackPainter,
                                                error = fallbackPainter,
                                                fallback = fallbackPainter,
                                                contentDescription = label,
                                                modifier = Modifier.size(iconSize)
                                            )
                                        } else {
                                            Image(
                                                painter = fallbackPainter,
                                                contentDescription = label,
                                                modifier = Modifier.size(iconSize)
                                            )
                                        }
                                    }
                                }
                                if (tab == PartnerTab.Print && pendingPrintCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-3).dp, y = 1.dp)
                                            .sizeIn(minWidth = 15.dp, minHeight = 15.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0B63B8))
                                            .padding(horizontal = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (pendingPrintCount > 9) "9+" else pendingPrintCount.toString(),
                                            color = Color.White,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                if (tab == PartnerTab.Inbox && unreadChatCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-3).dp, y = 1.dp)
                                            .sizeIn(minWidth = 15.dp, minHeight = 15.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFEF4444))
                                            .padding(horizontal = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (unreadChatCount > 9) "9+" else unreadChatCount.toString(),
                                            color = Color.White,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (selected) accent else Color(0xFF64748B),
                                maxLines = 1
                            )
                        }
                    }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = PartnerTab.Home.route,
            modifier = Modifier.padding(innerPadding).imePadding(),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            composable(PartnerTab.Home.route) {
                when {
                    role.isRider -> RiderHomeScreen(
                        state = state,
                        onToggleDuty = viewModel::toggleDuty,
                        onRefresh = viewModel::refreshAll,
                        onRequestPermissions = { requestCaptainPermissions() },
                        onToggleLanguage = viewModel::toggleLanguage
                    )
                    role.isDeliveryBoy -> DeliveryHomeScreen(
                        state = state,
                        onToggleDuty = viewModel::toggleDuty,
                        onRefresh = viewModel::refreshAll,
                        onRequestPermissions = { requestCaptainPermissions() },
                        onToggleLanguage = viewModel::toggleLanguage
                    )
                    else -> PartnerHomeScreen(
                        state = state,
                        onToggleDuty = { online -> viewModel.toggleDuty(online) },
                        onRefresh = viewModel::refreshAll,
                        onOpenTab = { target ->
                            navController.navigate(target) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onToggleLanguage = viewModel::toggleLanguage,
                        onActivatePass = viewModel::activateDailyPass,
                        onAcceptRide = { bid ->
                            PartnerRideAlertHelper.cancelRideNotification(context, bid)
                            viewModel.acceptRide(bid)
                        },
                        onStartRide = viewModel::startRideWithPin,
                        onCompleteRide = viewModel::completeRide,
                        onRequestPermissions = { requestCaptainPermissions() }
                    )
                }
            }
            if (role.isRider || role.isDeliveryBoy || role == com.hingoli.delivery.data.model.PartnerRole.SHOP_SELLER) {
                composable(PartnerTab.Requests.route) {
                    when {
                        role.isRider -> RiderHistoryScreen(state = state, onRefresh = viewModel::refreshAll)
                        role.isDeliveryBoy -> DeliveryHistoryScreen(state = state, onRefresh = viewModel::refreshAll)
                        else -> PartnerRequestsScreen(
                            state = state,
                            onUpdateRequestStatus = viewModel::updateRequestStatus,
                            onUpdateOrderStatus = viewModel::updateOrderStatus,
                            onRefresh = viewModel::refreshAll
                        )
                    }
                }
            }
            if (role.isDeliveryBoy) {
                composable(PartnerTab.Print.route) {
                    DeliveryPrintOrdersScreen(
                        state = state,
                        onAccept = { oid ->
                            PartnerRideAlertHelper.cancelPrintOrderNotification(context, oid)
                            viewModel.acceptPrintOrder(oid)
                        },
                        onDecline = { oid ->
                            PartnerRideAlertHelper.cancelPrintOrderNotification(context, oid)
                            viewModel.declinePrintOrder(oid)
                        },
                        onUpdateStatus = viewModel::updatePrintOrderStatus,
                        onRefresh = viewModel::loadPrintOrders
                    )
                }
            }
            if (!role.isRider && !role.isDeliveryBoy) {
                composable(PartnerTab.Manage.route) {
                    when (role) {
                        com.hingoli.delivery.data.model.PartnerRole.REAL_ESTATE -> PartnerRealEstateManageScreen(
                            state = state,
                            onRefresh = viewModel::refreshAll,
                            onCreate = viewModel::createRealEstateListing,
                            onUpdateStatus = viewModel::updateRealEstateStatus
                        )
                        com.hingoli.delivery.data.model.PartnerRole.SELL_OLD -> PartnerSellOldManageScreen(
                            state = state,
                            onRefresh = viewModel::refreshAll,
                            onCreate = viewModel::createOldProduct,
                            onUpdateStatus = viewModel::updateOldProductStatus
                        )
                        else -> PartnerManageScreen(
                            state = state,
                            onCreateListing = viewModel::createListing,
                            onLoadCategories = viewModel::fetchCategories,
                            onToggleListingStatus = viewModel::toggleListingStatus,
                            onToggleProductStock = viewModel::toggleProductStock,
                            onAddProduct = { n, p, d, q, desc, img, online -> viewModel.addProduct(n, p, d, q, desc, img, sellOnline = online) },
                            onToggleFleet = viewModel::toggleFleetAvailability,
                            onUpdateFleetRate = viewModel::updateFleetRate,
                            onAddFleet = { n, s, t, ac, nac, mk, fl, img -> viewModel.addFleetVehicle(n, s, t, ac, nac, mk, fl, img) },
                            onAddRateItem = { n, p, u, o, desc, cat, mins -> viewModel.addRateItem(n, p, u, o, desc, cat, mins) },
                            onUpdateRateItem = viewModel::updateRateItem,
                            onToggleRateItemActive = viewModel::toggleRateItemActive,
                            onDeleteRateItem = viewModel::deleteRateItem,
                            onPostJob = { t, l, smin, smax, v, desc, emp, sp, rem, exp, edu ->
                                viewModel.postJob(t, l, smin, smax, v, desc, emp, sp, rem, exp, edu)
                            },
                            onCloseJob = viewModel::closeJob
                        )
                    }
                }
            }
            if (!role.isRider) {
                composable(PartnerTab.Inbox.route) {
                    PartnerInboxScreen(
                        state = state,
                        onReplyReview = viewModel::replyReview,
                        onRefresh = viewModel::refreshAll,
                        onOpenThread = viewModel::openChatThread,
                        onOpenSupportChat = viewModel::openSupportChat,
                        onCloseThread = viewModel::closeChatThread,
                        onSendChatReply = viewModel::sendPartnerChatReply,
                        onRefreshChat = viewModel::refreshActiveChatMessages
                    )
                }
            }
            composable(PartnerTab.Account.route) {
                PartnerAccountScreen(
                    state = state,
                    onSaveProfile = viewModel::saveProfile,
                    onSaveUpiOnly = viewModel::saveUpiOnly,
                    onRequestWithdraw = viewModel::requestWithdrawal,
                    onRefreshWallet = viewModel::loadWallet,
                    onSubmitKyc = viewModel::submitKyc,
                    onChangePin = viewModel::changePin,
                    onOpenSupportChat = viewModel::openSupportChat,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onLogout = viewModel::logout
                )
            }
        }
    }

    // Top-50% Floating Ride / Delivery Offer Overlay (live map & tabs remain visible below!)
    if (role.isRider) {
        state.pendingRideOffer?.let { offer ->
            IncomingRideOfferOverlay(
                ride = offer,
                isMr = state.isMarathi,
                onAccept = { bid ->
                    PartnerRideAlertHelper.cancelRideNotification(context, bid)
                    viewModel.acceptRide(bid)
                },
                onDecline = { bid, reason ->
                    PartnerRideAlertHelper.cancelRideNotification(context, bid)
                    viewModel.declineRide(bid, reason)
                }
            )
        }
    } else if (role.isDeliveryBoy) {
        state.pendingDeliveryOffer?.let { offer ->
            IncomingDeliveryOfferOverlay(
                order = offer,
                isMr = state.isMarathi,
                onAccept = viewModel::acceptDelivery,
                onDecline = viewModel::declineDelivery
            )
        }
    }

    // Full-screen 2-way Real-time Chat Overlay
    } // end root Box for Scaffold + top-50% offer overlay
    state.activeChatThread?.let { thread ->
        androidx.activity.compose.BackHandler { viewModel.closeChatThread() }
        var draft by remember(thread.threadId) { mutableStateOf("") }
        val chatListState = rememberLazyListState()
        LaunchedEffect(state.activeChatMessages.size) {
            if (state.activeChatMessages.isNotEmpty()) {
                chatListState.animateScrollToItem(state.activeChatMessages.size - 1)
            }
        }
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF1F5F9)) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
                Surface(color = PartnerNavy, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = viewModel::closeChatThread) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(thread.customerName, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            thread.listingTitle?.takeIf { it.isNotBlank() }?.let {
                                Text(it, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                            }
                        }
                    }
                }
                LazyColumn(
                    state = chatListState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.activeChatMessages, key = { it.messageId }) { msg ->
                        val sup = com.hingoli.core.config.HingoliRemoteConfigStore.current.support
                        val myPhone = state.profile?.phone?.trim().orEmpty()
                        val isSupportOp = sup.chatPartnerId > 0L && (state.profile?.partnerId == sup.chatPartnerId || (sup.chatPhone.isNotBlank() && myPhone == sup.chatPhone))
                        val isRequesterSupportChat = sup.chatPartnerId > 0L && thread.partnerId == sup.chatPartnerId && !isSupportOp
                        val isMe = if (isRequesterSupportChat) msg.senderType == "customer" else msg.senderType == "partner"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isMe) PartnerBlue else Color.White,
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = msg.messageText,
                                        color = if (isMe) Color.White else PartnerTextPrimary,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
                Surface(color = Color.White, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text(if (state.isMarathi) "उत्तर लिहा..." else "Type reply...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (draft.isNotBlank()) {
                                    viewModel.sendPartnerChatReply(draft)
                                    draft = ""
                                }
                            },
                            modifier = Modifier.clip(CircleShape).background(PartnerBlue)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    // Top Popup for Incoming WebRTC Call (Accept / Decline) + Full-screen Active Call UI
    activePopupAd?.let { ad ->
        if (state.isLoggedIn) {
            com.hingoli.delivery.ui.ads.PartnerPopupAdOverlay(
                ad = ad,
                playableVideoUriProvider = popupAdManager::getPlayableVideoUri,
                onDismiss = { popupAdManager.onAdDismissed(ad) },
                onCtaClick = { clickedAd ->
                    popupAdManager.onAdClicked(clickedAd)
                    val target = com.hingoli.core.deeplink.HingoliDeepLink.parse(clickedAd.deeplinkUrl)
                    val destRoute = when (target) {
                        is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PartnerRequests -> PartnerTab.Requests.route
                        is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PartnerManage -> PartnerTab.Manage.route
                        is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PartnerInbox -> PartnerTab.Inbox.route
                        is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PartnerAccount -> PartnerTab.Account.route
                        is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PartnerHome -> PartnerTab.Home.route
                        else -> null
                    }
                    if (destRoute != null) {
                        runCatching {
                            navController.navigate(destRoute) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    } else if (clickedAd.deeplinkUrl.isNotBlank()) {
                        openPartnerExternalOrLink(clickedAd.deeplinkUrl)
                    }
                }
            )
        }
    }

    val incoming = state.incomingCall
    val activeCall = state.activeCall

    val answerIncomingCall: (com.hingoli.delivery.data.model.WebRtcCallInfo) -> Unit = { callToAnswer ->
        PartnerRideAlertHelper.cancelIncomingCallNotification(context, callToAnswer.callId)
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            pendingAnswerCallRef.value = callToAnswer
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            scope.launch { snackbarHostState.showSnackbar("कॉल सुरू करण्यासाठी Microphone permission 'Allow' करा.") }
        } else {
            isOutgoingWebRtcCall = false
            outgoingAnswerApplied = false
            viewModel.setActiveCall(callToAnswer, "कनेक्ट होत आहे...")
            val mgr = PartnerWebRtcAudioManager(
                context = context,
                onLocalIceCandidate = { mid, idx, sdp ->
                    scope.launch { viewModel.sendIce(callToAnswer.callId, "callee", mid, idx, sdp) }
                },
                onConnected = { viewModel.updateCallStatus("कनेक्ट झाले (In-App Audio)") },
                onDisconnected = {
                    viewModel.updateCallStatus("कॉल समाप्त")
                    rtcManager.value?.release()
                    rtcManager.value = null
                    viewModel.endCallRemote(callToAnswer.callId, "ended")
                }
            )
            rtcManager.value = mgr
            val offer = callToAnswer.sdpOffer
            if (!offer.isNullOrBlank()) {
                mgr.answerOffer(
                    remoteOfferSdp = offer,
                    onAnswerReady = { answerSdp ->
                        scope.launch {
                            when (val r = viewModel.answerCallSdp(callToAnswer.callId, answerSdp)) {
                                is Result.Success -> viewModel.updateCallStatus("ऑडिओ कनेक्ट होत आहे...")
                                is Result.Error -> viewModel.updateCallStatus("Answer error: ${r.message}")
                            }
                        }
                    },
                    onError = { err -> viewModel.updateCallStatus("Error: $err") }
                )
            } else {
                viewModel.updateCallStatus("कॉल सिग्नल उपलब्ध नाही")
            }
        }
    }

    // Auto-answer immediately when user taps "स्वीकारा" (Accept) right on the Android notification!
    LaunchedEffect(pendingAcceptCallId, incoming?.callId, state.isLoggedIn) {
        val targetId = pendingAcceptCallId ?: return@LaunchedEffect
        if (!state.isLoggedIn) return@LaunchedEffect
        if (incoming != null && incoming.callId == targetId) {
            onConsumePendingAcceptCall()
            answerIncomingCall(incoming)
        } else {
            viewModel.pollIncomingCalls {}
        }
    }

    LaunchedEffect(incoming?.callId, activeCall?.callId) {
        onSetLockScreenCallMode(incoming != null || activeCall != null)
    }

    if (incoming != null && activeCall == null) {
        // Play looping ringtone + vibration while the in-app full-screen call screen is visible
        DisposableEffect(incoming.callId) {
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
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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

        // Sliding-down top in-app popup (NOT full screen) rendered above Maps, Scaffold, Chat & Popup Ads
        androidx.compose.ui.window.Dialog(
            onDismissRequest = {},
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        ) {
            var visible by remember(incoming.callId) { mutableStateOf(false) }
            LaunchedEffect(incoming.callId) { visible = true }
            val pulseTransition = rememberInfiniteTransition(label = "incoming_call_pulse")
            val pulseScale1 by pulseTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.45f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1100, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "pulse_scale_1"
            )
            val pulseAlpha1 by pulseTransition.animateFloat(
                initialValue = 0.45f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1100, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "pulse_alpha_1"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedVisibility(
                    visible = visible,
                    enter = slideInVertically(
                        initialOffsetY = { -it },
                        animationSpec = tween(durationMillis = 280)
                    ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = PartnerNavy,
                        shadowElevation = 20.dp,
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, PartnerGreen.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .scale(pulseScale1)
                                            .clip(CircleShape)
                                            .background(PartnerGreen.copy(alpha = pulseAlpha1))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(PartnerGreen.copy(alpha = 0.24f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Call,
                                            contentDescription = null,
                                            tint = Color(0xFF4ADE80),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "इनकमिंग कॉल • In-App Audio",
                                        color = Color(0xFF86EFAC),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = incoming.callerName,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = incoming.listingTitle ?: "Hingoli Connect कॉल",
                                        color = Color.White.copy(alpha = 0.82f),
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = {
                                        PartnerRideAlertHelper.cancelIncomingCallNotification(context, incoming.callId)
                                        viewModel.endCallRemote(incoming.callId, "rejected")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PartnerRed),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("नाकारा", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.White)
                                }
                                Button(
                                    onClick = { answerIncomingCall(incoming) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1.25f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("स्वीकारा", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    } else if (activeCall != null) {
        val displayCall = activeCall
        val isPartnerCallConnected = state.callStatusText.contains("कनेक्ट झाले") ||
            state.callStatusText.contains("Connected", ignoreCase = true)
        val isPartnerCallRinging = isOutgoingWebRtcCall && !outgoingAnswerApplied && !isPartnerCallConnected &&
            !state.callStatusText.contains("समाप्त") && !state.callStatusText.contains("Error", ignoreCase = true)
        val partnerRingback = remember(displayCall.callId) { com.hingoli.core.call.CallRingbackPlayer() }
        LaunchedEffect(isPartnerCallRinging) {
            if (isPartnerCallRinging) partnerRingback.start() else partnerRingback.stop()
        }
        DisposableEffect(displayCall.callId) {
            onDispose { partnerRingback.stop() }
        }
        var callRemainingSeconds by remember(displayCall.callId) { mutableIntStateOf(300) }
        // Hard 5-minute (300s) call duration limit with live countdown & auto-disconnect
        LaunchedEffect(displayCall.callId, isPartnerCallConnected) {
            if (displayCall.callId <= 0L || !isPartnerCallConnected) return@LaunchedEffect
            callRemainingSeconds = 300
            while (callRemainingSeconds > 0) {
                delay(1_000L)
                callRemainingSeconds--
            }
            viewModel.updateCallStatus("5 मिनिटे पूर्ण — कॉल समाप्त होत आहे...")
            rtcManager.value?.release()
            rtcManager.value = null
            isOutgoingWebRtcCall = false
            outgoingAnswerApplied = false
            viewModel.endCallRemote(displayCall.callId, "ended")
        }
        Surface(modifier = Modifier.fillMaxSize(), color = PartnerNavy) {
            Column(
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(48.dp))
                    Text(
                        text = state.callStatusText.ifBlank { "कनेक्ट झाले" },
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                    if (isPartnerCallConnected) {
                        val mm = callRemainingSeconds / 60
                        val ss = callRemainingSeconds % 60
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = if (callRemainingSeconds <= 30) PartnerRed.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = String.format(java.util.Locale.US, "%02d:%02d शिल्लक • कमाल 5 मिनिटे", mm, ss),
                                color = if (callRemainingSeconds <= 30) Color(0xFFFCA5A5) else Color(0xFF86EFAC),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier.size(96.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(52.dp))
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(displayCall.callerName, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(displayCall.listingTitle ?: "Hingoli Connect कॉल", color = Color.White.copy(alpha = 0.82f), fontSize = 14.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.navigationBarsPadding().padding(bottom = 56.dp)) {
                    FloatingActionButton(
                        onClick = {
                            val next = !state.isCallMuted
                            viewModel.setCallMuted(next)
                            rtcManager.value?.setMuted(next)
                        },
                        containerColor = if (state.isCallMuted) PartnerOrange else Color.White.copy(alpha = 0.2f)
                    ) {
                        Icon(if (state.isCallMuted) Icons.Default.MicOff else Icons.Default.Mic, contentDescription = "Mute", tint = Color.White)
                    }
                    FloatingActionButton(
                        onClick = {
                            val next = !state.isCallSpeaker
                            viewModel.setCallSpeaker(next)
                            rtcManager.value?.setSpeaker(next)
                        },
                        containerColor = if (state.isCallSpeaker) PartnerBlue else Color.White.copy(alpha = 0.2f)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = "Speaker", tint = Color.White)
                    }
                    FloatingActionButton(
                        onClick = {
                            rtcManager.value?.release()
                            rtcManager.value = null
                            viewModel.endCallRemote(displayCall.callId, "ended")
                        },
                        containerColor = PartnerRed
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = "End Call", tint = Color.White)
                    }
                }
            }
        }
    }
}
