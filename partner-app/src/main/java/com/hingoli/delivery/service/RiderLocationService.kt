package com.hingoli.delivery.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.hingoli.delivery.MainActivity
import com.hingoli.delivery.R
import com.hingoli.delivery.data.repository.PartnerRepository
import com.hingoli.delivery.data.repository.Result
import com.hingoli.delivery.ui.partner.PartnerRtdbLive
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Play-Store-safe foreground location service (`FOREGROUND_SERVICE_LOCATION`, no
 * `ACCESS_BACKGROUND_LOCATION`) exclusively for rider roles (bike/auto/cab/tempo).
 *
 * - Online + active ride: 4s HIGH_ACCURACY / 10m -> public RTDB + MySQL (30s/100m throttle)
 * - Online + idle:        20s BALANCED / 25m     -> public RTDB + MySQL (60s/100m throttle)
 * - Switched OFF:         2.5m BALANCED / 100m   -> MySQL ONLY (never public RTDB!)
 * - Stops ONLY on explicit logout or non-rider role.
 */
@AndroidEntryPoint
class RiderLocationService : Service() {

    @Inject lateinit var repo: PartnerRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var fused: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null

    private var partnerId: Long = 0L
    private var role: String = "auto_rider"
    private var vehicleType: String = ""
    private var rating: Double = 4.8
    private var isOnline: Boolean = false
    private var onActiveRide: Boolean = false
    private var isMarathi: Boolean = true
    private var currentModeKey: String = ""

    private var lastMysqlLat: Double = Double.NaN
    private var lastMysqlLng: Double = Double.NaN
    private var lastMysqlAtMs: Long = 0L

    private var lastRtdbLat: Double = Double.NaN
    private var lastRtdbLng: Double = Double.NaN
    private var lastRtdbAtMs: Long = 0L
    private var lastValidHeading: Float = 0f

