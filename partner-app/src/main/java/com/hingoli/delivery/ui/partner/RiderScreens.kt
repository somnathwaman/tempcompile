package com.hingoli.delivery.ui.partner

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.hingoli.delivery.data.model.PartnerDeliveryOrder
import com.hingoli.delivery.data.model.PartnerRequestItem
import kotlinx.coroutines.delay
import java.util.Locale

private val HINGOLI_CENTER = LatLng(19.7173, 77.1489)

/**
 * Dedicated Rider Home Screen (auto_rider / cab_rider / tempo_driver ONLY).
 * Clean Uber/Rapido-style layout: Duty switch, live Hingoli Google Map, Today's earnings strip.
 * Zero products, rate card, fleet, jobs, or business links.
 */
@Composable
fun RiderHomeScreen(
    state: PartnerUiState,
    onToggleDuty: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onRequestPermissions: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val isMr = state.isMarathi
    val profile = state.profile
    val role = profile?.roleEnum ?: state.selectedRole
    val riderLatLng = LatLng(
        state.lastLat ?: profile?.lastLat ?: HINGOLI_CENTER.latitude,
        state.lastLng ?: profile?.lastLng ?: HINGOLI_CENTER.longitude
    )
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(riderLatLng, 14.5f)
    }
    LaunchedEffect(riderLatLng.latitude, riderLatLng.longitude) {
        cameraState.position = CameraPosition.fromLatLngZoom(riderLatLng, 14.5f)
    }

    Column(modifier = Modifier.fillMaxSize().background(PartnerCanvas)) {
        // Top Header + Online Toggle
        Surface(color = PartnerNavy, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.name ?: (if (isMr) role.titleMr else role.titleEn),
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${if (isMr) role.titleMr else role.titleEn} • ${profile?.vehicleNumber?.ifBlank { "Hingoli" } ?: "Hingoli"}",
                            color = Color.White.copy(0.8f),
                            fontSize = 11.5.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onToggleLanguage) {
                            Text(if (isMr) "EN" else "मराठी", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (profile?.isOnline == true) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
                                        if (isMr) "ऑनलाइन — राईड सूचना सुरू" else "ONLINE — Waiting for Rides"
                                    } else {
                                        if (isMr) "ऑफलाइन — ड्युटी बंद" else "OFFLINE — Duty Off"
                                    },
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = if (profile?.isOnline == true) Color(0xFF166534) else Color(0xFF991B1B)
                                )
                                Text(
                                    text = if (isMr) "1 किमी परिसरातील ग्राहकांच्या राईड येतील" else "Receiving matching rides within ${String.format(Locale.US, "%.1f", state.config.dispatchRadiusKm)} km",
                                    fontSize = 10.5.sp,
                                    color = PartnerTextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = profile?.isOnline == true,
                            onCheckedChange = {
                                if (it) onRequestPermissions()
                                onToggleDuty(it)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PartnerGreen)
                        )
                    }
                }
            }
        }

        // Live Full-Width Map
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraState
            ) {
                Marker(
                    state = MarkerState(position = riderLatLng),
                    title = if (isMr) "तुमचे लोकेशन" else "Your Location"
                )
            }

            // Bottom floating Today Summary strip
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, PartnerBorder),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(if (isMr) "आजच्या राईड्स" else "Today's Rides", fontSize = 11.sp, color = PartnerTextSecondary)
                            Text("${state.todayRides.completedRides}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = PartnerBlue)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (isMr) "आजची कमाई" else "Today's Fare", fontSize = 11.sp, color = PartnerTextSecondary)
                            Text(
                                "₹${String.format(Locale.US, "%.0f", state.todayRides.todayFareTotal)}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PartnerGreen
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(if (isMr) "एकूण" else "Lifetime", fontSize = 11.sp, color = PartnerTextSecondary)
                            Text(
                                "₹${String.format(Locale.US, "%.0f", state.earnings?.total ?: 0.0)}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PartnerNavy
                            )
                        }
                    }
                    if (!state.config.dailyPassEnabled) {
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFDCFCE7), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (isMr) "🎉 नवीन वर्ष लॉन्च ऑफर: 0% कमिशन — पूर्णपणे मोफत!" else "🎉 Free New Year Launch: 0% Commission",
                                color = Color(0xFF166534),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-Screen Incoming Ride Offer (30s countdown + vibration).
 * Once declined OR timer reaches 0, ride is permanently dismissed via API and never re-shown!
 */
