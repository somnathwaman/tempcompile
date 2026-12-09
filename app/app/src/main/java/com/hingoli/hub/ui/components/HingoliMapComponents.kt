package com.hingoli.hub.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.hingoli.hub.BuildConfig
import com.hingoli.hub.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.*

data class HingoliGeoPoint(
    val lat: Double,
    val lng: Double,
    val label: String,
    val labelMr: String = label
)

data class HingoliMapPin(
    val id: Long,
    val point: HingoliGeoPoint,
    val title: String,
    val subtitle: String = ""
)

val HINGOLI_CENTER = HingoliGeoPoint(19.7157, 77.1494, "Gandhi Chowk, Hingoli", "गांधी चौक, हिंगोली")

val HINGOLI_LANDMARKS = listOf(
    HingoliGeoPoint(19.7157, 77.1494, "Gandhi Chowk, Hingoli", "गांधी चौक, हिंगोली"),
    HingoliGeoPoint(19.7192, 77.1462, "Hingoli Bus Stand", "हिंगोली बस स्टँड"),
    HingoliGeoPoint(19.7082, 77.1525, "Hingoli Railway Station", "रेल्वे स्टेशन, हिंगोली"),
    HingoliGeoPoint(19.7235, 77.1430, "APMC Market Yard", "मार्केट यार्ड, हिंगोली"),
    HingoliGeoPoint(19.7115, 77.1518, "Civil Hospital Hingoli", "सिव्हिल हॉस्पिटल, हिंगोली"),
    HingoliGeoPoint(19.7285, 77.1420, "Akola Road / Vasmat Phata", "अकोला रोड, हिंगोली"),
    HingoliGeoPoint(19.7010, 77.1498, "Nanded Road / Paltan", "नांदेड रोड, हिंगोली"),
    HingoliGeoPoint(19.7210, 77.1355, "Risod Road / Santosh Nagar", "रिसोड रोड, हिंगोली"),
    HingoliGeoPoint(19.7128, 77.1506, "Station Road, Hingoli", "स्टेशन रोड, हिंगोली")
)

fun calculateDistanceKm(from: HingoliGeoPoint, to: HingoliGeoPoint): Double {
    val r = 6371.0
    val dLat = Math.toRadians(to.lat - from.lat)
    val dLon = Math.toRadians(to.lng - from.lng)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(from.lat)) * cos(Math.toRadians(to.lat)) * sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    val straight = r * c
    return (straight * 1.28).coerceAtLeast(0.8)
}

fun calculateAutoFare(distanceKm: Double): Double {
    val extraKm = (distanceKm - 1.5).coerceAtLeast(0.0)
    return ((30.0 + extraKm * 15.0) / 5.0).roundToInt() * 5.0
}

fun calculateCabFare(distanceKm: Double): Double {
    val extraKm = (distanceKm - 2.0).coerceAtLeast(0.0)
    return ((99.0 + extraKm * 22.0) / 5.0).roundToInt() * 5.0
}

fun calculateParcelFare(distanceKm: Double): Double {
    val extraKm = (distanceKm - 1.5).coerceAtLeast(0.0)
    return ((45.0 + extraKm * 18.0) / 5.0).roundToInt() * 5.0
}

fun resolveNearestLandmark(lat: Double, lng: Double, isMarathi: Boolean = true): HingoliGeoPoint {
    val target = HingoliGeoPoint(lat, lng, "")
    val nearest = HINGOLI_LANDMARKS.minByOrNull { calculateDistanceKm(target, it) }
    return if (nearest != null && calculateDistanceKm(target, nearest) < 0.7) {
        HingoliGeoPoint(lat, lng, nearest.label, nearest.labelMr)
    } else {
        val formatted = String.format(Locale.US, "%.4f, %.4f", lat, lng)
        HingoliGeoPoint(
            lat,
            lng,
            "Selected Point ($formatted)",
            if (isMarathi) "निवडलेले ठिकाण ($formatted)" else "Selected ($formatted)"
        )
    }
}

