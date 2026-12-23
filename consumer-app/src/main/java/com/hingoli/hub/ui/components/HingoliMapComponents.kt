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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.JointType
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.RoundCap
import com.google.maps.android.compose.*
import com.hingoli.core.config.HingoliRemoteConfigStore
import com.hingoli.hub.BuildConfig
import com.hingoli.hub.R
import com.hingoli.hub.ui.theme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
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
    HingoliGeoPoint(19.7128, 77.1506, "Station Road, Hingoli", "स्टेशन रोड, हिंगोली"),
    HingoliGeoPoint(19.7165, 77.1458, "Jawahar Nagar, Hingoli", "जवाहर नगर, हिंगोली"),
    HingoliGeoPoint(19.7140, 77.1538, "Shastri Nagar, Hingoli", "शास्त्री नगर, हिंगोली"),
    HingoliGeoPoint(19.7185, 77.1545, "Adarsh Colony, Hingoli", "आदर्श कॉलनी, हिंगोली"),
    HingoliGeoPoint(19.7136, 77.1476, "Azad Maidan, Hingoli", "आझाद मैदान, हिंगोली"),
    HingoliGeoPoint(19.7204, 77.1505, "Collector Office, Hingoli", "जिल्हाधिकारी कार्यालय, हिंगोली"),
    HingoliGeoPoint(19.7270, 77.1585, "MIDC Area, Hingoli", "एमआयडीसी, हिंगोली")
)

data class HingoliRouteResult(
    val points: List<HingoliGeoPoint>,
    val distanceKm: Double,
    val durationMins: Int
)

fun isInsideHingoliCity(lat: Double, lng: Double): Boolean {
    val rs = com.hingoli.core.config.HingoliRemoteConfigStore.current.rideSettings
    val center = HingoliGeoPoint(rs.centerLat, rs.centerLng, "")
    return calculateDistanceKm(center, HingoliGeoPoint(lat, lng, "")) <= rs.serviceRadiusKm.coerceAtLeast(1.0)
}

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

fun calculateBikeFare(distanceKm: Double): Double =
    com.hingoli.core.config.HingoliRemoteConfigStore.current.rideSettings.fallbackFares["bike"]?.estimate(distanceKm) ?: 0.0

fun calculateAutoFare(distanceKm: Double): Double =
    com.hingoli.core.config.HingoliRemoteConfigStore.current.rideSettings.fallbackFares["auto"]?.estimate(distanceKm) ?: 0.0

fun calculateCabFare(distanceKm: Double): Double =
    com.hingoli.core.config.HingoliRemoteConfigStore.current.rideSettings.fallbackFares["cab"]?.estimate(distanceKm) ?: 0.0

fun calculateParcelFare(distanceKm: Double): Double =
    com.hingoli.core.config.HingoliRemoteConfigStore.current.rideSettings.fallbackFares["parcel"]?.estimate(distanceKm) ?: 0.0

fun activeHingoliLandmarks(): List<HingoliGeoPoint> {
    val remote = com.hingoli.core.config.HingoliRemoteConfigStore.current.landmarks
    return if (remote.isNotEmpty()) {
        remote.map { HingoliGeoPoint(it.latitude, it.longitude, it.nameEn, it.nameMr) }
    } else {
        HINGOLI_LANDMARKS
    }
}

