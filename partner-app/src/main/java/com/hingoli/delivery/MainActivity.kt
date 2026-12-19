package com.hingoli.delivery

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HingoliPartnerTheme {
                HingoliPartnerAppRoot()
            }
        }
    }
}

sealed class PartnerTab(val route: String, val labelEn: String, val labelMr: String, val icon: ImageVector) {
    data object Home : PartnerTab("home", "Home", "होम", Icons.Default.Dashboard)
    data object Requests : PartnerTab("requests", "Orders", "ऑर्डर्स", Icons.Default.Assignment)
    data object Manage : PartnerTab("manage", "Manage", "व्यवस्थापन", Icons.Default.Storefront)
    data object Inbox : PartnerTab("inbox", "Inbox", "चॅट", Icons.Default.Chat)
    data object Account : PartnerTab("account", "Account", "खाते", Icons.Default.Person)
}

@Composable
fun HingoliPartnerAppRoot(
    viewModel: PartnerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> /* Permissions evaluated below inside LaunchedEffect */ }

    fun requestCaptainPermissions() {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permLauncher.launch(perms.toTypedArray())
    }

    // Live GPS heartbeat + 1 km nearby ride alert polling while logged in as Captain & online
    @SuppressLint("MissingPermission")
    LaunchedEffect(state.isLoggedIn, state.profile?.isOnline, state.profile?.role) {
        val isCaptain = state.profile?.roleEnum?.isCaptain == true
        if (!state.isLoggedIn || !isCaptain || state.profile?.isOnline != true) return@LaunchedEffect
        PartnerRideAlertHelper.ensureChannel(context)
        val fused = LocationServices.getFusedLocationProviderClient(context)
        while (true) {
            val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (hasLoc) {
                fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { loc ->
                        if (loc != null) viewModel.pushLiveLocation(loc.latitude, loc.longitude)
                    }
            }
            viewModel.pollNearbyRides { ride ->
                PartnerRideAlertHelper.showNearbyRideNotification(context, ride)
            }
            delay(10_000L)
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
        PartnerLoginScreen(
            state = state,
            onPhoneChange = viewModel::updatePhone,
            onPasswordChange = viewModel::updatePassword,
            onLogin = viewModel::loginWithPassword,
            onToggleLanguage = viewModel::toggleLanguage
        )
        return
    }

    val navController = rememberNavController()
    val tabs = listOf(
        PartnerTab.Home,
        PartnerTab.Requests,
        PartnerTab.Manage,
        PartnerTab.Inbox,
        PartnerTab.Account
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDest = navBackStackEntry?.destination
                tabs.forEach { tab ->
                    val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        icon = { Icon(tab.icon, contentDescription = tab.labelEn) },
                        label = { Text(if (state.isMarathi) tab.labelMr else tab.labelEn) },
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = PartnerTab.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(PartnerTab.Home.route) {
                PartnerHomeScreen(
                    state = state,
                    onToggleDuty = { online ->
                        if (online && state.profile?.roleEnum?.isCaptain == true) {
                            requestCaptainPermissions()
                        }
                        viewModel.toggleDuty(online)
                    },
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
                    onAcceptRide = viewModel::acceptRide,
                    onStartRide = viewModel::startRideWithPin,
                    onCompleteRide = viewModel::completeRide,
                    onRequestPermissions = { requestCaptainPermissions() }
                )
            }
            composable(PartnerTab.Requests.route) {
                PartnerRequestsScreen(
                    state = state,
                    onUpdateRequestStatus = viewModel::updateRequestStatus,
                    onUpdateOrderStatus = viewModel::updateOrderStatus,
                    onRefresh = viewModel::refreshAll
                )
            }
            composable(PartnerTab.Manage.route) {
                PartnerManageScreen(
                    state = state,
                    onCreateListing = viewModel::createListing,
                    onToggleListingStatus = viewModel::toggleListingStatus,
                    onToggleProductStock = viewModel::toggleProductStock,
                    onAddProduct = viewModel::addProduct,
                    onToggleFleet = viewModel::toggleFleetAvailability,
                    onUpdateFleetRate = viewModel::updateFleetRate,
                    onAddFleet = viewModel::addFleetVehicle,
                    onAddRateItem = viewModel::addRateItem,
                    onDeleteRateItem = viewModel::deleteRateItem,
                    onPostJob = viewModel::postJob,
                    onCloseJob = viewModel::closeJob
                )
            }
            composable(PartnerTab.Inbox.route) {
                PartnerInboxScreen(
                    state = state,
                    onReplyReview = viewModel::replyReview,
                    onRefresh = viewModel::refreshAll
                )
            }
            composable(PartnerTab.Account.route) {
                PartnerAccountScreen(
                    state = state,
                    onSaveProfile = viewModel::saveProfile,
                    onSubmitKyc = viewModel::submitKyc,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onLogout = viewModel::logout
                )
            }
        }
    }
}