@Suppress("DEPRECATION")
suspend fun resolvePlaceName(context: Context, lat: Double, lng: Double, isMarathi: Boolean): HingoliGeoPoint =
    withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val results = geocoder.getFromLocation(lat, lng, 1)
            val addr = results?.firstOrNull()
            val area = listOfNotNull(addr?.subLocality, addr?.thoroughfare, addr?.locality)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(", ")
            if (area.isNotBlank()) {
                return@withContext HingoliGeoPoint(lat, lng, area, area)
            }
        } catch (_: Exception) {
        }
        resolveNearestLandmark(lat, lng, isMarathi)
    }

@Suppress("DEPRECATION")
suspend fun searchHingoliPlaces(context: Context, query: String): List<HingoliGeoPoint> =
    withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isBlank()) return@withContext HINGOLI_LANDMARKS
        val localMatches = HINGOLI_LANDMARKS.filter {
            it.label.contains(q, ignoreCase = true) || it.labelMr.contains(q, ignoreCase = true)
        }
        val geoMatches = try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val res = geocoder.getFromLocationName("$q, Hingoli, Maharashtra, India", 4) ?: emptyList()
            res.mapNotNull { addr ->
                val title = listOfNotNull(addr.featureName, addr.subLocality, addr.locality)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(", ")
                if (title.isBlank()) null else HingoliGeoPoint(addr.latitude, addr.longitude, title, title)
            }
        } catch (_: Exception) {
            emptyList()
        }
        (localMatches + geoMatches).distinctBy { "${(it.lat * 1000).roundToInt()}_${(it.lng * 1000).roundToInt()}" }
    }

fun inferListingGeoPoint(title: String, location: String?): HingoliGeoPoint {
    val text = "$title ${location.orEmpty()}".lowercase()
    return when {
        text.contains("akola") || text.contains("vasmat") -> HINGOLI_LANDMARKS[5]
        text.contains("nanded") || text.contains("paltan") -> HINGOLI_LANDMARKS[6]
        text.contains("station") || text.contains("railway") -> HINGOLI_LANDMARKS[2]
        text.contains("bus") || text.contains("stand") -> HINGOLI_LANDMARKS[1]
        text.contains("market") || text.contains("apmc") || text.contains("mandi") -> HINGOLI_LANDMARKS[3]
        text.contains("hospital") || text.contains("clinic") || text.contains("civil") -> HINGOLI_LANDMARKS[4]
        text.contains("risod") || text.contains("santosh") -> HINGOLI_LANDMARKS[7]
        else -> {
            // Deterministic micro-offset around Gandhi Chowk so business pins distribute cleanly on map
            val hash = abs(title.hashCode())
            val dLat = ((hash % 180) - 90) * 0.00011
            val dLng = (((hash / 180) % 180) - 90) * 0.00012
            HingoliGeoPoint(
                HINGOLI_CENTER.lat + dLat,
                HINGOLI_CENTER.lng + dLng,
                location ?: "Hingoli",
                location ?: "हिंगोली"
            )
        }
    }
}

class HingoliLocationTrackerState(
    val hasPermission: Boolean,
    val isTracking: Boolean,
    val currentLocation: HingoliGeoPoint?,
    val requestLocationPermission: () -> Unit
)

@SuppressLint("MissingPermission")
@Composable
fun rememberHingoliLocationTracker(
    autoStartIfGranted: Boolean = true,
    onLocationUpdated: (HingoliGeoPoint) -> Unit = {}
): HingoliLocationTrackerState {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isTracking by remember { mutableStateOf(false) }
    var currentLocation by remember { mutableStateOf<HingoliGeoPoint?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    val latestCallback by rememberUpdatedState(onLocationUpdated)

    DisposableEffect(hasPermission, autoStartIfGranted) {
        if (!hasPermission || !autoStartIfGranted) {
            isTracking = false
            return@DisposableEffect onDispose { }
        }
        val client = LocationServices.getFusedLocationProviderClient(context)
        isTracking = true

        client.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                val pt = resolveNearestLandmark(loc.latitude, loc.longitude)
                currentLocation = pt
                latestCallback(pt)
            }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3500L)
            .setMinUpdateDistanceMeters(5f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                val pt = resolveNearestLandmark(loc.latitude, loc.longitude)
                currentLocation = pt
                latestCallback(pt)
            }
        }

        client.requestLocationUpdates(request, callback, Looper.getMainLooper())

        onDispose {
            client.removeLocationUpdates(callback)
            isTracking = false
        }
    }

    return HingoliLocationTrackerState(
        hasPermission = hasPermission,
        isTracking = isTracking,
        currentLocation = currentLocation,
        requestLocationPermission = {
            launcher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    )
}

