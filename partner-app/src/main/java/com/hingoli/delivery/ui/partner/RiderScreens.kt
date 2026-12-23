package com.hingoli.delivery.ui.partner

import android.content.Context
import com.hingoli.core.config.HingoliConfig
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.hingoli.delivery.data.model.PartnerDeliveryOrder
import com.hingoli.delivery.data.model.PartnerPrintOrder
import com.hingoli.delivery.data.model.PartnerRequestItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

private val HINGOLI_CENTER = LatLng(HingoliConfig.HINGOLI_LAT, HingoliConfig.HINGOLI_LNG)

/**
 * Dedicated Rider Home Screen (bike_rider / auto_rider / cab_rider / tempo_driver ONLY).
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
        // Dynamic role-colored rounded Top Bar + Duty Card
        PartnerDynamicTopBar(
            title = profile?.name ?: (if (isMr) role.titleMr else role.titleEn),
            subtitle = "${if (isMr) role.titleMr else role.titleEn} • ${profile?.vehicleNumber?.ifBlank { "Hingoli" } ?: "Hingoli"}",
            accent = roleColor(role),
            isOnline = profile?.isOnline == true,
            onRefresh = onRefresh,
            bottomContent = {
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
                                    text = if (isMr) "${String.format(Locale.US, "%.1f", state.config.dispatchRadiusKm)} किमी परिसरातील राईड येतील" else "Matching rides within ${String.format(Locale.US, "%.1f", state.config.dispatchRadiusKm)} km",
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
        )

        // Live Full-Width Map
        val remoteCfgHome = com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState().value
        val ownSpriteUrl = when (profile?.roleEnum) {
            com.hingoli.delivery.data.model.PartnerRole.BIKE_RIDER -> remoteCfgHome.assets.mapBikeIconUrl
            com.hingoli.delivery.data.model.PartnerRole.CAB_RIDER -> remoteCfgHome.assets.mapCabIconUrl
            else -> remoteCfgHome.assets.mapAutoIconUrl
        }
        val ownSpriteHeightDp = when (profile?.roleEnum) {
            com.hingoli.delivery.data.model.PartnerRole.BIKE_RIDER -> remoteCfgHome.rideSettings.mapBikeHeightDp.coerceIn(28f, 64f)
            com.hingoli.delivery.data.model.PartnerRole.CAB_RIDER -> remoteCfgHome.rideSettings.mapCabHeightDp.coerceIn(28f, 68f)
            else -> remoteCfgHome.rideSettings.mapAutoHeightDp.coerceIn(28f, 64f)
        }
        val ownMarkerDensity = androidx.compose.ui.platform.LocalDensity.current.density
        var ownSpriteBmp by remember(ownSpriteUrl) { mutableStateOf<android.graphics.Bitmap?>(null) }
        LaunchedEffect(ownSpriteUrl, ownSpriteHeightDp) {
            if (ownSpriteUrl.startsWith("http")) {
                ownSpriteBmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val conn = java.net.URL(ownSpriteUrl).openConnection() as java.net.HttpURLConnection
                        conn.connectTimeout = 4000; conn.readTimeout = 4000
                        if (conn.responseCode == 200) {
                            val raw = conn.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) }
                            if (raw != null && raw.height > 0) {
                                val h = (ownSpriteHeightDp * ownMarkerDensity).toInt().coerceIn(48, 180)
                                val w = ((raw.width.toFloat() / raw.height) * h).toInt().coerceAtLeast(24)
                                android.graphics.Bitmap.createScaledBitmap(raw, w, h, true).also { if (it !== raw) raw.recycle() }
                            } else null
                        } else null
                    }.getOrNull()
                }
            }
        }
        val ownMarkerDesc = remember(ownSpriteBmp) {
            ownSpriteBmp?.let { runCatching { BitmapDescriptorFactory.fromBitmap(it) }.getOrNull() }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraState
            ) {
                Marker(
                    state = MarkerState(position = riderLatLng),
                    title = if (isMr) "तुमचे लोकेशन" else "Your Location",
                    rotation = state.lastBearing ?: 0f,
                    flat = ownMarkerDesc != null,
                    anchor = if (ownMarkerDesc != null) androidx.compose.ui.geometry.Offset(0.5f, 0.5f) else androidx.compose.ui.geometry.Offset(0.5f, 1.0f),
                    icon = ownMarkerDesc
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
                    // Server-driven Daily Target / Bonus Streak Bar
                    val tgtRides = remoteCfgHome.rapidoSettings.dailyTargetRides.coerceAtLeast(1)
                    val tgtBonus = remoteCfgHome.rapidoSettings.dailyTargetBonusInr
                    val doneToday = state.todayRides.completedRides
                    val prog = (doneToday.toFloat() / tgtRides.toFloat()).coerceIn(0f, 1f)
                    if (tgtBonus > 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = if (doneToday >= tgtRides) {
                                        if (isMr) "🎉 ₹$tgtBonus बोनस टार्गेट पूर्ण!" else "🎉 ₹$tgtBonus Daily Bonus Unlocked!"
                                    } else {
                                        if (isMr) "आजचे टार्गेट: $doneToday/$tgtRides राईड्स → ₹$tgtBonus बोनस" else "Daily Target: $doneToday/$tgtRides rides → ₹$tgtBonus bonus"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (doneToday >= tgtRides) Color(0xFF15803D) else PartnerNavy
                                )
                            }
                            LinearProgressIndicator(
                                progress = { prog },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                                color = if (doneToday >= tgtRides) PartnerGreen else PartnerAmber,
                                trackColor = Color(0xFFE2E8F0)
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
        // Responsive Top Floating Incoming Ride Offer Sheet (auto-sizes, scrolls on short phones, never clips!)
        Surface(
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            color = Color.White,
            shadowElevation = 16.dp,
            border = BorderStroke(1.5.dp, PartnerGreen.copy(alpha = 0.55f)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .wrapContentHeight()
                .heightIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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

private data class OsrmRouteInfo(
    val points: List<LatLng>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val nextStepMeters: Double,
    val nextInstructionEn: String,
    val nextInstructionMr: String,
    val maneuverModifier: String
)

private suspend fun fetchOsrmDrivingRoute(
    from: LatLng,
    to: LatLng,
    isToDrop: Boolean = true
): OsrmRouteInfo? =
    withContext(Dispatchers.IO) {
        runCatching {
            val urlStr = String.format(
                Locale.US,
                "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson&steps=true",
                from.longitude, from.latitude, to.longitude, to.latitude
            )
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "HingoliConnectPartner/2.8")
            }
            val code = conn.responseCode
            if (code != 200) {
                conn.disconnect()
                return@withContext null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val root = JSONObject(body)
            val routes = root.optJSONArray("routes") ?: return@withContext null
            if (routes.length() == 0) return@withContext null
            val route = routes.getJSONObject(0)
            val dist = route.optDouble("distance", 0.0)
            val dur = route.optDouble("duration", 0.0)
            val coords = route.getJSONObject("geometry").getJSONArray("coordinates")
            val pts = ArrayList<LatLng>(coords.length())
            for (i in 0 until coords.length()) {
                val c = coords.getJSONArray(i)
                pts.add(LatLng(c.getDouble(1), c.getDouble(0)))
            }
            var en = "Follow the highlighted route"
            var mr = "दाखवलेल्या मार्गाने जा"
            var modifier = "straight"
            var nextStepMeters = 0.0
            val legs = route.optJSONArray("legs")
            if (legs != null && legs.length() > 0) {
                val steps = legs.getJSONObject(0).optJSONArray("steps")
                if (steps != null && steps.length() > 0) {
                    nextStepMeters = steps.getJSONObject(0).optDouble("distance", 0.0)
                    val step = if (steps.length() > 1) steps.getJSONObject(1) else steps.getJSONObject(0)
                    val man = step.optJSONObject("maneuver")
                    val type = man?.optString("type", "") ?: ""
                    modifier = man?.optString("modifier", "straight") ?: "straight"
                    val roadName = step.optString("name", "").trim()
                    val onRoadEn = if (roadName.isNotEmpty()) " onto $roadName" else ""
                    val onRoadMr = if (roadName.isNotEmpty()) " ($roadName)" else ""
                    when {
                        type == "arrive" -> {
                            en = if (isToDrop) "Arriving at destination" else "Arriving at pickup"
                            mr = if (isToDrop) "डेस्टिनेशनवर पोहोचत आहात" else "पिकअप पॉईंटवर पोहोचत आहात"
                            modifier = "arrive"
                        }
                        modifier.contains("uturn") -> {
                            en = "Make a U-turn$onRoadEn"
                            mr = "यू-टर्न घ्या$onRoadMr"
                        }
                        modifier.contains("left") -> {
                            en = "Turn left$onRoadEn"
                            mr = "डावीकडे वळा$onRoadMr"
                        }
                        modifier.contains("right") -> {
                            en = "Turn right$onRoadEn"
                            mr = "उजवीकडे वळा$onRoadMr"
                        }
                        type == "roundabout" || type == "rotary" -> {
                            en = "Take the roundabout$onRoadEn"
                            mr = "चौकातून पुढे जा$onRoadMr"
                        }
                        else -> {
                            en = "Continue straight$onRoadEn"
                            mr = "सरळ पुढे जा$onRoadMr"
                        }
                    }
                }
            }
            OsrmRouteInfo(
                points = pts,
                distanceMeters = dist,
                durationSeconds = dur,
                nextStepMeters = nextStepMeters,
                nextInstructionEn = en,
                nextInstructionMr = mr,
                maneuverModifier = modifier
            )
        }.getOrNull()
    }

private fun maneuverIcon(modifier: String): ImageVector = when {
    modifier == "arrive" -> Icons.Default.LocationOn
    modifier.contains("uturn") -> Icons.Default.UTurnLeft
    modifier.contains("left") -> Icons.Default.TurnLeft
    modifier.contains("right") -> Icons.Default.TurnRight
    else -> Icons.Default.Straight
}

@Composable
private fun rememberDeviceHeadingDegrees(enabled: Boolean): Float {
    val context = LocalContext.current
    var heading by remember { mutableFloatStateOf(0f) }
    DisposableEffect(context, enabled) {
        if (!enabled) {
            return@DisposableEffect onDispose { }
        }
        val mgr = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotSensor = mgr?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (mgr == null || rotSensor == null) {
            return@DisposableEffect onDispose { }
        }
        val rotMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var lastAngle = 0f
        var initialized = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                SensorManager.getOrientation(rotMatrix, orientation)
                val deg = ((Math.toDegrees(orientation[0].toDouble()).toFloat()) + 360f) % 360f
                if (!initialized) {
                    lastAngle = deg
                    heading = deg
                    initialized = true
                } else {
                    var delta = deg - lastAngle
                    while (delta > 180f) delta -= 360f
                    while (delta < -180f) delta += 360f
                    if (kotlin.math.abs(delta) > 1.5f) {
                        lastAngle = (lastAngle + delta * 0.22f + 360f) % 360f
                        heading = lastAngle
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        mgr.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { mgr.unregisterListener(listener) }
    }
    return heading
}

private fun createNavigationArrowBitmap(colorHex: Int): BitmapDescriptor {
    val size = 104
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f
    // Soft outer halo
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 37, 99, 235)
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 46f, haloPaint)
    // White circle base
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    c.drawCircle(cx, cy, 32f, bgPaint)
    // Crisp directional arrow pointing UP (North = 0°)
    val arrowPath = Path().apply {
        moveTo(cx, cy - 23f)
        lineTo(cx + 16f, cy + 17f)
        lineTo(cx, cy + 9f)
        lineTo(cx - 16f, cy + 17f)
        close()
    }
    val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorHex
        style = Paint.Style.FILL
    }
    c.drawPath(arrowPath, arrowPaint)
    return BitmapDescriptorFactory.fromBitmap(bmp)
}

/**
 * Full-Screen Active Ride Map (replaces tabs until completed).
 * Features:
 *  - Ride Accepted spring celebration animation overlay
 *  - Live gyro/rotation-vector heading rotating both camera (3D tilted) & rider arrow marker
 *  - Real road-following OSRM driving route polyline + turn-by-turn redirect instruction banner
 *  - Stage 1 (accepted): Navigate to Pickup -> Enter customer's 4-digit PIN
 *  - Stage 2 (in_progress): Navigate to Drop -> Left-to-Right Slide to Complete Ride
 */
