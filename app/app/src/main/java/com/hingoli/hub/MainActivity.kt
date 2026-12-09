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
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hingoli.hub.data.repository.AuthRepository
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.FullScreenDrawerContent
import com.hingoli.hub.ui.navigation.AppNavigation
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.navigation.bottomNavItems
import com.hingoli.hub.ui.theme.HingoliConnectTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    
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
    
    // Permission launcher for notifications (Android 13+)
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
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
        
        // TEMP: Bypass login screen and launch directly into main Home screen
        val startDestination = Screen.Home.route
        
        // Get user info for drawer
        val userName = runBlocking { authRepository.getCurrentUserName() }
        val userPhone = runBlocking { authRepository.getCurrentUserPhone() }
        
        // Get deep link extras from notification
        val listingId = intent?.getStringExtra("listingId")?.toLongOrNull()
        val conversationId = intent?.getStringExtra("conversationId")
        val deepLink = intent?.getStringExtra("deepLink")
        val notificationType = intent?.getStringExtra("notificationType")
        
        // Parse reel deep link from URL
        val reelId = parseReelDeepLink(intent)
        
        setContent {
            HingoliConnectTheme {
                MainScreen(
                    startDestination = startDestination,
                    userName = userName,
                    userPhone = userPhone,
                    authRepository = authRepository,
                    settingsManager = settingsManager,
                    chatRepository = chatRepository,
                    apiService = apiService,
                    sharedDataRepository = sharedDataRepository,
                    initialListingId = listingId,
                    initialConversationId = conversationId,
                    initialDeepLink = deepLink,
                    initialNotificationType = notificationType,
                    initialReelId = reelId
                )
            }
        }
    }
    
    /**
     * Parse reel ID from deep link intent
     * Handles: https://hingoliconnect.in/reel/{id}
     *          https://hingoliconnect.in/apiv5/reel/{id}
     *          hingoliconnect://reel/{id}
     *          hingolihub://reel/{id} (legacy)
     */
    private fun parseReelDeepLink(intent: Intent?): Int? {
        val data = intent?.data
        Log.d("DeepLink", "=== Deep Link Debug ===")
        Log.d("DeepLink", "Intent action: ${intent?.action}")
        Log.d("DeepLink", "Intent data URI: $data")
        Log.d("DeepLink", "Scheme: ${data?.scheme}")
        Log.d("DeepLink", "Host: ${data?.host}")
        Log.d("DeepLink", "Path: ${data?.path}")
        Log.d("DeepLink", "PathSegments: ${data?.pathSegments}")
        Log.d("DeepLink", "LastPathSegment: ${data?.lastPathSegment}")
        
        if (data == null) {
            Log.d("DeepLink", "No data in intent")
            return null
        }
        
        return try {
            val reelId = when {
                // Custom scheme: hingoliconnect://reel/123 or legacy hingolihub://reel/123
                (data.scheme?.equals("hingoliconnect", ignoreCase = true) == true ||
                    data.scheme?.equals("hingolihub", ignoreCase = true) == true) && data.host == "reel" -> {
                    Log.d("DeepLink", "Matched custom scheme ${data.scheme}://reel")
                    val id = data.pathSegments?.firstOrNull()?.toIntOrNull()
                        ?: data.lastPathSegment?.toIntOrNull()
                    Log.d("DeepLink", "Extracted reel ID from custom scheme: $id")
                    id
                }
                // HTTPS: https://hingoliconnect.in/reel/123 or https://hingoliconnect.in/apiv5/reel/123
                data.host in listOf("hingoliconnect.in", "www.hingoliconnect.in") && data.path?.contains("/reel/") == true -> {
                    Log.d("DeepLink", "Matched HTTPS hingoliconnect.in/reel")
                    val id = data.lastPathSegment?.toIntOrNull()
                    Log.d("DeepLink", "Extracted reel ID from HTTPS: $id")
                    id
                }
                else -> {
                    Log.d("DeepLink", "No match for deep link pattern")
                    null
                }
            }
            Log.d("DeepLink", "Final reel ID: $reelId")
            reelId
        } catch (e: Exception) {
            Log.e("DeepLink", "Failed to parse reel deep link: ${e.message}")
            null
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
    initialListingId: Long? = null,
    initialConversationId: String? = null,
    initialDeepLink: String? = null,
    initialNotificationType: String? = null,
    initialReelId: Int? = null
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val selectedLanguage by settingsManager.languageFlow.collectAsState(initial = AppLanguage.MARATHI)
    val isMarathi = selectedLanguage == AppLanguage.MARATHI
    
    // Force update state
    var showForceUpdateDialog by remember { mutableStateOf(false) }
    var forceUpdateMessage by remember { mutableStateOf("") }
    var forceUpdateUrl by remember { mutableStateOf("") }
    
    // Check for force update on app start
    LaunchedEffect(Unit) {
        try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val currentVersion = packageInfo.versionName ?: "1.0.0"
            
            val response = apiService.getAppConfig(currentVersion)
            if (response.isSuccessful) {
                response.body()?.data?.let { config ->
                    if (config.forceUpdate || config.updateRequired) {
                        forceUpdateMessage = if (isMarathi) config.updateMessageMr else config.updateMessage
                        forceUpdateUrl = config.playStoreUrl
                        showForceUpdateDialog = true
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("ForceUpdate", "Failed to check for update: ${e.message}")
            // Don't block app if version check fails
        }
    }
    
    // Show Force Update Dialog if required
    if (showForceUpdateDialog) {
        com.hingoli.hub.ui.components.ForceUpdateDialog(
            message = forceUpdateMessage,
            playStoreUrl = forceUpdateUrl,
            isMarathi = isMarathi
        )
    }
    
    // User state - refreshes when navigation changes
    var currentUserName by remember { mutableStateOf(userName) }
    var currentUserPhone by remember { mutableStateOf(userPhone) }
    
    // TEMP: Allow deep link navigation without redirecting to Login while login is disabled
    LaunchedEffect(Unit) {
        if (initialNotificationType == "admin_notification") {
            navController.navigate(Screen.Notifications.route)
        }
        initialListingId?.let { navController.navigate(Screen.ListingDetail.createRoute(it)) }
        initialConversationId?.let { navController.navigate(Screen.Conversation.createRoute(it, "Chat")) }
        initialReelId?.let { reelId ->
            Log.d("DeepLink", "Opening reel: $reelId")
            navController.navigate(Screen.Reels.route)
        }
    }
    
    // Refresh user details on main screens (after login)
    LaunchedEffect(currentDestination?.route) {
        if (currentDestination?.route in listOf(
                Screen.Home.route, Screen.Services.route,
                Screen.Old.route, Screen.Transport.route, Screen.Businesses.route,
                Screen.CityHub.route, Screen.Jobs.route
            )) {
            currentUserName = authRepository.getCurrentUserName()
            currentUserPhone = authRepository.getCurrentUserPhone()
        }
    }
    
    // Persistent 5-Tab Bottom Bar across the 5 root Super App screens
    val showBottomBar = remember(currentDestination) {
        currentDestination?.route in listOf(
            Screen.Home.route, Screen.Services.route,
            Screen.Old.route, Screen.Transport.route, Screen.Businesses.route
        )
    }

    // Lifted mini-app filter preselection so Home 3x3 grid routes directly into pre-filtered tabs
    var sevaFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var bazaarFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var shodhMode by rememberSaveable { mutableStateOf<String?>(null) }

    val switchMiniAppTab: (String, String?) -> Unit = { targetRoute, filterKey ->
        scope.launch { drawerState.close() }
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
    
    // Drawer enabled except on login screen
    val showDrawer = currentDestination?.route != Screen.Login.route
    
    // Track login state
    var isLoggedIn by remember { mutableStateOf(currentUserName != null) }
    
    // Update login state when user details change
    LaunchedEffect(currentUserName) {
        isLoggedIn = currentUserName != null
    }
    
    // Open-login mode: do not block drawer or interactive flows with LoginScreen redirect
    val requireLogin: () -> Boolean = { true }
    
    // Navigation helper - closes drawer and navigates to route
    val navigateTo: (String, Boolean) -> Unit = { route, popToStart ->
        scope.launch { drawerState.close() }
        navController.navigate(route) {
            if (popToStart) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            }
            launchSingleTop = true
        }
    }
    
    // Navigation helper with auth check - only navigates if logged in
    val navigateWithAuth: (String) -> Unit = { route ->
        if (requireLogin()) {
            scope.launch { drawerState.close() }
            navController.navigate(route) { launchSingleTop = true }
        }
    }
    
    // Logout handler
    val handleLogout: () -> Unit = {
        scope.launch {
            authRepository.logout()
            // Clear all cached data to prevent data leakage between users
            sharedDataRepository.clearCache()
            // Clear user state
            currentUserName = null
            currentUserPhone = null
            isLoggedIn = false
            drawerState.close()
            navController.navigate(Screen.Login.route) {
                popUpTo(0) { inclusive = true }
            }
        }
    }
    
    // Placeholder click handler for coming soon features
    val showComingSoon: () -> Unit = {
        Toast.makeText(context, "Coming Soon!", Toast.LENGTH_SHORT).show()
        scope.launch { drawerState.close() }
    }
    
    // Share app handler
    val handleShare: () -> Unit = {
        val shareText = if (selectedLanguage == AppLanguage.MARATHI) {
            "हिंगोली कनेक्ट - तुमचे स्थानिक मार्केटप्लेस!\n\nडाउनलोड करा: https://play.google.com/store/apps/details?id=com.hingoli.hub"
        } else {
            "Check out HINGOLI CONNECT - Your Local Marketplace!\n\nhttps://play.google.com/store/apps/details?id=com.hingoli.hub"
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "HINGOLI CONNECT App")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(shareIntent, if (selectedLanguage == AppLanguage.MARATHI) "शेअर करा" else "Share via"))
        scope.launch { drawerState.close() }
    }
    
    
    if (showDrawer) {
        
        // Handle back button press - close drawer if open (must be inside the drawer scope)
        BackHandler(enabled = drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }
        
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = showBottomBar,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.85f), // 85% of screen width instead of full screen
                    drawerContainerColor = androidx.compose.ui.graphics.Color.White
                ) {
                    FullScreenDrawerContent(
                        userName = currentUserName,
                        userPhone = currentUserPhone,
                        selectedLanguage = selectedLanguage,
                        onCloseClick = { scope.launch { drawerState.close() } },
                        onEditProfileClick = { navigateWithAuth(Screen.EditProfile.route) },
                        onHomeClick = { navigateTo(Screen.Home.route, true) },
                        onChatsClick = { navigateWithAuth(Screen.ChatList.route) },
                        onMyListingsClick = { navigateWithAuth(Screen.MyListings.route) },
                        onMyBookingsClick = { navigateWithAuth(Screen.MyBookings.route) },
                        onPartnerDashboardClick = { navigateWithAuth(Screen.PartnerDashboard.route) },
                        onSavedFavoritesClick = { navigateWithAuth(Screen.SavedFavorites.route) },
                        onJobsClick = { navigateTo(Screen.Jobs.route, false) },
                        onOldItemsClick = { switchMiniAppTab(Screen.Old.route, com.hingoli.hub.ui.navigation.MiniAppFilters.BAZAAR_OLD) },
                        // Registration & Selling callbacks
                        onServiceRegistrationClick = { navigateWithAuth(Screen.PostListing.createRoute("services")) },
                        onBusinessRegistrationClick = { navigateWithAuth(Screen.PostListing.createRoute("business")) },
                        onSellOldProductClick = { navigateWithAuth(Screen.PostListing.createRouteWithCondition("selling", "old")) },
                        onHelpClick = {
                            scope.launch { 
                                drawerState.close()
                                val userId = authRepository.getCurrentUserId() ?: 1L
                                try {
                                    val conversationId = chatRepository.getOrCreateSupportConversation(
                                        currentUserId = userId
                                    )
                                    navController.navigate(Screen.Conversation.createRoute(conversationId, "Help & Support"))
                                } catch (e: Exception) {
                                    android.util.Log.e("MainActivity", "Failed to create support chat: ${e.message}")
                                    navController.navigate(Screen.CityHub.route)
                                }
                            }
                        },
                        onRateUsClick = {
                            scope.launch { drawerState.close() }
                            // Open Play Store app page
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=com.hingoli.hub")))
                            } catch (e: android.content.ActivityNotFoundException) {
                                // Fall back to browser if Play Store not installed
                                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://play.google.com/store/apps/details?id=com.hingoli.hub")))
                            }
                        },
                        onShareClick = handleShare,
                        onPrivacyClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(
                                Screen.WebPage.createRoute(
                                    if (selectedLanguage == AppLanguage.MARATHI) "गोपनीयता धोरण" else "Privacy Policy",
                                    "${BuildConfig.API_BASE_URL}privacy-policy.html"
                                )
                            )
                        },
                        onTermsClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(
                                Screen.WebPage.createRoute(
                                    if (selectedLanguage == AppLanguage.MARATHI) "सेवा अटी" else "Terms of Service",
                                    "${BuildConfig.API_BASE_URL}terms-of-service.html"
                                )
                            )
                        },
                        onAboutClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(
                                Screen.WebPage.createRoute( 
                                    if (selectedLanguage == AppLanguage.MARATHI) "अ‍ॅप माहिती" else "About App",
                                    "${BuildConfig.API_BASE_URL}about-app.html"
                                )
                            )
                        },
                        onRefundClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(
                                Screen.WebPage.createRoute(
                                    if (selectedLanguage == AppLanguage.MARATHI) "परतावा धोरण" else "Refund Policy",
                                    "${BuildConfig.API_BASE_URL}refund-policy.html"
                                )
                            )
                        },
                        onLogoutClick = handleLogout,
                        onLanguageChange = { language ->
                            scope.launch {
                                settingsManager.setLanguage(language)
                            }
                        }
                    )
                }
            }
        ) {
            MainScaffold(
                navController = navController,
                startDestination = startDestination,
                showBottomBar = showBottomBar,
                currentDestination = currentDestination,
                onMenuClick = { 
                    scope.launch { drawerState.open() } 
                },
                selectedLanguage = selectedLanguage,
                settingsManager = settingsManager,
                authRepository = authRepository,
                sevaFilter = sevaFilter,
                onConsumeSevaFilter = { sevaFilter = null },
                bazaarFilter = bazaarFilter,
                onConsumeBazaarFilter = { bazaarFilter = null },
                shodhMode = shodhMode,
                onConsumeShodhMode = { shodhMode = null },
                onSwitchMiniAppTab = switchMiniAppTab
            )
        }
    } else {
        MainScaffold(
            navController = navController,
            startDestination = startDestination,
            showBottomBar = false,
            currentDestination = currentDestination,
            selectedLanguage = selectedLanguage,
            settingsManager = settingsManager,
            authRepository = authRepository,
            sevaFilter = sevaFilter,
            onConsumeSevaFilter = { sevaFilter = null },
            bazaarFilter = bazaarFilter,
            onConsumeBazaarFilter = { bazaarFilter = null },
            shodhMode = shodhMode,
            onConsumeShodhMode = { shodhMode = null },
            onSwitchMiniAppTab = switchMiniAppTab
        )
    }
}

@Composable
private fun MainScaffold(
    navController: androidx.navigation.NavHostController,
    startDestination: String,
    showBottomBar: Boolean,
    currentDestination: androidx.navigation.NavDestination?,
    onMenuClick: () -> Unit = {},
    selectedLanguage: AppLanguage = AppLanguage.MARATHI,
    settingsManager: SettingsManager? = null,
    authRepository: AuthRepository? = null,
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
                    shadowElevation = 8.dp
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
                                .height(66.dp)
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bottomNavItems.forEach { item ->
                                val isSelected = currentDestination?.hierarchy?.any {
                                    it.route == item.screen.route
                                } == true
                                val accent = item.accentColor
                                val inactiveColor = Color(0xFF64748B)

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
        AppNavigation(
            navController = navController,
            startDestination = startDestination,
            onMenuClick = onMenuClick,
            settingsManager = settingsManager,
            authRepository = authRepository,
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