    override fun onCreate() {
        super.onCreate()
        fused = LocationServices.getFusedLocationProviderClient(this)
        ensureChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopLocationUpdates()
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                    } else {
                        @Suppress("DEPRECATION")
                        stopForeground(true)
                    }
                }
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_TOGGLE_DUTY -> {
                val targetOnline = intent.getBooleanExtra(EXTRA_TARGET_ONLINE, !isOnline)
                handleNotificationDutyToggle(targetOnline)
                return START_STICKY
            }

            else -> {
                if (intent != null) {
                    partnerId = intent.getLongExtra(EXTRA_PARTNER_ID, partnerId)
                    intent.getStringExtra(EXTRA_ROLE)?.let { role = it }
                    intent.getStringExtra(EXTRA_VEHICLE_TYPE)?.let { vehicleType = it }
                    rating = intent.getDoubleExtra(EXTRA_RATING, rating)
                    isOnline = intent.getBooleanExtra(EXTRA_IS_ONLINE, isOnline)
                    onActiveRide = intent.getBooleanExtra(EXTRA_ON_ACTIVE_RIDE, onActiveRide)
                    isMarathi = intent.getBooleanExtra(EXTRA_IS_MARATHI, isMarathi)
                }

                if (!hasLocationPermission(this) || partnerId <= 0L) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                val notif = buildNotification()
                val fgStarted = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        startForeground(
                            NOTIFICATION_ID,
                            notif,
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                        )
                    } else {
                        startForeground(NOTIFICATION_ID, notif)
                    }
                }.isSuccess
                if (!fgStarted) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                updateNotification()
                restartLocationUpdatesIfNeeded()
                return START_STICKY
            }
        }
    }

    private fun handleNotificationDutyToggle(targetOnline: Boolean) {
        scope.launch {
            val curLoc = _lastFix.value
            val res = if (curLoc != null) {
                repo.updateDuty(targetOnline, curLoc.first, curLoc.second)
            } else {
                repo.updateDuty(targetOnline)
            }
            if (res is Result.Success) {
                isOnline = res.data
                _dutyEvents.value = DutyEvent(partnerId = partnerId, isOnline = isOnline, ts = System.currentTimeMillis())
                if (!isOnline) {
                    PartnerRtdbLive.removeCaptain(partnerId)
                } else if (curLoc != null && curLoc.first != 0.0) {
                    if (PartnerRtdbLive.ensureSignedIn(repo)) {
                        PartnerRtdbLive.pushCaptainLocation(
                            partnerId = partnerId,
                            role = role,
                            vehicleType = vehicleType,
                            rating = rating,
                            lat = curLoc.first,
                            lng = curLoc.second
                        )
                    }
                }
                updateNotification()
                restartLocationUpdatesIfNeeded()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun restartLocationUpdatesIfNeeded() {
        if (!hasLocationPermission(this)) return
        val modeKey = when {
            onActiveRide -> "ride"
            isOnline -> "online"
            else -> "off"
        }
        if (modeKey == currentModeKey && locationCallback != null) return
        currentModeKey = modeKey
        stopLocationUpdates()

        val req = when (modeKey) {
            "ride" -> LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4_000L)
                .setMinUpdateIntervalMillis(2_000L)
                .setMinUpdateDistanceMeters(10f)
                .setWaitForAccurateLocation(false)
                .build()
            "online" -> LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 20_000L)
                .setMinUpdateIntervalMillis(10_000L)
                .setMinUpdateDistanceMeters(25f)
                .build()
            else -> LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 150_000L)
                .setMinUpdateIntervalMillis(120_000L)
                .setMinUpdateDistanceMeters(100f)
                .build()
        }

        val cb = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                onNewLocation(loc)
            }
        }
        locationCallback = cb
        runCatching { fused.requestLocationUpdates(req, cb, Looper.getMainLooper()) }
        runCatching {
            fused.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) onNewLocation(loc)
            }
        }
    }

    private fun onNewLocation(loc: Location) {
        val lat = loc.latitude
        val lng = loc.longitude
        if (lat == 0.0 || lng == 0.0) return
        _lastFix.value = lat to lng

        val now = System.currentTimeMillis()

        if (loc.hasBearing() && (!loc.hasSpeed() || loc.speed >= 0.8f)) {
            lastValidHeading = ((loc.bearing % 360f) + 360f) % 360f
        }
        val headingToSend = lastValidHeading

        // 1. Public RTDB captain pin ONLY when switched ONLINE (never expose switched-OFF riders!)
        if (isOnline) {
            val rtdbIntervalMs = if (onActiveRide) 5_000L else 30_000L
            val rtdbDistThresh = if (onActiveRide) 15f else 40f
            val rtdbMoved = distanceMeters(lastRtdbLat, lastRtdbLng, lat, lng)
            if (rtdbMoved >= rtdbDistThresh || (now - lastRtdbAtMs) >= rtdbIntervalMs) {
                lastRtdbLat = lat
                lastRtdbLng = lng
                lastRtdbAtMs = now
                scope.launch {
                    if (PartnerRtdbLive.isSignedIn() || PartnerRtdbLive.ensureSignedIn(repo)) {
                        PartnerRtdbLive.pushCaptainLocation(
                            partnerId = partnerId,
                            role = role,
                            vehicleType = vehicleType,
                            rating = rating,
                            lat = lat,
                            lng = lng,
                            heading = headingToSend
                        )
                    }
                }
            }
        }

        // 2. MySQL partner_profiles ALWAYS updated (24/7 backend tracking — even when switched OFF!)
        val mysqlIntervalMs = when {
            onActiveRide -> 30_000L
            isOnline -> 60_000L
            else -> 150_000L // 2.5 minutes when switched OFF
        }
        val mysqlDistThresh = 100f
        val mysqlMoved = distanceMeters(lastMysqlLat, lastMysqlLng, lat, lng)
        if (mysqlMoved >= mysqlDistThresh || (now - lastMysqlAtMs) >= mysqlIntervalMs) {
            lastMysqlLat = lat
            lastMysqlLng = lng
            lastMysqlAtMs = now
            scope.launch {
                runCatching { repo.updateLocation(lat, lng) }
            }
        }
    }

    private fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        if (lat1.isNaN() || lng1.isNaN()) return 999f
        val out = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, out)
        return out[0]
    }

    private fun stopLocationUpdates() {
        locationCallback?.let { cb ->
            runCatching { fused.removeLocationUpdates(cb) }
        }
        locationCallback = null
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Rider Duty & Location",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Keeps Hingoli Connect Partner location active for riders"
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                mgr.createNotificationChannel(ch)
            }
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this,
            901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, RiderLocationService::class.java).apply {
            action = ACTION_TOGGLE_DUTY
            putExtra(EXTRA_TARGET_ONLINE, !isOnline)
        }
        val togglePi = PendingIntent.getService(
            this,
            902,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isOnline) {
            if (isMarathi) "ऑनलाइन — राईड्ससाठी तयार" else "ONLINE — Ready for rides"
        } else {
            if (isMarathi) "ऑफलाइन — लोकेशन चालू (नकाशा लपवला)" else "OFF — Location active (Map hidden)"
        }
        val text = if (isOnline) {
            if (isMarathi) "ग्राहकांना नकाशावर तुमचे वाहन दिसत आहे" else "Your vehicle is visible on the Connect map"
        } else {
            if (isMarathi) "राईड अलर्ट बंद आहेत" else "Ride alerts paused"
        }
        val actionLabel = if (isOnline) {
            if (isMarathi) "ऑफ करा" else "Go Offline"
        } else {
            if (isMarathi) "ऑनलाइन व्हा" else "Go Online"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openPi)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, actionLabel, togglePi)
            .build()
    }

    private fun updateNotification() {
        val mgr = getSystemService(NotificationManager::class.java) ?: return
        runCatching { mgr.notify(NOTIFICATION_ID, buildNotification()) }
    }

    override fun onDestroy() {
        stopLocationUpdates()
        scope.cancel()
        super.onDestroy()
    }

    data class DutyEvent(val partnerId: Long, val isOnline: Boolean, val ts: Long)

    companion object {
        const val PREFS_NAME = "hc_rider_fg_prefs"
        private const val CHANNEL_ID = "hc_rider_location_fg"
        private const val NOTIFICATION_ID = 4401

        private const val ACTION_START_OR_UPDATE = "com.hingoli.delivery.action.LOC_START_UPDATE"
        private const val ACTION_STOP = "com.hingoli.delivery.action.LOC_STOP"
        private const val ACTION_TOGGLE_DUTY = "com.hingoli.delivery.action.LOC_TOGGLE_DUTY"

        private const val EXTRA_PARTNER_ID = "partner_id"
        private const val EXTRA_ROLE = "role"
        private const val EXTRA_VEHICLE_TYPE = "vehicle_type"
        private const val EXTRA_RATING = "rating"
        private const val EXTRA_IS_ONLINE = "is_online"
        private const val EXTRA_ON_ACTIVE_RIDE = "on_active_ride"
        private const val EXTRA_IS_MARATHI = "is_marathi"
        private const val EXTRA_TARGET_ONLINE = "target_online"

        private val _lastFix = MutableStateFlow<Pair<Double, Double>?>(null)
        val lastFix: StateFlow<Pair<Double, Double>?> = _lastFix.asStateFlow()

        private val _dutyEvents = MutableStateFlow<DutyEvent?>(null)
        val dutyEvents: StateFlow<DutyEvent?> = _dutyEvents.asStateFlow()

        fun hasLocationPermission(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }

        fun startOrUpdate(
            context: Context,
            partnerId: Long,
            role: String,
            vehicleType: String?,
            rating: Double,
            isOnline: Boolean,
            onActiveRide: Boolean,
            isMarathi: Boolean = true
        ) {
            if (!hasLocationPermission(context) || partnerId <= 0L) return
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putLong("partner_id", partnerId)
                .putString("role", role)
                .putString("vehicle_type", vehicleType.orEmpty())
                .putFloat("rating", rating.toFloat())
                .putBoolean("is_online", isOnline)
                .putBoolean("is_marathi", isMarathi)
                .apply()
            val i = Intent(context, RiderLocationService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_PARTNER_ID, partnerId)
                putExtra(EXTRA_ROLE, role)
                putExtra(EXTRA_VEHICLE_TYPE, vehicleType.orEmpty())
                putExtra(EXTRA_RATING, rating)
                putExtra(EXTRA_IS_ONLINE, isOnline)
                putExtra(EXTRA_ON_ACTIVE_RIDE, onActiveRide)
                putExtra(EXTRA_IS_MARATHI, isMarathi)
            }
            runCatching { ContextCompat.startForegroundService(context, i) }
        }

        fun stop(context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
            val i = Intent(context, RiderLocationService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.stopService(i) }
        }
    }
}