/**
 * Hingoli Map View supporting native Google Maps Compose SDK when MAPS_API_KEY is supplied,
 * plus an accurate real-coordinate Hingoli City fallback map with live GPS dot, tap selection & distance pins.
 */
@Composable
fun HingoliMapView(
    centerPoint: HingoliGeoPoint,
    pickupPoint: HingoliGeoPoint? = null,
    dropPoint: HingoliGeoPoint? = null,
    liveUserLocation: HingoliGeoPoint? = null,
    pins: List<HingoliMapPin> = emptyList(),
    hasLocationPermission: Boolean = false,
    accentColor: Color = PravasThemeColor,
    height: Dp = 190.dp,
    pickModeHint: String? = null,
    onMapCoordinateTap: ((HingoliGeoPoint) -> Unit)? = null,
    onPinClick: ((HingoliMapPin) -> Unit)? = null,
    onRequestGpsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val hasGoogleKey = remember { BuildConfig.MAPS_API_KEY.isNotBlank() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFEAF2F8),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasGoogleKey) {
                val cameraState = rememberCameraPositionState {
                    position = CameraPosition.fromLatLngZoom(LatLng(centerPoint.lat, centerPoint.lng), 14f)
                }
                LaunchedEffect(centerPoint.lat, centerPoint.lng) {
                    cameraState.animate(
                        CameraUpdateFactory.newLatLngZoom(LatLng(centerPoint.lat, centerPoint.lng), 14f)
                    )
                }
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraState,
                    properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
                    uiSettings = MapUiSettings(myLocationButtonEnabled = false, zoomControlsEnabled = false),
                    onMapClick = { latLng ->
                        onMapCoordinateTap?.invoke(GeoPointWithFallback(latLng.latitude, latLng.longitude))
                    }
                ) {
                    if (pickupPoint != null) {
                        Marker(
                            state = remember(pickupPoint.lat, pickupPoint.lng) {
                                MarkerState(position = LatLng(pickupPoint.lat, pickupPoint.lng))
                            },
                            title = pickupPoint.label
                        )
                    }
                    if (dropPoint != null) {
                        Marker(
                            state = remember(dropPoint.lat, dropPoint.lng) {
                                MarkerState(position = LatLng(dropPoint.lat, dropPoint.lng))
                            },
                            title = dropPoint.label
                        )
                    }
                    if (pickupPoint != null && dropPoint != null) {
                        Polyline(
                            points = listOf(LatLng(pickupPoint.lat, pickupPoint.lng), LatLng(dropPoint.lat, dropPoint.lng)),
                            color = accentColor,
                            width = 8f
                        )
                    }
                    pins.forEach { pin ->
                        Marker(
                            state = remember(pin.id, pin.point.lat, pin.point.lng) {
                                MarkerState(position = LatLng(pin.point.lat, pin.point.lng))
                            },
                            title = pin.title,
                            snippet = pin.subtitle,
                            onClick = {
                                onPinClick?.invoke(pin)
                                true
                            }
                        )
                    }
                }
            } else {
                // Interactive Hingoli Real-Coordinate Street Canvas (Active until MAPS_API_KEY is added)
                val minLat = 19.696
                val maxLat = 19.734
                val minLng = 77.129
                val maxLng = 77.162

                fun project(pt: HingoliGeoPoint, w: Float, h: Float): Offset {
                    val x = ((pt.lng - minLng) / (maxLng - minLng)).toFloat().coerceIn(0.04f, 0.96f) * w
                    val y = (1f - ((pt.lat - minLat) / (maxLat - minLat)).toFloat().coerceIn(0.06f, 0.94f)) * h
                    return Offset(x, y)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(onMapCoordinateTap) {
                            detectTapGestures { tap ->
                                onMapCoordinateTap?.let { callback ->
                                    val fracX = (tap.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val fracY = (1f - (tap.y / size.height.toFloat())).coerceIn(0f, 1f)
                                    val lat = minLat + fracY * (maxLat - minLat)
                                    val lng = minLng + fracX * (maxLng - minLng)
                                    callback(resolveNearestLandmark(lat, lng))
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Green park & Kayadhu water tint zones
                        drawRect(Color(0xFFEDF4FA))
                        drawLine(Color(0xFFBAE6FD), Offset(0f, h * 0.86f), Offset(w, h * 0.72f), strokeWidth = 18f)

                        // Minor street grid
                        for (i in 1..4) {
                            drawLine(Color.White.copy(alpha = 0.65f), Offset(0f, h * i / 5f), Offset(w, h * i / 5f), strokeWidth = 3f)
                            drawLine(Color.White.copy(alpha = 0.65f), Offset(w * i / 5f, 0f), Offset(w * i / 5f, h), strokeWidth = 3f)
                        }

                        // Hingoli main highways (Akola Rd <-> Nanded Rd, Risod Rd <-> Station Rd)
                        val akola = project(HINGOLI_LANDMARKS[5], w, h)
                        val chowk = project(HINGOLI_LANDMARKS[0], w, h)
                        val nanded = project(HINGOLI_LANDMARKS[6], w, h)
                        val risod = project(HINGOLI_LANDMARKS[7], w, h)
                        val station = project(HINGOLI_LANDMARKS[2], w, h)
                        val busStand = project(HINGOLI_LANDMARKS[1], w, h)

                        drawLine(Color(0xFFFDE68A), akola, chowk, strokeWidth = 11f)
                        drawLine(Color(0xFFFDE68A), chowk, nanded, strokeWidth = 11f)
                        drawLine(Color.White, risod, busStand, strokeWidth = 9f)
                        drawLine(Color.White, busStand, chowk, strokeWidth = 9f)
                        drawLine(Color.White, chowk, station, strokeWidth = 9f)

                        // Live Pickup -> Drop Route Polyline
                        if (pickupPoint != null && dropPoint != null) {
                            val p1 = project(pickupPoint, w, h)
                            val p2 = project(dropPoint, w, h)
                            val routePath = Path().apply {
                                moveTo(p1.x, p1.y)
                                quadraticBezierTo((p1.x + p2.x) / 2f, min(p1.y, p2.y) - 18f, p2.x, p2.y)
                            }
                            drawPath(
                                path = routePath,
                                color = accentColor,
                                style = Stroke(width = 7f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f)))
                            )
                            drawCircle(Color.White, 13f, p1)
                            drawCircle(SuccessGreen, 9f, p1)
                            drawCircle(Color.White, 13f, p2)
                            drawCircle(ErrorRed, 9f, p2)
                        }

                        // Real-time User GPS Blue Dot
                        liveUserLocation?.let { gps ->
                            val gpsOff = project(gps, w, h)
                            drawCircle(Color(0xFF2563EB).copy(alpha = 0.22f), 24f, gpsOff)
                            drawCircle(Color.White, 10f, gpsOff)
                            drawCircle(Color(0xFF2563EB), 7f, gpsOff)
                        }

                        // Directory / City Pins
                        pins.take(14).forEach { pin ->
                            val pOff = project(pin.point, w, h)
                            drawCircle(Color.White, 9f, pOff)
                            drawCircle(accentColor, 6.5f, pOff)
                        }
                    }

                    // Key Landmark Badges for clarity
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clickable { onMapCoordinateTap?.invoke(HINGOLI_CENTER) },
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Text("गांधी चौक", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = DarkSlate)
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, top = 8.dp)
                            .clickable { onMapCoordinateTap?.invoke(HINGOLI_LANDMARKS[1]) },
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Text("बस स्टँड", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 36.dp)
                            .clickable { onMapCoordinateTap?.invoke(HINGOLI_LANDMARKS[2]) },
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Text("रेल्वे स्टेशन", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    }
                }
            }

            // Pick-mode helper pill
            pickModeHint?.let { hint ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.TouchApp, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(hint, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Live GPS Re-Center Floating Pill
            onRequestGpsClick?.let { onGps ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clickable(onClick = onGps),
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Live GPS",
                            tint = if (hasLocationPermission) accentColor else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (liveUserLocation != null) "GPS Live" else "GPS",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

private fun GeoPointWithFallback(lat: Double, lng: Double): HingoliGeoPoint = resolveNearestLandmark(lat, lng)
