package com.hingoli.delivery.ui.partner

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hingoli.delivery.MainActivity
import com.hingoli.delivery.data.model.PartnerRequestItem
import java.util.Locale

object PartnerRideAlertHelper {
    private const val CHANNEL_ID = "hc_partner_ride_alerts"
    private const val CHANNEL_NAME = "Nearby Ride Alerts (1 km)"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts when a customer requests an Auto/Cab within 1 km."
                    enableVibration(true)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    fun showNearbyRideNotification(context: Context, ride: PartnerRequestItem) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(context)

        val fare = String.format(Locale.US, "%.0f", ride.estimatedAmount)
        val dist = ride.distanceKm?.let { String.format(Locale.US, "%.1f km", it) }
            ?: ride.pickupDistanceKm?.let { String.format(Locale.US, "%.1f km away", it) }
            ?: "Nearby"
        val pickup = ride.pickupLocation?.ifBlank { "Hingoli" } ?: "Hingoli"
        val drop = ride.dropLocation?.ifBlank { "Destination" } ?: "Destination"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            ride.bookingId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("New Ride • ₹$fare ($dist)")
            .setContentText("Pickup: $pickup → Drop: $drop")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Fare: ₹$fare | Distance: $dist\nPickup: $pickup\nDrop: $drop\nOpen app to accept and verify customer's 4-digit PIN."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setTimeoutAfter(30_000L)
            .setContentIntent(pi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(ride.bookingId.toInt(), notif)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun showNearbyDeliveryNotification(
        context: Context,
        orderId: Long,
        orderNumber: String,
        shopName: String,
        dropAddress: String,
        deliveryFee: Double
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            (30_000L + orderId).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val fee = String.format(Locale.US, "%.0f", deliveryFee)
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_send)
            .setContentTitle("New Bazaar Delivery #$orderNumber • ₹$fee")
            .setContentText("Pickup: $shopName → $dropAddress")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setTimeoutAfter(30_000L)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify((30_000L + orderId).toInt(), notif)
        } catch (_: SecurityException) {}
    }

    fun showNewChatNotification(
        context: Context,
        threadId: Long,
        customerName: String,
        listingTitle: String?,
        messageText: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            (10_000L + threadId).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (!listingTitle.isNullOrBlank()) "$customerName • $listingTitle" else "Message from $customerName"
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle(title)
            .setContentText(messageText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify((10_000L + threadId).toInt(), notif)
        } catch (_: SecurityException) {}
    }

    fun showIncomingCallNotification(
        context: Context,
        callId: Long,
        callerName: String,
        listingTitle: String?
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            (20_000L + callId).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("Incoming Call: $callerName")
            .setContentText(listingTitle ?: "Hingoli Connect in-app voice call")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setOngoing(true)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify((20_000L + callId).toInt(), notif)
        } catch (_: SecurityException) {}
    }
}