@Composable
fun ActiveRideMapScreen(
    ride: PartnerRequestItem,
    riderLat: Double?,
    riderLng: Double?,
    riderBearing: Float? = null,
    riderSpeedMps: Float? = null,
    pinError: String? = null,
    onClearPinError: () -> Unit = {},
    isMr: Boolean,
    onStartWithPin: (Long, String) -> Unit,
    onComplete: (Long, Double) -> Unit,
    onCancelRide: (Long, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pinInput by remember(ride.bookingId) { mutableStateOf("") }
    // Start in route-overview mode so driver immediately sees the FULL route to customer;
    // tapping the compass FAB enables 3D gyro follow navigation.
    var followGyro by remember(ride.bookingId) { mutableStateOf(false) }
    var showAcceptedAnim by remember(ride.bookingId) { mutableStateOf(ride.status == "accepted") }
    var showCancelDialog by remember(ride.bookingId) { mutableStateOf(false) }
    var lastAnimBearing by remember(ride.bookingId) { mutableFloatStateOf(-999f) }
    var lastAnimPos by remember(ride.bookingId) { mutableStateOf<LatLng?>(null) }

    val pickup = LatLng(ride.pickupLat ?: HINGOLI_CENTER.latitude, ride.pickupLng ?: HINGOLI_CENTER.longitude)
    val drop = LatLng(ride.dropLat ?: (pickup.latitude + 0.012), ride.dropLng ?: (pickup.longitude + 0.010))
    val hasDriverGps = riderLat != null && riderLng != null && riderLat != 0.0 && riderLng != 0.0
    val me = if (riderLat != null && riderLng != null && riderLat != 0.0 && riderLng != 0.0) LatLng(riderLat, riderLng) else HINGOLI_CENTER
    val isInProgress = ride.status == "in_progress"
    val target = if (isInProgress) drop else pickup
    val routeColor = if (isInProgress) Color(0xFF0F9D58) else Color(0xFF1A73E8)
    val routeOuterColor = if (isInProgress) Color(0xFF0B6B3A) else Color(0xFF1557B0)

    // Brief full-route overview during Ride Accepted animation, then auto-switch into Google-style 3D navigation!
    LaunchedEffect(ride.bookingId) {
        if (ride.status == "accepted") {
            showAcceptedAnim = true
            delay(1600L)
            showAcceptedAnim = false
            followGyro = true
        } else if (ride.status == "in_progress") {
            followGyro = true
        }
    }

    // Prefer true GPS driving bearing while moving (>= 1.0 m/s), fall back to device compass only when stationary in gyro-follow mode
    val isMoving = (riderSpeedMps ?: 0f) >= 1.0f && riderBearing != null
    val compassHeadingDeg = rememberDeviceHeadingDegrees(enabled = followGyro && !isMoving)
    val headingDeg = if (isMoving && riderBearing != null) riderBearing else compassHeadingDeg

    // Fetch real road-following OSRM route (retries cleanly if driver moves >= 150m or stage switches)
    var routeInfo by remember(ride.bookingId, isInProgress) { mutableStateOf<OsrmRouteInfo?>(null) }
    var lastRouteOrigin by remember(ride.bookingId, isInProgress) { mutableStateOf<LatLng?>(null) }
    var routeRetryTick by remember(ride.bookingId, isInProgress) { mutableIntStateOf(0) }
    LaunchedEffect(ride.bookingId, isInProgress, me.latitude, me.longitude, target.latitude, target.longitude, routeRetryTick) {
        val prev = lastRouteOrigin
        val movedMeters = if (prev != null) {
            val out = FloatArray(1)
            Location.distanceBetween(prev.latitude, prev.longitude, me.latitude, me.longitude, out)
            out[0]
        } else Float.MAX_VALUE
        if (prev == null || movedMeters >= 150f || (routeInfo == null && routeRetryTick > 0)) {
            lastRouteOrigin = me
            val fetched = fetchOsrmDrivingRoute(me, target, isToDrop = isInProgress)
            if (fetched != null) {
                routeInfo = fetched
            } else if (routeRetryTick < 2) {
                delay(2500L)
                routeRetryTick += 1
            }
        }
    }

    // Always draw a crisp route polyline immediately (OSRM road points when loaded, straight line fallback otherwise)
    val straightDistMeters = run {
        val out = FloatArray(1)
        Location.distanceBetween(me.latitude, me.longitude, target.latitude, target.longitude, out)
        out[0]
    }
    val polylinePoints = routeInfo?.points?.takeIf { it.size >= 2 }
        ?: if (straightDistMeters > 15f) listOf(me, target) else listOf(pickup, drop)
    val remainingKm = routeInfo?.let { it.distanceMeters / 1000.0 } ?: (straightDistMeters / 1000.0)
    val remainingMins = routeInfo?.let { (it.durationSeconds / 60.0).roundToInt().coerceAtLeast(1) }
        ?: (remainingKm * 3.2).roundToInt().coerceAtLeast(1)

    val midLat = (me.latitude + target.latitude) / 2.0
    val midLng = (me.longitude + target.longitude) / 2.0
    val cam = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(midLat, midLng), 14.5f)
    }

    // Fit full route (me -> target) on screen when ride opens, stage switches, or OSRM route arrives!
    LaunchedEffect(ride.bookingId, isInProgress, routeInfo?.points?.size, hasDriverGps) {
        if (!followGyro && polylinePoints.size >= 2) {
            runCatching {
                val builder = LatLngBounds.builder()
                polylinePoints.forEach { builder.include(it) }
                builder.include(me)
                builder.include(target)
                cam.animate(CameraUpdateFactory.newLatLngBounds(builder.build(), 160), durationMs = 550)
            }
        }
    }

    // Smoothly track BOTH forward movement (>= 2m) AND heading turns (>= 6°) while follow-mode is active!
    LaunchedEffect(me.latitude, me.longitude, headingDeg, followGyro, isInProgress) {
        if (followGyro) {
            val prevPos = lastAnimPos
            val movedMeters = if (prevPos != null) {
                val out = FloatArray(1)
                Location.distanceBetween(prevPos.latitude, prevPos.longitude, me.latitude, me.longitude, out)
                out[0]
            } else Float.MAX_VALUE
            var delta = headingDeg - lastAnimBearing
            while (delta > 180f) delta -= 360f
            while (delta < -180f) delta += 360f
            if (prevPos == null || movedMeters >= 2f || lastAnimBearing < -100f || kotlin.math.abs(delta) >= 6f) {
                lastAnimPos = me
                lastAnimBearing = headingDeg
                runCatching {
                    cam.animate(
                        CameraUpdateFactory.newCameraPosition(
                            CameraPosition.Builder()
                                .target(me)
                                .zoom(17.5f)
                                .bearing(headingDeg)
                                .tilt(52f)
                                .build()
                        ),
                        durationMs = if (movedMeters >= 2f) 450 else 280
                    )
                }
            }
        }
    }

    // Disable auto-follow gently if user drags the map manually
    LaunchedEffect(cam.isMoving) {
        if (cam.isMoving && cam.cameraMoveStartedReason == com.google.maps.android.compose.CameraMoveStartedReason.GESTURE) {
            followGyro = false
        }
    }

    val meMarkerState = remember { MarkerState(position = me) }
    val pickupMarkerState = remember { MarkerState(position = pickup) }
    val dropMarkerState = remember { MarkerState(position = drop) }
    LaunchedEffect(me.latitude, me.longitude) { meMarkerState.position = me }
    LaunchedEffect(pickup.latitude, pickup.longitude) { pickupMarkerState.position = pickup }
    LaunchedEffect(drop.latitude, drop.longitude) { dropMarkerState.position = drop }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cam,
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                compassEnabled = false,
                myLocationButtonEnabled = false
            )
        ) {
            val riderArrowIcon = remember(isInProgress) {
                runCatching {
                    createNavigationArrowBitmap(if (isInProgress) 0xFF16A34A.toInt() else 0xFF2563EB.toInt())
                }.getOrNull()
            }
            // Road-following dual-layer route polyline
            Polyline(points = polylinePoints, color = routeOuterColor, width = 17f, zIndex = 1f)
            Polyline(points = polylinePoints, color = routeColor, width = 11f, zIndex = 2f)

            // Rotated live rider arrow marker tracking gyro heading
            Marker(
                state = meMarkerState,
                icon = riderArrowIcon,
                rotation = headingDeg,
                flat = true,
                anchor = Offset(0.5f, 0.5f),
                title = if (isMr) "तुम्ही" else "You",
                zIndex = 4f
            )
            Marker(
                state = pickupMarkerState,
                title = if (isMr) "पिकअप: ${ride.pickupLocation ?: ""}" else "Pickup: ${ride.pickupLocation ?: ""}",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
            )
            Marker(
                state = dropMarkerState,
                title = if (isMr) "ड्रॉप: ${ride.dropLocation ?: ""}" else "Drop: ${ride.dropLocation ?: ""}",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
            )
        }

        // Top Turn-by-Turn Navigation & Redirect Instruction Banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isInProgress) Color(0xFF064E3B) else PartnerNavy,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = routeColor,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = maneuverIcon(routeInfo?.maneuverModifier ?: "straight"),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        val stepMeters = (routeInfo?.nextStepMeters ?: 0.0).roundToInt()
                        if (stepMeters >= 15) {
                            Text(
                                text = if (stepMeters >= 1000) {
                                    String.format(Locale.US, "%.1f km", stepMeters / 1000.0)
                                } else {
                                    "$stepMeters m"
                                },
                                color = Color(0xFFFDE68A),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = if (isMr) {
                                routeInfo?.nextInstructionMr ?: if (isInProgress) "ड्रॉपकडे जात आहात" else "पिकअपकडे जात आहात"
                            } else {
                                routeInfo?.nextInstructionEn ?: if (isInProgress) "Heading to Drop" else "Heading to Pickup"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = (if (isInProgress) ride.dropLocation else ride.pickupLocation) ?: "Hingoli",
                            color = Color.White.copy(0.78f),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            val uri = Uri.parse("google.navigation:q=${target.latitude},${target.longitude}&mode=d")
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.18f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(if (isMr) "मॅप" else "GMaps", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Live Distance + ETA + Stage Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = Color.White.copy(alpha = 0.14f)) {
                        Text(
                            text = "${String.format(Locale.US, "%.1f", remainingKm)} km",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = Color.White.copy(alpha = 0.14f)) {
                        Text(
                            text = "~$remainingMins min",
                            color = Color(0xFFFDE68A),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isInProgress) PartnerGreen else PartnerAmber
                    ) {
                        Text(
                            text = if (isInProgress) {
                                if (isMr) "ग्राहकासोबत प्रवास" else "TO DROP"
                            } else {
                                if (isMr) "पिकअपकडे" else "TO PICKUP"
                            },
                            color = if (isInProgress) Color.White else Color(0xFF451A03),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Google Maps-style Re-center Pill (appears immediately when user drags/pans map or views overview)
        AnimatedVisibility(
            visible = !followGyro,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 14.dp, bottom = if (isInProgress) 182.dp else 296.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.clickable {
                    followGyro = true
                    lastAnimBearing = -999f
                    scope.launch {
                        runCatching {
                            cam.animate(
                                CameraUpdateFactory.newCameraPosition(
                                    CameraPosition.Builder()
                                        .target(me)
                                        .zoom(17.0f)
                                        .bearing(headingDeg)
                                        .tilt(52f)
                                        .build()
                                ),
                                durationMs = 380
                            )
                        }
                    }
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Re-center",
                        tint = Color(0xFF1A73E8),
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = if (isMr) "मध्यभागी आणा" else "Re-center",
                        color = Color(0xFF1A73E8),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Route Overview / Toggle 3D Follow FAB on bottom-right
        FloatingActionButton(
            onClick = {
                if (followGyro) {
                    followGyro = false
                    scope.launch {
                        runCatching {
                            val builder = LatLngBounds.builder()
                            polylinePoints.forEach { builder.include(it) }
                            builder.include(me)
                            builder.include(target)
                            cam.animate(CameraUpdateFactory.newLatLngBounds(builder.build(), 160), durationMs = 450)
                        }
                    }
                } else {
                    followGyro = true
                    lastAnimBearing = -999f
                    scope.launch {
                        runCatching {
                            cam.animate(
                                CameraUpdateFactory.newCameraPosition(
                                    CameraPosition.Builder()
                                        .target(me)
                                        .zoom(17.0f)
                                        .bearing(headingDeg)
                                        .tilt(52f)
                                        .build()
                                ),
                                durationMs = 380
                            )
                        }
                    }
                }
            },
            containerColor = if (followGyro) Color(0xFF1A73E8) else Color.White,
            contentColor = if (followGyro) Color.White else Color(0xFF1A73E8),
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 14.dp, bottom = if (isInProgress) 182.dp else 296.dp)
                .size(48.dp)
        ) {
            Icon(
                imageVector = if (followGyro) Icons.Default.Route else Icons.Default.Navigation,
                contentDescription = if (followGyro) "Route Overview" else "Start Navigation",
                modifier = Modifier.size(22.dp)
            )
        }

        // Bottom Action Card (PIN in Stage 1 / Slide Left-to-Right in Stage 2)
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = Color.White,
            shadowElevation = 14.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${ride.pickupLocation ?: "Pickup"} → ${ride.dropLocation ?: "Drop"}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFDCFCE7)) {
                        Text(
                            "₹${String.format(Locale.US, "%.0f", ride.estimatedAmount)}",
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF15803D),
                            fontSize = 17.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (!isInProgress) {
                    // Server-driven "I've Arrived" button + Driver Quick-Reply chips
                    val actRemote = com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState().value.rapidoSettings
                    val actVm: PartnerViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                    var markedArrived by remember(ride.bookingId) { mutableStateOf(false) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                actVm.markRideArrived(ride.bookingId) { markedArrived = true }
                            },
                            enabled = !markedArrived,
                            colors = ButtonDefaults.buttonColors(containerColor = if (markedArrived) PartnerGreen else Color(0xFF0EA5E9)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            modifier = Modifier.fillMaxWidth().height(38.dp)
                        ) {
                            Icon(if (markedArrived) Icons.Default.CheckCircle else Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (markedArrived) {
                                    if (isMr) "पोहोचल्याची सूचना पाठवली ✓" else "Arrived — Customer Notified ✓"
                                } else {
                                    if (isMr) "मी पिकअपवर पोहोचलो" else "I've Arrived at Pickup"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (actRemote.driverQuickReplyChips.isNotEmpty() && !ride.customerPhone.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            actRemote.driverQuickReplyChips.forEach { chip ->
                                val msg = if (isMr) chip.mr.ifBlank { chip.en } else chip.en
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFFF1F5F9),
                                    border = BorderStroke(1.dp, PartnerBorder),
                                    modifier = Modifier.clickable {
                                        val digits = ride.customerPhone.filter { it.isDigit() }.takeLast(10)
                                        val url = "https://wa.me/91$digits?text=${Uri.encode(msg)}"
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                    }
                                ) {
                                    Text(
                                        text = msg,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PartnerTextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    // Customer Contact + 1-Tap Call Row
                    if (!ride.customerPhone.isNullOrBlank() || !ride.customerName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF0F9FF),
                            border = BorderStroke(1.dp, PartnerBlue.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = PartnerBlue, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text(
                                            text = ride.customerName?.takeIf { it.isNotBlank() } ?: (if (isMr) "ग्राहक" else "Customer"),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = PartnerTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!ride.customerPhone.isNullOrBlank()) {
                                            Text(ride.customerPhone, fontSize = 11.sp, color = PartnerTextSecondary)
                                        }
                                    }
                                }
                                if (!ride.customerPhone.isNullOrBlank()) {
                                    Button(
                                        onClick = {
                                            PartnerCallBus.requestCall(
                                                phone = ride.customerPhone,
                                                name = ride.customerName ?: "Customer",
                                                contextLabel = "Ride #${ride.bookingId}"
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = "Call Customer", tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isMr) "कॉल" else "Call", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    val hasPinError = !pinError.isNullOrBlank()
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 4 && it.all { c -> c.isDigit() }) {
                                pinInput = it
                                if (hasPinError) onClearPinError()
                            }
                        },
                        label = {
                            Text(if (isMr) "ग्राहकाचा 4-अंकी राईड PIN टाका" else "Enter Customer's 4-Digit Ride PIN")
                        },
                        isError = hasPinError,
                        supportingText = if (hasPinError) {
                            {
                                Text(
                                    text = pinError.orEmpty(),
                                    color = PartnerRed,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                )
                            }
                        } else null,
                        colors = OutlinedTextFieldDefaults.colors(
                            errorBorderColor = PartnerRed,
                            errorLabelColor = PartnerRed,
                            errorCursorColor = PartnerRed
                        ),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showCancelDialog = true },
                            border = BorderStroke(1.5.dp, PartnerRed.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.95f).height(52.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = PartnerRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isMr) "रद्द करा" else "Cancel", color = PartnerRed, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        }
                        Button(
                            onClick = { onStartWithPin(ride.bookingId, pinInput) },
                            enabled = pinInput.length == 4,
                            colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue),
                            modifier = Modifier.weight(1.65f).height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(if (isMr) "PIN तपासा व सुरू करा" else "START WITH PIN", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                    }
                } else {
                    SlideToCompleteRide(
                        label = if (isMr) "राईड पूर्ण करण्यासाठी उजवीकडे स्लाइड करा →" else "Slide right to complete ride →",
                        fareText = "₹${String.format(Locale.US, "%.0f", ride.estimatedAmount)}",
                        onCompleted = { onComplete(ride.bookingId, ride.estimatedAmount) }
                    )
                }
            }
        }

        // Punchy Driver Cancel Ride Modal Card
        if (showCancelDialog) {
            val remoteReasons = com.hingoli.core.config.HingoliRemoteConfigStore.current.rideCancelReasons
            val reasons = remoteReasons.mapIndexed { idx, r ->
                val icon = when (idx % 4) {
                    0 -> Icons.Default.PhoneMissed
                    1 -> Icons.Default.PersonOff
                    2 -> Icons.Default.WrongLocation
                    else -> Icons.Default.Build
                }
                Triple(r.en, r.mr.ifBlank { r.en }, icon)
            }
            var selectedReason by remember { mutableStateOf(reasons.firstOrNull()?.first ?: "Other") }

            androidx.compose.ui.window.Dialog(
                onDismissRequest = { showCancelDialog = false },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFFEE2E2),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Cancel,
                                        contentDescription = null,
                                        tint = PartnerRed,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMr) "राईड रद्द करायची का?" else "Cancel this ride?",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    color = PartnerTextPrimary
                                )
                                Text(
                                    text = if (isMr) "कृपया योग्य कारण निवडा" else "Select a reason below",
                                    fontSize = 12.sp,
                                    color = PartnerTextSecondary
                                )
                            }
                            IconButton(
                                onClick = { showCancelDialog = false },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = PartnerTextSecondary, modifier = Modifier.size(20.dp))
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            reasons.forEach { (en, mr, icon) ->
                                val active = selectedReason == en
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) Color(0xFFFEF2F2) else Color(0xFFF8FAFC),
                                    border = BorderStroke(
                                        width = if (active) 1.5.dp else 1.dp,
                                        color = if (active) PartnerRed else PartnerBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedReason = en }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (active) Color(0xFFFEE2E2) else Color(0xFFE2E8F0).copy(alpha = 0.65f),
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = if (active) PartnerRed else Color(0xFF475569),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (isMr) mr else en,
                                            color = if (active) Color(0xFF991B1B) else PartnerTextPrimary,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 13.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (active) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PartnerRed, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showCancelDialog = false },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, Color(0xFFCBD5E1)),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text(
                                    text = if (isMr) "सुरू ठेवा" else "Keep Ride",
                                    color = PartnerTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1
                                )
                            }
                            Button(
                                onClick = {
                                    showCancelDialog = false
                                    onCancelRide(ride.bookingId, selectedReason)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PartnerRed),
                                shape = RoundedCornerShape(12.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text(
                                    text = if (isMr) "रद्द करा" else "Cancel Ride",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Brief Ride Accepted Celebration Animation Overlay
        AnimatedVisibility(
            visible = showAcceptedAnim,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.85f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
            exit = fadeOut(tween(280)) + scaleOut(targetScale = 1.05f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val ringPulse = rememberInfiniteTransition(label = "acc_ring")
            val p by ringPulse.animateFloat(
                initialValue = 0.6f,
                targetValue = 1.25f,
                animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "acc_p"
            )
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF065F46),
                shadowElevation = 20.dp,
                border = BorderStroke(2.dp, Color(0xFF6EE7B7)),
                modifier = Modifier.padding(28.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 28.dp, horizontal = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(92.dp)) {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .scale(p)
                                .clip(CircleShape)
                                .background(Color(0xFF34D399).copy(alpha = 0.3f))
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF10B981),
                            shadowElevation = 8.dp,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(38.dp))
                            }
                        }
                    }
                    Text(
                        text = if (isMr) "राईड स्वीकारली!" else "Ride Accepted!",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "₹${String.format(Locale.US, "%.0f", ride.estimatedAmount)} • ${ride.pickupLocation ?: "Pickup"}",
                        color = Color(0xFFA7F3D0),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Tactile left-to-right draggable slider for completing a ride safely on arrival.
 */
@Composable
private fun SlideToCompleteRide(
    label: String,
    fareText: String,
    onCompleted: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val trackHeight = 58.dp
    val thumbSize = 50.dp
    val paddingPx = with(density) { 4.dp.toPx() }
    val thumbPx = with(density) { thumbSize.toPx() }
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val maxDragPx = (trackWidthPx - thumbPx - paddingPx * 2f).coerceAtLeast(1f)
    val offsetX = remember { Animatable(0f) }
    var completed by remember { mutableStateOf(false) }

    val progress = (offsetX.value / maxDragPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(trackHeight)
            .clip(RoundedCornerShape(50))
            .background(Color(0xFFECFDF5))
            .onSizeChanged { trackWidthPx = it.width.toFloat() },
        contentAlignment = Alignment.CenterStart
    ) {
        // Green progress fill following thumb
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction = (0.14f + progress * 0.86f).coerceIn(0f, 1f))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF059669), Color(0xFF16A34A))
                    )
                )
        )

        // Centered slider label fading out as thumb moves right
        Text(
            text = "$label  ($fareText)",
            color = if (progress > 0.45f) Color.White else Color(0xFF065F46),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = 58.dp, end = 16.dp)
                .alpha((1f - progress * 1.15f).coerceIn(0f, 1f))
        )

        // Draggable white thumb
        Surface(
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 6.dp,
            modifier = Modifier
                .padding(start = 4.dp)
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .size(thumbSize)
                .pointerInput(maxDragPx, completed) {
                    if (completed) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (offsetX.value / maxDragPx >= 0.80f && !completed) {
                                    completed = true
                                    offsetX.animateTo(maxDragPx, tween(120))
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onCompleted()
                                } else {
                                    offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch { offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (offsetX.value + dragAmount).coerceIn(0f, maxDragPx)
                            scope.launch { offsetX.snapTo(next) }
                        }
                    )
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (completed) Icons.Default.Check else Icons.Default.DoubleArrow,
                    contentDescription = null,
                    tint = Color(0xFF15803D),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

/**
 * Full-Screen Celebratory Ride Completed Animation ("राईड पूर्ण झाली!").
 */
@Composable
fun RideCompletedOverlay(
    ride: PartnerRequestItem,
    isMr: Boolean,
    onDone: () -> Unit
) {
    val popScale = remember(ride.bookingId) { Animatable(0.35f) }
    LaunchedEffect(ride.bookingId) {
        popScale.animateTo(
            1f,
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
        )
    }
    val infinite = rememberInfiniteTransition(label = "complete_rings")
    val ring1 by infinite.animateFloat(0f, 1f, infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart), label = "r1")
    val ring2 by infinite.animateFloat(0f, 1f, infiniteRepeatable(tween(2000, delayMillis = 1000, easing = LinearEasing), RepeatMode.Restart), label = "r2")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF10B981))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.size(160.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f
                    listOf(ring1, ring2).forEach { p ->
                        drawCircle(
                            color = Color.White.copy(alpha = (1f - p) * 0.35f),
                            radius = maxR * (0.45f + 0.55f * p),
                            center = c
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 18.dp,
                    modifier = Modifier.size(96.dp).scale(popScale.value)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }
            }

            Text(
                text = if (isMr) "राईड पूर्ण झाली!" else "Ride Completed!",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isMr) "उत्कृष्ट कामगिरी! कमाई तुमच्या खात्यात जमा झाली." else "Great trip! Fare has been added to today's earnings.",
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isMr) "आजची कमाई (ही राईड)" else "TRIP FARE EARNED",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = PartnerTextSecondary
                    )
                    Text(
                        text = "₹${String.format(Locale.US, "%.0f", ride.estimatedAmount)}",
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF059669)
                    )
                    ride.distanceKm?.takeIf { it > 0 }?.let { km ->
                        Surface(shape = RoundedCornerShape(50), color = Color(0xFFECFDF5)) {
                            Text(
                                text = if (isMr) "प्रवास: ${String.format(Locale.US, "%.1f", km)} किमी" else "Distance: ${String.format(Locale.US, "%.1f", km)} km",
                                color = Color(0xFF065F46),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                    ride.dropLocation?.takeIf { it.isNotBlank() }?.let { drop ->
                        Text(
                            text = drop,
                            color = PartnerTextSecondary,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onDone,
                colors = ButtonDefaults.buttonColors(containerColor = PartnerNavy),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text(
                    text = if (isMr) "होमवर परत जा" else "Back to Home",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun RiderHistoryScreen(state: PartnerUiState, onRefresh: () -> Unit) {
    val isMr = state.isMarathi
    val hist = state.rideHistory
    val role = state.profile?.roleEnum ?: state.selectedRole
    Column(modifier = Modifier.fillMaxSize().background(PartnerCanvas)) {
        PartnerDynamicTopBar(
            title = if (isMr) "मागील राईड्स" else "Past Rides",
            subtitle = if (isMr) "पूर्ण: ${hist.completedRides} • एकूण ₹${String.format(Locale.US, "%.0f", hist.todayFareTotal)}"
            else "Completed: ${hist.completedRides} • Total ₹${String.format(Locale.US, "%.0f", hist.todayFareTotal)}",
            accent = roleColor(role),
            isOnline = state.profile?.isOnline == true,
            onRefresh = onRefresh
        )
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
        PartnerDynamicTopBar(
            title = profile?.name ?: "Delivery Partner",
            subtitle = if (isMr) "डिलिव्हरी पार्टनर • हिंगोली बाजार" else "Bazaar Delivery Partner • Hingoli",
            accent = PartnerOrange,
            isOnline = profile?.isOnline == true,
            onRefresh = onRefresh,
            bottomContent = {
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
        )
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
        // Responsive Top Floating Incoming Delivery Offer Sheet (auto-sizes, scrolls on short phones!)
        Surface(
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            color = Color.White,
            shadowElevation = 16.dp,
            border = BorderStroke(1.5.dp, PartnerOrange.copy(alpha = 0.6f)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .wrapContentHeight()
                .heightIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            PartnerCallBus.requestCall(
                                phone = order.customerPhone,
                                name = order.customerName,
                                contextLabel = "Order #${order.orderNumber}"
                            )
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
        PartnerDynamicTopBar(
            title = if (isMr) "मागील डिलिव्हरी" else "Past Deliveries",
            subtitle = if (isMr) "एकूण: ${state.deliveryHistory.size} ऑर्डर्स" else "Total: ${state.deliveryHistory.size} orders",
            accent = PartnerOrange,
            isOnline = state.profile?.isOnline == true,
            onRefresh = onRefresh
        )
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

@Composable
fun DeliveryPrintOrdersScreen(
    state: PartnerUiState,
    onAccept: (Long) -> Unit,
    onDecline: (Long) -> Unit,
    onUpdateStatus: (Long, String) -> Unit,
    onRefresh: () -> Unit
) {
    val isMr = state.isMarathi
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = New Available, 1 = My Accepted
    val avail = state.availablePrintOrders
    val mine = state.myPrintOrders

    Column(modifier = Modifier.fillMaxSize().background(PartnerCanvas)) {
        PartnerDynamicTopBar(
            title = if (isMr) "झेरॉक्स व प्रिंट ऑर्डर्स" else "Xerox & Print Orders",
            subtitle = if (isMr) "नवीन: ${avail.size} • माझ्या: ${mine.size}" else "New: ${avail.size} • Mine: ${mine.size}",
            accent = Color(0xFF0B63B8),
            isOnline = state.profile?.isOnline == true,
            onRefresh = onRefresh,
            bottomContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        label = {
                            Text(
                                if (isMr) "नवीन ऑर्डर्स (${avail.size})" else "New (${avail.size})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF0B63B8),
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFFF1F5F9),
                            labelColor = PartnerTextPrimary
                        ),
                        border = null
                    )
                    FilterChip(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        label = {
                            Text(
                                if (isMr) "माझ्या ऑर्डर्स (${mine.size})" else "Accepted (${mine.size})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF0D9488),
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFFF1F5F9),
                            labelColor = PartnerTextPrimary
                        ),
                        border = null
                    )
                }
            }
        )

        val list = if (subTab == 0) avail else mine
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (list.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, PartnerBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalPrintshop,
                                contentDescription = null,
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (subTab == 0) {
                                    if (isMr) "सध्या नवीन प्रिंट ऑर्डर नाही." else "No new print orders right now."
                                } else {
                                    if (isMr) "तुम्ही अद्याप कोणतीही प्रिंट ऑर्डर स्वीकारलेली नाही." else "No accepted print orders yet."
                                },
                                color = PartnerTextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            } else {
                items(list, key = { "po_${subTab}_${it.orderId}" }) { o ->
                    PrintOrderDispatchCard(
                        order = o,
                        isMine = subTab == 1,
                        isMr = isMr,
                        onOpenFile = { url ->
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                )
                            }
                        },
                        onCall = {
                            if (o.phone.isNotBlank()) {
                                PartnerCallBus.requestCall(
                                    phone = o.phone,
                                    name = o.customerName,
                                    contextLabel = "Print #${o.orderId}"
                                )
                            }
                        },
                        onAccept = { onAccept(o.orderId) },
                        onDecline = { onDecline(o.orderId) },
                        onUpdateStatus = { next -> onUpdateStatus(o.orderId, next) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PrintOrderDispatchCard(
    order: PartnerPrintOrder,
    isMine: Boolean,
    isMr: Boolean,
    onOpenFile: (String) -> Unit,
    onCall: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onUpdateStatus: (String) -> Unit
) {
    val colorBadge = if (order.colorMode == "color") "Color" else "B&W"
    val sideLbl = if (order.sides == "double") (if (isMr) "दुहेरी बाजू" else "Double-side") else (if (isMr) "एक बाजू" else "Single-side")
    val sizeInfo = if (order.printType == "banner" && order.widthFt != null && order.heightFt != null) {
        "${order.widthFt}×${order.heightFt} ft"
    } else {
        order.sizeLabel
    }
    val statusColor = when (order.status) {
        "confirmed" -> Color(0xFF0B63B8)
        "printing" -> Color(0xFFD97706)
        "out_for_delivery" -> Color(0xFF7C3AED)
        "delivered" -> PartnerGreen
        else -> PartnerOrange
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, if (isMine) statusColor.copy(alpha = 0.4f) else PartnerBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFEFF6FF)) {
                        Text(
                            "#${order.orderId}",
                            color = Color(0xFF0B63B8),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = if (isMr) order.printTitleMr else order.printTitleEn,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = PartnerTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "₹${String.format(Locale.US, "%.0f", order.totalPrice)}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = PartnerGreen
                )
            }

            Text(
                text = listOfNotNull(
                    colorBadge,
                    sideLbl,
                    order.paperType,
                    sizeInfo,
                    "${order.pages}p × ${order.copies}",
                    order.binding.takeIf { it != "none" && it.isNotBlank() }?.let { "Binding: $it" }
                ).joinToString(" • "),
                fontSize = 11.5.sp,
                color = Color(0xFF334155),
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${order.customerName} • ${order.phone}",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PartnerTextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (order.deliveryFee > 0.0) {
                    Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFDCFCE7)) {
                        Text(
                            text = (if (isMr) "कमाई " else "Fee ") + "₹${String.format(Locale.US, "%.0f", order.deliveryFee)}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF166534),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = order.address,
                fontSize = 12.sp,
                color = PartnerTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            order.notes?.takeIf { it.isNotBlank() }?.let { note ->
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFFFBEB), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = (if (isMr) "टीप: " else "Note: ") + note,
                        fontSize = 11.sp,
                        color = Color(0xFF92400E),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            if (!order.fileUrl.isNullOrBlank()) {
                OutlinedButton(
                    onClick = { onOpenFile(order.fileUrl) },
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF0B63B8).copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = Color(0xFF0B63B8), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = (if (isMr) "फाईल पहा: " else "Open File: ") + (order.fileName ?: "Document"),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0B63B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isMine) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDecline,
                        border = BorderStroke(1.dp, PartnerRed.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(42.dp)
                    ) {
                        Text(if (isMr) "वगळा" else "Skip", color = PartnerRed, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.8f).height(42.dp)
                    ) {
                        Text(if (isMr) "ऑर्डर स्वीकारा" else "Accept Order", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onCall,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = "Call", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isMr) "कॉल" else "Call", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    when (order.status) {
                        "confirmed" -> Button(
                            onClick = { onUpdateStatus("printing") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text(if (isMr) "प्रिंटिंग सुरू करा" else "Start Printing", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        }
                        "printing" -> Button(
                            onClick = { onUpdateStatus("out_for_delivery") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text(if (isMr) "डिलिव्हरीसाठी निघालो" else "Out for Delivery", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        }
                        "out_for_delivery" -> Button(
                            onClick = { onUpdateStatus("delivered") },
                            colors = ButtonDefaults.buttonColors(containerColor = PartnerGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text(if (isMr) "डिलिव्हरी पूर्ण करा" else "Mark Delivered", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        }
                        else -> Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = statusColor.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    order.status.uppercase(),
                                    color = statusColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