fun resolveNearestLandmark(lat: Double, lng: Double, isMarathi: Boolean = true): HingoliGeoPoint {
    val target = HingoliGeoPoint(lat, lng, "")
    val nearest = activeHingoliLandmarks().minByOrNull { calculateDistanceKm(target, it) }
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
            val geoArea = withTimeoutOrNull(1800L) {
                val geocoder = Geocoder(context, if (isMarathi) Locale("mr", "IN") else Locale("en", "IN"))
                val results = geocoder.getFromLocation(lat, lng, 1)
                val addr = results?.firstOrNull()
                val rawParts = listOfNotNull(
                    addr?.subLocality,
                    addr?.thoroughfare,
                    addr?.featureName?.takeIf { feat ->
                        !feat.contains("+") && feat.any { ch -> ch.isLetter() }
                    },
                    addr?.locality ?: addr?.subAdminArea
                )
                    .map { it.trim() }
                    .filter { it.isNotBlank() && !it.equals("Unnamed Road", ignoreCase = true) }
                    .distinct()
                val trimmed = rawParts.take(3).toMutableList()
                if (isInsideHingoliCity(lat, lng) && trimmed.none { it.contains("Hingoli", true) || it.contains("हिंगोली") }) {
                    trimmed.add(if (isMarathi) "हिंगोली" else "Hingoli")
                }
                trimmed.take(3).joinToString(", ")
            }.orEmpty()
            if (geoArea.isNotBlank()) {
                return@withContext HingoliGeoPoint(lat, lng, geoArea, geoArea)
            }
        } catch (_: Exception) {
        }
        // Fast fallback live reverse geocode via OpenStreetMap Nominatim
        try {
            val url = URL("https://nominatim.openstreetmap.org/reverse?format=json&lat=$lat&lon=$lng&zoom=17&addressdetails=1")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 2000
                readTimeout = 2000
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
        val allLandmarks = activeHingoliLandmarks()
        val q = query.trim()
        if (q.isBlank()) return@withContext allLandmarks.take(15)

        val localMatches = allLandmarks.filter {
            it.label.contains(q, ignoreCase = true) || it.labelMr.contains(q, ignoreCase = true)
        }
        if (localMatches.size >= 5) {
            return@withContext localMatches
                .distinctBy { "${(it.lat * 10000).roundToInt()}_${(it.lng * 10000).roundToInt()}_${it.labelMr}" }
                .take(10)
        }

        val (geoMatches, osmMatches) = coroutineScope {
            val geoJob = async {
                withTimeoutOrNull(1800L) {
                    try {
                        val geocoder = Geocoder(context, Locale.getDefault())
                        val res = geocoder.getFromLocationName("$q, Hingoli, Maharashtra, India", 5) ?: emptyList()
                        res.filter { isInsideHingoliCity(it.latitude, it.longitude) }.mapNotNull { addr ->
                            val title = listOfNotNull(addr.featureName, addr.subLocality, addr.locality)
                                .filter { it.isNotBlank() }
                                .distinct()
                                .joinToString(", ")
                            if (title.isBlank()) null else HingoliGeoPoint(addr.latitude, addr.longitude, title, title)
                        }
                    } catch (_: Exception) {
                        emptyList()
                    }
                }.orEmpty()
            }
            val osmJob = async {
                withTimeoutOrNull(2000L) {
                    try {
                        val cityQuery = if (q.contains("hingoli", ignoreCase = true) || q.contains("हिंगोली")) q else "$q, Hingoli"
                        val encoded = URLEncoder.encode(cityQuery, "UTF-8")
                        val url = URL("https://nominatim.openstreetmap.org/search?format=json&q=$encoded&countrycodes=in&bounded=1&viewbox=77.08,19.77,77.22,19.66&limit=5")
                        val conn = (url.openConnection() as HttpURLConnection).apply {
                            connectTimeout = 1800
                            readTimeout = 1800
                            setRequestProperty("User-Agent", "HingoliConnectAndroid/1.0")
                        }
                        if (conn.responseCode == 200) {
                            val arr = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
                            val out = mutableListOf<HingoliGeoPoint>()
                            for (i in 0 until arr.length()) {
                                val item = arr.optJSONObject(i) ?: continue
                                val lat = item.optString("lat").toDoubleOrNull() ?: continue
                                val lon = item.optString("lon").toDoubleOrNull() ?: continue
                                if (!isInsideHingoliCity(lat, lon)) continue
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
                }.orEmpty()
            }
            geoJob.await() to osmJob.await()
        }

        (localMatches + osmMatches + geoMatches)
            .filter { isInsideHingoliCity(it.lat, it.lng) }
            .distinctBy { "${(it.lat * 1000).roundToInt()}_${(it.lng * 1000).roundToInt()}" }
            .take(10)
    }

suspend fun fetchRoadRoute(
    pickup: HingoliGeoPoint,
    drop: HingoliGeoPoint
): HingoliRouteResult = withContext(Dispatchers.IO) {
    // Primary: Google Routes API (New) strictly configured for Four-Wheeler (DRIVE) roads ONLY (never two-wheeler shortcuts)
    if (BuildConfig.MAPS_API_KEY.isNotBlank()) {
        try {
            val url = URL("https://routes.googleapis.com/directions/v2:computeRoutes")
            val bodyJson = JSONObject().apply {
                put(
                    "origin",
                    JSONObject().put(
                        "location",
                        JSONObject().put(
                            "latLng",
                            JSONObject().put("latitude", pickup.lat).put("longitude", pickup.lng)
                        )
                    )
                )
                put(
                    "destination",
                    JSONObject().put(
                        "location",
                        JSONObject().put(
                            "latLng",
                            JSONObject().put("latitude", drop.lat).put("longitude", drop.lng)
                        )
                    )
                )
                put("travelMode", "DRIVE")
                put("routingPreference", "TRAFFIC_AWARE")
            }.toString()
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("X-Goog-Api-Key", BuildConfig.MAPS_API_KEY)
                setRequestProperty(
                    "X-Goog-FieldMask",
                    "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline"
                )
            }
            conn.outputStream.use { it.write(bodyJson.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode == 200) {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val routeObj = json.optJSONArray("routes")?.optJSONObject(0)
                val encoded = routeObj?.optJSONObject("polyline")?.optString("encodedPolyline").orEmpty()
                if (encoded.isNotBlank()) {
                    val decoded = decodeGooglePolyline(encoded)
                    if (decoded.size >= 2) {
                        val distMeters = routeObj?.optDouble("distanceMeters", 0.0) ?: 0.0
                        val distKm = if (distMeters > 50.0) distMeters / 1000.0 else calculateDistanceKm(pickup, drop)
                        val durStr = routeObj?.optString("duration").orEmpty().removeSuffix("s")
                        val durSecs = durStr.toDoubleOrNull() ?: (distKm * 204.0)
                        val mins = (durSecs / 60.0).roundToInt().coerceIn(3, 90)
                        return@withContext HingoliRouteResult(
                            points = decoded,
                            distanceKm = distKm,
                            durationMins = mins
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    // Secondary Fallback: OSRM driving car profile (exact road geometry only, no straight off-road skips)
    try {
        val url = URL(
            "https://router.project-osrm.org/route/v1/driving/" +
                "${pickup.lng},${pickup.lat};${drop.lng},${drop.lat}" +
                "?overview=full&geometries=geojson"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 4500
            readTimeout = 4500
            setRequestProperty("User-Agent", "HingoliConnectAndroid/1.0")
        }
        if (conn.responseCode == 200) {
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val routeObj = json.optJSONArray("routes")?.optJSONObject(0)
            val coords = routeObj?.optJSONObject("geometry")?.optJSONArray("coordinates")
            if (coords != null && coords.length() >= 2) {
                val pts = mutableListOf<HingoliGeoPoint>()
                for (i in 0 until coords.length()) {
                    val pair = coords.optJSONArray(i) ?: continue
                    val lon = pair.optDouble(0, Double.NaN)
                    val lat = pair.optDouble(1, Double.NaN)
                    if (!lat.isNaN() && !lon.isNaN()) {
                        pts.add(HingoliGeoPoint(lat, lon, ""))
                    }
                }
                if (pts.size >= 2) {
                    val distKm = (routeObj.optDouble("distance", 0.0) / 1000.0)
                        .takeIf { it > 0.05 } ?: calculateDistanceKm(pickup, drop)
                    val mins = (routeObj.optDouble("duration", 0.0) / 60.0)
                        .roundToInt()
                        .coerceIn(3, 90)
                    return@withContext HingoliRouteResult(
                        points = pts,
                        distanceKm = distKm,
                        durationMins = mins
                    )
                }
            }
        }
    } catch (_: Exception) {
    }

    val fallbackDist = calculateDistanceKm(pickup, drop)
    HingoliRouteResult(
        points = listOf(pickup, drop),
        distanceKm = fallbackDist,
        durationMins = (fallbackDist * 3.4).roundToInt().coerceIn(4, 45)
    )
}

private fun decodeGooglePolyline(encoded: String): List<HingoliGeoPoint> {
    val poly = mutableListOf<HingoliGeoPoint>()
    var index = 0
    val len = encoded.length
    var lat = 0
    var lng = 0
    while (index < len) {
        var b: Int
        var shift = 0
        var result = 0
        do {
            b = encoded[index++].code - 63
            result = result or ((b and 0x1f) shl shift)
            shift += 5
        } while (b >= 0x20 && index < len)
        val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
        lat += dlat
        shift = 0
        result = 0
        do {
            b = encoded[index++].code - 63
            result = result or ((b and 0x1f) shl shift)
            shift += 5
        } while (b >= 0x20 && index < len)
        val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
        lng += dlng
        poly.add(HingoliGeoPoint(lat / 1E5, lng / 1E5, ""))
    }
    return poly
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
    val requestLocationPermission: () -> Unit,
    val requestLocationPermissionDirect: () -> Unit = requestLocationPermission,
    val detectNow: ((HingoliGeoPoint?) -> Unit) -> Unit = {}
)

/**
 * Shared singleton holding the auto-fetched exact Hingoli city GPS location & resolved street/area name
 * so Home can pre-fetch silently in the background and Services, Bazaar, and Auto show it instantaneously.
 */
object HingoliLiveLocationStore {
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _currentLocation = MutableStateFlow<HingoliGeoPoint?>(null)
    val currentLocation: StateFlow<HingoliGeoPoint?> = _currentLocation.asStateFlow()

    @Volatile
    var hasRequestedPermissionThisSession: Boolean = false

    @Volatile
    private var lastLat: Double = Double.NaN

    @Volatile
    private var lastLng: Double = Double.NaN

    @Volatile
    private var lastMarathi: Boolean? = null

    @Volatile
    var isManualOverride: Boolean = false
        private set

    fun setManualLocation(point: HingoliGeoPoint) {
        if (!isInsideHingoliCity(point.lat, point.lng)) return
        isManualOverride = true
        _currentLocation.value = point
    }

    fun clearManualOverride() {
        isManualOverride = false
    }

    fun resolveInBackground(
        context: Context,
        lat: Double,
        lng: Double,
        isMarathi: Boolean = true,
        force: Boolean = false,
        onResolved: ((HingoliGeoPoint) -> Unit)? = null
    ) {
        if (isManualOverride && !force) {
            _currentLocation.value?.let { onResolved?.invoke(it) }
            return
        }
        if (force) isManualOverride = false
        val movedEnough = lastLat.isNaN() ||
            abs(lat - lastLat) > 0.0002 ||
            abs(lng - lastLng) > 0.0002
        val cached = _currentLocation.value
        if (!force && !movedEnough && cached != null && lastMarathi == isMarathi) {
            onResolved?.invoke(cached)
            return
        }
        lastLat = lat
        lastLng = lng
        lastMarathi = isMarathi
        val appCtx = context.applicationContext
        bgScope.launch {
            val resolved = resolvePlaceName(appCtx, lat, lng, isMarathi)
            _currentLocation.value = resolved
            withContext(Dispatchers.Main) {
                onResolved?.invoke(resolved)
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun rememberHingoliLocationTracker(
    autoStartIfGranted: Boolean = true,
    isMarathi: Boolean = true,
    continuousTracking: Boolean = false,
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
    val sharedLocation by HingoliLiveLocationStore.currentLocation.collectAsState()
    var currentLocation by remember { mutableStateOf(sharedLocation) }

    LaunchedEffect(sharedLocation) {
        if (sharedLocation != null) {
            currentLocation = sharedLocation
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    val latestCallback by rememberUpdatedState(onLocationUpdated)

    DisposableEffect(hasPermission, autoStartIfGranted, isMarathi, continuousTracking) {
        if (!hasPermission || !autoStartIfGranted) {
            isTracking = false
            return@DisposableEffect onDispose { }
        }
        val client = LocationServices.getFusedLocationProviderClient(context)
        isTracking = continuousTracking
        var bestAccuracy = Float.MAX_VALUE
        var lastSnappedLat = 0.0
        var lastSnappedLng = 0.0

        fun acceptLocationFix(loc: android.location.Location, maxAccuracyMeters: Float = 1500f): Boolean {
            if (HingoliLiveLocationStore.isManualOverride) return false
            val acc = if (loc.hasAccuracy()) loc.accuracy else 250f
            val needsInitialFix = (currentLocation == null && HingoliLiveLocationStore.currentLocation.value == null)
            if (!needsInitialFix && acc > maxAccuracyMeters) return false
            val movedEnough = lastSnappedLat == 0.0 ||
                kotlin.math.abs(loc.latitude - lastSnappedLat) > 0.00012 ||
                kotlin.math.abs(loc.longitude - lastSnappedLng) > 0.00012
            if (needsInitialFix || acc < bestAccuracy - 5f || movedEnough) {
                bestAccuracy = minOf(bestAccuracy, acc)
                lastSnappedLat = loc.latitude
                lastSnappedLng = loc.longitude
                HingoliLiveLocationStore.resolveInBackground(
                    context = context,
                    lat = loc.latitude,
                    lng = loc.longitude,
                    isMarathi = isMarathi,
                    force = movedEnough && !HingoliLiveLocationStore.isManualOverride
                ) { exactPt ->
                    currentLocation = exactPt
                    latestCallback(exactPt)
                }
                return true
            }
            return false
        }

        // Seed immediately from cached fused fix (never hang on "Detecting location...") then refine in background
        client.lastLocation.addOnSuccessListener { loc ->
            if (loc != null && (System.currentTimeMillis() - loc.time) < 3_600_000L) {
                acceptLocationFix(loc, maxAccuracyMeters = 2500f)
            } else if (currentLocation == null && sharedLocation == null && !HingoliLiveLocationStore.isManualOverride) {
                val ctsQuick = com.google.android.gms.tasks.CancellationTokenSource()
                client.getCurrentLocation(
                    com.google.android.gms.location.CurrentLocationRequest.Builder()
                        .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                        .setMaxUpdateAgeMillis(60_000L)
                        .build(),
                    ctsQuick.token
                ).addOnSuccessListener { quickLoc ->
                    if (quickLoc != null) {
                        acceptLocationFix(quickLoc, maxAccuracyMeters = 2500f)
                    }
                }
            }
        }

        // Non-map screens only need one-shot balanced fix (avoids locking GPS hardware every 1.5s indoors)
        if (!continuousTracking) {
            onDispose {
                isTracking = false
            }
        } else {
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4_000L)
                .setMinUpdateIntervalMillis(2_500L)
                .setMinUpdateDistanceMeters(10f)
                .setWaitForAccurateLocation(false)
                .build()

            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val loc = result.lastLocation ?: return
                    acceptLocationFix(loc, maxAccuracyMeters = if (currentLocation == null) 2500f else 85f)
                }
            }

            client.requestLocationUpdates(request, callback, Looper.getMainLooper())

            onDispose {
                client.removeLocationUpdates(callback)
                isTracking = false
            }
        }
    }

    var showSoftLocationRationale by remember { mutableStateOf(false) }

    if (showSoftLocationRationale) {
        LocationRationaleDialog(
            onAllow = {
                showSoftLocationRationale = false
                HingoliLiveLocationStore.hasRequestedPermissionThisSession = true
                launcher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            },
            onDismiss = {
                showSoftLocationRationale = false
                HingoliLiveLocationStore.hasRequestedPermissionThisSession = true
            }
        )
    }

    return HingoliLocationTrackerState(
        hasPermission = hasPermission,
        isTracking = isTracking,
        currentLocation = currentLocation ?: sharedLocation,
        requestLocationPermission = {
            if (!hasPermission && !HingoliLiveLocationStore.hasRequestedPermissionThisSession) {
                showSoftLocationRationale = true
            }
        },
        requestLocationPermissionDirect = {
            if (!hasPermission && !HingoliLiveLocationStore.hasRequestedPermissionThisSession) {
                HingoliLiveLocationStore.hasRequestedPermissionThisSession = true
                launcher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        },
        detectNow = { onResult ->
            if (!hasPermission) {
                if (!HingoliLiveLocationStore.hasRequestedPermissionThisSession) {
                    showSoftLocationRationale = true
                }
                onResult(null)
            } else {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val cts = com.google.android.gms.tasks.CancellationTokenSource()
                client.getCurrentLocation(
                    com.google.android.gms.location.CurrentLocationRequest.Builder()
                        .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                        .setMaxUpdateAgeMillis(30_000L)
                        .build(),
                    cts.token
                ).addOnSuccessListener { freshLoc ->
                    if (freshLoc != null && (!freshLoc.hasAccuracy() || freshLoc.accuracy <= 2500f)) {
                        HingoliLiveLocationStore.resolveInBackground(
                            context = context,
                            lat = freshLoc.latitude,
                            lng = freshLoc.longitude,
                            isMarathi = isMarathi,
                            force = true
                        ) { exactPt ->
                            currentLocation = exactPt
                            onResult(exactPt)
                        }
                    } else {
                        client.lastLocation.addOnSuccessListener { cachedLoc ->
                            if (cachedLoc != null) {
                                HingoliLiveLocationStore.resolveInBackground(
                                    context = context,
                                    lat = cachedLoc.latitude,
                                    lng = cachedLoc.longitude,
                                    isMarathi = isMarathi,
                                    force = true
                                ) { exactPt ->
                                    currentLocation = exactPt
                                    onResult(exactPt)
                                }
                            } else {
                                onResult(currentLocation ?: sharedLocation ?: HINGOLI_CENTER)
                            }
                        }.addOnFailureListener {
                            onResult(currentLocation ?: sharedLocation ?: HINGOLI_CENTER)
                        }
                    }
                }.addOnFailureListener {
                    onResult(currentLocation ?: sharedLocation ?: HINGOLI_CENTER)
                }
            }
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
    routePoints: List<HingoliGeoPoint> = emptyList(),
    captainApproachPoints: List<HingoliGeoPoint> = emptyList(),
    extraBoundsPoint: HingoliGeoPoint? = null,
    temporaryFocusPickup: Boolean = false,
    focusTrigger: Int = 0,
    liveUserLocation: HingoliGeoPoint? = null,
    pins: List<HingoliMapPin> = emptyList(),
    hasLocationPermission: Boolean = false,
    accentColor: Color = PravasThemeColor,
    height: Dp? = 190.dp,
    cornerRadius: Dp = 16.dp,
    mapContentPadding: PaddingValues = PaddingValues(0.dp),
    centerPinColor: Color = ErrorRed,
    pickModeHint: String? = null,
    mapTypeSatellite: Boolean = false,
    enableCenterPinSelection: Boolean = false,
    showNearbyVehicles: Boolean = false,
    liveCaptains: List<NearbyMapVehicle> = emptyList(),
    onCenterPinSettled: ((HingoliGeoPoint) -> Unit)? = null,
    onMapCoordinateTap: ((HingoliGeoPoint) -> Unit)? = null,
    onPinClick: ((HingoliMapPin) -> Unit)? = null,
    onRequestGpsClick: (() -> Unit)? = null,
    onMapTouchStateChanged: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasGoogleKey = remember { BuildConfig.MAPS_API_KEY.isNotBlank() }
    var mountNativeMap by remember { mutableStateOf(false) }

    LaunchedEffect(hasGoogleKey) {
        if (hasGoogleKey) {
            try {
                MapsInitializer.initialize(context.applicationContext, MapsInitializer.Renderer.LATEST) { }
            } catch (_: Exception) {
            }
            kotlinx.coroutines.delay(32)
            mountNativeMap = true
        }
    }

    val boxShape = RoundedCornerShape(cornerRadius)
    val vehicleAnchor = pickupPoint ?: centerPoint
    val anchorCacheKey = Pair((vehicleAnchor.lat * 400).roundToInt(), (vehicleAnchor.lng * 400).roundToInt())
    var onRoadNearbyFleet by remember { mutableStateOf<List<NearbyMapVehicle>>(emptyList()) }

    LaunchedEffect(showNearbyVehicles, anchorCacheKey) {
        // Real live captains only — dummy road-loop vehicles removed
        onRoadNearbyFleet = emptyList()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (height != null) Modifier.height(height) else Modifier.fillMaxHeight())
            .then(if (cornerRadius > 0.dp) Modifier.clip(boxShape).border(1.dp, accentColor.copy(alpha = 0.28f), boxShape) else Modifier)
            .background(Color(0xFFE9EFF8))
            .then(
                if (onMapTouchStateChanged != null) {
                    Modifier.pointerInput(onMapTouchStateChanged) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                val anyPressed = event.changes.any { it.pressed }
                                onMapTouchStateChanged(anyPressed)
                            }
                        }
                    }
                } else Modifier
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasGoogleKey && mountNativeMap) {
                val rideCfg = HingoliRemoteConfigStore.state.collectAsState().value.rideSettings
                val defaultMapZoom = rideCfg.defaultZoom.coerceIn(11f, 19f)
                val focusMapZoom = rideCfg.focusZoom.coerceIn(12f, 20f)
                val cameraState = rememberCameraPositionState {
                    position = CameraPosition.fromLatLngZoom(LatLng(centerPoint.lat, centerPoint.lng), defaultMapZoom)
                }
                var isProgrammaticCameraMove by remember { mutableStateOf(false) }
                var isMapLoaded by remember { mutableStateOf(false) }
                var mapWidthPx by remember { mutableIntStateOf(0) }
                var mapHeightPx by remember { mutableIntStateOf(0) }
                val density = LocalDensity.current
                val mapProperties = remember(mapTypeSatellite, hasLocationPermission) {
                    MapProperties(
                        mapType = if (mapTypeSatellite) MapType.HYBRID else MapType.NORMAL,
                        isMyLocationEnabled = hasLocationPermission && liveUserLocation == null,
                        isTrafficEnabled = true
                    )
                }
                val mapUiSettings = remember {
                    MapUiSettings(
                        myLocationButtonEnabled = false,
                        zoomControlsEnabled = false,
                        zoomGesturesEnabled = true,
                        scrollGesturesEnabled = true,
                        tiltGesturesEnabled = true,
                        mapToolbarEnabled = false
                    )
                }

                LaunchedEffect(
                    pickupPoint?.lat, pickupPoint?.lng,
                    dropPoint?.lat, dropPoint?.lng,
                    extraBoundsPoint?.lat, extraBoundsPoint?.lng,
                    routePoints.size,
                    temporaryFocusPickup,
                    focusTrigger,
                    centerPoint.lat, centerPoint.lng,
                    isMapLoaded, mapWidthPx, mapHeightPx
                ) {
                    isProgrammaticCameraMove = true
                    try {
                        if (temporaryFocusPickup && pickupPoint != null) {
                            cameraState.animate(
                                CameraUpdateFactory.newLatLngZoom(LatLng(pickupPoint.lat, pickupPoint.lng), focusMapZoom)
                            )
                        } else if (pickupPoint != null && dropPoint != null) {
                            val allPoints = if (routePoints.size >= 2) routePoints else listOf(pickupPoint, dropPoint)
                            val latSpan = (allPoints.maxOf { it.lat } - allPoints.minOf { it.lat })
                            val lngSpan = (allPoints.maxOf { it.lng } - allPoints.minOf { it.lng })
                            if (latSpan < 0.0005 && lngSpan < 0.0005) {
                                cameraState.animate(
                                    CameraUpdateFactory.newLatLngZoom(LatLng(pickupPoint.lat, pickupPoint.lng), defaultMapZoom)
                                )
                            } else if (isMapLoaded && mapWidthPx > 0 && mapHeightPx > 0) {
                                val builder = LatLngBounds.Builder()
                                    .include(LatLng(pickupPoint.lat, pickupPoint.lng))
                                    .include(LatLng(dropPoint.lat, dropPoint.lng))
                                extraBoundsPoint?.let { ep -> builder.include(LatLng(ep.lat, ep.lng)) }
                                allPoints.forEach { pt -> builder.include(LatLng(pt.lat, pt.lng)) }
                                val bounds = builder.build()
                                val paddingPx = with(density) { 48.dp.roundToPx() }
                                    .coerceAtMost(minOf(mapWidthPx, mapHeightPx) / 3)
                                cameraState.animate(
                                    CameraUpdateFactory.newLatLngBounds(bounds, mapWidthPx, mapHeightPx, paddingPx)
                                )
                            } else {
                                val midLat = (pickupPoint.lat + dropPoint.lat) / 2.0
                                val midLng = (pickupPoint.lng + dropPoint.lng) / 2.0
                                cameraState.animate(
                                    CameraUpdateFactory.newLatLngZoom(LatLng(midLat, midLng), 13.5f)
                                )
                            }
                        } else {
                            val cur = cameraState.position.target
                            val dist = abs(cur.latitude - centerPoint.lat) + abs(cur.longitude - centerPoint.lng)
                            if (dist > 0.00015 || focusTrigger > 0) {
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

                var wasGestureMove by remember { mutableStateOf(false) }
                LaunchedEffect(enableCenterPinSelection, onCenterPinSettled) {
                    if (enableCenterPinSelection && onCenterPinSettled != null) {
                        snapshotFlow { cameraState.isMoving }
                            .distinctUntilChanged()
                            .collect { moving ->
                                if (moving) {
                                    wasGestureMove = (cameraState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE)
                                } else if (wasGestureMove && !isProgrammaticCameraMove) {
                                    wasGestureMove = false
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
                    contentPadding = mapContentPadding,
                    onMapLoaded = { isMapLoaded = true },
                    onMapClick = { latLng ->
                        onMapCoordinateTap?.invoke(GeoPointWithFallback(latLng.latitude, latLng.longitude))
                    }
                ) {
                    val pickupMatchesLiveGps = pickupPoint != null && liveUserLocation != null &&
                        kotlin.math.abs(pickupPoint.lat - liveUserLocation.lat) < 0.00025 &&
                        kotlin.math.abs(pickupPoint.lng - liveUserLocation.lng) < 0.00025
                    if (liveUserLocation != null && hasLocationPermission) {
                        val blueDotIcon = remember(density.density) {
                            runCatching { BitmapDescriptorFactory.fromBitmap(createGoogleBlueDotBitmap(density.density)) }.getOrNull()
                        }
                        if (blueDotIcon != null) {
                            Marker(
                                state = remember(liveUserLocation.lat, liveUserLocation.lng) {
                                    MarkerState(position = LatLng(liveUserLocation.lat, liveUserLocation.lng))
                                },
                                title = "Your Location",
                                anchor = Offset(0.5f, 0.5f),
                                flat = true,
                                zIndex = 2f,
                                icon = blueDotIcon
                            )
                        }
                    }
                    if (pickupPoint != null && (!pickupMatchesLiveGps || dropPoint != null)) {
                        val pickupPinIcon = remember(density.density) {
                            runCatching {
                                BitmapDescriptorFactory.fromBitmap(
                                    createCirclePinMarkerBitmap(android.graphics.Color.rgb(22, 163, 74), density.density)
                                )
                            }.getOrNull()
                        }
                        Marker(
                            state = remember(pickupPoint.lat, pickupPoint.lng) {
                                MarkerState(position = LatLng(pickupPoint.lat, pickupPoint.lng))
                            },
                            title = pickupPoint.label,
                            anchor = Offset(0.5f, 1.0f),
                            icon = pickupPinIcon ?: BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
                        )
                    }
                    if (dropPoint != null) {
                        val dropPinIcon = remember(density.density) {
                            runCatching {
                                BitmapDescriptorFactory.fromBitmap(
                                    createCirclePinMarkerBitmap(android.graphics.Color.rgb(220, 38, 38), density.density)
                                )
                            }.getOrNull()
                        }
                        Marker(
                            state = remember(dropPoint.lat, dropPoint.lng) {
                                MarkerState(position = LatLng(dropPoint.lat, dropPoint.lng))
                            },
                            title = dropPoint.label,
                            anchor = Offset(0.5f, 1.0f),
                            icon = dropPinIcon ?: BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                        )
                    }
                    // Show ONLY real live captains from Firebase RTDB / DB (zero dummy vehicles!)
                    val vehiclesToShow = liveCaptains
                    if (showNearbyVehicles && isMapLoaded && vehiclesToShow.isNotEmpty()) {
                        val remoteAssets = HingoliRemoteConfigStore.state.collectAsState().value.assets
                        val bikeIcon = rememberMapVehicleDescriptor(
                            context = context,
                            remoteUrl = remoteAssets.mapBikeIconUrl,
                            fallbackResId = R.drawable.ic_map_bike,
                            targetHeightDp = rideCfg.mapBikeHeightDp.coerceIn(24f, 64f),
                            density = density.density,
                            lastResortFactory = { createBikeMarkerBitmap(density.density) }
                        )
                        val autoIcon = rememberMapVehicleDescriptor(
                            context = context,
                            remoteUrl = remoteAssets.mapAutoIconUrl,
                            fallbackResId = R.drawable.ic_map_auto,
                            targetHeightDp = rideCfg.mapAutoHeightDp.coerceIn(24f, 64f),
                            density = density.density,
                            lastResortFactory = { createAutoMarkerBitmap(density.density) }
                        )
                        val cabIcon = rememberMapVehicleDescriptor(
                            context = context,
                            remoteUrl = remoteAssets.mapCabIconUrl,
                            fallbackResId = R.drawable.ic_map_cab,
                            targetHeightDp = rideCfg.mapCabHeightDp.coerceIn(24f, 68f),
                            density = density.density,
                            lastResortFactory = { createCabMarkerBitmap(density.density) }
                        )
                        val glideMs = HingoliRemoteConfigStore.state.collectAsState().value.rapidoSettings.glideDurationMs.coerceIn(300, 5000)
                        vehiclesToShow.forEach { v ->
                            key(v.id) {
                                var startLat by remember { mutableDoubleStateOf(v.point.lat) }
                                var startLng by remember { mutableDoubleStateOf(v.point.lng) }
                                var startH by remember { mutableFloatStateOf(v.headingDeg) }
                                var endLat by remember { mutableDoubleStateOf(v.point.lat) }
                                var endLng by remember { mutableDoubleStateOf(v.point.lng) }
                                var endH by remember { mutableFloatStateOf(v.headingDeg) }
                                var curHeading by remember { mutableFloatStateOf(v.headingDeg) }
                                val progress = remember { androidx.compose.animation.core.Animatable(1f) }
                                val markerState = remember {
                                    MarkerState(position = LatLng(v.point.lat, v.point.lng))
                                }
                                LaunchedEffect(v.point.lat, v.point.lng, v.headingDeg, glideMs) {
                                    val curP = progress.value.toDouble()
                                    startLat = startLat + (endLat - startLat) * curP
                                    startLng = startLng + (endLng - startLng) * curP
                                    startH = curHeading
                                    endLat = v.point.lat
                                    endLng = v.point.lng
                                    val delta = ((v.headingDeg - startH + 540f) % 360f) - 180f
                                    endH = startH + delta
                                    progress.snapTo(0f)
                                    progress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = androidx.compose.animation.core.tween(
                                            durationMillis = glideMs,
                                            easing = androidx.compose.animation.core.LinearEasing
                                        )
                                    )
                                }
                                LaunchedEffect(progress.value) {
                                    val p = progress.value.toDouble()
                                    val latNow = startLat + (endLat - startLat) * p
                                    val lngNow = startLng + (endLng - startLng) * p
                                    markerState.position = LatLng(latNow, lngNow)
                                    curHeading = startH + (endH - startH) * progress.value
                                }
                                Marker(
                                    state = markerState,
                                    title = v.label,
                                    snippet = v.etaLabel,
                                    rotation = ((curHeading % 360f) + 360f) % 360f,
                                    flat = true,
                                    anchor = Offset(0.5f, 0.5f),
                                    icon = when {
                                        v.isBike -> bikeIcon ?: BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)
                                        v.isAuto -> autoIcon ?: BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_YELLOW)
                                        else -> cabIcon ?: BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                                    }
                                )
                            }
                        }
                    }
                    if (captainApproachPoints.size >= 2) {
                        val approachLatLngs = remember(captainApproachPoints) {
                            captainApproachPoints.map { LatLng(it.lat, it.lng) }
                        }
                        Polyline(
                            points = approachLatLngs,
                            color = Color(0xFF16A34A),
                            width = 9f,
                            jointType = JointType.ROUND,
                            startCap = RoundCap(),
                            endCap = RoundCap()
                        )
                    }
                    if (pickupPoint != null && dropPoint != null) {
                        val polyLatLngs = remember(pickupPoint.lat, pickupPoint.lng, dropPoint.lat, dropPoint.lng, routePoints) {
                            if (routePoints.size >= 2) {
                                routePoints.map { LatLng(it.lat, it.lng) }
                            } else {
                                listOf(LatLng(pickupPoint.lat, pickupPoint.lng), LatLng(dropPoint.lat, dropPoint.lng))
                            }
                        }
                        Polyline(
                            points = polyLatLngs,
                            color = Color(0xFF1E1B4B),
                            width = 14f,
                            jointType = JointType.ROUND,
                            startCap = RoundCap(),
                            endCap = RoundCap()
                        )
                        Polyline(
                            points = polyLatLngs,
                            color = Color(0xFF38BDF8),
                            width = 8.5f,
                            jointType = JointType.ROUND,
                            startCap = RoundCap(),
                            endCap = RoundCap()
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
            } else if (!hasGoogleKey) {
                // Interactive Pan & Zoom Satellite-Style Hingoli Real-Coordinate Map Canvas
                var viewCenterLat by remember { mutableDoubleStateOf(centerPoint.lat) }
                var viewCenterLng by remember { mutableDoubleStateOf(centerPoint.lng) }
                var zoomFactor by remember { mutableFloatStateOf(1.25f) }

                LaunchedEffect(
                    pickupPoint?.lat, pickupPoint?.lng,
                    dropPoint?.lat, dropPoint?.lng,
                    extraBoundsPoint?.lat, extraBoundsPoint?.lng,
                    routePoints.size,
                    temporaryFocusPickup,
                    focusTrigger,
                    centerPoint.lat, centerPoint.lng
                ) {
                    if (temporaryFocusPickup && pickupPoint != null) {
                        viewCenterLat = pickupPoint.lat
                        viewCenterLng = pickupPoint.lng
                        zoomFactor = 1.65f
                    } else if (pickupPoint != null && dropPoint != null) {
                        val allPts = if (routePoints.size >= 2) routePoints else listOf(pickupPoint, dropPoint)
                        val minLt = allPts.minOf { it.lat }
                        val maxLt = allPts.maxOf { it.lat }
                        val minLg = allPts.minOf { it.lng }
                        val maxLg = allPts.maxOf { it.lng }
                        viewCenterLat = (minLt + maxLt) / 2.0
                        viewCenterLng = (minLg + maxLg) / 2.0
                        val reqLat = ((maxLt - minLt) * 1.45).coerceAtLeast(0.008)
                        val reqLng = ((maxLg - minLg) * 1.45).coerceAtLeast(0.008)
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
                    val fallbackDensity = LocalDensity.current.density
                    val fallbackRemote = HingoliRemoteConfigStore.state.collectAsState().value
                    val fallbackAssets = fallbackRemote.assets
                    val fallbackBikeBmp = rememberMapVehicleBitmap(
                        context = context,
                        remoteUrl = fallbackAssets.mapBikeIconUrl,
                        fallbackResId = R.drawable.ic_map_bike,
                        targetHeightDp = fallbackRemote.rideSettings.mapBikeHeightDp.coerceIn(24f, 64f),
                        density = fallbackDensity,
                        lastResortFactory = { createBikeMarkerBitmap(fallbackDensity) }
                    )
                    val fallbackAutoBmp = rememberMapVehicleBitmap(
                        context = context,
                        remoteUrl = fallbackAssets.mapAutoIconUrl,
                        fallbackResId = R.drawable.ic_map_auto,
                        targetHeightDp = fallbackRemote.rideSettings.mapAutoHeightDp.coerceIn(24f, 64f),
                        density = fallbackDensity,
                        lastResortFactory = { createAutoMarkerBitmap(fallbackDensity) }
                    )
                    val fallbackCabBmp = rememberMapVehicleBitmap(
                        context = context,
                        remoteUrl = fallbackAssets.mapCabIconUrl,
                        fallbackResId = R.drawable.ic_map_cab,
                        targetHeightDp = fallbackRemote.rideSettings.mapCabHeightDp.coerceIn(24f, 68f),
                        density = fallbackDensity,
                        lastResortFactory = { createCabMarkerBitmap(fallbackDensity) }
                    )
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

                        val mainHighwayColor = if (mapTypeSatellite) WarningOrange.copy(alpha = 0.85f) else Color(0xFFFDE68A)
                        val secRoadColor = if (mapTypeSatellite) DisabledButton.copy(alpha = 0.65f) else Color.White
                        drawLine(mainHighwayColor, akola, chowk, strokeWidth = 10f)
                        drawLine(mainHighwayColor, chowk, nanded, strokeWidth = 10f)
                        drawLine(secRoadColor, risod, busStand, strokeWidth = 7f)
                        drawLine(secRoadColor, busStand, chowk, strokeWidth = 7f)
                        drawLine(secRoadColor, chowk, station, strokeWidth = 7f)

                        if (pickupPoint != null && dropPoint != null) {
                            val ptsToDraw = if (routePoints.size >= 2) routePoints else listOf(pickupPoint, dropPoint)
                            val p1 = project(pickupPoint, w, h)
                            val p2 = project(dropPoint, w, h)
                            val routePath = Path().apply {
                                val first = project(ptsToDraw.first(), w, h)
                                moveTo(first.x, first.y)
                                for (i in 1 until ptsToDraw.size) {
                                    val next = project(ptsToDraw[i], w, h)
                                    lineTo(next.x, next.y)
                                }
                            }
                            drawPath(
                                path = routePath,
                                color = TextHeading,
                                style = Stroke(width = 10f)
                            )
                            drawPath(
                                path = routePath,
                                color = Color(0xFF38BDF8),
                                style = Stroke(width = 6f)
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

                        if (showNearbyVehicles && onRoadNearbyFleet.isNotEmpty()) {
                            onRoadNearbyFleet.forEach { v ->
                                val vOff = project(v.point, w, h)
                                val bmp = when {
                                    v.isBike -> fallbackBikeBmp
                                    v.isAuto -> fallbackAutoBmp
                                    else -> fallbackCabBmp
                                }
                                val nc = drawContext.canvas.nativeCanvas
                                nc.save()
                                nc.translate(vOff.x, vOff.y)
                                nc.rotate(v.headingDeg)
                                val halfW = bmp.width / 2f
                                val halfH = bmp.height / 2f
                                nc.drawBitmap(bmp, -halfW, -halfH, null)
                                nc.restore()
                            }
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

                }
            }

            // Fixed Center Pin for Pan & Zoom Location Picking (matches green/red circle pin style)
            if (enableCenterPinSelection) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(mapContentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.offset(y = (-14).dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(centerPinColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(10.dp)
                                .background(Color(0xFF0F172A))
                        )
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
                    color = accentColor.copy(alpha = 0.92f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.TouchApp, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(hint, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                            fontSize = 10.sp,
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

data class NearbyMapVehicle(
    val id: String,
    val isAuto: Boolean,
    val point: HingoliGeoPoint,
    val headingDeg: Float,
    val label: String,
    val etaLabel: String,
    val isBike: Boolean = false
)

private val nearbyVehiclesCache = java.util.concurrent.ConcurrentHashMap<Pair<Int, Int>, List<NearbyMapVehicle>>()

// Real captains only — dummy road vehicles removed

private fun computeStreetBearingDeg(from: HingoliGeoPoint, to: HingoliGeoPoint): Float {
    val dLat = to.lat - from.lat
    val dLng = (to.lng - from.lng) * cos(Math.toRadians(from.lat))
    val deg = Math.toDegrees(atan2(dLng, dLat)).toFloat()
    return ((deg + 360f) % 360f)
}

private fun sampleVehiclesAlongRoadVertices(vertices: List<HingoliGeoPoint>): List<NearbyMapVehicle> {
    if (vertices.size < 2) return emptyList()
    val picked = mutableListOf<Pair<HingoliGeoPoint, Float>>()
    for (i in 0 until vertices.lastIndex) {
        val cur = vertices[i]
        val next = vertices.drop(i + 1).firstOrNull {
            abs(it.lat - cur.lat) + abs(it.lng - cur.lng) > 0.00004
        } ?: continue
        val farEnough = picked.none { (prevPt, _) ->
            abs(prevPt.lat - cur.lat) + abs(prevPt.lng - cur.lng) < 0.00085
        }
        if (farEnough) {
            picked.add(cur to computeStreetBearingDeg(cur, next))
            if (picked.size >= 10) break
        }
    }
    return picked.mapIndexed { idx, (pt, bearing) ->
        val isAuto = idx % 2 == 0 || idx == 5
        NearbyMapVehicle(
            id = "nv_$idx",
            isAuto = isAuto,
            point = pt,
            headingDeg = bearing,
            label = if (isAuto) "Hingoli Auto #${idx + 1}" else "Hingoli Cab #${idx + 1}",
            etaLabel = "${2 + (idx % 4)} min away"
        )
    }
}

/**
 * Fetches real 4-wheeler street coordinates and street lane headings around [anchor]
 * so every Auto & Cab mascot sits strictly on drivable roads (never inside buildings or fields).
 */
private suspend fun fetchOnRoadNearbyVehicles(anchor: HingoliGeoPoint): List<NearbyMapVehicle> =
    withContext(Dispatchers.IO) {
        val key = Pair((anchor.lat * 400).roundToInt(), (anchor.lng * 400).roundToInt())
        nearbyVehiclesCache[key]?.let { return@withContext it }

        // 1. Primary: Google Routes API (DRIVE loop around anchor -> 100% 4-wheeler road centerline vertices)
        if (BuildConfig.MAPS_API_KEY.isNotBlank()) {
            try {
                val url = URL("https://routes.googleapis.com/directions/v2:computeRoutes")
                fun llObj(lat: Double, lng: Double) = JSONObject().put(
                    "location",
                    JSONObject().put("latLng", JSONObject().put("latitude", lat).put("longitude", lng))
                )
                val bodyJson = JSONObject().apply {
                    put("origin", llObj(anchor.lat + 0.0028, anchor.lng + 0.0028))
                    put(
                        "intermediates",
                        JSONArray().apply {
                            put(llObj(anchor.lat + 0.0026, anchor.lng - 0.0028))
                            put(llObj(anchor.lat - 0.0026, anchor.lng - 0.0026))
                        }
                    )
                    put("destination", llObj(anchor.lat - 0.0028, anchor.lng + 0.0026))
                    put("travelMode", "DRIVE")
                }.toString()
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 4500
                    readTimeout = 4500
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("X-Goog-Api-Key", BuildConfig.MAPS_API_KEY)
                    setRequestProperty("X-Goog-FieldMask", "routes.polyline.encodedPolyline")
                }
                conn.outputStream.use { it.write(bodyJson.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode == 200) {
                    val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    val encoded = json.optJSONArray("routes")?.optJSONObject(0)
                        ?.optJSONObject("polyline")?.optString("encodedPolyline").orEmpty()
                    if (encoded.isNotBlank()) {
                        val sampled = sampleVehiclesAlongRoadVertices(decodeGooglePolyline(encoded))
                        if (sampled.isNotEmpty()) {
                            nearbyVehiclesCache[key] = sampled
                            return@withContext sampled
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        // 2. Secondary: OSRM driving loop around anchor
        try {
            val coordsStr = "${anchor.lng + 0.0028},${anchor.lat + 0.0028};" +
                "${anchor.lng - 0.0028},${anchor.lat + 0.0026};" +
                "${anchor.lng - 0.0026},${anchor.lat - 0.0026};" +
                "${anchor.lng + 0.0026},${anchor.lat - 0.0028}"
            val url = URL("https://router.project-osrm.org/route/v1/driving/$coordsStr?overview=full&geometries=geojson")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                setRequestProperty("User-Agent", "HingoliConnectAndroid/1.0")
            }
            if (conn.responseCode == 200) {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val coords = json.optJSONArray("routes")?.optJSONObject(0)
                    ?.optJSONObject("geometry")?.optJSONArray("coordinates")
                if (coords != null && coords.length() >= 4) {
                    val pts = (0 until coords.length()).mapNotNull { idx ->
                        val pair = coords.optJSONArray(idx) ?: return@mapNotNull null
                        HingoliGeoPoint(pair.optDouble(1), pair.optDouble(0), "")
                    }
                    val sampled = sampleVehiclesAlongRoadVertices(pts)
                    if (sampled.isNotEmpty()) {
                        nearbyVehiclesCache[key] = sampled
                        return@withContext sampled
                    }
                }
            }
        } catch (_: Exception) {
        }

        emptyList()
    }

private fun createGoogleBlueDotBitmap(density: Float = 3f): android.graphics.Bitmap {
    val size = (42f * density).roundToInt().coerceAtLeast(64)
    val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    // Soft Google-style translucent blue halo
    paint.color = android.graphics.Color.argb(58, 26, 115, 232)
    canvas.drawCircle(cx, cy, size * 0.44f, paint)
    // Crisp white border ring
    paint.color = android.graphics.Color.WHITE
    canvas.drawCircle(cx, cy, size * 0.23f, paint)
    // Google Maps primary blue dot (#1A73E8)
    paint.color = android.graphics.Color.parseColor("#1A73E8")
    canvas.drawCircle(cx, cy, size * 0.17f, paint)
    return bmp
}

private fun createCirclePinMarkerBitmap(fillColor: Int, density: Float = 3f): android.graphics.Bitmap {
    val scale = (density / 3f).coerceIn(0.9f, 1.3f)
    val w = (64f * scale).roundToInt().coerceAtLeast(48)
    val h = (84f * scale).roundToInt().coerceAtLeast(62)
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    c.scale(w / 64f, h / 84f)

    // Ground shadow dot
    val shadow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 0, 0, 0)
    }
    c.drawOval(android.graphics.RectF(21f, 75f, 43f, 83f), shadow)

    // Crisp dark stem
    val stem = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(15, 23, 42)
        strokeWidth = 6f
        strokeCap = android.graphics.Paint.Cap.ROUND
    }
    c.drawLine(32f, 44f, 32f, 78f, stem)

    // Outer white ring
    val white = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    val headShadow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(45, 0, 0, 0)
    }
    c.drawCircle(32f, 29f, 23f, headShadow)
    c.drawCircle(32f, 27f, 22f, white)

    // Colored circle head (green pickup / red drop)
    val head = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
    }
    c.drawCircle(32f, 27f, 18.5f, head)

    // Inner white dot
    c.drawCircle(32f, 27f, 7f, white)

    return bmp
}

private val mapVehicleBitmapCache = java.util.concurrent.ConcurrentHashMap<String, android.graphics.Bitmap>()

private fun scaleBitmapToHeight(
    src: android.graphics.Bitmap,
    targetHeightPx: Int
): android.graphics.Bitmap {
    val safeH = targetHeightPx.coerceAtLeast(32)
    if (src.height <= 0 || src.width <= 0) return src
    if (src.height == safeH) return src
    val scaledW = ((src.width.toFloat() / src.height.toFloat()) * safeH).roundToInt().coerceAtLeast(16)
    return android.graphics.Bitmap.createScaledBitmap(src, scaledW, safeH, true)
}

private suspend fun loadMapVehicleSprite(
    context: Context,
    remoteUrl: String,
    fallbackResId: Int,
    targetHeightDp: Float,
    density: Float
): android.graphics.Bitmap? = withContext(Dispatchers.IO) {
    val targetH = (targetHeightDp * density).roundToInt().coerceIn(48, 180)
    val remoteKey = "url:$remoteUrl:$targetH"
    mapVehicleBitmapCache[remoteKey]?.let { return@withContext it }

    if (remoteUrl.startsWith("http://") || remoteUrl.startsWith("https://")) {
        val downloaded = runCatching {
            val conn = (URL(remoteUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                useCaches = true
            }
            if (conn.responseCode == 200) {
                conn.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) }
            } else {
                null
            }
        }.getOrNull()
        if (downloaded != null) {
            val scaled = scaleBitmapToHeight(downloaded, targetH)
            if (scaled !== downloaded) downloaded.recycle()
            mapVehicleBitmapCache[remoteKey] = scaled
            return@withContext scaled
        }
    }

    val localKey = "res:$fallbackResId:$targetH"
    mapVehicleBitmapCache[localKey]?.let { return@withContext it }
    runCatching {
        val decoded = android.graphics.BitmapFactory.decodeResource(context.resources, fallbackResId)
        if (decoded != null) {
            val scaled = scaleBitmapToHeight(decoded, targetH)
            if (scaled !== decoded) decoded.recycle()
            mapVehicleBitmapCache[localKey] = scaled
            scaled
        } else {
            null
        }
    }.getOrNull()
}

@Composable
private fun rememberMapVehicleBitmap(
    context: Context,
    remoteUrl: String,
    fallbackResId: Int,
    targetHeightDp: Float,
    density: Float,
    lastResortFactory: () -> android.graphics.Bitmap
): android.graphics.Bitmap {
    val targetH = remember(targetHeightDp, density) { (targetHeightDp * density).roundToInt().coerceIn(48, 180) }
    var bmp by remember(remoteUrl, fallbackResId, targetH) {
        mutableStateOf(
            mapVehicleBitmapCache["url:$remoteUrl:$targetH"]
                ?: mapVehicleBitmapCache["res:$fallbackResId:$targetH"]
                ?: runCatching {
                    android.graphics.BitmapFactory.decodeResource(context.resources, fallbackResId)?.let { decoded ->
                        scaleBitmapToHeight(decoded, targetH).also { scaled ->
                            if (scaled !== decoded) decoded.recycle()
                            mapVehicleBitmapCache["res:$fallbackResId:$targetH"] = scaled
                        }
                    }
                }.getOrNull()
                ?: lastResortFactory()
        )
    }
    LaunchedEffect(remoteUrl, fallbackResId, targetH) {
        loadMapVehicleSprite(context, remoteUrl, fallbackResId, targetHeightDp, density)?.let { loaded ->
            bmp = loaded
        }
    }
    return bmp
}

@Composable
private fun rememberMapVehicleDescriptor(
    context: Context,
    remoteUrl: String,
    fallbackResId: Int,
    targetHeightDp: Float,
    density: Float,
    lastResortFactory: () -> android.graphics.Bitmap
): com.google.android.gms.maps.model.BitmapDescriptor? {
    val bmp = rememberMapVehicleBitmap(context, remoteUrl, fallbackResId, targetHeightDp, density, lastResortFactory)
    return remember(bmp) {
        runCatching { BitmapDescriptorFactory.fromBitmap(bmp) }.getOrNull()
    }
}

private fun createBikeMarkerBitmap(density: Float = 3f): android.graphics.Bitmap {
    val scale = (density / 3f).coerceIn(0.85f, 1.25f)
    val w = (52f * scale).roundToInt().coerceAtLeast(40)
    val h = (78f * scale).roundToInt().coerceAtLeast(58)
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    c.scale(w / 52f, h / 78f)

    val shadow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(80, 0, 0, 0)
    }
    c.drawRoundRect(android.graphics.RectF(17f, 8f, 37f, 72f), 10f, 10f, shadow)

    // Front & rear tires
    val tire = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(15, 23, 42)
    }
    c.drawRoundRect(android.graphics.RectF(21f, 5f, 31f, 23f), 5f, 5f, tire)
    c.drawRoundRect(android.graphics.RectF(21f, 53f, 31f, 71f), 5f, 5f, tire)

    // Handlebar
    val bar = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(30, 41, 59)
        strokeWidth = 5f
        strokeCap = android.graphics.Paint.Cap.ROUND
    }
    c.drawLine(8f, 20f, 44f, 20f, bar)

    // Sleek bike body / tank (brand orange-amber)
    val body = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(249, 115, 22)
    }
    c.drawRoundRect(android.graphics.RectF(18f, 20f, 34f, 59f), 8f, 8f, body)

    val rim = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 2f
        color = android.graphics.Color.argb(235, 255, 255, 255)
    }
    c.drawRoundRect(android.graphics.RectF(18f, 20f, 34f, 59f), 8f, 8f, rim)

    // Rider helmet top-down circle
    val helmet = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(30, 64, 175)
    }
    c.drawCircle(26f, 37f, 8.5f, helmet)
    c.drawCircle(26f, 37f, 8.5f, rim)

    return bmp
}

private fun createAutoMarkerBitmap(density: Float = 3f): android.graphics.Bitmap {
    val scale = (density / 3f).coerceIn(0.85f, 1.25f)
    val w = (64f * scale).roundToInt().coerceAtLeast(48)
    val h = (76f * scale).roundToInt().coerceAtLeast(56)
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    c.scale(w / 64f, h / 76f)

    val shadow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(85, 0, 0, 0)
    }
    c.drawRoundRect(android.graphics.RectF(11f, 9f, 55f, 70f), 16f, 16f, shadow)

    val bodyGreen = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(21, 128, 61)
    }
    c.drawRoundRect(android.graphics.RectF(9f, 7f, 53f, 68f), 15f, 15f, bodyGreen)

    val rim = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 2f
        color = android.graphics.Color.argb(230, 255, 255, 255)
    }
    c.drawRoundRect(android.graphics.RectF(9f, 7f, 53f, 68f), 15f, 15f, rim)

    val glass = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(15, 23, 42)
    }
    c.drawRoundRect(android.graphics.RectF(16f, 12f, 46f, 22f), 5f, 5f, glass)

    val roofYellow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(250, 204, 21)
    }
    c.drawRoundRect(android.graphics.RectF(12f, 20f, 50f, 63f), 12f, 12f, roofYellow)

    return bmp
}

private fun createCabMarkerBitmap(density: Float = 3f): android.graphics.Bitmap {
    val scale = (density / 3f).coerceIn(0.85f, 1.25f)
    val w = (64f * scale).roundToInt().coerceAtLeast(48)
    val h = (82f * scale).roundToInt().coerceAtLeast(60)
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    c.scale(w / 64f, h / 82f)

    val shadow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(85, 0, 0, 0)
    }
    c.drawRoundRect(android.graphics.RectF(11f, 9f, 55f, 76f), 15f, 15f, shadow)

    val bodyWhite = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    c.drawRoundRect(android.graphics.RectF(9f, 7f, 53f, 74f), 14f, 14f, bodyWhite)

    val borderPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 2.6f
        color = android.graphics.Color.rgb(79, 70, 229)
    }
    c.drawRoundRect(android.graphics.RectF(9f, 7f, 53f, 74f), 14f, 14f, borderPaint)

    val glass = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(15, 23, 42)
    }
    c.drawRoundRect(android.graphics.RectF(14f, 20f, 48f, 36f), 5f, 5f, glass)
    c.drawRoundRect(android.graphics.RectF(15f, 49f, 47f, 60f), 4f, 4f, glass)

    return bmp
}

/**
 * Shared Hingoli-only location picker modal dialog/sheet for Services & Bazaar headers:
 * handles edge-to-edge IME keyboard padding cleanly so keyboard never overlaps the search input box,
 * shows top 3 Hingoli suggestions inline directly below input, and provides live Google Map pin adjustment.
 */
@Composable
fun HingoliLocationPickerSheet(
    isMarathi: Boolean,
    currentLocation: HingoliGeoPoint?,
    accentColor: Color = PrimaryBlue,
    locationTracker: HingoliLocationTrackerState,
    onSelectLocation: (HingoliGeoPoint) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var isDetectingGps by remember { mutableStateOf(false) }
    var isResolvingPin by remember { mutableStateOf(false) }
    var mapFocusTrigger by remember { mutableIntStateOf(0) }
    var selectedPinPoint by remember {
        mutableStateOf(
            currentLocation?.takeIf { isInsideHingoliCity(it.lat, it.lng) } ?: HINGOLI_CENTER
        )
    }
    var isPinOutsideHingoli by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf(HINGOLI_LANDMARKS.take(3)) }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            suggestions = HINGOLI_LANDMARKS.take(3)
        } else {
            val instantLocal = HINGOLI_LANDMARKS.filter {
                it.label.contains(q, ignoreCase = true) || it.labelMr.contains(q, ignoreCase = true)
            }
            if (instantLocal.isNotEmpty()) {
                suggestions = instantLocal.take(3)
            }
            delay(100)
            suggestions = searchHingoliPlaces(context, q)
                .filter { isInsideHingoliCity(it.lat, it.lng) }
                .take(3)
        }
    }

    val confirmAndClose: (HingoliGeoPoint) -> Unit = { chosen ->
        if (isInsideHingoliCity(chosen.lat, chosen.lng)) {
            selectedPinPoint = chosen
            isPinOutsideHingoli = false
            isSearchFocused = false
            focusManager.clearFocus()
            HingoliLiveLocationStore.setManualLocation(chosen)
            onSelectLocation(chosen)
            onDismiss()
        }
    }

    val hostDensity = LocalDensity.current
    val activityNavBottom = remember(context) {
        val act = (context as? android.app.Activity) ?: (context as? android.content.ContextWrapper)?.baseContext as? android.app.Activity
        val px = act?.window?.decorView?.let { dv ->
            androidx.core.view.ViewCompat.getRootWindowInsets(dv)
                ?.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
                ?.bottom ?: 0
        } ?: 0
        with(hostDensity) { px.toDp() }
    }
    val sheetNavBottom = maxOf(
        WindowInsets.navigationBars.union(WindowInsets.tappableElement.only(WindowInsetsSides.Bottom)).asPaddingValues().calculateBottomPadding(),
        activityNavBottom
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClick = onDismiss)
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 590.dp)
                    .clickable(enabled = false, onClick = {}),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = Color.White,
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = maxOf(16.dp, sheetNavBottom + 12.dp))
                ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(scrollState)
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFFD1D5DB))
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMarathi) "हिंगोली लोकेशन निवडा" else "Select Hingoli Location",
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                            Text(
                                text = if (isMarathi) "सर्च करा किंवा नकाशावर अचूक पिन सेट करा" else "Search or pin exact spot on map",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !isDetectingGps) {
                                    focusManager.clearFocus()
                                    HingoliLiveLocationStore.clearManualOverride()
                                    if (!locationTracker.hasPermission) {
                                        locationTracker.requestLocationPermission()
                                    } else {
                                        isDetectingGps = true
                                        locationTracker.detectNow { detected ->
                                            isDetectingGps = false
                                            val point = detected?.takeIf { isInsideHingoliCity(it.lat, it.lng) } ?: HINGOLI_CENTER
                                            selectedPinPoint = point
                                            isPinOutsideHingoli = false
                                            mapFocusTrigger++
                                            onSelectLocation(point)
                                            onDismiss()
                                        }
                                    }
                                },
                            shape = RoundedCornerShape(50),
                            color = accentColor.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isDetectingGps) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 2.dp,
                                        color = accentColor
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.GpsFixed,
                                        contentDescription = "GPS",
                                        tint = accentColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isMarathi) "GPS ऑटो" else "Auto GPS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Search bar + Top 3 Hingoli suggestions seamlessly attached with zero extra gap
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, if (isSearchFocused) accentColor else Color(0xFFD5DAE2))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { fs -> isSearchFocused = fs.isFocused },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        val topMatch = suggestions.firstOrNull()
                                        if (topMatch != null) {
                                            confirmAndClose(topMatch)
                                        }
                                    }
                                ),
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                },
                                placeholder = {
                                    Text(
                                        text = if (isMarathi) "हिंगोलीतील एरिया/गल्ली शोधा (उदा. गांधी चौक)..." else "Search Hingoli area (e.g. Gandhi Chowk)...",
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                )
                            )

                            if (isSearchFocused || searchQuery.isNotBlank()) {
                                HorizontalDivider(color = InputBorder)
                                if (suggestions.isEmpty() && searchQuery.isNotBlank()) {
                                    Text(
                                        text = if (isMarathi) "केवळ हिंगोली शहरातील लोकेशन उपलब्ध आहेत" else "Only Hingoli city locations are supported",
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                } else {
                                    suggestions.take(3).forEachIndexed { idx, place ->
                                        val label = if (isMarathi) place.labelMr else place.label
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    confirmAndClose(place)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.LocationOn,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = label,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (idx < suggestions.take(3).lastIndex) {
                                            HorizontalDivider(color = SurfaceMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isSearchFocused) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    isSearchFocused = false
                                    focusManager.clearFocus()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isMarathi) "नकाशा पहा" else "Show Map",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                        ) {
                            HingoliMapView(
                                centerPoint = selectedPinPoint,
                                focusTrigger = mapFocusTrigger,
                                liveUserLocation = currentLocation,
                                hasLocationPermission = locationTracker.hasPermission,
                                accentColor = accentColor,
                                height = 210.dp,
                                cornerRadius = 16.dp,
                                mapTypeSatellite = false,
                                enableCenterPinSelection = true,
                                onCenterPinSettled = { geo ->
                                    val inside = isInsideHingoliCity(geo.lat, geo.lng)
                                    isPinOutsideHingoli = !inside
                                    if (inside) {
                                        selectedPinPoint = geo
                                        isResolvingPin = true
                                        scope.launch {
                                            val resolved = resolvePlaceName(context, geo.lat, geo.lng, isMarathi)
                                            selectedPinPoint = resolved
                                            isResolvingPin = false
                                        }
                                    }
                                },
                                onMapCoordinateTap = { geo ->
                                    focusManager.clearFocus()
                                    val inside = isInsideHingoliCity(geo.lat, geo.lng)
                                    isPinOutsideHingoli = !inside
                                    if (inside) {
                                        selectedPinPoint = geo
                                        mapFocusTrigger++
                                        isResolvingPin = true
                                        scope.launch {
                                            val resolved = resolvePlaceName(context, geo.lat, geo.lng, isMarathi)
                                            selectedPinPoint = resolved
                                            isResolvingPin = false
                                        }
                                    }
                                },
                                onRequestGpsClick = {
                                    focusManager.clearFocus()
                                    HingoliLiveLocationStore.clearManualOverride()
                                    if (!locationTracker.hasPermission) {
                                        locationTracker.requestLocationPermission()
                                    } else {
                                        isDetectingGps = true
                                        locationTracker.detectNow { detected ->
                                            isDetectingGps = false
                                            val point = detected?.takeIf { isInsideHingoliCity(it.lat, it.lng) } ?: HINGOLI_CENTER
                                            selectedPinPoint = point
                                            isPinOutsideHingoli = false
                                            mapFocusTrigger++
                                        }
                                    }
                                }
                            )

                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Selected Pin",
                                tint = ErrorRed,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(y = (-16).dp)
                                    .size(38.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPinOutsideHingoli) Color(0xFFFEF2F2) else CanvasLight,
                            border = BorderStroke(
                                1.dp,
                                if (isPinOutsideHingoli) Color(0xFFFCA5A5) else InputBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = if (isPinOutsideHingoli) StatusError else accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            isPinOutsideHingoli -> if (isMarathi) "हिंगोली शहराबाहेर पिन आहे" else "Pin outside Hingoli city"
                                            isResolvingPin -> if (isMarathi) "पत्ता शोधत आहे..." else "Fetching address..."
                                            else -> if (isMarathi) selectedPinPoint.labelMr else selectedPinPoint.label
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPinOutsideHingoli) Color(0xFFB91C1C) else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isPinOutsideHingoli) {
                                            if (isMarathi) "कृपया हिंगोली शहराच्या आत पिन सरकवा" else "Move pin inside Hingoli city (431513)"
                                        } else {
                                            if (isMarathi) "नकाशा सरकवून किंवा टॅप करून पिन सेट करा • हिंगोली" else "Pan or tap map to adjust pin • Hingoli 431513"
                                        },
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                    }
                }
                if (!isSearchFocused) {
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                        Button(
                            onClick = {
                                if (!isPinOutsideHingoli && isInsideHingoliCity(selectedPinPoint.lat, selectedPinPoint.lng)) {
                                    HingoliLiveLocationStore.setManualLocation(selectedPinPoint)
                                    onSelectLocation(selectedPinPoint)
                                    onDismiss()
                                }
                            },
                            enabled = !isPinOutsideHingoli,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMarathi) "हे लोकेशन निवडा" else "Confirm Location",
                                fontSize = 14.sp,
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
