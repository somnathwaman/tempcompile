package com.hingoli.delivery.ui.partner

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hingoli.delivery.data.model.*
import java.util.Locale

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
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = profile?.businessName?.ifBlank { profile.name } ?: "Hingoli Partner",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (profile?.kycStatus == "verified") {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.Default.Verified, contentDescription = "Verified", tint = Color(0xFF4ADE80), modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = if (isMr) role.titleMr else role.titleEn,
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = onRefresh) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                            }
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

                    // Live Duty / Online Toggle Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (profile?.isOnline == true) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (profile?.isOnline == true) PartnerGreen else PartnerRed)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (profile?.isOnline == true) {
                                            if (isMr) "ऑनलाइन — ऑर्डर्स व राईड्स सुरू" else "ONLINE — Accepting Requests"
                                        } else {
                                            if (isMr) "ऑफलाइन — ड्युटी बंद" else "OFFLINE — Duty Paused"
                                        },
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp,
                                        color = if (profile?.isOnline == true) Color(0xFF166534) else Color(0xFF991B1B)
                                    )
                                    Text(
                                        text = if (isMr) "हिंगोली कनेक्ट मुख्य अ‍ॅपवर लाइव्ह स्थिती" else "Live status synced with Hingoli Connect app",
                                        fontSize = 10.5.sp,
                                        color = PartnerTextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = profile?.isOnline == true,
                                onCheckedChange = onToggleDuty,
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PartnerGreen)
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
                                text = if (isMr) "KYC पडताळणी प्रलंबित आहे" else "KYC Verification Pending",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF92400E)
                            )
                            Text(
                                text = if (isMr) "निळा Verified टिक मिळवण्यासाठी कागदपत्र सबमिट करा" else "Submit document reference to get Verified Tick",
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
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(
                        title = if (role.isCaptain) (if (isMr) "राईड्स व डिलिव्हरी" else "Rides & Orders")
                        else (if (isMr) "बुकिंग विनंत्या" else "Bookings"),
                        subtitle = "${state.requests.size + state.orders.size} active",
                        icon = Icons.Default.Assignment,
                        color = PartnerBlue,
                        onClick = { onOpenTab("requests") },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = when (role) {
                            PartnerRole.SHOP -> if (isMr) "वस्तू व स्टॉक" else "Products & Stock"
                            PartnerRole.BUSINESS, PartnerRole.CAPTAIN_CAB, PartnerRole.CAPTAIN_TEMPO -> if (isMr) "गाड्या व दर" else "Fleet & Rates"
                            else -> if (isMr) "सेवा रेट कार्ड" else "Rate Card"
                        },
                        subtitle = when (role) {
                            PartnerRole.SHOP -> "${state.products.size} items"
                            PartnerRole.BUSINESS, PartnerRole.CAPTAIN_CAB, PartnerRole.CAPTAIN_TEMPO -> "${state.fleet.size} vehicles"
                            else -> "${state.rateCard.size} services"
                        },
                        icon = Icons.Default.Inventory2,
                        color = PartnerTeal,
                        onClick = { onOpenTab("manage") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(
                        title = if (isMr) "ग्राहक चॅट व चौकशी" else "Customer Inbox",
                        subtitle = "${state.inbox?.enquiries?.size ?: 0} inquiries",
                        icon = Icons.Default.Chat,
                        color = PartnerOrange,
                        onClick = { onOpenTab("inbox") },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = if (isMr) "कमाई व खाते" else "Earnings & KYC",
                        subtitle = "₹${String.format(Locale.US, "%.0f", dash?.totalEarnings ?: 0.0)}",
                        icon = Icons.Default.AccountBalanceWallet,
                        color = PartnerGreen,
                        onClick = { onOpenTab("account") },
                        modifier = Modifier.weight(1f)
                    )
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
    var subTab by remember { mutableIntStateOf(if (state.profile?.roleEnum == PartnerRole.SHOP) 1 else 0) }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PartnerCanvas)
    ) {
        Surface(color = PartnerNavy, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isMr) "विनंत्या व ऑर्डर्स" else "Requests & Orders",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        label = { Text(if (isMr) "राईड्स व सेवा (${state.requests.size})" else "Rides/Jobs (${state.requests.size})") }
                    )
                    FilterChip(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        label = { Text(if (isMr) "बाजार ऑर्डर्स (${state.orders.size})" else "Orders (${state.orders.size})") }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (subTab == 0) {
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
                                            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+91${o.customerPhone}"))) }
                                        }) { Text(if (isMr) "कॉल" else "Call", fontSize = 12.sp) }
                                    }
                                    when (o.orderStatus) {
                                        "pending", "confirmed" -> Button(
                                            onClick = { onUpdateOrderStatus(o.orderId, "packed") },
                                            colors = ButtonDefaults.buttonColors(containerColor = PartnerOrange),
                                            modifier = Modifier.weight(1f)
                                        ) { Text(if (isMr) "पॅक करा" else "Mark Packed", fontSize = 12.sp) }
                                        "packed" -> Button(
                                            onClick = { onUpdateOrderStatus(o.orderId, "out_for_delivery") },
                                            colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue),
                                            modifier = Modifier.weight(1f)
                                        ) { Text(if (isMr) "डिलिव्हरीसाठी निघाले" else "Out for Delivery", fontSize = 12.sp) }
                                        "out_for_delivery" -> Button(
                                            onClick = { onUpdateOrderStatus(o.orderId, "delivered") },
                                            colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen),
                                            modifier = Modifier.weight(1f)
                                        ) { Text(if (isMr) "डिलिव्हरी पूर्ण" else "Mark Delivered", fontSize = 12.sp) }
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
    onCreateListing: (String, String, String, String, String) -> Unit,
    onToggleListingStatus: (Long, Boolean) -> Unit,
    onToggleProductStock: (Long, Boolean) -> Unit,
    onAddProduct: (String, Double, Double?, Int) -> Unit,
    onToggleFleet: (Long, Boolean) -> Unit,
    onUpdateFleetRate: (Long, Int, Int?) -> Unit,
    onAddFleet: (String, String, Boolean, Int) -> Unit,
    onAddRateItem: (String, Double) -> Unit,
    onDeleteRateItem: (Long) -> Unit,
    onPostJob: (String, String, Double, Double, Int) -> Unit,
    onCloseJob: (Long) -> Unit
) {
    val isMr = state.isMarathi
    val initialTab = when (state.profile?.roleEnum) {
        PartnerRole.SHOP -> 1
        PartnerRole.BUSINESS -> 0
        PartnerRole.CAPTAIN_CAB, PartnerRole.CAPTAIN_TEMPO -> 2
        else -> 3
    }
    var manageTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showAddListing by remember { mutableStateOf(false) }
    var showAddProduct by remember { mutableStateOf(false) }
    var showAddVehicle by remember { mutableStateOf(false) }
    var showAddRate by remember { mutableStateOf(false) }
    var showAddJob by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(PartnerCanvas)) {
        Surface(color = PartnerNavy, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isMr) "व्यवसाय, सेवा, गाड्या व जॉब्स" else "Manage Business & Services",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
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
                        colors = ButtonDefaults.buttonColors(containerColor = PartnerOrange),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("+ Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = manageTab == 0, onClick = { manageTab = 0 }, label = { Text(if (isMr) "लिस्टिंग (${state.listings.size})" else "Listings (${state.listings.size})") })
                    FilterChip(selected = manageTab == 1, onClick = { manageTab = 1 }, label = { Text(if (isMr) "बाजार वस्तू" else "Products") })
                    FilterChip(selected = manageTab == 2, onClick = { manageTab = 2 }, label = { Text(if (isMr) "गाड्या / टेम्पो" else "Fleet") })
                    FilterChip(selected = manageTab == 3, onClick = { manageTab = 3 }, label = { Text(if (isMr) "रेट कार्ड" else "Rate Card") })
                    FilterChip(selected = manageTab == 4, onClick = { manageTab = 4 }, label = { Text(if (isMr) "नोकऱ्या (${state.jobs.size})" else "Jobs (${state.jobs.size})") })
                }
            }
        }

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
                                    Text("₹${String.format(Locale.US, "%.0f", displayPrice)} • Qty ${p.stockQty}", fontSize = 12.sp, color = PartnerOrange, fontWeight = FontWeight.SemiBold)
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
                    items(state.rateCard, key = { "rc_${it.id}" }) { rc ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, PartnerBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rc.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text("₹${String.format(Locale.US, "%.0f", rc.price)}", color = PartnerTeal, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                                IconButton(onClick = { onDeleteRateItem(rc.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = PartnerRed)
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
        var title by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(if (state.profile?.roleEnum == PartnerRole.BUSINESS) "business" else "services") }
        var desc by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf(state.profile?.address?.ifBlank { "Hingoli" } ?: "Hingoli") }
        AlertDialog(
            onDismissRequest = { showAddListing = false },
            title = { Text(if (isMr) "नवीन व्यवसाय / सेवा जोडा" else "Add Business / Service Listing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Listing Title") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "services", onClick = { type = "services" }, label = { Text("Service") })
                        FilterChip(selected = type == "business", onClick = { type = "business" }, label = { Text("Business") })
                    }
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("Hingoli Area / Address") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onCreateListing(title.trim(), type, desc.trim(), loc.trim(), state.profile?.phone ?: "")
                        showAddListing = false
                    }
                }) { Text("Publish Live") }
            },
            dismissButton = { TextButton(onClick = { showAddListing = false }) { Text("Cancel") } }
        )
    }

    if (showAddJob) {
        var title by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf("Hingoli") }
        var salMin by remember { mutableStateOf("10000") }
        var salMax by remember { mutableStateOf("18000") }
        AlertDialog(
            onDismissRequest = { showAddJob = false },
            title = { Text(if (isMr) "नवीन नोकरी जाहिरात" else "Post Job in Hingoli") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Job Role (e.g. Sales Staff)") })
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("Location") })
                    OutlinedTextField(value = salMin, onValueChange = { salMin = it }, label = { Text("Min Salary ₹/mo") })
                    OutlinedTextField(value = salMax, onValueChange = { salMax = it }, label = { Text("Max Salary ₹/mo") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onPostJob(title.trim(), loc.trim(), salMin.toDoubleOrNull() ?: 10000.0, salMax.toDoubleOrNull() ?: 18000.0, 1)
                        showAddJob = false
                    }
                }) { Text("Post Job") }
            },
            dismissButton = { TextButton(onClick = { showAddJob = false }) { Text("Cancel") } }
        )
    }

    if (showAddProduct) {
        var name by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        var disc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddProduct = false },
            title = { Text(if (isMr) "नवीन उत्पादन जोडा" else "Add Bazaar Product") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") })
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("MRP (₹)") })
                    OutlinedTextField(value = disc, onValueChange = { disc = it }, label = { Text("Offer Price (₹, optional)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val pVal = price.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && pVal > 0) {
                        onAddProduct(name.trim(), pVal, disc.toDoubleOrNull(), 20)
                        showAddProduct = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddProduct = false }) { Text("Cancel") } }
        )
    }

    if (showAddVehicle) {
        var name by remember { mutableStateOf("") }
        var seats by remember { mutableStateOf("7 Seater") }
        var rate by remember { mutableStateOf("14") }
        var isTempo by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddVehicle = false },
            title = { Text(if (isMr) "नवीन गाडी / टेम्पो जोडा" else "Add Fleet Vehicle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Vehicle Name (e.g. Innova)") })
                    OutlinedTextField(value = seats, onValueChange = { seats = it }, label = { Text("Seats / Capacity") })
                    OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("AC Rate ₹/km") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isTempo, onCheckedChange = { isTempo = it })
                        Text("Cargo / Shifting Tempo")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddFleet(name.trim(), seats.trim(), isTempo, rate.toIntOrNull() ?: 14)
                        showAddVehicle = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddVehicle = false }) { Text("Cancel") } }
        )
    }

    if (showAddRate) {
        var name by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddRate = false },
            title = { Text(if (isMr) "नवीन सेवा दर जोडा" else "Add Service Rate") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Service Name (e.g. Fan Repair)") })
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Price (₹)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val pr = price.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && pr > 0) {
                        onAddRateItem(name.trim(), pr)
                        showAddRate = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddRate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun PartnerInboxScreen(
    state: PartnerUiState,
    onReplyReview: (Long, String) -> Unit,
    onRefresh: () -> Unit,
    onOpenThread: (RtcChatThread) -> Unit = {},
    onCloseThread: () -> Unit = {},
    onSendChatReply: (String) -> Unit = {},
    onRefreshChat: () -> Unit = {}
) {
    val isMr = state.isMarathi
    val context = LocalContext.current
    val enquiries = state.inbox?.enquiries.orEmpty()
    val bookings = state.inbox?.bookings.orEmpty()
    var inboxTab by remember { mutableIntStateOf(0) }
    var replyingReview by remember { mutableStateOf<PartnerReviewItem?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(PartnerCanvas)) {
        Surface(color = PartnerNavy, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isMr) "चॅट, चौकशी व रिव्ह्यूज" else "Inbox & Reviews",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = inboxTab == 0, onClick = { inboxTab = 0 }, label = { Text(if (isMr) "चौकशी व बुकिंग" else "Chats & Leads") })
                    FilterChip(selected = inboxTab == 1, onClick = { inboxTab = 1 }, label = { Text(if (isMr) "रिव्ह्यूज (${state.reviews.size})" else "Reviews (${state.reviews.size})") })
                }
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                if (inboxTab == 0) {
                if (state.chatThreads.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isMr) "लाइव्ह ग्राहक चॅट्स (${state.chatThreads.size})" else "Live Customer Chats (${state.chatThreads.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = PartnerBlue
                        )
                    }
                    items(state.chatThreads, key = { "chat_${it.threadId}" }) { t ->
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
                                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+91${e.phone}"))) }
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

@Composable
fun PartnerAccountScreen(
    state: PartnerUiState,
    onSaveProfile: (String, PartnerRole, String, String, String, String, String) -> Unit,
    onSubmitKyc: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onLogout: () -> Unit
) {
    val isMr = state.isMarathi
    val profile = state.profile
    val earnings = state.earnings

    var name by remember(profile?.name) { mutableStateOf(profile?.name ?: "") }
    var businessName by remember(profile?.businessName) { mutableStateOf(profile?.businessName ?: "") }
    var address by remember(profile?.address) { mutableStateOf(profile?.address ?: "") }
    var vehicleType by remember(profile?.vehicleType) { mutableStateOf(profile?.vehicleType ?: "") }
    var vehicleNo by remember(profile?.vehicleNumber) { mutableStateOf(profile?.vehicleNumber ?: "") }
    var upiId by remember(profile?.upiId) { mutableStateOf(profile?.upiId ?: "") }
    var role by remember(profile?.role) { mutableStateOf(profile?.roleEnum ?: PartnerRole.SERVICE) }
    var kycDoc by remember(profile?.kycDocRef) { mutableStateOf(profile?.kycDocRef ?: "") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PartnerCanvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.statusBarsPadding())
            Surface(shape = RoundedCornerShape(16.dp), color = PartnerNavy, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (isMr) "कमाई व पेआउट सारांश" else "Earnings & Payout Ledger", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(if (isMr) "आज" else "Today", color = Color.White.copy(0.75f), fontSize = 11.sp)
                            Text("₹${String.format(Locale.US, "%.0f", earnings?.today ?: 0.0)}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                        Column {
                            Text(if (isMr) "7 दिवस" else "7 Days", color = Color.White.copy(0.75f), fontSize = 11.sp)
                            Text("₹${String.format(Locale.US, "%.0f", earnings?.thisWeek ?: 0.0)}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                        Column {
                            Text(if (isMr) "30 दिवस" else "30 Days", color = Color.White.copy(0.75f), fontSize = 11.sp)
                            Text("₹${String.format(Locale.US, "%.0f", earnings?.thisMonth ?: 0.0)}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                        Column {
                            Text(if (isMr) "एकूण" else "Total", color = Color.White.copy(0.75f), fontSize = 11.sp)
                            Text("₹${String.format(Locale.US, "%.0f", earnings?.total ?: 0.0)}", color = Color(0xFF4ADE80), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, PartnerBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isMr) "पार्टनर प्रोफाइल व भूमिका" else "Partner Profile & Role", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Shop / Agency Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Hingoli Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vehicleType, onValueChange = { vehicleType = it }, label = { Text("Vehicle Type (if Captain)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vehicleNo, onValueChange = { vehicleNo = it }, label = { Text("Vehicle No (MH-38-...)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID for Payouts") }, modifier = Modifier.fillMaxWidth())

                    Text(if (isMr) "भूमिका बदला" else "Switch Active Role", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    PartnerRole.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { r ->
                                FilterChip(
                                    selected = role == r,
                                    onClick = { role = r },
                                    label = { Text(if (isMr) r.titleMr else r.titleEn, fontSize = 11.sp, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onSaveProfile(name, role, businessName, address, vehicleType, vehicleNo, upiId) },
                        colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isMr) "प्रोफाइल जतन करा" else "Save Profile") }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, PartnerBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (isMr) "KYC पडताळणी" else "KYC Verification", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        StatusPill(profile?.kycStatus ?: "pending")
                    }
                    OutlinedTextField(
                        value = kycDoc,
                        onValueChange = { kycDoc = it },
                        label = { Text("Aadhaar / DL / RC / Shop License Ref") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { if (kycDoc.isNotBlank()) onSubmitKyc(kycDoc.trim()) },
                        colors = ButtonDefaults.buttonColors(containerColor = PartnerTeal),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isMr) "KYC सबमिट करा" else "Submit KYC") }
                }
            }
        }

        item {
            if (state.pendingEdits.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isMr) "पडताळणी प्रतीक्षा यादी (${state.pendingEdits.size})" else "Verification Queue (${state.pendingEdits.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = Color(0xFF92400E)
                        )
                        state.pendingEdits.take(6).forEach { edit ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${edit.entityType.uppercase()} • ${edit.action.uppercase()}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PartnerTextPrimary
                                    )
                                    edit.reviewNote?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, fontSize = 10.5.sp, color = PartnerTextSecondary)
                                    }
                                }
                                StatusPill(edit.status)
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onToggleLanguage, modifier = Modifier.weight(1f)) {
                    Text(if (isMr) "Switch to English" else "मराठीत पहा")
                }
                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = PartnerRed),
                    modifier = Modifier.weight(1f)
                ) { Text(if (isMr) "लॉगआउट" else "Logout") }
            }
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val (bg, fg) = when (status.lowercase()) {
        "verified", "completed", "delivered" -> Color(0xFFDCFCE7) to Color(0xFF166534)
        "accepted", "packed", "in_progress", "out_for_delivery" -> Color(0xFFDBEAFE) to Color(0xFF1E40AF)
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
