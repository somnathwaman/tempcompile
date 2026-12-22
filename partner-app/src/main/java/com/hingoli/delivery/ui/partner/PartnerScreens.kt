package com.hingoli.delivery.ui.partner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.hingoli.core.share.BusinessShareCardHelper
import com.hingoli.core.share.BusinessShareData
import com.hingoli.core.state.FormDraftStore
import com.hingoli.delivery.data.model.*
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartnerHomeScreen(
    state: PartnerUiState,
    onToggleDuty: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onOpenTab: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onActivatePass: () -> Unit = {},
    onAcceptRide: (Long) -> Unit = {},
    onStartRide: (Long, String) -> Unit = { _, _ -> },
    onCompleteRide: (Long, Double) -> Unit = { _, _ -> },
    onRequestPermissions: () -> Unit = {}
) {
    val isMr = state.isMarathi
    val profile = state.profile
    val role = profile?.roleEnum ?: state.selectedRole
    val accent = roleColor(role)
    val dash = state.dashboard
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSharingHomeCard by remember { mutableStateOf(false) }
    var isPullRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(isPullRefreshing) {
        if (isPullRefreshing) {
            kotlinx.coroutines.delay(950L)
            isPullRefreshing = false
        }
    }

    PullToRefreshBox(
        isRefreshing = isPullRefreshing,
        onRefresh = {
            isPullRefreshing = true
            onRefresh()
        },
        modifier = Modifier
            .fillMaxSize()
            .background(PartnerCanvas)
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PartnerCanvas),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(Brush.verticalGradient(listOf(PartnerNavy, accent)))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    HingoliPartnerLogoMark(size = 28.dp)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = profile?.businessName?.ifBlank { profile.name } ?: "Hingoli Partner",
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (profile?.kycStatus == "verified") {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(Icons.Default.Verified, contentDescription = "Verified", tint = Color(0xFF4ADE80), modifier = Modifier.size(17.dp))
                                    }
                                }
                                Text(
                                    text = if (isMr) role.titleMr else role.titleEn,
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.clickable(onClick = onToggleLanguage)
                            ) {
                                Text(
                                    text = if (isMr) "EN" else "मराठी",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Punchy High-Contrast Live Duty / Online Toggle Card
                    val isOnline = profile?.isOnline == true
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.5.dp,
                            if (isOnline) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.28f)
                        ),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.horizontalGradient(
                                    if (isOnline) listOf(Color(0xFF059669), Color(0xFF047857))
                                    else listOf(Color(0xFF1E293B), Color(0xFF334155))
                                )
                            )
                            .clickable { onToggleDuty(!isOnline) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (isOnline) Color(0xFF4ADE80).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Default.WifiTethering else Icons.Default.PowerSettingsNew,
                                    contentDescription = null,
                                    tint = if (isOnline) Color(0xFFDCFCE7) else Color(0xFFFCA5A5),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isOnline) Color(0xFF4ADE80) else Color(0xFFEF4444)
                                    ) {
                                        Text(
                                            text = if (isOnline) "● LIVE" else "● OFF",
                                            color = if (isOnline) Color(0xFF064E3B) else Color.White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isOnline) {
                                            if (isMr) "तुम्ही ऑनलाइन आहात" else "You are ONLINE"
                                        } else {
                                            if (isMr) "ड्युटी बंद (ऑफलाइन)" else "Duty Paused"
                                        },
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (isOnline) {
                                        if (isMr) "ग्राहकांच्या राईड्स व ऑर्डर्स मिळत आहेत" else "Receiving live customer requests"
                                    } else {
                                        if (isMr) "नवीन ऑर्डर्स मिळवण्यासाठी चालू करा" else "Turn ON to accept rides & orders"
                                    },
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = isOnline,
                                onCheckedChange = onToggleDuty,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF065F46),
                                    checkedTrackColor = Color(0xFF86EFAC),
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = Color(0xFF64748B)
                                )
                            )
                        }
                    }
                }
            }
        }

        // ₹20/day Captain Pass Banner (controlled by backend app_config; FREE during launch)
        if (role.isCaptain) {
            item {
                val cfg = state.config
                val passAmount = cfg.dailyPassAmountInr.toInt()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (!cfg.dailyPassEnabled || cfg.hasActivePassToday) Color(0xFFECFDF5) else Color(0xFFFFF7ED),
                    border = BorderStroke(
                        1.dp,
                        if (!cfg.dailyPassEnabled || cfg.hasActivePassToday) Color(0xFF86EFAC) else Color(0xFFFDBA74)
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (!cfg.dailyPassEnabled || cfg.hasActivePassToday) Icons.Default.Verified else Icons.Default.ConfirmationNumber,
                            contentDescription = null,
                            tint = if (!cfg.dailyPassEnabled || cfg.hasActivePassToday) PartnerGreen else PartnerOrange
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    !cfg.dailyPassEnabled -> if (isMr) "नववर्ष मोफत लाँच ऑफर (₹0/दिवस)" else "Free Launch Offer (₹0/day)"
                                    cfg.hasActivePassToday -> if (isMr) "आजचा ₹$passAmount कॅप्टन पास सक्रिय" else "Today's ₹$passAmount Pass Active"
                                    else -> if (isMr) "आजसाठी ₹$passAmount कॅप्टन पास घ्या" else "Activate Today's ₹$passAmount Pass"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = PartnerTextPrimary
                            )
                            Text(
                                text = when {
                                    !cfg.dailyPassEnabled -> if (isMr) "दररोजचा पास सध्या बंद आहे • सर्व राईड्स मोफत" else "Daily pass disabled by admin • Rides are free"
                                    cfg.hasActivePassToday -> if (isMr) "1 km मधील सर्व राईड अलर्ट्स सुरू" else "Eligible for all 1 km nearby rides today"
                                    else -> if (isMr) "ड्युटी सुरू करण्यासाठी आजचा पास सक्रिय करा" else "Required to go online & accept rides today"
                                },
                                fontSize = 11.sp,
                                color = PartnerTextSecondary
                            )
                        }
                        if (cfg.dailyPassEnabled && !cfg.hasActivePassToday) {
                            Button(
                                onClick = onActivatePass,
                                colors = ButtonDefaults.buttonColors(containerColor = PartnerOrange),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Pay ₹$passAmount", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Live GPS Sharing + Today's Rides Summary
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (state.isGpsSharing) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, if (state.isGpsSharing) PartnerBlue.copy(0.4f) else PartnerBorder),
                        modifier = Modifier.fillMaxWidth().clickable { onRequestPermissions() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.MyLocation, contentDescription = null, tint = if (state.isGpsSharing) PartnerBlue else PartnerTextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (state.isGpsSharing && state.lastLat != null) {
                                        if (isMr) "लाइव्ह GPS शेअरिंग सुरू (${String.format(Locale.US, "%.4f, %.4f", state.lastLat, state.lastLng ?: 0.0)})"
                                        else "Live GPS Sharing Active (${String.format(Locale.US, "%.4f, %.4f", state.lastLat, state.lastLng ?: 0.0)})"
                                    } else {
                                        if (isMr) "GPS व अलर्ट परवानगी देण्यासाठी टॅप करा" else "Tap to enable Live GPS & Ride Alerts"
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PartnerTextPrimary
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            title = if (isMr) "आजच्या राईड्स" else "Today's Rides",
                            value = "${state.todayRides.completedRides}/${state.todayRides.totalRides}",
                            color = PartnerBlue,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = if (isMr) "आजचे भाडे" else "Today's Ride Fare",
                            value = "₹${String.format(Locale.US, "%.0f", state.todayRides.todayFareTotal)}",
                            color = PartnerGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Active Ride Cards (Enter 4-digit PIN to Start -> Mark Completed)
            if (state.activeRides.isNotEmpty()) {
                items(state.activeRides, key = { "active_ride_${it.bookingId}" }) { ride ->
                    var pinInput by remember(ride.bookingId) { mutableStateOf("") }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(1.5.dp, PartnerBlue),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (ride.status == "in_progress") {
                                        if (isMr) "चालू राईड #${ride.bookingId}" else "Ride In Progress #${ride.bookingId}"
                                    } else {
                                        if (isMr) "स्वीकारलेली राईड #${ride.bookingId}" else "Accepted Ride #${ride.bookingId}"
                                    },
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = PartnerNavy
                                )
                                Text("₹${String.format(Locale.US, "%.0f", ride.estimatedAmount)}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = PartnerGreen)
                            }
                            Text("Pickup: ${ride.pickupLocation ?: "Hingoli"}", fontSize = 12.sp, color = PartnerTextPrimary)
                            Text("Drop: ${ride.dropLocation ?: "Destination"}", fontSize = 12.sp, color = PartnerTextPrimary)
                            ride.distanceKm?.let {
                                Text("Distance: ${String.format(Locale.US, "%.1f km", it)}", fontSize = 11.5.sp, color = PartnerTextSecondary)
                            }
                            if (ride.status == "accepted") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = pinInput,
                                        onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) pinInput = it },
                                        label = { Text(if (isMr) "4-अंकी PIN" else "4-digit PIN") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = { onStartRide(ride.bookingId, pinInput) },
                                        colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue)
                                    ) {
                                        Text(if (isMr) "सुरू करा" else "Start Ride")
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { onCompleteRide(ride.bookingId, ride.estimatedAmount) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isMr) "राईड पूर्ण झाल्याची नोंद करा" else "Mark Ride Completed")
                                }
                            }
                        }
                    }
                }
            }

            // Nearby Rides within 1 km
            if (state.nearbyRides.isNotEmpty()) {
                item {
                    Text(
                        text = if (isMr) "1 km मधील नवीन राईड्स (${state.nearbyRides.size})" else "Nearby Rides within 1 km (${state.nearbyRides.size})",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = PartnerTextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                items(state.nearbyRides, key = { "near_ride_${it.bookingId}" }) { ride ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, PartnerOrange.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("₹${String.format(Locale.US, "%.0f", ride.estimatedAmount)} • ${ride.distanceKm?.let { String.format(Locale.US, "%.1f km", it) } ?: "Local"}", fontWeight = FontWeight.ExtraBold, color = PartnerGreen, fontSize = 14.5.sp)
                                ride.pickupDistanceKm?.let {
                                    Text("${String.format(Locale.US, "%.1f km away", it)}", fontSize = 11.sp, color = PartnerOrange, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text("Pickup: ${ride.pickupLocation ?: "Hingoli"}", fontSize = 12.sp, color = PartnerTextPrimary)
                            Text("Drop: ${ride.dropLocation ?: "Destination"}", fontSize = 12.sp, color = PartnerTextSecondary)
                            Button(
                                onClick = { onAcceptRide(ride.bookingId) },
                                colors = ButtonDefaults.buttonColors(containerColor = PartnerOrange),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isMr) "राईड स्वीकारा" else "Accept Ride")
                            }
                        }
                    }
                }
            }
        }

        // KPI Metric Grid
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = if (isMr) "आजची कमाई" else "Today's Earnings",
                        value = "₹${String.format(Locale.US, "%.0f", dash?.todayEarnings ?: 0.0)}",
                        color = PartnerGreen,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = if (isMr) "प्रलंबित विनंत्या" else "Pending Queue",
                        value = "${(dash?.pendingRequests ?: 0) + (dash?.pendingOrders ?: 0)}",
                        color = PartnerOrange,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = if (isMr) "एकूण पूर्ण कामे" else "Total Completed",
                        value = "${dash?.totalJobs ?: profile?.totalJobs ?: 0}",
                        color = PartnerBlue,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = if (isMr) "स्टार रेटिंग" else "Rating",
                        value = "★ ${String.format(Locale.US, "%.1f", profile?.rating ?: 4.8)}",
                        color = PartnerAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // KYC Warning Banner
        if (profile?.kycStatus != "verified") {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenTab("account") }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = PartnerAmber)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (profile?.kycStatus == "unverified") {
                                    "Verified ✓ बॅज मिळवा (ऐच्छिक)"
                                } else if (isMr) "KYC पडताळणी प्रलंबित आहे" else "KYC Verification Pending",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF92400E)
                            )
                            Text(
                                text = if (profile?.kycStatus == "unverified") {
                                    "तुमचे खाते सुरू आहे • हवे असल्यास खाते टॅबवरून ऐच्छिक पडताळणी करा"
                                } else if (isMr) "निळा Verified टिक मिळवण्यासाठी कागदपत्र सबमिट करा" else "Submit document reference to get Verified Tick",
                                fontSize = 11.sp,
                                color = Color(0xFFB45309)
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = PartnerAmber)
                    }
                }
            }
        }

        // Role Quick Actions
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isMr) "झटपट व्यवस्थापन" else "Quick Actions",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = PartnerTextPrimary
                )
                if (role == PartnerRole.SHOP_SELLER || role.isCaptain) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile(
                            title = if (role.isCaptain) (if (isMr) "राईड्स व डिलिव्हरी" else "Rides & Orders")
                            else (if (isMr) "ऑर्डर्स" else "Orders"),
                            subtitle = "${state.orders.size + state.requests.size} active",
                            icon = Icons.Default.Assignment,
                            color = PartnerBlue,
                            onClick = { onOpenTab("requests") },
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            title = if (isMr) "वस्तू व स्टॉक" else "Products & Stock",
                            subtitle = "${state.products.size} items",
                            icon = Icons.Default.Inventory2,
                            color = PartnerTeal,
                            onClick = { onOpenTab("manage") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile(
                            title = if (isMr) "ग्राहक चॅट व चौकशी" else "Customer Chat",
                            subtitle = "${state.chatThreads.size} chats",
                            icon = Icons.Default.Chat,
                            color = PartnerOrange,
                            onClick = { onOpenTab("inbox") },
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            title = if (isMr) "खाते व KYC" else "Account & KYC",
                            subtitle = when (profile?.kycStatus) {
                                "verified" -> "पडताळणी पूर्ण ✓"
                                "unverified" -> "खाते सुरू • ऐच्छिक पडताळणी"
                                else -> "पडताळणी प्रलंबित"
                            },
                            icon = Icons.Default.AccountCircle,
                            color = PartnerGreen,
                            onClick = { onOpenTab("account") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else if (role == PartnerRole.REAL_ESTATE || role == PartnerRole.SELL_OLD) {
                    val isRe = role == PartnerRole.REAL_ESTATE
                    val count = if (isRe) state.realEstateListings.size else state.oldProducts.size
                    val pendingCount = if (isRe) {
                        state.realEstateListings.count { it.status == "pending" }
                    } else {
                        state.oldProducts.count { it.status == "pending" }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile(
                            title = if (isRe) "माझ्या प्रॉपर्टी" else "माझ्या जुन्या वस्तू",
                            subtitle = if (pendingCount > 0) "$count एकूण • $pendingCount पडताळणीत" else "$count एकूण",
                            icon = if (isRe) Icons.Default.HomeWork else Icons.Default.Sell,
                            color = roleColor(role),
                            onClick = { onOpenTab("manage") },
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            title = if (isMr) "ग्राहक चॅट" else "Customer Chat",
                            subtitle = "${state.chatThreads.size} chats",
                            icon = Icons.Default.Chat,
                            color = PartnerBlue,
                            onClick = { onOpenTab("inbox") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    QuickActionTile(
                        title = "खाते व KYC",
                        subtitle = when (profile?.kycStatus) {
                            "verified" -> "पडताळणी पूर्ण ✓"
                            "unverified" -> "खाते सुरू • ऐच्छिक पडताळणी"
                            else -> "पडताळणी प्रलंबित"
                        },
                        icon = Icons.Default.AccountCircle,
                        color = PartnerGreen,
                        onClick = { onOpenTab("account") },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile(
                            title = if (isMr) "ग्राहक चॅट व चौकशी" else "Customer Chat",
                            subtitle = "${state.chatThreads.size} chats",
                            icon = Icons.Default.Chat,
                            color = PartnerBlue,
                            onClick = { onOpenTab("inbox") },
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            title = when (role) {
                                PartnerRole.TRAVEL_AGENCY -> if (isMr) "गाड्या व दर" else "Fleet & Rates"
                                PartnerRole.BUSINESS_DIRECTORY -> if (isMr) "व्यवसाय व जॉब्स" else "Business & Jobs"
                                else -> if (isMr) "सेवा रेट कार्ड" else "Rate Catalog"
                            },
                            subtitle = when (role) {
                                PartnerRole.TRAVEL_AGENCY -> "${state.fleet.size} vehicles"
                                PartnerRole.BUSINESS_DIRECTORY -> "${state.jobs.size} jobs"
                                else -> "${state.rateCard.size} services"
                            },
                            icon = Icons.Default.Inventory2,
                            color = PartnerTeal,
                            onClick = { onOpenTab("manage") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    QuickActionTile(
                        title = if (isMr) "खाते व KYC" else "Account & KYC",
                        subtitle = when (profile?.kycStatus) {
                            "verified" -> "पडताळणी पूर्ण ✓"
                            "unverified" -> "खाते सुरू • ऐच्छिक पडताळणी"
                            else -> "पडताळणी प्रलंबित"
                        },
                        icon = Icons.Default.AccountCircle,
                        color = PartnerGreen,
                        onClick = { onOpenTab("account") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // High-CTR WhatsApp / Business Card Share CTA for listing owners
                val shareListing = state.listings.firstOrNull()
                if (shareListing != null && !role.isCaptain) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Button(
                        enabled = !isSharingHomeCard,
                        onClick = {
                            isSharingHomeCard = true
                            scope.launch {
                                try {
                                    val highlights = state.rateCard.take(3).map { item ->
                                        val p = item.discountedPrice ?: item.price
                                        "${item.name} • ₹${String.format(Locale.US, "%.0f", p)}"
                                    }
                                    BusinessShareCardHelper.shareBusinessCard(
                                        context = context,
                                        data = BusinessShareData(
                                            listingId = shareListing.listingId,
                                            title = shareListing.title,
                                            categoryName = shareListing.categoryName.ifBlank { shareListing.listingType },
                                            location = shareListing.location.ifBlank { shareListing.city },
                                            phone = shareListing.phone.ifBlank { profile?.phone ?: "" },
                                            rating = shareListing.avgRating,
                                            reviewCount = shareListing.reviewCount,
                                            isVerified = shareListing.isVerified,
                                            imageUrl = shareListing.mainImageUrl,
                                            description = shareListing.description,
                                            highlights = highlights,
                                            isMarathi = isMr
                                        )
                                    )
                                } finally {
                                    isSharingHomeCard = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PartnerOrange),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (isSharingHomeCard) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMr) "माझे बिझनेस कार्ड शेअर करा (WhatsApp)" else "Share My Business Card",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun KpiCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PartnerBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontSize = 11.5.sp, color = PartnerTextSecondary, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = color)
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PartnerBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PartnerTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 11.sp, color = PartnerTextSecondary)
        }
    }
}

@Composable
fun PartnerRequestsScreen(
    state: PartnerUiState,
    onUpdateRequestStatus: (Long, String) -> Unit,
    onUpdateOrderStatus: (Long, String) -> Unit,
    onRefresh: () -> Unit
) {
    val isMr = state.isMarathi
    val isShopSeller = state.profile?.roleEnum == PartnerRole.SHOP_SELLER
    val context = LocalContext.current

    val role = state.profile?.roleEnum ?: state.selectedRole
    val accent = roleColor(role)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PartnerCanvas)
    ) {
        PartnerDynamicTopBar(
            title = if (isShopSeller) {
                if (isMr) "बाजार ऑर्डर्स (${state.orders.size})" else "Shop Orders (${state.orders.size})"
            } else {
                if (isMr) "ग्राहक बुकिंग्ज (${state.requests.size})" else "Customer Bookings (${state.requests.size})"
            },
            subtitle = if (isMr) "${role.titleMr} • लाइव्ह यादी" else "${role.titleEn} • Live Queue",
            accent = accent,
            isOnline = state.profile?.isOnline == true,
            onRefresh = onRefresh
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isShopSeller) {
                if (state.requests.isEmpty()) {
                    item {
                        EmptyPartnerCard(if (isMr) "सध्या नवीन बुकिंग किंवा राईड विनंती नाही." else "No incoming rides or service bookings yet.")
                    }
                } else {
                    items(state.requests, key = { "req_${it.bookingId}" }) { req ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, PartnerBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(req.listingTitle.ifBlank { req.bookingType }, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    StatusPill(req.status)
                                }
                                if (!req.pickupLocation.isNullOrBlank()) {
                                    Text("Pickup: ${req.pickupLocation}", fontSize = 12.sp, color = PartnerTextSecondary)
                                }
                                if (!req.dropLocation.isNullOrBlank()) {
                                    Text("Drop: ${req.dropLocation}", fontSize = 12.sp, color = PartnerTextSecondary)
                                }
                                if (!req.selectedItems.isNullOrBlank()) {
                                    Text(req.selectedItems, fontSize = 12.sp, color = PartnerTextSecondary)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (req.estimatedAmount > 0) "₹${String.format(Locale.US, "%.0f", req.estimatedAmount)}" else "Quote / Direct",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PartnerGreen,
                                        fontSize = 14.sp
                                    )
                                    Text("${req.scheduledDate ?: "Today"} • ${req.timeSlot ?: ""}", fontSize = 11.sp, color = PartnerTextSecondary)
                                }
                                if (req.status != "completed" && req.status != "cancelled") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                                        if (req.status == "pending" || req.status == "confirmed") {
                                            Button(
                                                onClick = { onUpdateRequestStatus(req.bookingId, "accepted") },
                                                colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue),
                                                modifier = Modifier.weight(1f)
                                            ) { Text(if (isMr) "स्वीकारा" else "Accept", fontSize = 12.sp) }
                                            OutlinedButton(
                                                onClick = { onUpdateRequestStatus(req.bookingId, "cancelled") },
                                                modifier = Modifier.weight(1f)
                                            ) { Text(if (isMr) "रद्द" else "Reject", fontSize = 12.sp, color = PartnerRed) }
                                        } else if (req.status == "accepted") {
                                            Button(
                                                onClick = { onUpdateRequestStatus(req.bookingId, "in_progress") },
                                                colors = ButtonDefaults.buttonColors(containerColor = PartnerAmber),
                                                modifier = Modifier.weight(1f)
                                            ) { Text(if (isMr) "सुरू करा" else "Start Trip/Job", fontSize = 12.sp) }
                                        } else if (req.status == "in_progress") {
                                            Button(
                                                onClick = { onUpdateRequestStatus(req.bookingId, "completed") },
                                                colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen),
                                                modifier = Modifier.weight(1f)
                                            ) { Text(if (isMr) "पूर्ण झाले" else "Mark Complete", fontSize = 12.sp) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (state.orders.isEmpty()) {
                    item { EmptyPartnerCard(if (isMr) "सध्या बाजार ऑर्डर्स नाहीत." else "No Hingoli Bazaar orders yet.") }
                } else {
                    items(state.orders, key = { "ord_${it.orderId}" }) { o ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, PartnerBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("#${o.orderNumber} • ₹${String.format(Locale.US, "%.0f", o.totalAmount)}", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                    StatusPill(o.orderStatus)
                                }
                                Text("${o.customerName} • ${o.deliveryAddress}", fontSize = 12.sp, color = PartnerTextSecondary)
                                Text("Pay: ${o.paymentMethod.uppercase()} (${o.paymentStatus})", fontSize = 11.5.sp, color = PartnerBlue)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (o.customerPhone.isNotBlank()) {
                                        OutlinedButton(onClick = {
                                            PartnerCallBus.requestCall(
                                                phone = o.customerPhone,
                                                name = o.customerName,
                                                contextLabel = "Order #${o.orderNumber}"
                                            )
                                        }) { Text(if (isMr) "कॉल" else "Call", fontSize = 12.sp) }
                                    }
                                    when (o.orderStatus) {
                                        "pending" -> Button(
                                            onClick = { onUpdateOrderStatus(o.orderId, "confirmed") },
                                            colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue),
                                            modifier = Modifier.weight(1f)
                                        ) { Text(if (isMr) "स्वीकारा" else "Confirm Order", fontSize = 12.sp) }
                                        "confirmed", "processing" -> Button(
                                            onClick = { onUpdateOrderStatus(o.orderId, "packed") },
                                            colors = ButtonDefaults.buttonColors(containerColor = PartnerOrange),
                                            modifier = Modifier.weight(1f)
                                        ) { Text(if (isMr) "पॅक करा (डिलिव्हरीला पाठवा)" else "Mark Packed → Dispatch", fontSize = 12.sp) }
                                        "packed" -> Text(
                                            if (isMr) "डिलिव्हरी बॉय प्रतीक्षेत..." else "Waiting for Delivery Boy...",
                                            fontSize = 12.sp,
                                            color = PartnerAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PartnerManageScreen(
    state: PartnerUiState,
    onCreateListing: (String, String, String, String, String, Int?, Int?) -> Unit,
    onLoadCategories: suspend (String, Int?) -> List<com.hingoli.delivery.data.model.PartnerCategoryDto> = { _, _ -> emptyList() },
    onToggleListingStatus: (Long, Boolean) -> Unit,
    onToggleProductStock: (Long, Boolean) -> Unit,
    onAddProduct: (String, Double, Double?, Int, String, String, Boolean) -> Unit,
    onToggleFleet: (Long, Boolean) -> Unit,
    onUpdateFleetRate: (Long, Int, Int?) -> Unit,
    onAddFleet: (String, String, Boolean, Int, Int?, Int, String?, String) -> Unit,
    onAddRateItem: (String, Double, String, Double?, String, String, Int?) -> Unit,
    onUpdateRateItem: (Long, String, Double, String, Double?, String) -> Unit,
    onToggleRateItemActive: (Long, Boolean) -> Unit,
    onDeleteRateItem: (Long) -> Unit,
    onPostJob: (String, String, Double, Double, Int, String, String, String, String, Int, String) -> Unit,
    onCloseJob: (Long) -> Unit
) {
    val isMr = state.isMarathi
    val role = state.profile?.roleEnum ?: PartnerRole.SERVICE_PROVIDER
    // Strictly show ONLY tabs belonging to this partner's immutable single role
    val allowedTabs: List<Pair<Int, String>> = when (role) {
        PartnerRole.TRAVEL_AGENCY -> listOf(
            2 to (if (isMr) "गाड्या व दर" else "Fleet & Rates"),
            0 to (if (isMr) "एजन्सी माहिती" else "Agency Info")
        )
        PartnerRole.SERVICE_PROVIDER -> listOf(
            3 to (if (isMr) "दर पत्रक (Rate Catalog)" else "Rate Catalog"),
            0 to (if (isMr) "सेवा माहिती" else "Service Info")
        )
        PartnerRole.SHOP_SELLER -> listOf(
            1 to (if (isMr) "माझी उत्पादने" else "My Products"),
            0 to (if (isMr) "दुकान माहिती" else "Shop Info")
        )
        PartnerRole.BUSINESS_DIRECTORY -> listOf(
            3 to (if (isMr) "दर पत्रक" else "Rate Card"),
            0 to (if (isMr) "व्यवसाय माहिती" else "Business Info"),
            4 to (if (isMr) "नोकऱ्या (${state.jobs.size})" else "Jobs (${state.jobs.size})")
        )
        else -> emptyList()
    }
    var manageTab by remember(role) { mutableIntStateOf(allowedTabs.firstOrNull()?.first ?: 0) }
    var editingRate by remember { mutableStateOf<PartnerRateItem?>(null) }
    var showAddListing by remember { mutableStateOf(false) }
    var showAddProduct by remember { mutableStateOf(false) }
    var showAddVehicle by remember { mutableStateOf(false) }
    var showAddRate by remember { mutableStateOf(false) }
    var showAddJob by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(PartnerCanvas)) {
        PartnerDynamicTopBar(
            title = when (role) {
                PartnerRole.TRAVEL_AGENCY -> if (isMr) "ट्रॅव्हल्स व गाड्या" else "Fleet & Agency"
                PartnerRole.SERVICE_PROVIDER -> if (isMr) "सेवा दर पत्रक" else "Service Rate Catalog"
                PartnerRole.SHOP_SELLER -> if (isMr) "दुकान व उत्पादने" else "Products & Shop"
                else -> if (isMr) "व्यवसाय व नोकऱ्या" else "Business & Jobs"
            },
            subtitle = if (isMr) "${role.titleMr} • व्यवस्थापन" else "${role.titleEn} • Manage",
            accent = roleColor(role),
            isOnline = state.profile?.isOnline == true,
            trailing = {
                Button(
                    onClick = {
                        when (manageTab) {
                            0 -> showAddListing = true
                            1 -> showAddProduct = true
                            2 -> showAddVehicle = true
                            3 -> showAddRate = true
                            else -> showAddJob = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = roleColor(role), contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("+ Add", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            },
            bottomContent = {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allowedTabs.forEach { (tabId, label) ->
                        FilterChip(
                            selected = manageTab == tabId,
                            onClick = { manageTab = tabId },
                            label = { Text(label, fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = roleColor(role),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFFF1F5F9),
                                labelColor = PartnerTextPrimary
                            ),
                            border = null
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (manageTab) {
                0 -> {
                    if (state.listings.isEmpty()) {
                        item { EmptyPartnerCard(if (isMr) "तुमची पहिली व्यवसाय/सेवा लिस्टिंग जोडण्यासाठी + Add दाबा." else "Tap + Add to create your Business or Service listing.") }
                    } else {
                        items(state.listings, key = { "lst_${it.listingId}" }) { lst ->
                            val lstContext = LocalContext.current
                            val lstScope = rememberCoroutineScope()
                            var sharingThis by remember(lst.listingId) { mutableStateOf(false) }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, PartnerBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(lst.title, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                if (lst.isVerified) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Icon(Icons.Default.Verified, contentDescription = null, tint = PartnerGreen, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            Text("${lst.listingType.uppercase()} • ${lst.location.ifBlank { lst.city }}", fontSize = 11.5.sp, color = PartnerTextSecondary)
                                            Text("Views ${lst.viewCount} • ★ ${String.format(Locale.US, "%.1f", lst.avgRating)} (${lst.reviewCount})", fontSize = 11.sp, color = PartnerBlue, fontWeight = FontWeight.SemiBold)
                                        }
                                        Switch(
                                            checked = lst.status == "active",
                                            onCheckedChange = { onToggleListingStatus(lst.listingId, it) }
                                        )
                                    }
                                    OutlinedButton(
                                        enabled = !sharingThis,
                                        onClick = {
                                            sharingThis = true
                                            lstScope.launch {
                                                try {
                                                    val highlights = state.rateCard.take(3).map { item ->
                                                        val p = item.discountedPrice ?: item.price
                                                        "${item.name} • ₹${String.format(Locale.US, "%.0f", p)}"
                                                    }
                                                    BusinessShareCardHelper.shareBusinessCard(
                                                        context = lstContext,
                                                        data = BusinessShareData(
                                                            listingId = lst.listingId,
                                                            title = lst.title,
                                                            categoryName = lst.categoryName.ifBlank { lst.listingType },
                                                            location = lst.location.ifBlank { lst.city },
                                                            phone = lst.phone.ifBlank { state.profile?.phone ?: "" },
                                                            rating = lst.avgRating,
                                                            reviewCount = lst.reviewCount,
                                                            isVerified = lst.isVerified,
                                                            imageUrl = lst.mainImageUrl,
                                                            description = lst.description,
                                                            highlights = highlights,
                                                            isMarathi = isMr
                                                        )
                                                    )
                                                } finally {
                                                    sharingThis = false
                                                }
                                            }
                                        },
                                        border = BorderStroke(1.dp, PartnerOrange),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.fillMaxWidth().height(38.dp)
                                    ) {
                                        if (sharingThis) {
                                            CircularProgressIndicator(color = PartnerOrange, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                        } else {
                                            Icon(Icons.Default.Share, contentDescription = null, tint = PartnerOrange, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isMr) "बिझनेस कार्ड शेअर करा (फोटो + लिंक)" else "Share Business Card (Photo + Link)",
                                            color = PartnerOrange,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    items(state.products, key = { "prod_${it.productId}" }) { p ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, PartnerBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = p.imageUrl,
                                    contentDescription = p.productName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).background(PartnerCanvas)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.productName, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val displayPrice = p.discountedPrice ?: p.price
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("₹${String.format(Locale.US, "%.0f", displayPrice)} • Qty ${p.stockQty}", fontSize = 12.sp, color = PartnerOrange, fontWeight = FontWeight.SemiBold)
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (p.sellOnline) Color(0xFFECFDF5) else Color(0xFFF1F5F9)
                                        ) {
                                            Text(
                                                text = if (p.sellOnline) "बाजार" else "फक्त कॅटलॉग",
                                                color = if (p.sellOnline) Color(0xFF047857) else Color(0xFF475569),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Switch(checked = p.isActive, onCheckedChange = { onToggleProductStock(p.productId, it) })
                            }
                        }
                    }
                }
                2 -> {
                    items(state.fleet, key = { "veh_${it.vehicleId}" }) { v ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, PartnerBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = v.imageUrl,
                                    contentDescription = v.vehicleName,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(58.dp).clip(RoundedCornerShape(10.dp)).background(PartnerCanvas)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(v.vehicleName, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                                    Text(v.seatsOrCapacity, fontSize = 11.5.sp, color = PartnerTextSecondary)
                                    val rateTxt = v.flatPriceLabel ?: "AC ₹${v.acRatePerKm}/km" + (v.nonAcRatePerKm?.let { " • Non-AC ₹$it/km" } ?: "")
                                    Text(rateTxt, fontSize = 12.sp, color = PartnerGreen, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Switch(checked = v.isAvailable, onCheckedChange = { onToggleFleet(v.vehicleId, it) })
                                    TextButton(onClick = { onUpdateFleetRate(v.vehicleId, v.acRatePerKm + 1, v.nonAcRatePerKm) }) {
                                        Text("+₹1/km", fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    if (state.rateCard.isEmpty()) {
                        item {
                            EmptyPartnerCard(
                                if (isMr) "तुमचे सेवा दर जोडण्यासाठी + Add दाबा (उदा. बोअर नळ फिटिंग ₹200 / प्रति सेवा)."
                                else "Tap + Add to build your price catalog (e.g. Bor Nal Fitting ₹200 / per service)."
                            )
                        }
                    } else {
                        items(state.rateCard, key = { "rc_${it.id}" }) { rc ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, PartnerBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rc.name, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                            val unitLabel = if (isMr) rc.unitEnum.labelMr else rc.unitEnum.labelEn
                                            val activePrice = rc.discountedPrice ?: rc.price
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    "₹${String.format(Locale.US, "%.0f", activePrice)} / $unitLabel",
                                                    color = PartnerTeal,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 13.5.sp
                                                )
                                                if (rc.discountedPrice != null && rc.discountedPrice < rc.price) {
                                                    Text(
                                                        "MRP ₹${String.format(Locale.US, "%.0f", rc.price)}",
                                                        fontSize = 11.sp,
                                                        color = PartnerTextSecondary
                                                    )
                                                }
                                            }
                                            if (rc.description.isNotBlank()) {
                                                Text(rc.description, fontSize = 11.5.sp, color = PartnerTextSecondary)
                                            }
                                        }
                                        Switch(
                                            checked = rc.isActive,
                                            onCheckedChange = { onToggleRateItemActive(rc.id, it) }
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { editingRate = rc }) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isMr) "दर बदला" else "Edit Rate", fontSize = 12.sp)
                                        }
                                        TextButton(onClick = { onDeleteRateItem(rc.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = PartnerRed, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isMr) "काढा" else "Delete", color = PartnerRed, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (state.jobs.isEmpty()) {
                        item { EmptyPartnerCard(if (isMr) "सध्या कोणतीही नोकरी जाहिरात नाही." else "No job posts yet. Tap + Add to hire in Hingoli.") }
                    } else {
                        items(state.jobs, key = { "job_${it.listingId}" }) { j ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, PartnerBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(j.title, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                        Text("₹${j.salaryMin.toInt()} - ₹${j.salaryMax.toInt()}/mo • ${j.vacancies} Vacancies", fontSize = 12.sp, color = PartnerGreen, fontWeight = FontWeight.SemiBold)
                                        Text("${j.location} • ${j.status.uppercase()}", fontSize = 11.sp, color = PartnerTextSecondary)
                                    }
                                    if (j.status == "active") {
                                        TextButton(onClick = { onCloseJob(j.listingId) }) {
                                            Text(if (isMr) "बंद करा" else "Close", color = PartnerRed, fontSize = 11.5.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddListing) {
        val dlgCtx = LocalContext.current
        val draftKey = "partner_add_listing"
        var title by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(if (role == PartnerRole.SERVICE_PROVIDER) "services" else "business") }
        var desc by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf(state.profile?.address?.ifBlank { "Hingoli" } ?: "Hingoli") }
        var draftReady by remember { mutableStateOf(false) }
        var parentCats by remember(type) { mutableStateOf<List<com.hingoli.delivery.data.model.PartnerCategoryDto>>(emptyList()) }
        var subCats by remember(type) { mutableStateOf<List<com.hingoli.delivery.data.model.PartnerCategoryDto>>(emptyList()) }
        var pickedCat by remember(type) { mutableStateOf<com.hingoli.delivery.data.model.PartnerCategoryDto?>(null) }
        var pickedSub by remember(type) { mutableStateOf<com.hingoli.delivery.data.model.PartnerCategoryDto?>(null) }
        var loadingCats by remember(type) { mutableStateOf(false) }
        var loadingSubs by remember(type) { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            if (!draftReady) {
                FormDraftStore.loadField(dlgCtx, draftKey, "title").takeIf { it.isNotBlank() }?.let { title = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "type").takeIf { it == "services" || it == "business" }?.let { type = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "loc").takeIf { it.isNotBlank() }?.let { loc = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "desc").takeIf { it.isNotBlank() }?.let { desc = it }
                draftReady = true
            }
        }
        LaunchedEffect(draftReady, title, type, loc, desc) {
            if (!draftReady) return@LaunchedEffect
            FormDraftStore.saveFields(dlgCtx, draftKey, mapOf("title" to title, "type" to type, "loc" to loc, "desc" to desc))
        }

        LaunchedEffect(type) {
            loadingCats = true
            parentCats = onLoadCategories(type, null)
            loadingCats = false
        }
        LaunchedEffect(pickedCat?.categoryId, type) {
            val p = pickedCat
            pickedSub = null
            if (p == null) {
                subCats = emptyList()
                return@LaunchedEffect
            }
            loadingSubs = true
            subCats = onLoadCategories(type, p.categoryId)
            loadingSubs = false
        }

        val categoryReady = pickedCat != null && (subCats.isEmpty() || pickedSub != null)
        PartnerFullScreenFormScaffold(
            title = if (isMr) "नवीन व्यवसाय / सेवा जोडा" else "Add Business / Service Listing",
            subtitle = if (isMr) "अ‍ॅडमिन मंजुरीनंतर हिंगोली कनेक्टवर दिसेल" else "Published after admin verification",
            accent = roleColor(role),
            submitLabel = if (isMr) "पडताळणीसाठी पाठवा" else "Submit for Approval",
            submitEnabled = title.isNotBlank() && categoryReady,
            onDismiss = { showAddListing = false },
            onSubmit = {
                onCreateListing(
                    title.trim(),
                    type,
                    desc.trim(),
                    loc.trim(),
                    state.profile?.phone ?: "",
                    pickedSub?.categoryId ?: pickedCat?.categoryId,
                    pickedCat?.categoryId
                )
                FormDraftStore.clearAll(dlgCtx, draftKey, emptyList())
                showAddListing = false
            }
        ) {
            PartnerFormSectionCard(title = "1. लिस्टिंग प्रकार व श्रेणी", accent = roleColor(role)) {
                Text("प्रकार निवडा", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PartnerTextSecondary)
                PartnerFormPillRow(
                    items = listOf("services" to "सेवा (Service)", "business" to "व्यवसाय (Business)"),
                    selectedKey = type,
                    accent = roleColor(role),
                    onSelect = { type = it }
                )
                PartnerCategoryPickerField(
                    label = if (isMr) "मुख्य श्रेणी *" else "Category *",
                    placeholder = if (isMr) "श्रेणी निवडा" else "Select category",
                    items = parentCats,
                    selected = pickedCat,
                    isMr = isMr,
                    isLoading = loadingCats,
                    accent = roleColor(role),
                    onSelect = { pickedCat = it }
                )
                if (pickedCat != null) {
                    PartnerCategoryPickerField(
                        label = if (isMr) "उप-श्रेणी *" else "Sub-category *",
                        placeholder = if (subCats.isEmpty() && !loadingSubs) (if (isMr) "उप-श्रेणी उपलब्ध नाही" else "None") else (if (isMr) "उप-श्रेणी निवडा" else "Select sub-category"),
                        items = subCats,
                        selected = pickedSub,
                        isMr = isMr,
                        isLoading = loadingSubs,
                        enabled = subCats.isNotEmpty() || loadingSubs,
                        accent = roleColor(role),
                        onSelect = { pickedSub = it }
                    )
                }
            }

            PartnerFormSectionCard(title = "2. नाव, पत्ता व माहिती", accent = roleColor(role)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isMr) "व्यवसाय / सेवेचे नाव *" else "Listing Title *") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = loc,
                    onValueChange = { loc = it },
                    label = { Text(if (isMr) "हिंगोली परिसर / पत्ता" else "Hingoli Area / Address") },
                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(if (isMr) "अधिक माहिती" else "Description") },
                    shape = RoundedCornerShape(12.dp),
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showAddJob) {
        val dlgCtx = LocalContext.current
        val draftKey = "partner_add_job"
        var title by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf(state.profile?.address?.ifBlank { "Hingoli" } ?: "Hingoli") }
        var salMin by remember { mutableStateOf("10000") }
        var salMax by remember { mutableStateOf("18000") }
        var vacancies by remember { mutableStateOf("1") }
        var expYears by remember { mutableStateOf("0") }
        var education by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var empType by remember { mutableStateOf("full_time") }
        var salPeriod by remember { mutableStateOf("monthly") }
        var remoteOpt by remember { mutableStateOf("on_site") }
        var draftReady by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            if (!draftReady) {
                FormDraftStore.loadField(dlgCtx, draftKey, "title").takeIf { it.isNotBlank() }?.let { title = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "loc").takeIf { it.isNotBlank() }?.let { loc = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "salMin").takeIf { it.isNotBlank() }?.let { salMin = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "salMax").takeIf { it.isNotBlank() }?.let { salMax = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "vacancies").takeIf { it.isNotBlank() }?.let { vacancies = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "expYears").takeIf { it.isNotBlank() }?.let { expYears = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "education").takeIf { it.isNotBlank() }?.let { education = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "desc").takeIf { it.isNotBlank() }?.let { desc = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "empType").takeIf { it.isNotBlank() }?.let { empType = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "salPeriod").takeIf { it.isNotBlank() }?.let { salPeriod = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "remoteOpt").takeIf { it.isNotBlank() }?.let { remoteOpt = it }
                draftReady = true
            }
        }
        LaunchedEffect(draftReady, title, loc, salMin, salMax, vacancies, expYears, education, desc, empType, salPeriod, remoteOpt) {
            if (!draftReady) return@LaunchedEffect
            FormDraftStore.saveFields(
                dlgCtx, draftKey,
                mapOf("title" to title, "loc" to loc, "salMin" to salMin, "salMax" to salMax,
                    "vacancies" to vacancies, "expYears" to expYears, "education" to education,
                    "desc" to desc, "empType" to empType, "salPeriod" to salPeriod, "remoteOpt" to remoteOpt)
            )
        }

        PartnerFullScreenFormScaffold(
            title = if (isMr) "नवीन नोकरी जाहिरात" else "Post Job in Hingoli",
            subtitle = if (isMr) "हिंगोलीतील योग्य उमेदवारांपर्यंत पोहोचा" else "Hire local staff in Hingoli",
            accent = roleColor(role),
            submitLabel = if (isMr) "पडताळणीसाठी पाठवा" else "Submit for Approval",
            submitEnabled = title.isNotBlank(),
            onDismiss = { showAddJob = false },
            onSubmit = {
                onPostJob(
                    title.trim(),
                    loc.trim().ifBlank { "Hingoli" },
                    salMin.toDoubleOrNull() ?: 10000.0,
                    salMax.toDoubleOrNull() ?: 18000.0,
                    (vacancies.toIntOrNull() ?: 1).coerceAtLeast(1),
                    desc.trim(),
                    empType,
                    salPeriod,
                    remoteOpt,
                    expYears.toIntOrNull() ?: 0,
                    education.trim()
                )
                FormDraftStore.clearAll(dlgCtx, draftKey, emptyList())
                showAddJob = false
            }
        ) {
            PartnerFormSectionCard(title = "1. पद व पगार", accent = roleColor(role)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isMr) "पदाचे नाव (उदा. सेल्स स्टाफ) *" else "Job Role (e.g. Sales Staff) *") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = loc,
                    onValueChange = { loc = it },
                    label = { Text(if (isMr) "कामाचे ठिकाण" else "Location") },
                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = salMin, onValueChange = { salMin = it.filter { ch -> ch.isDigit() } }, label = { Text("किमान पगार (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = salMax, onValueChange = { salMax = it.filter { ch -> ch.isDigit() } }, label = { Text("कमाल पगार (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("पगार कालावधी", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PartnerTextSecondary)
                PartnerFormPillRow(
                    items = listOf("monthly" to "मासिक", "daily" to "रोजंदारी", "weekly" to "साप्ताहिक", "yearly" to "वार्षिक"),
                    selectedKey = salPeriod,
                    accent = roleColor(role),
                    onSelect = { salPeriod = it }
                )
            }

            PartnerFormSectionCard(title = "2. कामाचा प्रकार", accent = roleColor(role)) {
                Text("नोकरी प्रकार", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PartnerTextSecondary)
                PartnerFormPillRow(
                    items = listOf("full_time" to "फुल्ल टाईम", "part_time" to "पार्ट टाईम", "contract" to "कंत्राटी", "internship" to "इंटर्नशिप"),
                    selectedKey = empType,
                    accent = roleColor(role),
                    onSelect = { empType = it }
                )
                Text("कामाची पद्धत", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PartnerTextSecondary)
                PartnerFormPillRow(
                    items = listOf("on_site" to "ऑन-साईट", "remote" to "रिमोट", "hybrid" to "हायब्रिड"),
                    selectedKey = remoteOpt,
                    accent = roleColor(role),
                    onSelect = { remoteOpt = it }
                )
            }

            PartnerFormSectionCard(title = "3. पात्रता व तपशील", accent = roleColor(role)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = vacancies, onValueChange = { vacancies = it.filter { ch -> ch.isDigit() }.take(3) }, label = { Text("जागा (Vacancies)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = expYears, onValueChange = { expYears = it.filter { ch -> ch.isDigit() }.take(2) }, label = { Text("अनुभव (वर्षे)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = education, onValueChange = { education = it }, label = { Text("शिक्षण (उदा. 12 वी / पदवीधर)") }, shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("कामाची अधिक माहिती") }, shape = RoundedCornerShape(12.dp), minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (showAddProduct) {
        val dlgCtx = LocalContext.current
        val dlgScope = rememberCoroutineScope()
        val draftKey = "partner_add_product"
        var name by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        var disc by remember { mutableStateOf("") }
        var stock by remember { mutableStateOf("20") }
        var desc by remember { mutableStateOf("") }
        var sellOnline by remember { mutableStateOf(false) }
        var photoBmp by remember { mutableStateOf<Bitmap?>(null) }
        var photoB64 by remember { mutableStateOf("") }
        var draftReady by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            if (!draftReady) {
                FormDraftStore.loadField(dlgCtx, draftKey, "name").takeIf { it.isNotBlank() }?.let { name = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "price").takeIf { it.isNotBlank() }?.let { price = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "disc").takeIf { it.isNotBlank() }?.let { disc = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "stock").takeIf { it.isNotBlank() }?.let { stock = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "desc").takeIf { it.isNotBlank() }?.let { desc = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "sellOnline").takeIf { it.isNotBlank() }?.let { sellOnline = it == "1" }
                if (photoBmp == null) FormDraftStore.loadBitmapAndBase64(dlgCtx, draftKey, "main")?.let { photoBmp = it.first; photoB64 = it.second }
                draftReady = true
            }
        }
        LaunchedEffect(draftReady, name, price, disc, stock, desc, sellOnline) {
            if (!draftReady) return@LaunchedEffect
            FormDraftStore.saveFields(
                dlgCtx,
                draftKey,
                mapOf(
                    "name" to name,
                    "price" to price,
                    "disc" to disc,
                    "stock" to stock,
                    "desc" to desc,
                    "sellOnline" to if (sellOnline) "1" else "0"
                )
            )
        }
        val prodGallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) dlgScope.launch {
                reOldUriToBase64(dlgCtx, uri)?.let { photoBmp = it.first; photoB64 = it.second; FormDraftStore.saveBitmap(dlgCtx, draftKey, "main", it.first) }
            }
        }
        val prodCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
            if (bmp != null) dlgScope.launch {
                val res = reOldBitmapToBase64(bmp)
                photoBmp = res.first; photoB64 = res.second; FormDraftStore.saveBitmap(dlgCtx, draftKey, "main", res.first)
            }
        }
        val prodCamPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) prodCamera.launch(null) }

        val pValCheck = price.toDoubleOrNull() ?: 0.0
        PartnerFullScreenFormScaffold(
            title = if (isMr) "नवीन उत्पादन जोडा" else "Add Bazaar Product",
            subtitle = if (isMr) "तुमच्या दुकानातील वस्तू ऑनलाईन विक्रीसाठी" else "List product for online bazaar orders",
            accent = roleColor(role),
            submitLabel = if (isMr) "पडताळणीसाठी पाठवा" else "Submit for Approval",
            submitEnabled = name.isNotBlank() && pValCheck > 0.0,
            onDismiss = { showAddProduct = false },
            onSubmit = {
                onAddProduct(name.trim(), pValCheck, disc.toDoubleOrNull()?.takeIf { it > 0 }, (stock.toIntOrNull() ?: 20).coerceAtLeast(1), desc.trim(), photoB64, sellOnline)
                FormDraftStore.clearAll(dlgCtx, draftKey, listOf("main"))
                showAddProduct = false
            }
        ) {
            PartnerFormSectionCard(title = "1. उत्पादन माहिती व किंमत", accent = roleColor(role)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("उत्पादनाचे नाव *") }, shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = price, onValueChange = { price = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("MRP (₹) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = disc, onValueChange = { disc = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("ऑफर दर (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = stock, onValueChange = { stock = it.filter { ch -> ch.isDigit() }.take(5) }, label = { Text("स्टॉक संख्या (Stock Qty)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("तपशील (ऐच्छिक)") }, shape = RoundedCornerShape(12.dp), minLines = 3, maxLines = 4, modifier = Modifier.fillMaxWidth())
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (sellOnline) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, if (sellOnline) Color(0xFF6EE7B7) else PartnerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = if (isMr) "ऑनलाईन बाजारात विक्री (Sell Online)" else "Sell Online in Bazaar",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sellOnline) Color(0xFF065F46) else PartnerTextPrimary
                            )
                            Text(
                                text = if (sellOnline) {
                                    if (isMr) "चालू: मुख्य हिंगोली बाजार व कॅटलॉग दोन्हीकडे दिसेल" else "ON: Visible in Bazaar & your catalog"
                                } else {
                                    if (isMr) "बंद: फक्त तुमच्या वैयक्तिक कॅटलॉग पेजवर दिसेल" else "OFF: Visible only on your catalog page"
                                },
                                fontSize = 11.sp,
                                color = PartnerTextSecondary
                            )
                        }
                        Switch(
                            checked = sellOnline,
                            onCheckedChange = { sellOnline = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF059669)
                            )
                        )
                    }
                }
            }

            PartnerFormSectionCard(title = "2. उत्पादन फोटो (ऐच्छिक)", accent = roleColor(role)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF1F5F9))
                    ) {
                        if (photoBmp != null) {
                            Image(bitmap = photoBmp!!.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Default.Inventory2, contentDescription = null, tint = PartnerTextSecondary, modifier = Modifier.size(26.dp))
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = {
                                if (ContextCompat.checkSelfPermission(dlgCtx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) prodCamera.launch(null)
                                else prodCamPerm.launch(Manifest.permission.CAMERA)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("कॅमेरा फोटो", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { prodGallery.launch("image/*") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("गॅलरीमधून निवडा", fontSize = 12.sp) }
                    }
                }
            }
        }
    }

    if (showAddVehicle) {
        val dlgCtx = LocalContext.current
        val dlgScope = rememberCoroutineScope()
        val draftKey = "partner_add_vehicle"
        var name by remember { mutableStateOf("") }
        var seats by remember { mutableStateOf("7 Seater") }
        var rate by remember { mutableStateOf("14") }
        var nonAcRate by remember { mutableStateOf("") }
        var minKm by remember { mutableStateOf("300") }
        var flatLabel by remember { mutableStateOf("") }
        var isTempo by remember { mutableStateOf(false) }
        var vehBmp by remember { mutableStateOf<Bitmap?>(null) }
        var vehB64 by remember { mutableStateOf("") }
        var draftReady by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            if (!draftReady) {
                FormDraftStore.loadField(dlgCtx, draftKey, "name").takeIf { it.isNotBlank() }?.let { name = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "seats").takeIf { it.isNotBlank() }?.let { seats = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "rate").takeIf { it.isNotBlank() }?.let { rate = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "nonAcRate").takeIf { it.isNotBlank() }?.let { nonAcRate = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "minKm").takeIf { it.isNotBlank() }?.let { minKm = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "flatLabel").takeIf { it.isNotBlank() }?.let { flatLabel = it }
                isTempo = FormDraftStore.loadBoolean(dlgCtx, draftKey, "isTempo", false)
                if (vehBmp == null) FormDraftStore.loadBitmapAndBase64(dlgCtx, draftKey, "main")?.let { vehBmp = it.first; vehB64 = it.second }
                draftReady = true
            }
        }
        LaunchedEffect(draftReady, name, seats, rate, nonAcRate, minKm, flatLabel, isTempo) {
            if (!draftReady) return@LaunchedEffect
            FormDraftStore.saveFields(dlgCtx, draftKey, mapOf("name" to name, "seats" to seats, "rate" to rate, "nonAcRate" to nonAcRate, "minKm" to minKm, "flatLabel" to flatLabel))
            FormDraftStore.saveBoolean(dlgCtx, draftKey, "isTempo", isTempo)
        }
        val vehGallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) dlgScope.launch {
                reOldUriToBase64(dlgCtx, uri)?.let { vehBmp = it.first; vehB64 = it.second; FormDraftStore.saveBitmap(dlgCtx, draftKey, "main", it.first) }
            }
        }
        val vehCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
            if (bmp != null) dlgScope.launch {
                val res = reOldBitmapToBase64(bmp)
                vehBmp = res.first; vehB64 = res.second; FormDraftStore.saveBitmap(dlgCtx, draftKey, "main", res.first)
            }
        }
        val vehCamPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) vehCamera.launch(null) }

        PartnerFullScreenFormScaffold(
            title = if (isMr) "नवीन गाडी / टेम्पो जोडा" else "Add Fleet Vehicle",
            subtitle = if (isMr) "गाडीचे दर व तपशील ग्राहकांना दाखवा" else "Show vehicle rates & seating to travelers",
            accent = roleColor(role),
            submitLabel = if (isMr) "पडताळणीसाठी पाठवा" else "Submit for Approval",
            submitEnabled = name.isNotBlank(),
            onDismiss = { showAddVehicle = false },
            onSubmit = {
                onAddFleet(
                    name.trim(),
                    seats.trim().ifBlank { "7 Seater" },
                    isTempo,
                    rate.toIntOrNull() ?: 14,
                    nonAcRate.toIntOrNull()?.takeIf { it > 0 },
                    minKm.toIntOrNull() ?: 300,
                    flatLabel.trim().takeIf { it.isNotBlank() },
                    vehB64
                )
                FormDraftStore.clearAll(dlgCtx, draftKey, listOf("main"))
                showAddVehicle = false
            }
        ) {
            PartnerFormSectionCard(title = "1. गाडीची माहिती", accent = roleColor(role)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("गाडीचे नाव (उदा. Innova / Ertiga) *") }, shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = seats, onValueChange = { seats = it }, label = { Text("सीट्स / क्षमता (उदा. 7 Seater)") }, shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { isTempo = !isTempo }
                ) {
                    Checkbox(checked = isTempo, onCheckedChange = { isTempo = it }, colors = CheckboxDefaults.colors(checkedColor = roleColor(role)))
                    Text("सामान वाहू टेम्पो (Cargo / Shifting Tempo)", fontSize = 13.sp, color = PartnerTextPrimary, fontWeight = FontWeight.Medium)
                }
            }

            PartnerFormSectionCard(title = "2. दर (Rates)", accent = roleColor(role)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = rate, onValueChange = { rate = it.filter { ch -> ch.isDigit() } }, label = { Text("AC दर ₹/km *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = nonAcRate, onValueChange = { nonAcRate = it.filter { ch -> ch.isDigit() } }, label = { Text("Non-AC ₹/km") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = minKm, onValueChange = { minKm = it.filter { ch -> ch.isDigit() } }, label = { Text("किमान km/दिवस") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = flatLabel, onValueChange = { flatLabel = it }, label = { Text("फ्लॅट दर (ऐच्छिक)") }, shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f))
                }
            }

            PartnerFormSectionCard(title = "3. गाडीचा फोटो (ऐच्छिक)", accent = roleColor(role)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF1F5F9))
                    ) {
                        if (vehBmp != null) {
                            Image(bitmap = vehBmp!!.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = PartnerTextSecondary, modifier = Modifier.size(26.dp))
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = {
                                if (ContextCompat.checkSelfPermission(dlgCtx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) vehCamera.launch(null)
                                else vehCamPerm.launch(Manifest.permission.CAMERA)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("कॅमेरा फोटो", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { vehGallery.launch("image/*") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("गॅलरीमधून निवडा", fontSize = 12.sp) }
                    }
                }
            }
        }
    }

    if (showAddRate || editingRate != null) {
        val dlgCtx = LocalContext.current
        val draftKey = "partner_add_rate"
        val target = editingRate
        var name by remember(target?.id) { mutableStateOf(target?.name ?: "") }
        var price by remember(target?.id) { mutableStateOf(target?.price?.toInt()?.toString() ?: "") }
        var offer by remember(target?.id) { mutableStateOf(target?.discountedPrice?.toInt()?.toString() ?: "") }
        var desc by remember(target?.id) { mutableStateOf(target?.description ?: "") }
        var itemCat by remember(target?.id) { mutableStateOf("") }
        var durationMins by remember(target?.id) { mutableStateOf("") }
        var unit by remember(target?.id) { mutableStateOf(target?.unitEnum ?: PriceUnit.PER_SERVICE) }
        var draftReady by remember(target?.id) { mutableStateOf(target != null) }

        LaunchedEffect(target?.id) {
            if (target == null && !draftReady) {
                FormDraftStore.loadField(dlgCtx, draftKey, "name").takeIf { it.isNotBlank() }?.let { name = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "price").takeIf { it.isNotBlank() }?.let { price = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "offer").takeIf { it.isNotBlank() }?.let { offer = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "desc").takeIf { it.isNotBlank() }?.let { desc = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "itemCat").takeIf { it.isNotBlank() }?.let { itemCat = it }
                FormDraftStore.loadField(dlgCtx, draftKey, "durationMins").takeIf { it.isNotBlank() }?.let { durationMins = it }
                val uCode = FormDraftStore.loadField(dlgCtx, draftKey, "unit")
                PriceUnit.entries.firstOrNull { it.code == uCode }?.let { unit = it }
                draftReady = true
            }
        }
        LaunchedEffect(draftReady, target?.id, name, price, offer, desc, itemCat, durationMins, unit) {
            if (target != null || !draftReady) return@LaunchedEffect
            FormDraftStore.saveFields(
                dlgCtx, draftKey,
                mapOf("name" to name, "price" to price, "offer" to offer, "desc" to desc,
                    "itemCat" to itemCat, "durationMins" to durationMins, "unit" to unit.code)
            )
        }

        val prCheck = price.toDoubleOrNull() ?: 0.0
        PartnerFullScreenFormScaffold(
            title = if (target != null) (if (isMr) "सेवा दर बदला" else "Edit Service Rate") else (if (isMr) "नवीन सेवा दर जोडा" else "Add Service Rate"),
            subtitle = if (isMr) "तुमच्या सेवा दर पत्रकात (Rate Card) दिसेल" else "Appears on your Hingoli Connect rate card",
            accent = roleColor(role),
            submitLabel = if (isMr) "पडताळणीसाठी पाठवा" else "Submit for Approval",
            submitEnabled = name.isNotBlank() && prCheck > 0.0,
            onDismiss = { showAddRate = false; editingRate = null },
            onSubmit = {
                val offVal = offer.toDoubleOrNull()?.takeIf { it > 0 }
                if (target != null) {
                    onUpdateRateItem(target.id, name.trim(), prCheck, unit.code, offVal, desc.trim())
                } else {
                    onAddRateItem(name.trim(), prCheck, unit.code, offVal, desc.trim(), itemCat.trim(), durationMins.toIntOrNull()?.takeIf { it > 0 })
                    FormDraftStore.clearAll(dlgCtx, draftKey, emptyList())
                }
                showAddRate = false
                editingRate = null
            }
        ) {
            PartnerFormSectionCard(title = "1. सेवा व दर", accent = roleColor(role)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isMr) "सेवेचे नाव (उदा. बोअर नळ फिटिंग) *" else "Service Name *") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(if (isMr) "दर (₹) *" else "Price (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = offer,
                        onValueChange = { offer = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(if (isMr) "ऑफर दर (₹)" else "Offer (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(if (isMr) "दर प्रकार निवडा" else "Pricing Unit", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PartnerTextSecondary)
                PartnerFormPillRow(
                    items = PriceUnit.entries.map { it.code to (if (isMr) it.labelMr else it.labelEn) },
                    selectedKey = unit.code,
                    accent = roleColor(role),
                    onSelect = { code -> PriceUnit.entries.firstOrNull { it.code == code }?.let { unit = it } }
                )
            }

            PartnerFormSectionCard(title = "2. अधिक तपशील (ऐच्छिक)", accent = roleColor(role)) {
                if (target == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = itemCat, onValueChange = { itemCat = it }, label = { Text("प्रकार / श्रेणी") }, shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = durationMins, onValueChange = { durationMins = it.filter { ch -> ch.isDigit() }.take(4) }, label = { Text("वेळ (मिनिटे)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), singleLine = true, modifier = Modifier.weight(0.75f))
                    }
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(if (isMr) "टीप (उदा. साहित्य वेगळे)" else "Note (e.g. Materials extra)") },
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun PartnerInboxScreen(
    state: PartnerUiState,
    onReplyReview: (Long, String) -> Unit,
    onRefresh: () -> Unit,
    onOpenThread: (RtcChatThread) -> Unit = {},
    onOpenSupportChat: () -> Unit = {},
    onCloseThread: () -> Unit = {},
    onSendChatReply: (String) -> Unit = {},
    onRefreshChat: () -> Unit = {}
) {
    val isMr = state.isMarathi
    val context = LocalContext.current
    val enquiries = state.inbox?.enquiries.orEmpty()
    val bookings = state.inbox?.bookings.orEmpty()
    val remoteCfg by com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState()
    val supCfg = remoteCfg.support
    val supPartnerId = supCfg.chatPartnerId
    val supName = supCfg.chatName.ifBlank { "Hingoli Connect Support" }
    val myPhone = state.profile?.phone?.trim().orEmpty()
    val isSupportOp = supPartnerId > 0L && (state.profile?.partnerId == supPartnerId || (supCfg.chatPhone.isNotBlank() && myPhone == supCfg.chatPhone))
    val existingSupportThread = remember(state.chatThreads, supPartnerId, isSupportOp) {
        if (supPartnerId > 0L && !isSupportOp) state.chatThreads.firstOrNull { it.partnerId == supPartnerId } else null
    }
    val nonSupportThreads = remember(state.chatThreads, supPartnerId, isSupportOp) {
        if (supPartnerId > 0L && !isSupportOp) state.chatThreads.filterNot { it.partnerId == supPartnerId } else state.chatThreads
    }
    var inboxTab by remember { mutableIntStateOf(0) }
    var replyingReview by remember { mutableStateOf<PartnerReviewItem?>(null) }

    val role = state.profile?.roleEnum ?: state.selectedRole
    val hasReviews = role != PartnerRole.REAL_ESTATE && role != PartnerRole.SELL_OLD && !role.isDeliveryBoy
    Column(modifier = Modifier.fillMaxSize().background(PartnerCanvas)) {
        PartnerDynamicTopBar(
            title = if (hasReviews) (if (isMr) "चॅट, चौकशी व रिव्ह्यूज" else "Inbox & Reviews") else (if (isMr) "ग्राहक चॅट" else "Customer Chat"),
            subtitle = if (hasReviews) {
                if (isMr) "${state.chatThreads.size} लाइव्ह चॅट्स • ${state.reviews.size} रिव्ह्यूज"
                else "${state.chatThreads.size} Live Chats • ${state.reviews.size} Reviews"
            } else {
                if (isMr) "${state.chatThreads.size} लाइव्ह चॅट्स" else "${state.chatThreads.size} Live Chats"
            },
            accent = roleColor(role),
            isOnline = state.profile?.isOnline == true,
            onRefresh = onRefresh,
            bottomContent = {
                if (hasReviews) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = inboxTab == 0,
                            onClick = { inboxTab = 0 },
                            label = { Text(if (isMr) "चौकशी व बुकिंग" else "Chats & Leads", fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = roleColor(role),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFFF1F5F9),
                                labelColor = PartnerTextPrimary
                            ),
                            border = null
                        )
                        FilterChip(
                            selected = inboxTab == 1,
                            onClick = { inboxTab = 1 },
                            label = { Text(if (isMr) "रिव्ह्यूज (${state.reviews.size})" else "Reviews (${state.reviews.size})", fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = roleColor(role),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFFF1F5F9),
                                labelColor = PartnerTextPrimary
                            ),
                            border = null
                        )
                    }
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                if (inboxTab == 0) {
                if (supPartnerId > 0L && !isSupportOp) {
                    item(key = "pinned_partner_support") {
                        val supUnread = (existingSupportThread?.unreadPartner ?: 0) > 0
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (supUnread) Color(0xFFEFF6FF) else Color.White,
                            border = BorderStroke(1.dp, if (supUnread) PartnerBlue else PartnerBorder),
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (existingSupportThread != null) onOpenThread(existingSupportThread)
                                else onOpenSupportChat()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Use Compose vector logo mark instead of adaptive-icon mipmap (painterResource crashes on adaptive-icon XML!)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0F2942)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    HingoliPartnerLogoMark(size = 26.dp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            supName,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            color = PartnerTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (supUnread) {
                                            Surface(shape = CircleShape, color = PartnerOrange) {
                                                Text(
                                                    "${existingSupportThread?.unreadPartner}",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = existingSupportThread?.lastMessage?.takeIf { it.isNotBlank() }
                                            ?: if (isMr) "अ‍ॅप किंवा पेमेंटबद्दल मदतीसाठी येथे मेसेज करा" else "Tap to message support",
                                        fontSize = 12.sp,
                                        color = PartnerTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                if (nonSupportThreads.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isMr) "लाइव्ह ग्राहक चॅट्स (${nonSupportThreads.size})" else "Live Customer Chats (${nonSupportThreads.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = PartnerBlue
                        )
                    }
                    items(nonSupportThreads, key = { "chat_${it.threadId}" }) { t ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (t.unreadPartner > 0) Color(0xFFEFF6FF) else Color.White,
                            border = BorderStroke(1.dp, if (t.unreadPartner > 0) PartnerBlue else PartnerBorder),
                            modifier = Modifier.fillMaxWidth().clickable { onOpenThread(t) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(CircleShape).background(PartnerBlue.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = t.customerName.take(1).uppercase(),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PartnerBlue,
                                        fontSize = 16.sp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(t.customerName, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        if (t.unreadPartner > 0) {
                                            Surface(shape = CircleShape, color = PartnerOrange) {
                                                Text("${t.unreadPartner}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                        }
                                    }
                                    t.listingTitle?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, fontSize = 11.sp, color = PartnerBlue, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(t.lastMessage ?: "Tap to open chat", fontSize = 12.sp, color = PartnerTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                item {
                    Text(if (isMr) "अलीकडील बुकिंग संदेश" else "Recent Booking Threads", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
                items(bookings, key = { "ib_${it.bookingId}" }) { b ->
                    Surface(shape = RoundedCornerShape(14.dp), color = Color.White, border = BorderStroke(1.dp, PartnerBorder), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(b.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                                StatusPill(b.status)
                            }
                            Text(b.summary, fontSize = 12.sp, color = PartnerTextSecondary)
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(if (isMr) "ग्राहक चौकशी (Enquiries)" else "Customer Enquiries", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
                items(enquiries, key = { "enq_${it.id}" }) { e ->
                    Surface(shape = RoundedCornerShape(14.dp), color = Color.White, border = BorderStroke(1.dp, PartnerBorder), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(e.customerName.ifBlank { "Hingoli Customer" }, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Text(e.title, fontSize = 12.sp, color = PartnerBlue, fontWeight = FontWeight.SemiBold)
                                Text(e.message, fontSize = 12.sp, color = PartnerTextSecondary)
                            }
                            if (e.phone.isNotBlank()) {
                                IconButton(onClick = {
                                    PartnerCallBus.requestCall(
                                        phone = e.phone,
                                        name = e.customerName.ifBlank { "Hingoli Customer" },
                                        contextLabel = e.title.ifBlank { "Enquiry" }
                                    )
                                }) {
                                    Icon(Icons.Default.Call, contentDescription = "Call", tint = PartnerGreen)
                                }
                            }
                        }
                    }
                }
            } else {
                if (state.reviews.isEmpty()) {
                    item { EmptyPartnerCard(if (isMr) "सध्या ग्राहक रिव्ह्यू नाहीत." else "No customer reviews yet.") }
                } else {
                    items(state.reviews, key = { "rev_${it.reviewId}" }) { r ->
                        Surface(shape = RoundedCornerShape(14.dp), color = Color.White, border = BorderStroke(1.dp, PartnerBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${r.reviewerName} • ★ ${r.rating}", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                                    TextButton(onClick = { replyingReview = r }) {
                                        Text(if (r.sellerResponse.isBlank()) (if (isMr) "उत्तर द्या" else "Reply") else (if (isMr) "बदला" else "Edit"))
                                    }
                                }
                                if (r.listingTitle.isNotBlank()) Text(r.listingTitle, fontSize = 11.5.sp, color = PartnerBlue)
                                Text(r.content, fontSize = 12.5.sp, color = PartnerTextPrimary)
                                if (r.sellerResponse.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = PartnerCanvas, modifier = Modifier.fillMaxWidth()) {
                                        Text("Owner Reply: ${r.sellerResponse}", fontSize = 12.sp, color = PartnerTeal, modifier = Modifier.padding(8.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    replyingReview?.let { target ->
        var replyText by remember(target.reviewId) { mutableStateOf(target.sellerResponse) }
        AlertDialog(
            onDismissRequest = { replyingReview = null },
            title = { Text(if (isMr) "ग्राहकाला उत्तर द्या" else "Reply to ${target.reviewerName}") },
            text = {
                OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("Your Response") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    if (replyText.isNotBlank()) {
                        onReplyReview(target.reviewId, replyText.trim())
                        replyingReview = null
                    }
                }) { Text("Post Reply") }
            },
            dismissButton = { TextButton(onClick = { replyingReview = null }) { Text("Cancel") } }
        )
    }
}

private data class ParsedKycInfo(
    val idType: String = "",
    val maskedNumber: String = "",
    val hasSelfie: Boolean = false,
    val hasIdPhoto: Boolean = false,
    val hasVehiclePhoto: Boolean = false,
    val submittedAt: String = ""
)

private fun parseKycDocRef(raw: String?): ParsedKycInfo {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty()) return ParsedKycInfo()
    return if (s.startsWith("{")) {
        runCatching {
            val obj = org.json.JSONObject(s)
            val t = obj.optString("identity_type", "").lowercase()
            val num = obj.optString("identity_number", "")
            val masked = if (num.length > 4) "XXXX-" + num.takeLast(4) else num
            val typeLabel = when (t) {
                "aadhaar" -> "आधार कार्ड"
                "driving_license" -> "ड्रायव्हिंग लायसन्स"
                "pan" -> "PAN कार्ड"
                "shop_act" -> "Shop Act / GST"
                else -> t.replace('_', ' ').uppercase()
            }
            ParsedKycInfo(
                idType = typeLabel,
                maskedNumber = masked,
                hasSelfie = obj.optString("selfie_file", "").isNotBlank(),
                hasIdPhoto = obj.optString("photo_file", "").isNotBlank(),
                hasVehiclePhoto = obj.optString("vehicle_photo_file", "").isNotBlank(),
                submittedAt = obj.optString("submitted_at", "").take(10)
            )
        }.getOrDefault(ParsedKycInfo(idType = "कागदपत्र", maskedNumber = "नोंदणीकृत"))
    } else {
        val masked = if (s.length > 4) "XXXX-" + s.takeLast(4) else s
        ParsedKycInfo(idType = "ओळखपत्र", maskedNumber = masked, hasIdPhoto = false)
    }
}

@Composable
fun PartnerAccountScreen(
    state: PartnerUiState,
    onSaveProfile: (String, PartnerRole, String, String, String, String, String) -> Unit,
    onSaveUpiOnly: (String) -> Unit = {},
    onRequestWithdraw: (Double, String, String) -> Unit = { _, _, _ -> },
    onRefreshWallet: () -> Unit = {},
    onSubmitKyc: (String) -> Unit,
    onChangePin: (String, String, (Boolean, String) -> Unit) -> Unit = { _, _, cb -> cb(false, "Unavailable") },
    onOpenSupportChat: () -> Unit = {},
    onToggleLanguage: () -> Unit,
    onLogout: () -> Unit
) {
    val profile = state.profile
    val earnings = state.earnings
    val wallet = state.wallet
    val role = profile?.roleEnum ?: PartnerRole.SERVICE_PROVIDER
    val parsedKyc = remember(profile?.kycDocRef) { parseKycDocRef(profile?.kycDocRef) }
    val showVehicleFields = role.isRider || role.isDeliveryBoy
    val isTransportPartner = showVehicleFields

    var upiId by remember(profile?.upiId) { mutableStateOf(profile?.upiId ?: "") }
    var showWithdrawDialog by remember { mutableStateOf(false) }

    val walletBalance = wallet?.balance ?: profile?.walletBalance ?: 0.0
    val rewardPerRide = wallet?.rewardPerRide ?: 5.0
    val minWithdraw = wallet?.minWithdrawal ?: 100.0
    val canWithdraw = walletBalance >= minWithdraw

    LaunchedEffect(isTransportPartner) { if (isTransportPartner) onRefreshWallet() }

    if (isTransportPartner && showWithdrawDialog) {
        var wdAmount by remember { mutableStateOf(walletBalance.toInt().toString()) }
        var wdUpi by remember { mutableStateOf(upiId.ifBlank { wallet?.upiId ?: "" }) }
        var wdBank by remember { mutableStateOf("") }
        var wdErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showWithdrawDialog = false },
            title = { Text("वॉलेटमधून पैसे काढा", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "उपलब्ध रक्कम: ₹${String.format(Locale.US, "%.0f", walletBalance)} (किमान ₹${minWithdraw.toInt()})",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = PartnerGreen
                    )
                    OutlinedTextField(
                        value = wdAmount,
                        onValueChange = { if (it.all { c -> c.isDigit() }) { wdAmount = it; wdErr = null } },
                        label = { Text("रक्कम (₹)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = wdUpi,
                        onValueChange = { wdUpi = it.trim(); wdErr = null },
                        label = { Text("UPI ID (उदा. mobile@ybl)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = wdBank,
                        onValueChange = { wdBank = it },
                        label = { Text("बँक खाते माहिती (ऐच्छिक)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    wdErr?.let { Text(it, color = PartnerRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = wdAmount.toDoubleOrNull() ?: 0.0
                        when {
                            amt < minWithdraw -> wdErr = "किमान ₹${minWithdraw.toInt()} काढावे लागतील."
                            amt > walletBalance -> wdErr = "पुरेशी रक्कम उपलब्ध नाही."
                            wdUpi.isBlank() && wdBank.isBlank() -> wdErr = "कृपया UPI ID किंवा बँक माहिती द्या."
                            wdUpi.isNotBlank() && !Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z]{2,32}$").matches(wdUpi) -> wdErr = "UPI ID अवैध आहे."
                            else -> {
                                showWithdrawDialog = false
                                onRequestWithdraw(amt, wdUpi, wdBank)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen)
                ) { Text("विनंती पाठवा", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showWithdrawDialog = false }) { Text("रद्द करा") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(PartnerCanvas)) {
        PartnerDynamicTopBar(
            title = profile?.name?.ifBlank { "माझे खाते" } ?: "माझे खाते",
            subtitle = "${role.titleMr} • +91 ${profile?.phone ?: ""}",
            accent = roleColor(role),
            isOnline = profile?.isOnline == true,
            onRefresh = onRefreshWallet
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Punchy Partner Wallet & Reward Card (ONLY Riders & Delivery Boy)
            if (isTransportPartner) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF065F46), Color(0xFF0D9488))))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("पार्टनर वॉलेट (Wallet)", color = Color.White.copy(0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "₹${String.format(Locale.US, "%.0f", walletBalance)}",
                                        color = Color.White,
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Surface(shape = RoundedCornerShape(50), color = Color.White.copy(0.20f)) {
                                    Text(
                                        "+₹${rewardPerRide.toInt()} / Ride रिवॉर्ड",
                                        color = Color(0xFFFEF08A),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Text(
                                if (canWithdraw) "तुम्ही पैसे बँक/UPI खात्यात काढू शकता!"
                                else "किमान ₹${minWithdraw.toInt()} जमा झाल्यावर Withdraw सुरू होईल (₹${(minWithdraw - walletBalance).coerceAtLeast(0.0).toInt()} बाकी).",
                                color = Color.White.copy(0.9f),
                                fontSize = 11.5.sp
                            )
                            Button(
                                onClick = { showWithdrawDialog = true },
                                enabled = canWithdraw,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF065F46),
                                    disabledContainerColor = Color.White.copy(0.35f),
                                    disabledContentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("पैसे काढा (Withdraw)", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            // Recent Wallet Transactions / Pending Withdrawals
            if ((wallet?.transactions?.isNotEmpty() == true) || (wallet?.withdrawals?.isNotEmpty() == true)) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, PartnerBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("वॉलेट व्यवहार", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            wallet?.withdrawals?.take(3)?.forEach { w ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Withdraw • ₹${w.amount.toInt()}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text(w.upiId.ifBlank { w.bankDetails }, fontSize = 10.5.sp, color = PartnerTextSecondary)
                                    }
                                    StatusPill(w.status)
                                }
                            }
                            wallet?.transactions?.take(4)?.forEach { tx ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(tx.description.ifBlank { tx.txType }, fontSize = 12.sp, color = PartnerTextPrimary, modifier = Modifier.weight(1f))
                                    Text(
                                        text = "${if (tx.amount >= 0) "+" else ""}₹${tx.amount.toInt()}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp,
                                        color = if (tx.amount >= 0) PartnerGreen else PartnerRed
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Earnings Ledger
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = PartnerNavy, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("कमाई सारांश (Earnings)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("आज", color = Color.White.copy(0.75f), fontSize = 11.sp)
                                Text("₹${String.format(Locale.US, "%.0f", earnings?.today ?: 0.0)}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                            Column {
                                Text("7 दिवस", color = Color.White.copy(0.75f), fontSize = 11.sp)
                                Text("₹${String.format(Locale.US, "%.0f", earnings?.thisWeek ?: 0.0)}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                            Column {
                                Text("30 दिवस", color = Color.White.copy(0.75f), fontSize = 11.sp)
                                Text("₹${String.format(Locale.US, "%.0f", earnings?.thisMonth ?: 0.0)}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                            Column {
                                Text("एकूण", color = Color.White.copy(0.75f), fontSize = 11.sp)
                                Text("₹${String.format(Locale.US, "%.0f", earnings?.total ?: 0.0)}", color = Color(0xFF4ADE80), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                        }
                    }
                }
            }
            } // end isTransportPartner (Wallet + Transactions + Earnings)

            // 3. Punchy KYC Verification Card (Clean parsed fields — ZERO raw JSON!)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.2.dp, if (profile?.kycStatus == "verified") PartnerGreen.copy(0.5f) else PartnerAmber.copy(0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (profile?.kycStatus == "verified") Icons.Default.VerifiedUser else Icons.Default.Badge,
                                    contentDescription = null,
                                    tint = if (profile?.kycStatus == "verified") PartnerGreen else PartnerAmber
                                )
                                Text("KYC पडताळणी", fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                            }
                            StatusPill(profile?.kycStatus ?: "pending")
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFF8FAFC), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                KycInfoRow("ओळखपत्र प्रकार", parsedKyc.idType.ifBlank { "सबमिट केलेले" })
                                KycInfoRow("कागदपत्र नंबर", parsedKyc.maskedNumber.ifBlank { "पडताळणी सुरू" })
                                if (parsedKyc.submittedAt.isNotBlank()) {
                                    KycInfoRow("दिनांक", parsedKyc.submittedAt)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (parsedKyc.hasSelfie) {
                                Surface(shape = RoundedCornerShape(50), color = Color(0xFFDCFCE7)) {
                                    Text("✓ लाईव्ह सेल्फी", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF166534), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                            if (parsedKyc.hasIdPhoto) {
                                Surface(shape = RoundedCornerShape(50), color = Color(0xFFDCFCE7)) {
                                    Text("✓ ओळखपत्र फोटो", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF166534), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                            if (parsedKyc.hasVehiclePhoto) {
                                Surface(shape = RoundedCornerShape(50), color = Color(0xFFDCFCE7)) {
                                    Text("✓ वाहन फोटो", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF166534), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                        Text(
                            text = when (profile?.kycStatus?.lowercase()) {
                                "verified" -> "तुमचे खाते पडताळले गेले आहे. सुरक्षा कारणास्तव नाव, पत्ता व वाहन तपशील बदलता येत नाहीत."
                                "unverified" -> "तुमचे खाते सुरू आहे! 'Verified ✓' बॅज आणि अमर्याद लिस्टिंग हवे असल्यास खाली ऐच्छिक पडताळणीसाठी कागदपत्र नंबर सबमिट करा."
                                else -> "आम्ही तुमच्या KYC माहितीची पडताळणी करत आहोत. गरज पडल्यास टीम कॉल करेल."
                            },
                            fontSize = 11.5.sp,
                            color = PartnerTextSecondary
                        )
                        if (profile?.kycStatus?.lowercase() == "unverified") {
                            var optDocRef by remember { mutableStateOf("") }
                            OutlinedTextField(
                                value = optDocRef,
                                onValueChange = { optDocRef = it.take(40) },
                                label = { Text("ऐच्छिक: Shop Act / GST / DL नंबर") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (optDocRef.trim().length >= 6) {
                                        onSubmitKyc(optDocRef.trim())
                                        optDocRef = ""
                                    }
                                },
                                enabled = optDocRef.trim().length >= 6,
                                colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Verified ✓ बॅजसाठी पाठवा", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }

            // 4. Locked Profile Details + Editable UPI ID ONLY
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = Color.White, border = BorderStroke(1.dp, PartnerBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("पार्टनर प्रोफाइल", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            Surface(shape = RoundedCornerShape(50), color = Color(0xFFF1F5F9)) {
                                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = PartnerTextSecondary, modifier = Modifier.size(12.dp))
                                    Text("सुरक्षित / लॉक", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PartnerTextSecondary)
                                }
                            }
                        }
                        KycInfoRow("नाव", profile?.name ?: "-")
                        KycInfoRow("मोबाईल", "+91 ${profile?.phone ?: "-"}")
                        KycInfoRow("भूमिका", role.titleMr)
                        if (!role.isRider && !role.isDeliveryBoy && !profile?.businessName.isNullOrBlank()) {
                            KycInfoRow("व्यवसाय / दुकान", profile?.businessName ?: "-")
                        }
                        if (!profile?.address.isNullOrBlank()) {
                            KycInfoRow("पत्ता", profile?.address ?: "-")
                        }
                        if (showVehicleFields) {
                            KycInfoRow("वाहन प्रकार", profile?.vehicleType?.ifBlank { "-" } ?: "-")
                            KycInfoRow("वाहन नंबर", profile?.vehicleNumber?.ifBlank { "-" } ?: "-")
                        }

                        if (isTransportPartner) {
                            HorizontalDivider(color = PartnerBorder)

                            Text("पेमेंट UPI ID (फक्त हेच बदलता येईल)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = PartnerBlue)
                            OutlinedTextField(
                                value = upiId,
                                onValueChange = { upiId = it.trim() },
                                label = { Text("UPI ID (उदा. mobile@ybl)") },
                                leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onSaveUpiOnly(upiId) },
                                colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("UPI ID सेव्ह करा", fontWeight = FontWeight.ExtraBold) }
                        }
                    }
                }
            }

            // 4a. Login PIN Change Card (lets legacy-password or existing partners set an easy 4-digit PIN)
            item {
                var currentPin by remember { mutableStateOf("") }
                var newPin by remember { mutableStateOf("") }
                var pinMsg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
                var isSavingPin by remember { mutableStateOf(false) }
                var useOldPass by remember { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, PartnerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Pin, contentDescription = null, tint = PartnerBlue)
                            Text("लॉगिन PIN बदला (4 अंकी)", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = PartnerTextPrimary)
                        }
                        OutlinedTextField(
                            value = currentPin,
                            onValueChange = { raw -> currentPin = if (useOldPass) raw else raw.filter { it.isDigit() }.take(4) },
                            label = { Text(if (useOldPass) "सध्याचा जुना पासवर्ड" else "सध्याचा 4-अंकी PIN") },
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = if (useOldPass) androidx.compose.ui.text.input.KeyboardType.Password else androidx.compose.ui.text.input.KeyboardType.NumberPassword
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(
                                onClick = { useOldPass = !useOldPass; currentPin = "" },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    if (useOldPass) "सध्याचा PIN वापरा" else "सध्याचा पासवर्ड वापरा?",
                                    fontSize = 11.sp,
                                    color = PartnerBlue
                                )
                            }
                        }
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { newPin = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("नवीन 4-अंकी PIN") },
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        pinMsg?.let { (ok, msg) ->
                            Text(msg, fontSize = 12.sp, color = if (ok) PartnerGreen else PartnerRed, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                if (currentPin.isBlank() || newPin.length != 4) {
                                    pinMsg = false to "सध्याचा PIN व नवीन 4 अंकी PIN टाका."
                                } else {
                                    isSavingPin = true
                                    onChangePin(currentPin, newPin) { ok, msg ->
                                        isSavingPin = false
                                        pinMsg = ok to msg
                                        if (ok) { currentPin = ""; newPin = ""; useOldPass = false }
                                    }
                                }
                            },
                            enabled = !isSavingPin,
                            colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text(if (isSavingPin) "सेव्ह होत आहे..." else "नवीन PIN सेव्ह करा", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 4b. Polished Support & Legal Card (Backend-driven from HingoliRemoteConfigStore)
            item {
                val remoteCfg by com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState()
                val supportCfg = remoteCfg.support
                val legalCtx = androidx.compose.ui.platform.LocalContext.current
                val openExternalUrl: (String) -> Unit = { url ->
                    runCatching {
                        legalCtx.startActivity(
                            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, PartnerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(Color(0xFFECFDF5))
                            ) {
                                Icon(Icons.Default.SupportAgent, contentDescription = null, tint = Color(0xFF047857), modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text("मदत व कायदेशीर माहिती", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = PartnerNavy)
                                Text("Support & Legal", fontSize = 11.sp, color = PartnerTextSecondary)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenSupportChat,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857)),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Icon(Icons.Default.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("सपोर्ट चॅट", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { openExternalUrl("tel:${supportCfg.phone}") },
                                border = BorderStroke(1.dp, PartnerBlue),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = PartnerBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("कॉल करा", color = PartnerBlue, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        HorizontalDivider(color = PartnerBorder)

                        val legalRows = listOf(
                            Triple(Icons.Default.PrivacyTip, "गोपनीयता धोरण (Privacy Policy)", com.hingoli.core.config.HingoliConfig.PRIVACY_POLICY_URL to PartnerTextPrimary),
                            Triple(Icons.Default.Description, "सेवा अटी (Terms of Service)", com.hingoli.core.config.HingoliConfig.TERMS_OF_SERVICE_URL to PartnerTextPrimary),
                            Triple(Icons.Default.Email, "ईमेल सपोर्ट (${supportCfg.email})", "mailto:${supportCfg.email}" to PartnerTextPrimary),
                            Triple(Icons.Default.DeleteForever, "खाते हटवा (Delete Account)", com.hingoli.core.config.HingoliConfig.DELETE_ACCOUNT_URL to PartnerRed)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            legalRows.forEachIndexed { idx, (icon, label, target) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { openExternalUrl(target.first) }
                                        .padding(horizontal = 6.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(icon, contentDescription = null, tint = if (target.second == PartnerRed) PartnerRed else PartnerTextSecondary, modifier = Modifier.size(19.dp))
                                    Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = target.second, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = PartnerTextSecondary, modifier = Modifier.size(18.dp))
                                }
                                if (idx < legalRows.lastIndex) {
                                    HorizontalDivider(color = PartnerBorder.copy(alpha = 0.5f), modifier = Modifier.padding(start = 34.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 5. Full-width Logout button (English switch removed everywhere!)
            item {
                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = PartnerRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("लॉगआउट (Logout)", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun KycInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = PartnerTextSecondary)
        Text(value, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PartnerTextPrimary)
    }
}

@Composable
private fun StatusPill(status: String) {
    val (bg, fg) = when (status.lowercase()) {
        "verified", "completed", "delivered" -> Color(0xFFDCFCE7) to Color(0xFF166534)
        "accepted", "packed", "in_progress", "out_for_delivery" -> Color(0xFFDBEAFE) to Color(0xFF1E40AF)
        "unverified" -> Color(0xFFF1F5F9) to Color(0xFF475569)
        "cancelled", "rejected" -> Color(0xFFFEE2E2) to Color(0xFF991B1B)
        else -> Color(0xFFFEF3C7) to Color(0xFF92400E)
    }
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = status.replace('_', ' ').uppercase(),
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun EmptyPartnerCard(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PartnerBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(28.dp), contentAlignment = Alignment.Center) {
            Text(message, color = PartnerTextSecondary, fontSize = 13.sp)
        }
    }
}