@Composable
fun IncomingRideOfferOverlay(
    ride: PartnerRequestItem,
    isMr: Boolean,
    onAccept: (Long) -> Unit,
    onDecline: (Long, String) -> Unit
) {
    val context = LocalContext.current
    val initialSeconds = ride.secondsRemaining.coerceIn(5, 30)
    var secondsLeft by remember(ride.bookingId) { mutableIntStateOf(initialSeconds) }

    LaunchedEffect(ride.bookingId) {
        runCatching {
            val vib = context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib?.vibrate(VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        onDecline(ride.bookingId, "timeout")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
    ) {
        // TOP-50% Floating Incoming Ride Offer Sheet (live map remains visible below!)
        Surface(
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            color = Color.White,
            shadowElevation = 16.dp,
            border = BorderStroke(1.5.dp, PartnerGreen.copy(alpha = 0.55f)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.50f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header + Countdown Badge
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = RoundedCornerShape(50), color = Color(0xFFFEF3C7)) {
                                Text(
                                    text = if (isMr) "नवीन राईड" else "NEW RIDE",
                                    color = Color(0xFF92400E),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = ride.pickupDistanceKm?.let { "${String.format(Locale.US, "%.1f", it)} km away" } ?: "Nearby",
                                color = PartnerBlue,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (secondsLeft <= 10) PartnerRed else PartnerNavy
                        ) {
                            Text(
                                text = "${secondsLeft}s",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Smooth countdown progress bar
                    LinearProgressIndicator(
                        progress = { secondsLeft / 30f },
                        color = if (secondsLeft <= 10) PartnerRed else PartnerGreen,
                        trackColor = Color(0xFFE2E8F0),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                // Fare + Distance + Pickup / Drop
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "₹${String.format(Locale.US, "%.0f", ride.estimatedAmount)}",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PartnerGreen
                        )
                        ride.distanceKm?.let {
                            Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFEFF6FF)) {
                                Text(
                                    text = if (isMr) "प्रवास: ${String.format(Locale.US, "%.1f", it)} किमी" else "Trip: ${String.format(Locale.US, "%.1f", it)} km",
                                    fontSize = 12.sp,
                                    color = PartnerBlue,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.TripOrigin, contentDescription = null, tint = PartnerGreen, modifier = Modifier.size(18.dp))
                        Text(
                            text = ride.pickupLocation?.ifBlank { "Hingoli" } ?: "Hingoli",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = PartnerRed, modifier = Modifier.size(18.dp))
                        Text(
                            text = ride.dropLocation?.ifBlank { "Destination" } ?: "Destination",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Decline & Accept Buttons
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onDecline(ride.bookingId, "declined") },
                        border = BorderStroke(1.5.dp, PartnerRed.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isMr) "नाकारा" else "Decline", color = PartnerRed, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                    Button(
                        onClick = { onAccept(ride.bookingId) },
                        colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen),
                        modifier = Modifier.weight(1.7f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isMr) "राईड स्वीकारा" else "Accept Ride", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

/**
 * Full-Screen Active Ride Map (replaces tabs until completed).
 * Stage 1 (accepted): Navigate to Pickup -> Enter customer's 4-digit PIN.
 * Stage 2 (in_progress): Navigate to Drop -> Complete Ride.
 */
@Composable
fun ActiveRideMapScreen(
    ride: PartnerRequestItem,
    riderLat: Double?,
    riderLng: Double?,
    isMr: Boolean,
    onStartWithPin: (Long, String) -> Unit,
    onComplete: (Long, Double) -> Unit
) {
    val context = LocalContext.current
    var pinInput by remember(ride.bookingId) { mutableStateOf("") }
    val pickup = LatLng(ride.pickupLat ?: HINGOLI_CENTER.latitude, ride.pickupLng ?: HINGOLI_CENTER.longitude)
    val drop = LatLng(ride.dropLat ?: (pickup.latitude + 0.012), ride.dropLng ?: (pickup.longitude + 0.010))
    val me = LatLng(riderLat ?: pickup.latitude, riderLng ?: pickup.longitude)
    val isInProgress = ride.status == "in_progress"
    val target = if (isInProgress) drop else pickup

    val cam = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(target, 14.5f)
    }
    LaunchedEffect(target.latitude, target.longitude) {
        cam.position = CameraPosition.fromLatLngZoom(target, 14.5f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(modifier = Modifier.fillMaxSize(), cameraPositionState = cam) {
            Marker(state = MarkerState(position = me), title = if (isMr) "तुम्ही" else "You")
            Marker(state = MarkerState(position = pickup), title = if (isMr) "पिकअप" else "Pickup: ${ride.pickupLocation ?: ""}")
            Marker(state = MarkerState(position = drop), title = if (isMr) "ड्रॉप" else "Drop: ${ride.dropLocation ?: ""}")
            Polyline(points = listOf(me, target), color = if (isInProgress) PartnerGreen else PartnerBlue, width = 10f)
        }

        // Top Navigate Pill
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PartnerNavy,
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(14.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isInProgress) {
                            if (isMr) "ड्रॉपकडे जात आहात" else "Heading to Drop"
                        } else {
                            if (isMr) "पिकअपकडे जात आहात" else "Heading to Pickup"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = (if (isInProgress) ride.dropLocation else ride.pickupLocation) ?: "Hingoli",
                        color = Color.White.copy(0.8f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = {
                        val uri = Uri.parse("google.navigation:q=${target.latitude},${target.longitude}&mode=d")
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isMr) "मॅप" else "Map", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Bottom Action Card (PIN or Complete)
        Surface(
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            color = Color.White,
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.navigationBarsPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${ride.pickupLocation ?: "Pickup"} → ${ride.dropLocation ?: "Drop"}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "₹${String.format(Locale.US, "%.0f", ride.estimatedAmount)}",
                        fontWeight = FontWeight.ExtraBold,
                        color = PartnerGreen,
                        fontSize = 18.sp
                    )
                }

                if (!isInProgress) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pinInput = it },
                        label = { Text(if (isMr) "ग्राहकाचा 4-अंकी राईड PIN टाका" else "Enter Customer's 4-Digit Ride PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onStartWithPin(ride.bookingId, pinInput) },
                        enabled = pinInput.length == 4,
                        colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isMr) "PIN तपासा व राईड सुरू करा" else "VERIFY PIN & START RIDE", fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    Button(
                        onClick = { onComplete(ride.bookingId, ride.estimatedAmount) },
                        colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (isMr) "राईड पूर्ण करा (₹${String.format(Locale.US, "%.0f", ride.estimatedAmount)})"
                            else "COMPLETE RIDE (₹${String.format(Locale.US, "%.0f", ride.estimatedAmount)})",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RiderHistoryScreen(state: PartnerUiState, onRefresh: () -> Unit) {
    val isMr = state.isMarathi
    val hist = state.rideHistory
    Column(modifier = Modifier.fillMaxSize().background(PartnerCanvas)) {
        Surface(color = PartnerNavy, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(if (isMr) "मागील राईड्स" else "Past Rides", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (isMr) "पूर्ण: ${hist.completedRides} • एकूण ₹${String.format(Locale.US, "%.0f", hist.todayFareTotal)}"
                        else "Completed: ${hist.completedRides} • Total ₹${String.format(Locale.US, "%.0f", hist.todayFareTotal)}",
                        color = Color.White.copy(0.8f),
                        fontSize = 11.5.sp
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                }
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (hist.rides.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(14.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.padding(28.dp), contentAlignment = Alignment.Center) {
                            Text(if (isMr) "अद्याप कोणतीही राईड नोंद नाही." else "No rides completed yet.", color = PartnerTextSecondary)
                        }
                    }
                }
            } else {
                items(hist.rides, key = { "rh_${it.bookingId}" }) { r ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, PartnerBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("#${r.bookingId}", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = PartnerBlue)
                                Text(
                                    "₹${String.format(Locale.US, "%.0f", r.estimatedAmount)} • ${r.status.uppercase()}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (r.status == "completed") PartnerGreen else PartnerAmber
                                )
                            }
                            Text("${r.pickupLocation ?: "Hingoli"} → ${r.dropLocation ?: "Destination"}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            r.createdAt?.let { Text(it, fontSize = 11.sp, color = PartnerTextSecondary) }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// DEDICATED DELIVERY BOY SCREENS (Bazaar Shopping Orders ONLY)
// ============================================================

@Composable
fun DeliveryHomeScreen(
    state: PartnerUiState,
    onToggleDuty: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onRequestPermissions: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val isMr = state.isMarathi
    val profile = state.profile
    val me = LatLng(
        state.lastLat ?: profile?.lastLat ?: HINGOLI_CENTER.latitude,
        state.lastLng ?: profile?.lastLng ?: HINGOLI_CENTER.longitude
    )
    val cam = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(me, 14f) }

    Column(modifier = Modifier.fillMaxSize().background(PartnerCanvas)) {
        Surface(color = PartnerOrange, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.name ?: "Delivery Partner", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        Text(if (isMr) "डिलिव्हरी पार्टनर • हिंगोली बाजार" else "Bazaar Delivery Partner • Hingoli", color = Color.White.copy(0.88f), fontSize = 11.5.sp)
                    }
                    Row {
                        TextButton(onClick = onToggleLanguage) { Text(if (isMr) "EN" else "मराठी", color = Color.White, fontWeight = FontWeight.Bold) }
                        IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White) }
                    }
                }
                Surface(shape = RoundedCornerShape(14.dp), color = if (profile?.isOnline == true) Color(0xFFDCFCE7) else Color(0xFFFEE2E2), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (profile?.isOnline == true) (if (isMr) "ऑनलाइन — ऑर्डर्स प्रतीक्षेत" else "ONLINE — Ready for Deliveries")
                            else (if (isMr) "ऑफलाइन — ड्युटी बंद" else "OFFLINE — Duty Off"),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (profile?.isOnline == true) Color(0xFF166534) else Color(0xFF991B1B),
                            fontSize = 13.sp
                        )
                        Switch(
                            checked = profile?.isOnline == true,
                            onCheckedChange = { if (it) onRequestPermissions(); onToggleDuty(it) }
                        )
                    }
                }
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            GoogleMap(modifier = Modifier.fillMaxSize(), cameraPositionState = cam) {
                Marker(state = MarkerState(position = me), title = if (isMr) "तुमचे लोकेशन" else "Your Location")
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(14.dp)
            ) {
                Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(if (isMr) "पॅक ऑर्डर्स" else "Ready Orders", fontSize = 11.sp, color = PartnerTextSecondary)
                        Text("${state.dashboard?.pendingOrders ?: 0}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = PartnerOrange)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (isMr) "आजची कमाई" else "Today", fontSize = 11.sp, color = PartnerTextSecondary)
                        Text("₹${String.format(Locale.US, "%.0f", state.earnings?.today ?: 0.0)}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = PartnerGreen)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(if (isMr) "एकूण" else "Total", fontSize = 11.sp, color = PartnerTextSecondary)
                        Text("₹${String.format(Locale.US, "%.0f", state.earnings?.total ?: 0.0)}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = PartnerNavy)
                    }
                }
            }
        }
    }
}

@Composable
fun IncomingDeliveryOfferOverlay(
    order: PartnerDeliveryOrder,
    isMr: Boolean,
    onAccept: (Long) -> Unit,
    onDecline: (Long, String) -> Unit
) {
    var secondsLeft by remember(order.orderId) { mutableIntStateOf(order.secondsRemaining.coerceIn(5, 30)) }
    LaunchedEffect(order.orderId) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        onDecline(order.orderId, "timeout")
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
    ) {
        // TOP-50% Floating Incoming Delivery Offer Sheet
        Surface(
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            color = Color.White,
            shadowElevation = 16.dp,
            border = BorderStroke(1.5.dp, PartnerOrange.copy(alpha = 0.6f)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.50f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(50), color = Color(0xFFFFEDD5)) {
                            Text(
                                if (isMr) "नवीन डिलिव्हरी #${order.orderNumber}" else "NEW DELIVERY #${order.orderNumber}",
                                color = PartnerOrange, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = if (secondsLeft <= 10) PartnerRed else PartnerNavy) {
                            Text("${secondsLeft}s", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                    }
                    LinearProgressIndicator(
                        progress = { secondsLeft / 30f },
                        color = if (secondsLeft <= 10) PartnerRed else PartnerOrange,
                        trackColor = Color(0xFFE2E8F0),
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("₹${String.format(Locale.US, "%.0f", order.deliveryEarnings)}", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = PartnerGreen)
                        Text("${order.itemCount} items • ${order.paymentMethod.uppercase()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PartnerBlue)
                    }
                    Text("Pickup: ${order.shopName}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Drop: ${order.deliveryAddress}", fontSize = 13.sp, color = PartnerTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onDecline(order.orderId, "declined") },
                        border = BorderStroke(1.5.dp, PartnerRed.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(if (isMr) "नाकारा" else "Decline", color = PartnerRed, fontWeight = FontWeight.ExtraBold) }
                    Button(
                        onClick = { onAccept(order.orderId) },
                        colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen),
                        modifier = Modifier.weight(1.7f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(if (isMr) "स्वीकारा" else "Accept Delivery", fontWeight = FontWeight.ExtraBold) }
                }
            }
        }
    }
}

@Composable
fun ActiveDeliveryScreen(
    order: PartnerDeliveryOrder,
    isMr: Boolean,
    onPickup: (Long) -> Unit,
    onComplete: (Long) -> Unit
) {
    val context = LocalContext.current
    val isPicked = order.orderStatus == "out_for_delivery"
    val cam = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(HINGOLI_CENTER, 14f) }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(modifier = Modifier.fillMaxSize(), cameraPositionState = cam) {
            Marker(state = MarkerState(position = HINGOLI_CENTER), title = if (isPicked) order.customerName else order.shopName)
        }
        Surface(shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), color = Color.White, shadowElevation = 10.dp, modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Column(modifier = Modifier.navigationBarsPadding().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("#${order.orderNumber} • ${order.itemCount} items", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = PartnerOrange)
                    Text("Fee ₹${String.format(Locale.US, "%.0f", order.deliveryEarnings)}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = PartnerGreen)
                }
                Text(if (isPicked) "Deliver to: ${order.customerName}" else "Pickup from: ${order.shopName}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(if (isPicked) order.deliveryAddress else order.shopAddress, fontSize = 12.5.sp, color = PartnerTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (order.customerPhone.isNotBlank()) {
                        OutlinedButton(onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+91${order.customerPhone}"))) }
                        }) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isMr) "कॉल" else "Call")
                        }
                    }
                    Button(
                        onClick = { if (isPicked) onComplete(order.orderId) else onPickup(order.orderId) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isPicked) PartnerGreen else PartnerBlue),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text(
                            if (isPicked) (if (isMr) "डिलिव्हरी पूर्ण" else "MARK DELIVERED")
                            else (if (isMr) "ऑर्डर पिकअप केली" else "MARK PICKED UP"),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeliveryHistoryScreen(state: PartnerUiState, onRefresh: () -> Unit) {
    val isMr = state.isMarathi
    Column(modifier = Modifier.fillMaxSize().background(PartnerCanvas)) {
        Surface(color = PartnerOrange, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (isMr) "मागील डिलिव्हरी" else "Past Deliveries", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White) }
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.deliveryHistory.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(14.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.padding(28.dp), contentAlignment = Alignment.Center) {
                            Text(if (isMr) "अद्याप कोणतीही डिलिव्हरी नाही." else "No deliveries yet.", color = PartnerTextSecondary)
                        }
                    }
                }
            } else {
                items(state.deliveryHistory, key = { "dh_${it.orderId}" }) { d ->
                    Surface(shape = RoundedCornerShape(14.dp), color = Color.White, border = BorderStroke(1.dp, PartnerBorder), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("#${d.orderNumber}", fontWeight = FontWeight.ExtraBold, color = PartnerOrange)
                                Text("₹${String.format(Locale.US, "%.0f", d.deliveryEarnings)} • ${d.orderStatus.uppercase()}", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = PartnerGreen)
                            }
                            Text(d.customerName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(d.deliveryAddress, fontSize = 12.sp, color = PartnerTextSecondary)
                        }
                    }
                }
            }
        }
    }
}
