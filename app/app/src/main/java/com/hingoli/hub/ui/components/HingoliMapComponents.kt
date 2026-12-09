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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.*
import com.hingoli.hub.BuildConfig
import com.hingoli.hub.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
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
            val area = listOfNotNull(addr?.subLocality, addr?.thoroughfare, addr?.featureName, addr?.locality)
                .filter { it.isNotBlank() && !it.equals("Unnamed Road", ignoreCase = true) }
                .distinct()
                .take(3)
                .joinToString(", ")
            if (area.isNotBlank()) {
                return@withContext HingoliGeoPoint(lat, lng, area, area)
            }
        } catch (_: Exception) {
        }
        // Fallback live reverse geocode via OpenStreetMap Nominatim
        try {
            val url = URL("https://nominatim.openstreetmap.org/reverse?format=json&lat=$lat&lon=$lng&zoom=17&addressdetails=1")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 3500
                setRequestProperty("User-Agent", "HingoliConnectAndroid/1.0")
            }
            if (conn.responseCode == 200) {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val addrObj = json.optJSONObject("address")
                val parts = listOfNotNull(
                    addrObj?.optString("road")?.takeIf { it.isNotBlank() },
                    addrObj?.optString("neighbourhood")?.takeIf { it.isNotBlank() },
                    addrObj?.optString("suburb")?.takeIf { it.isNotBlank() },
                    addrObj?.optString("village")?.takeIf { it.isNotBlank() },
                    addrObj?.optString("town")?.takeIf { it.isNotBlank() }
                        ?: addrObj?.optString("city")?.takeIf { it.isNotBlank() }
                ).distinct()
                val title = if (parts.isNotEmpty()) {
                    parts.take(3).joinToString(", ")
                } else {
                    json.optString("display_name").split(",").take(2).joinToString(",").trim()
                }
                if (title.isNotBlank()) {
                    return@withContext HingoliGeoPoint(lat, lng, title, title)
                }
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
            val res = geocoder.getFromLocationName("$q, Hingoli, Maharashtra, India", 5) ?: emptyList()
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

        val osmMatches = try {
            val encoded = URLEncoder.encode(q, "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?format=json&q=$encoded&countrycodes=in&viewbox=76.90,19.95,77.50,19.40&limit=6")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                setRequestProperty("User-Agent", "HingoliConnectAndroid/1.0")
            }
            if (conn.responseCode == 200) {
                val arr = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
                val out = mutableListOf<HingoliGeoPoint>()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val lat = item.optString("lat").toDoubleOrNull() ?: continue
                    val lon = item.optString("lon").toDoubleOrNull() ?: continue
                    val display = item.optString("display_name")
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .take(3)
                        .joinToString(", ")
                    if (display.isNotBlank()) {
                        out.add(HingoliGeoPoint(lat, lon, display, display))
                    }
                }
                out
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }

        (localMatches + osmMatches + geoMatches)
            .distinctBy { "${(it.lat * 1000).roundToInt()}_${(it.lng * 1000).roundToInt()}" }
            .take(8)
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
    mapTypeSatellite: Boolean = false,
    enableCenterPinSelection: Boolean = false,
    onCenterPinSettled: ((HingoliGeoPoint) -> Unit)? = null,
    onMapCoordinateTap: ((HingoliGeoPoint) -> Unit)? = null,
    onPinClick: ((HingoliMapPin) -> Unit)? = null,
    onRequestGpsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasGoogleKey = remember { BuildConfig.MAPS_API_KEY.isNotBlank() }

    LaunchedEffect(hasGoogleKey) {
        if (hasGoogleKey) {
            try {
                MapsInitializer.initialize(context.applicationContext, MapsInitializer.Renderer.LATEST) { }
            } catch (_: Exception) {
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasGoogleKey) {
                val cameraState = rememberCameraPositionState {
                    position = CameraPosition.fromLatLngZoom(LatLng(centerPoint.lat, centerPoint.lng), 15.5f)
                }
                var isProgrammaticCameraMove by remember { mutableStateOf(false) }
                var isMapLoaded by remember { mutableStateOf(false) }
                var mapWidthPx by remember { mutableIntStateOf(0) }
                var mapHeightPx by remember { mutableIntStateOf(0) }
                val density = LocalDensity.current
                val mapProperties = remember(mapTypeSatellite, hasLocationPermission) {
                    MapProperties(
                        mapType = if (mapTypeSatellite) MapType.HYBRID else MapType.NORMAL,
                        isMyLocationEnabled = hasLocationPermission
                    )
                }
                val mapUiSettings = remember {
                    MapUiSettings(
                        myLocationButtonEnabled = false,
                        zoomControlsEnabled = true,
                        zoomGesturesEnabled = true,
                        scrollGesturesEnabled = true,
                        tiltGesturesEnabled = true,
                        mapToolbarEnabled = false
                    )
                }

                LaunchedEffect(
                    pickupPoint?.lat, pickupPoint?.lng,
                    dropPoint?.lat, dropPoint?.lng,
                    centerPoint.lat, centerPoint.lng,
                    isMapLoaded, mapWidthPx, mapHeightPx
                ) {
                    isProgrammaticCameraMove = true
                    try {
                        if (pickupPoint != null && dropPoint != null) {
                            val latDiff = abs(pickupPoint.lat - dropPoint.lat)
                            val lngDiff = abs(pickupPoint.lng - dropPoint.lng)
                            if (latDiff < 0.0005 && lngDiff < 0.0005) {
                                cameraState.animate(
                                    CameraUpdateFactory.newLatLngZoom(LatLng(pickupPoint.lat, pickupPoint.lng), 15.5f)
                                )
                            } else if (isMapLoaded && mapWidthPx > 0 && mapHeightPx > 0) {
                                val bounds = LatLngBounds.Builder()
                                    .include(LatLng(pickupPoint.lat, pickupPoint.lng))
                                    .include(LatLng(dropPoint.lat, dropPoint.lng))
                                    .build()
                                val paddingPx = with(density) { 48.dp.roundToPx() }
                                    .coerceAtMost(minOf(mapWidthPx, mapHeightPx) / 3)
                                cameraState.animate(
                                    CameraUpdateFactory.newLatLngBounds(bounds, mapWidthPx, mapHeightPx, paddingPx)
                                )
                            } else {
                                val midLat = (pickupPoint.lat + dropPoint.lat) / 2.0
                                val midLng = (pickupPoint.lng + dropPoint.lng) / 2.0
                                cameraState.animate(
                                    CameraUpdateFactory.newLatLngZoom(LatLng(midLat, midLng), 13f)
                                )
                            }
                        } else {
                            val cur = cameraState.position.target
                            val dist = abs(cur.latitude - centerPoint.lat) + abs(cur.longitude - centerPoint.lng)
                            if (dist > 0.00015) {
                                cameraState.animate(
                                    CameraUpdateFactory.newLatLngZoom(
                                        LatLng(centerPoint.lat, centerPoint.lng),
                                        cameraState.position.zoom.coerceAtLeast(15.5f)
                                    )
                                )
                            }
                        }
                    } finally {
                        isProgrammaticCameraMove = false
                    }
                }

                LaunchedEffect(enableCenterPinSelection, onCenterPinSettled) {
                    if (enableCenterPinSelection && onCenterPinSettled != null) {
                        snapshotFlow { cameraState.isMoving }
                            .distinctUntilChanged()
                            .collect { moving ->
                                if (!moving && !isProgrammaticCameraMove) {
                                    val t = cameraState.position.target
                                    onCenterPinSettled(GeoPointWithFallback(t.latitude, t.longitude))
                                }
                            }
                    }
                }

                GoogleMap(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            mapWidthPx = coords.size.width
                            mapHeightPx = coords.size.height
                        },
                    cameraPositionState = cameraState,
                    properties = mapProperties,
                    uiSettings = mapUiSettings,
                    onMapLoaded = { isMapLoaded = true },
                    onMapClick = { latLng ->
                        onMapCoordinateTap?.invoke(GeoPointWithFallback(latLng.latitude, latLng.longitude))
                    }
                ) {
                    if (pickupPoint != null) {
                        Marker(
                            state = remember(pickupPoint.lat, pickupPoint.lng) {
                                MarkerState(position = LatLng(pickupPoint.lat, pickupPoint.lng))
                            },
                            title = pickupPoint.label,
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
                        )
                    }
                    if (dropPoint != null) {
                        Marker(
                            state = remember(dropPoint.lat, dropPoint.lng) {
                                MarkerState(position = LatLng(dropPoint.lat, dropPoint.lng))
                            },
                            title = dropPoint.label,
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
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
                // Interactive Pan & Zoom Satellite-Style Hingoli Real-Coordinate Map Canvas
                var viewCenterLat by remember { mutableDoubleStateOf(centerPoint.lat) }
                var viewCenterLng by remember { mutableDoubleStateOf(centerPoint.lng) }
                var zoomFactor by remember { mutableFloatStateOf(1.25f) }

                LaunchedEffect(
                    pickupPoint?.lat, pickupPoint?.lng,
                    dropPoint?.lat, dropPoint?.lng,
                    centerPoint.lat, centerPoint.lng
                ) {
                    if (pickupPoint != null && dropPoint != null) {
                        viewCenterLat = (pickupPoint.lat + dropPoint.lat) / 2.0
                        viewCenterLng = (pickupPoint.lng + dropPoint.lng) / 2.0
                        val reqLat = (abs(pickupPoint.lat - dropPoint.lat) * 1.45).coerceAtLeast(0.008)
                        val reqLng = (abs(pickupPoint.lng - dropPoint.lng) * 1.45).coerceAtLeast(0.008)
                        val zoomLat = 0.036 / reqLat
                        val zoomLng = 0.034 / reqLng
                        zoomFactor = minOf(zoomLat, zoomLng).coerceIn(0.35, 2.5).toFloat()
                    } else {
                        viewCenterLat = centerPoint.lat
                        viewCenterLng = centerPoint.lng
                        zoomFactor = 1.35f
                    }
                }

                val baseLatSpan = 0.036 / zoomFactor
                val baseLngSpan = 0.034 / zoomFactor
                val minLat = viewCenterLat - baseLatSpan / 2.0
                val maxLat = viewCenterLat + baseLatSpan / 2.0
                val minLng = viewCenterLng - baseLngSpan / 2.0
                val maxLng = viewCenterLng + baseLngSpan / 2.0

                fun project(pt: HingoliGeoPoint, w: Float, h: Float): Offset {
                    val x = ((pt.lng - minLng) / (maxLng - minLng)).toFloat() * w
                    val y = (1f - ((pt.lat - minLat) / (maxLat - minLat)).toFloat()) * h
                    return Offset(x, y)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (mapTypeSatellite) Color(0xFF13222A) else Color(0xFFEAF2F8))
                        .pointerInput(enableCenterPinSelection, baseLatSpan, baseLngSpan) {
                            detectDragGestures(
                                onDragEnd = {
                                    if (enableCenterPinSelection) {
                                        onCenterPinSettled?.invoke(resolveNearestLandmark(viewCenterLat, viewCenterLng))
                                    }
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                val dLng = -(dragAmount.x / size.width.toFloat()) * baseLngSpan
                                val dLat = (dragAmount.y / size.height.toFloat()) * baseLatSpan
                                viewCenterLat = (viewCenterLat + dLat).coerceIn(19.65, 19.78)
                                viewCenterLng = (viewCenterLng + dLng).coerceIn(77.08, 77.22)
                            }
                        }
                        .pointerInput(onMapCoordinateTap, minLat, maxLat, minLng, maxLng) {
                            detectTapGestures { tap ->
                                val fracX = (tap.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val fracY = (1f - (tap.y / size.height.toFloat())).coerceIn(0f, 1f)
                                val lat = minLat + fracY * (maxLat - minLat)
                                val lng = minLng + fracX * (maxLng - minLng)
                                onMapCoordinateTap?.invoke(resolveNearestLandmark(lat, lng))
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        if (mapTypeSatellite) {
                            // Satellite Earth & Terrain Canvas Aesthetic
                            drawRect(Color(0xFF15252B))
                            drawRect(Color(0xFF1A3428), topLeft = Offset(0f, 0f), size = androidx.compose.ui.geometry.Size(w * 0.42f, h * 0.45f))
                            drawRect(Color(0xFF1B3A2C), topLeft = Offset(w * 0.58f, h * 0.55f), size = androidx.compose.ui.geometry.Size(w * 0.42f, h * 0.45f))
                            drawLine(Color(0xFF0E4A6F), Offset(0f, h * 0.88f), Offset(w, h * 0.72f), strokeWidth = 22f)
                        } else {
                            drawRect(Color(0xFFEDF4FA))
                            drawLine(Color(0xFFBAE6FD), Offset(0f, h * 0.86f), Offset(w, h * 0.72f), strokeWidth = 18f)
                        }

                        val roadMinorColor = if (mapTypeSatellite) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.65f)
                        for (i in 1..5) {
                            drawLine(roadMinorColor, Offset(0f, h * i / 6f), Offset(w, h * i / 6f), strokeWidth = 2.5f)
                            drawLine(roadMinorColor, Offset(w * i / 6f, 0f), Offset(w * i / 6f, h), strokeWidth = 2.5f)
                        }

                        val akola = project(HINGOLI_LANDMARKS[5], w, h)
                        val chowk = project(HINGOLI_LANDMARKS[0], w, h)
                        val nanded = project(HINGOLI_LANDMARKS[6], w, h)
                        val risod = project(HINGOLI_LANDMARKS[7], w, h)
                        val station = project(HINGOLI_LANDMARKS[2], w, h)
                        val busStand = project(HINGOLI_LANDMARKS[1], w, h)

                        val mainHighwayColor = if (mapTypeSatellite) Color(0xFFF59E0B).copy(alpha = 0.85f) else Color(0xFFFDE68A)
                        val secRoadColor = if (mapTypeSatellite) Color(0xFFCBD5E1).copy(alpha = 0.65f) else Color.White
                        drawLine(mainHighwayColor, akola, chowk, strokeWidth = 10f)
                        drawLine(mainHighwayColor, chowk, nanded, strokeWidth = 10f)
                        drawLine(secRoadColor, risod, busStand, strokeWidth = 7f)
                        drawLine(secRoadColor, busStand, chowk, strokeWidth = 7f)
                        drawLine(secRoadColor, chowk, station, strokeWidth = 7f)

                        if (pickupPoint != null && dropPoint != null) {
                            val p1 = project(pickupPoint, w, h)
                            val p2 = project(dropPoint, w, h)
                            val routePath = Path().apply {
                                moveTo(p1.x, p1.y)
                                quadraticBezierTo((p1.x + p2.x) / 2f, min(p1.y, p2.y) - 18f, p2.x, p2.y)
                            }
                            drawPath(
                                path = routePath,
                                color = if (mapTypeSatellite) Color(0xFF38BDF8) else accentColor,
                                style = Stroke(width = 7f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f)))
                            )
                            drawCircle(Color.White, 13f, p1)
                            drawCircle(SuccessGreen, 9f, p1)
                            drawCircle(Color.White, 13f, p2)
                            drawCircle(ErrorRed, 9f, p2)
                        }

                        liveUserLocation?.let { gps ->
                            val gpsOff = project(gps, w, h)
                            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.28f), 24f, gpsOff)
                            drawCircle(Color.White, 10f, gpsOff)
                            drawCircle(Color(0xFF2563EB), 7f, gpsOff)
                        }

                        pins.take(14).forEach { pin ->
                            val pOff = project(pin.point, w, h)
                            drawCircle(Color.White, 9f, pOff)
                            drawCircle(accentColor, 6.5f, pOff)
                        }
                    }

                    // Dynamic Landmark Labels mapped to current pan/zoom viewport
                    listOf(
                        Triple(HINGOLI_LANDMARKS[0], "गांधी चौक", Alignment.TopStart),
                        Triple(HINGOLI_LANDMARKS[1], "बस स्टँड", Alignment.TopStart),
                        Triple(HINGOLI_LANDMARKS[2], "रेल्वे स्टेशन", Alignment.TopStart)
                    ).forEach { (pt, title, _) ->
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(
                                    x = (((pt.lng - minLng) / (maxLng - minLng)).toFloat() * 240f).coerceIn(8f, 220f).dp,
                                    y = ((1f - ((pt.lat - minLat) / (maxLat - minLat)).toFloat()) * 140f).coerceIn(10f, 155f).dp
                                )
                                .clickable {
                                    viewCenterLat = pt.lat
                                    viewCenterLng = pt.lng
                                    onMapCoordinateTap?.invoke(pt)
                                },
                            shape = RoundedCornerShape(6.dp),
                            color = if (mapTypeSatellite) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, if (mapTypeSatellite) Color.White.copy(alpha = 0.25f) else BorderLight)
                        ) {
                            Text(
                                text = title,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (mapTypeSatellite) Color.White else DarkSlate
                            )
                        }
                    }

                    // Zoom In / Out Buttons on left edge for smooth satellite zoom control
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(30.dp)
                                .clickable {
                                    zoomFactor = (zoomFactor * 1.35f).coerceAtMost(4.5f)
                                    if (enableCenterPinSelection) {
                                        onCenterPinSettled?.invoke(resolveNearestLandmark(viewCenterLat, viewCenterLng))
                                    }
                                },
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 3.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(30.dp)
                                .clickable {
                                    zoomFactor = (zoomFactor / 1.35f).coerceAtLeast(0.75f)
                                    if (enableCenterPinSelection) {
                                        onCenterPinSettled?.invoke(resolveNearestLandmark(viewCenterLat, viewCenterLng))
                                    }
                                },
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 3.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Clear hint when MAPS_API_KEY was missing at build time
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = "Offline Map (Add MAPS_API_KEY)",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            color = Color(0xFFFDE047),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Fixed Center Pin for Pan & Zoom Location Picking
            if (enableCenterPinSelection) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = (-14).dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Center Pin",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            // Pick-mode helper pill
            pickModeHint?.let { hint ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.92f)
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
                        .align(Alignment.TopEnd)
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
