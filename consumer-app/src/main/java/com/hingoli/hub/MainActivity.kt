package com.hingoli.hub

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hingoli.hub.data.repository.AuthRepository
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.navigation.AppNavigation
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.navigation.bottomNavItems
import com.hingoli.hub.ui.theme.HingoliConnectTheme
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    
    
    @Inject
    lateinit var authRepository: AuthRepository
    
    @Inject
    lateinit var settingsManager: SettingsManager
    
    @Inject
    lateinit var chatRepository: com.hingoli.hub.data.repository.ChatRepository
    
    @Inject
    lateinit var apiService: com.hingoli.hub.data.api.ApiService
    
    @Inject
    lateinit var sharedDataRepository: com.hingoli.hub.data.repository.SharedDataRepository

    @Inject
    lateinit var razorpayCheckoutManager: com.hingoli.hub.ui.old.RazorpayCheckoutManager

    @Inject
    lateinit var popupAdManager: com.hingoli.hub.ui.ads.PopupAdManager

    @Inject
    lateinit var notificationRepository: com.hingoli.hub.data.repository.NotificationRepository

    private val pendingDeepLinkUri = mutableStateOf<String?>(null)
    private val pendingChatTarget = mutableStateOf<Pair<String, String>?>(null)

    private fun extractIncomingCallIntent(intent: Intent?) {
        val type = intent?.getStringExtra("notificationType")
        val callId = intent?.getLongExtra("call_id", 0L) ?: 0L
        if (type == "incoming_call" && callId > 0L) {
            val action = intent.getStringExtra("call_action")
            intent.removeExtra("call_action")
            if (action == "decline") {
                com.hingoli.hub.service.ChatMessagingService.cancelIncomingCallNotification(this, callId)
                com.hingoli.hub.ui.call.ConsumerCallBus.clear()
                lifecycleScope.launch {
                    runCatching { apiService.endWebRtcCall(callId, mapOf("status" to "rejected")) }
                }
                moveTaskToBack(true)
                return
            }
            val caller = intent.getStringExtra("caller_name") ?: "Hingoli Partner"
            val title = intent.getStringExtra("listing_title") ?: "In-App Voice Call"
            val autoAccept = action == "accept"
            com.hingoli.hub.ui.call.ConsumerCallBus.notifyIncoming(callId, caller, title, autoAccept)
        }
    }

    private fun extractChatIntent(intent: Intent?): Pair<String, String>? {
        if (intent == null) return null
        val threadId = intent.getLongExtra("thread_id", 0L)
            .takeIf { it > 0L }
            ?: intent.getStringExtra("thread_id")?.toLongOrNull()?.takeIf { it > 0L }
            ?: 0L
        val rawConvId = intent.getStringExtra("conversationId")
        val convId = when {
            !rawConvId.isNullOrBlank() -> rawConvId
            threadId > 0L -> "rtc_$threadId"
            else -> null
        } ?: return null
        val title = intent.getStringExtra("sender_name")?.takeIf { it.isNotBlank() } ?: "Chat"
        return convId to title
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractIncomingCallIntent(intent)
        extractChatIntent(intent)?.let { target ->
            pendingChatTarget.value = target
            intent.removeExtra("thread_id")
            intent.removeExtra("conversationId")
        }
        val uriStr = intent.dataString ?: intent.getStringExtra("deepLink")
        if (!uriStr.isNullOrBlank()) {
            pendingDeepLinkUri.value = uriStr
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        razorpayCheckoutManager.dispatchSuccess(razorpayPaymentId, paymentData)
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        razorpayCheckoutManager.dispatchError(code, response)
    }
    
    // Permission launcher for notifications (Android 13+)
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        com.hingoli.core.telemetry.HingoliTelemetry.logEvent(
            com.hingoli.core.telemetry.HingoliTelemetry.Events.PERMISSION_RESULT,
            mapOf("perm" to "notifications", "granted" to isGranted)
        )
        if (isGranted) {
            Log.d("MainActivity", "✅ Notification permission granted")
        } else {
            Log.w("MainActivity", "❌ Notification permission denied")
            Toast.makeText(
                this, 
                "Notifications disabled. You won't receive call or message alerts.", 
                Toast.LENGTH_LONG
            ).show()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Print app hash for SMS Retriever (check Logcat with tag: AppSignatureHelper)
        com.hingoli.hub.util.AppSignatureHelper(this).printHash()
        
        // Request notification permission on Android 13+ (API 33+)
        requestNotificationPermission()
        
        // Instant non-blocking auth read from SharedPreferences mirror (eliminates 3x main-thread runBlocking!)
        val authPrefs = getSharedPreferences("auth_prefs", MODE_PRIVATE)
        val cachedUserId = authPrefs.getLong("user_id", 0L)
        val isUserLoggedIn = cachedUserId > 0L
        val startDestination = if (isUserLoggedIn) Screen.Home.route else Screen.Login.route
        val userName = authPrefs.getString("user_name", null)
        val userPhone: String? = null
        
        // Get deep link extras from notification or VIEW intent
        val listingId = intent?.getStringExtra("listingId")?.toLongOrNull()
        val initialChat = extractChatIntent(intent)
        val conversationId = initialChat?.first
        val initialChatTitle = initialChat?.second ?: "Chat"
        val deepLink = intent?.dataString ?: intent?.getStringExtra("deepLink")
        val notificationType = intent?.getStringExtra("notificationType")
        if (!deepLink.isNullOrBlank()) {
            pendingDeepLinkUri.value = deepLink
        }
        
        // Extract incoming call action if launched from notification
        extractIncomingCallIntent(intent)

        // Instant non-blocking remote config hydrate from local prefs mirror
        com.hingoli.core.config.HingoliRemoteConfigStore.hydrateFromPrefs(this)

        // Prefetch popup ads in background immediately on launch
        popupAdManager.fetchAndPrefetch()
        
        setContent {
            HingoliConnectTheme {
                // Keep consumer FCM token fresh & check for any ringing incoming call on launch + resume
                val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                LaunchedEffect(Unit) {
                    launch { com.hingoli.hub.ui.old.BazaarDeliveryConfigStore.refresh(apiService) }
                    launch {
                        runCatching {
                            val cfgRes = apiService.getRemoteConfigBootstrap()
                            val cfgData = cfgRes.body()?.data
                            if (cfgRes.isSuccessful && cfgData != null) {
                                com.hingoli.core.config.HingoliRemoteConfigStore.updateAndPersist(applicationContext, cfgData)
                            }
                        }
                    }
                    val uid = authRepository.getCurrentUserId()
                    if (uid != null && uid > 0L) {
                        runCatching { notificationRepository.registerFcmToken(uid) }
                        runCatching {
                            val resp = apiService.getIncomingCustomerCalls(userId = uid)
                            val call = resp.body()?.data?.firstOrNull()
                            if (call != null && call.callId > 0L && com.hingoli.hub.ui.call.ConsumerCallBus.incoming.value == null) {
                                com.hingoli.hub.ui.call.ConsumerCallBus.notifyIncoming(
                                    call.callId,
                                    call.callerName ?: "Hingoli Partner",
                                    call.listingTitle ?: "In-App Voice Call"
                                )
                            }
                        }
                    }
                }
                DisposableEffect(lifecycleOwner) {
                    val obs = androidx.lifecycle.LifecycleEventObserver { _, ev ->
                        if (ev == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                val uid = authRepository.getCurrentUserId() ?: return@launch
                                runCatching {
                                    val resp = apiService.getIncomingCustomerCalls(userId = uid)
                                    val call = resp.body()?.data?.firstOrNull()
                                    if (call != null && call.callId > 0L && com.hingoli.hub.ui.call.ConsumerCallBus.incoming.value == null) {
                                        com.hingoli.hub.ui.call.ConsumerCallBus.notifyIncoming(
                                            call.callId,
                                            call.callerName ?: "Hingoli Partner",
                                            call.listingTitle ?: "In-App Voice Call"
                                        )
                                    }
                                }
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(obs)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
                }
                LaunchedEffect(Unit) {
                    if (BuildConfig.MAPS_API_KEY.isNotBlank()) {
                        kotlinx.coroutines.delay(900)
                        runCatching {
                            com.google.android.gms.maps.MapsInitializer.initialize(
                                applicationContext,
                                com.google.android.gms.maps.MapsInitializer.Renderer.LATEST
                            ) {}
                        }
                    }
                }
                MainScreen(
                    startDestination = startDestination,
                    userName = userName,
                    userPhone = userPhone,
                    authRepository = authRepository,
                    settingsManager = settingsManager,
                    chatRepository = chatRepository,
                    apiService = apiService,
                    sharedDataRepository = sharedDataRepository,
                    popupAdManager = popupAdManager,
                    initialListingId = listingId,
                    initialConversationId = conversationId,
                    initialChatTitle = initialChatTitle,
                    liveChatTarget = pendingChatTarget.value,
                    onConsumeLiveChatTarget = { pendingChatTarget.value = null },
                    initialDeepLink = deepLink,
                    liveDeepLinkUri = pendingDeepLinkUri.value,
                    onConsumeLiveDeepLink = { pendingDeepLinkUri.value = null },
                    initialNotificationType = notificationType
                )
            }
        }
    }
    
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    Log.d("MainActivity", "✅ Notification permission already granted")
                }
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                    // Show rationale and request permission
                    Log.d("MainActivity", "📣 Showing notification permission rationale")
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                else -> {
                    // Request permission directly
                    Log.d("MainActivity", "📣 Requesting notification permission")
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    startDestination: String,
    userName: String?,
    userPhone: String?,
    authRepository: AuthRepository,
    settingsManager: SettingsManager,
    chatRepository: com.hingoli.hub.data.repository.ChatRepository,
    apiService: com.hingoli.hub.data.api.ApiService,
    sharedDataRepository: com.hingoli.hub.data.repository.SharedDataRepository,
    popupAdManager: com.hingoli.hub.ui.ads.PopupAdManager,
    initialListingId: Long? = null,
    initialConversationId: String? = null,
    initialChatTitle: String = "Chat",
    liveChatTarget: Pair<String, String>? = null,
    onConsumeLiveChatTarget: () -> Unit = {},
    initialDeepLink: String? = null,
    liveDeepLinkUri: String? = null,
    onConsumeLiveDeepLink: () -> Unit = {},
    initialNotificationType: String? = null
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedLanguage by settingsManager.languageFlow.collectAsState(initial = AppLanguage.MARATHI)
    val isMarathi = selectedLanguage == AppLanguage.MARATHI
    val hostView = androidx.compose.ui.platform.LocalView.current
    val currentRoute = currentDestination?.route
    LaunchedEffect(currentRoute) {
        if (!currentRoute.isNullOrBlank()) {
            com.hingoli.core.telemetry.HingoliTelemetry.logScreen(currentRoute)
        }
        if (!hostView.isInEditMode) {
            val activity = hostView.context as? android.app.Activity ?: return@LaunchedEffect
            val useDarkStatusIcons = currentRoute in setOf(
                Screen.Listings.route,
                Screen.AllServices.route,
                Screen.Transport.route
            )
            androidx.core.view.WindowCompat.getInsetsController(activity.window, hostView)
                .isAppearanceLightStatusBars = useDarkStatusIcons
        }
    }
    
    // Remote Maintenance & Force Update (100% server-driven from config/bootstrap)
    val remoteCfgState by com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState()
    var showForceUpdateDialog by remember { mutableStateOf(false) }
    var forceUpdateMessage by remember { mutableStateOf("") }
    var forceUpdateUrl by remember { mutableStateOf("") }

    LaunchedEffect(remoteCfgState.appVersions.consumer) {
        runCatching {
            val spec = remoteCfgState.appVersions.consumer
            val currentVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
            if (spec.forceUpdate || spec.requiresUpdate(currentVersion)) {
                forceUpdateMessage = (if (isMarathi) spec.messageMr else spec.messageEn)
                    .ifBlank { if (isMarathi) "कृपया अ‍ॅप अपडेट करा." else "Please update the app to continue." }
                forceUpdateUrl = spec.playStoreUrl.ifBlank { remoteCfgState.support.playStoreUrl }
                showForceUpdateDialog = true
            } else {
                showForceUpdateDialog = false
            }
        }
    }

    if (remoteCfgState.maintenance.enabled) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = {},
            properties = androidx.compose.ui.window.DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false
            )
        ) {
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.White
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isMarathi) "तांत्रिक काम सुरू आहे" else "Maintenance in Progress",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = (if (isMarathi) remoteCfgState.maintenance.messageMr else remoteCfgState.maintenance.messageEn)
                            .ifBlank { if (isMarathi) "कृपया थोड्या वेळाने पुन्हा प्रयत्न करा." else "Please try again shortly." },
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = Color(0xFF475569)
                    )
                }
            }
        }
    } else if (showForceUpdateDialog) {
        com.hingoli.hub.ui.components.ForceUpdateDialog(
            message = forceUpdateMessage,
            playStoreUrl = forceUpdateUrl,
            isMarathi = isMarathi
        )
    }
    
    // User state - refreshes when navigation changes
    var currentUserName by remember { mutableStateOf(userName) }
    var currentUserPhone by remember { mutableStateOf(userPhone) }
    
    // Track popup ads on every screen visit + app open
    val activePopupAd by popupAdManager.activeAd.collectAsState()
    var appOpenAdChecked by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(currentDestination?.route) {
        val route = currentDestination?.route
        if (!route.isNullOrBlank() && route != Screen.Login.route) {
            val isOpen = !appOpenAdChecked
            appOpenAdChecked = true
            popupAdManager.onScreenVisited(route, isAppOpen = isOpen)
        }
    }

    // Handle universal deep links (cold start + warm onNewIntent + popup ad CTAs)
    val dispatchDeepLink: (String) -> Unit = { rawUrl ->
        val target = com.hingoli.core.deeplink.HingoliDeepLink.parse(rawUrl)
        Log.d("DeepLink", "Dispatching: $rawUrl -> $target")
        when (target) {
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.Home ->
                navController.navigate(Screen.Home.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.Services ->
                navController.navigate(Screen.Services.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.AllServices ->
                navController.navigate(Screen.AllServices.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.Market ->
                navController.navigate(Screen.Old.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.Transport ->
                navController.navigate(Screen.Transport.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.Businesses ->
                navController.navigate(Screen.Businesses.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.Jobs ->
                navController.navigate(Screen.Home.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.Reel ->
                navController.navigate(Screen.Home.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.ListingDetail ->
                navController.navigate(Screen.ListingDetail.createRoute(target.listingId))
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.ListingsByCategory ->
                navController.navigate(Screen.Listings.createRoute(target.listingType, target.categoryId, target.categoryName))
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.OldProductsByCategory ->
                navController.navigate(Screen.OldProducts.createRoute(target.categoryId, target.categoryName))
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.ProductDetail ->
                navController.navigate(Screen.OldProductDetail.createRoute(target.productId, target.condition))
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.ChatList ->
                navController.navigate(Screen.ChatList.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.Conversation ->
                navController.navigate(Screen.Conversation.createRoute(target.conversationId, target.title, target.prefill))
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PostListing ->
                navController.navigate(Screen.PostListing.createRoute(target.listingType))
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.PostProduct ->
                navController.navigate(Screen.Home.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.MyListings ->
                navController.navigate(Screen.Home.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.EditProfile ->
                navController.navigate(Screen.EditProfile.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.Notifications ->
                navController.navigate(Screen.Notifications.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.CityHub ->
                navController.navigate(Screen.Home.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.B2bWholesale ->
                navController.navigate(Screen.B2bWholesale.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.NearMe ->
                navController.navigate(Screen.Services.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.FoodDelivery ->
                navController.navigate(Screen.Old.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.HealthEmergency ->
                navController.navigate(Screen.HealthEmergency.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.Account ->
                navController.navigate(Screen.Account.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.MyBookings ->
                navController.navigate(Screen.MyBookings.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.SavedFavorites ->
                navController.navigate(Screen.Account.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.Cart ->
                navController.navigate(Screen.Cart.route) { launchSingleTop = true }
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.WebPage ->
                navController.navigate(Screen.WebPage.createRoute(target.title, target.url))
            is com.hingoli.core.deeplink.HingoliDeepLinkTarget.ExternalUrl -> {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(target.url)))
                }
            }
            else -> { /* Partner-specific URL: open in external browser/Play/Partner app */
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(rawUrl)))
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (initialNotificationType == "admin_notification") {
            navController.navigate(Screen.Notifications.route)
        }
        initialListingId?.let { navController.navigate(Screen.ListingDetail.createRoute(it)) }
        initialConversationId?.let { navController.navigate(Screen.Conversation.createRoute(it, initialChatTitle)) }
    }

    LaunchedEffect(liveChatTarget) {
        val target = liveChatTarget ?: return@LaunchedEffect
        navController.navigate(Screen.Conversation.createRoute(target.first, target.second)) {
            launchSingleTop = true
        }
        onConsumeLiveChatTarget()
    }

    LaunchedEffect(liveDeepLinkUri) {
        val uri = liveDeepLinkUri
        if (!uri.isNullOrBlank()) {
            dispatchDeepLink(uri)
            onConsumeLiveDeepLink()
        }
    }
    
    // Refresh user details on main screens (after login)
    LaunchedEffect(currentDestination?.route) {
        if (currentDestination?.route in listOf(
                Screen.Home.route, Screen.Services.route,
                Screen.Old.route, Screen.Transport.route, Screen.Businesses.route,
                Screen.Account.route
            )) {
            currentUserName = authRepository.getCurrentUserName()
            currentUserPhone = authRepository.getCurrentUserPhone()
        }
    }
    
    // Persistent 5-Tab Bottom Bar across the 5 root Super App screens
    val showBottomBar = remember(currentDestination) {
        currentDestination?.route in listOf(
            Screen.Home.route, Screen.Services.route,
            Screen.Old.route, Screen.Transport.route, Screen.Account.route
        )
    }

    // Lifted mini-app filter preselection so Home tiles route directly into pre-filtered tabs
    var sevaFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var bazaarFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var shodhMode by rememberSaveable { mutableStateOf<String?>(null) }

    val switchMiniAppTab: (String, String?) -> Unit = { targetRoute, filterKey ->
        when (targetRoute) {
            Screen.Services.route -> if (filterKey != null) sevaFilter = filterKey
            Screen.Old.route -> if (filterKey != null) bazaarFilter = filterKey
            Screen.Businesses.route -> if (filterKey != null) shodhMode = filterKey
        }
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Logout handler
    val handleLogout: () -> Unit = {
        scope.launch {
            com.hingoli.core.telemetry.HingoliTelemetry.logEvent(com.hingoli.core.telemetry.HingoliTelemetry.Events.LOGOUT)
            com.hingoli.core.telemetry.HingoliTelemetry.clearUser()
            authRepository.logout()
            sharedDataRepository.clearCache()
            currentUserName = null
            currentUserPhone = null
            navController.navigate(Screen.Login.route) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    MainScaffold(
        navController = navController,
        startDestination = startDestination,
        showBottomBar = showBottomBar && currentDestination?.route != Screen.Login.route,
        currentDestination = currentDestination,
        selectedLanguage = selectedLanguage,
        settingsManager = settingsManager,
        authRepository = authRepository,
        userName = currentUserName,
        userPhone = currentUserPhone,
        onLogoutClick = handleLogout,
        sevaFilter = sevaFilter,
        onConsumeSevaFilter = { sevaFilter = null },
        bazaarFilter = bazaarFilter,
        onConsumeBazaarFilter = { bazaarFilter = null },
        shodhMode = shodhMode,
        onConsumeShodhMode = { shodhMode = null },
        onSwitchMiniAppTab = switchMiniAppTab
    )

    // Orientation-aware full-screen Image/Video Popup Ad Overlay
    activePopupAd?.let { ad ->
        com.hingoli.hub.ui.ads.PopupAdOverlay(
            ad = ad,
            playableVideoUriProvider = popupAdManager::getPlayableVideoUri,
            onDismiss = { popupAdManager.onAdDismissed(ad) },
            onCtaClick = { clickedAd ->
                popupAdManager.onAdClicked(clickedAd)
                if (clickedAd.deeplinkUrl.isNotBlank()) {
                    dispatchDeepLink(clickedAd.deeplinkUrl)
                }
            }
        )
    }

    // Live Firebase RTDB incoming-call watcher for Consumer (<100ms delivery even if FCM dropped!)
    DisposableEffect(currentUserPhone) {
        var detach: () -> Unit = {}
        val job = scope.launch {
            val uid = authRepository.getCurrentUserId() ?: return@launch
            if (uid <= 0L) return@launch
            com.hingoli.core.telemetry.HingoliTelemetry.setUser("customer", uid)
            if (com.hingoli.hub.ui.call.ConsumerRtdbLive.ensureSignedIn(apiService)) {
                detach = com.hingoli.hub.ui.call.ConsumerRtdbLive.observeIncomingCalls(
                    userId = uid,
                    onIncoming = { callId, callerName, listingTitle ->
                        com.hingoli.core.telemetry.HingoliTelemetry.logEvent(
                            com.hingoli.core.telemetry.HingoliTelemetry.Events.CALL_INCOMING,
                            mapOf("source" to "rtdb", "call_id" to callId)
                        )
                        com.hingoli.hub.ui.call.ConsumerCallBus.notifyIncoming(callId, callerName, listingTitle, false)
                    },
                    onRemoved = { callId ->
                        com.hingoli.hub.service.ChatMessagingService.cancelIncomingCallNotification(context, callId)
                        if (com.hingoli.hub.ui.call.ConsumerCallBus.incoming.value?.callId == callId) {
                            com.hingoli.hub.ui.call.ConsumerCallBus.clear()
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

    // Incoming In-App WebRTC Call from Partner (Drivers / Delivery / Shops / Services)
    val incomingPartnerCall by com.hingoli.hub.ui.call.ConsumerCallBus.incoming.collectAsState()
    incomingPartnerCall?.let { call ->
        com.hingoli.hub.ui.call.ConsumerIncomingCallOverlay(
            call = call,
            apiService = apiService,
            onDismiss = { com.hingoli.hub.ui.call.ConsumerCallBus.clear() }
        )
    }
}

@Composable
private fun MainScaffold(
    navController: androidx.navigation.NavHostController,
    startDestination: String,
    showBottomBar: Boolean,
    currentDestination: androidx.navigation.NavDestination?,
    selectedLanguage: AppLanguage = AppLanguage.MARATHI,
    settingsManager: SettingsManager? = null,
    authRepository: AuthRepository? = null,
    userName: String? = null,
    userPhone: String? = null,
    onLogoutClick: () -> Unit = {},
    sevaFilter: String? = null,
    onConsumeSevaFilter: () -> Unit = {},
    bazaarFilter: String? = null,
    onConsumeBazaarFilter: () -> Unit = {},
    shodhMode: String? = null,
    onConsumeShodhMode: () -> Unit = {},
    onSwitchMiniAppTab: (String, String?) -> Unit = { _, _ -> }
) {
    // State for selling condition toggle (old/new)
    var sellingCondition by remember { mutableStateOf("old") }
    
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                val isMarathi = selectedLanguage == AppLanguage.MARATHI
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        HorizontalDivider(color = com.hingoli.hub.ui.theme.BorderLight, thickness = 1.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bottomNavItems.forEach { item ->
                                val isSelected = currentDestination?.hierarchy?.any {
                                    it.route == item.screen.route
                                } == true
                                val accent = item.accentColor
                                val inactiveColor = com.hingoli.hub.ui.theme.SlateGray

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable {
                                            onSwitchMiniAppTab(item.screen.route, null)
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // Top accent indicator bar per mini-app color
                                    Box(
                                        modifier = Modifier
                                            .width(34.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                                            .background(if (isSelected) accent else Color.Transparent)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    // Tinted icon pill displaying full-color custom mini-app icon
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) accent.copy(alpha = 0.16f) else Color.Transparent)
                                            .padding(horizontal = 10.dp, vertical = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = item.colorIconRes),
                                            contentDescription = if (isMarathi) item.titleMr else item.title,
                                            modifier = if (item.screen == Screen.Transport) {
                                                Modifier.width(34.dp).height(26.dp)
                                            } else {
                                                Modifier.size(25.dp)
                                            },
                                            contentScale = ContentScale.Fit
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isMarathi) item.titleMr else item.title,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (isSelected) accent else inactiveColor,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            AppNavigation(
                navController = navController,
                startDestination = startDestination,
                settingsManager = settingsManager,
                authRepository = authRepository,
                userName = userName,
                userPhone = userPhone,
                onLogoutClick = onLogoutClick,
                sellingCondition = sellingCondition,
                sevaFilter = sevaFilter,
                onConsumeSevaFilter = onConsumeSevaFilter,
                bazaarFilter = bazaarFilter,
                onConsumeBazaarFilter = onConsumeBazaarFilter,
                shodhMode = shodhMode,
                onConsumeShodhMode = onConsumeShodhMode,
                onSwitchMiniAppTab = onSwitchMiniAppTab
            )
        }
    }
}

@Composable
private fun SellingConditionToggle(
    selectedCondition: String,
    onConditionChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            color = androidx.compose.ui.graphics.Color(0xFFF0F0F0),
            modifier = Modifier.height(44.dp)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Old button
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
                    color = if (selectedCondition == "old") 
                        androidx.compose.ui.graphics.Color.White 
                    else 
                        androidx.compose.ui.graphics.Color.Transparent,
                    shadowElevation = if (selectedCondition == "old") 3.dp else 0.dp,
                    modifier = Modifier
                        .clickable { onConditionChange("old") }
                ) {
                    Text(
                        text = "Old",
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selectedCondition == "old") 
                            androidx.compose.ui.text.font.FontWeight.Bold 
                        else 
                            androidx.compose.ui.text.font.FontWeight.Medium,
                        color = if (selectedCondition == "old") 
                            com.hingoli.hub.ui.theme.Primary 
                        else 
                            androidx.compose.ui.graphics.Color(0xFF757575)
                    )
                }
                
                // New button
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
                    color = if (selectedCondition == "new") 
                        androidx.compose.ui.graphics.Color.White 
                    else 
                        androidx.compose.ui.graphics.Color.Transparent,
                    shadowElevation = if (selectedCondition == "new") 3.dp else 0.dp,
                    modifier = Modifier
                        .clickable { onConditionChange("new") }
                ) {
                    Text(
                        text = "New",
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selectedCondition == "new") 
                            androidx.compose.ui.text.font.FontWeight.Bold 
                        else 
                            androidx.compose.ui.text.font.FontWeight.Medium,
                        color = if (selectedCondition == "new") 
                            com.hingoli.hub.ui.theme.Primary 
                        else 
                            androidx.compose.ui.graphics.Color(0xFF757575)
                    )
                }
            }
        }
    }
}

