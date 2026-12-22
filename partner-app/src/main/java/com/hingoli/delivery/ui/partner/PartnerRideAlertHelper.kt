package com.hingoli.delivery.ui.partner

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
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
    private const val CALL_CHANNEL_ID = "hc_partner_incoming_calls"
    private const val CALL_CHANNEL_NAME = "Incoming In-App Calls"
    const val EXTRA_CHAT_THREAD_ID = "chat_thread_id"
    const val EXTRA_OPEN_TAB = "open_tab"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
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
            if (nm.getNotificationChannel(CALL_CHANNEL_ID) == null) {
                val ringUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val callCh = NotificationChannel(
                    CALL_CHANNEL_ID,
                    CALL_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Incoming Hingoli Connect in-app voice calls."
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 600, 400, 600, 400, 600)
                    setSound(ringUri, attrs)
                }
                nm.createNotificationChannel(callCh)
            }
        }
    }

    fun cancelIncomingCallNotification(context: Context, callId: Long) {
        NotificationManagerCompat.from(context).cancel((20_000L + callId).toInt())
    }

    fun cancelChatNotification(context: Context, threadId: Long) {
        if (threadId <= 0L) return
        NotificationManagerCompat.from(context).cancel((10_000L + threadId).toInt())
    }

    fun cancelRideNotification(context: Context, bookingId: Long) {
        if (bookingId <= 0L) return
        NotificationManagerCompat.from(context).cancel(bookingId.toInt())
    }

    fun cancelPrintOrderNotification(context: Context, orderId: Long) {
        if (orderId <= 0L) return
        NotificationManagerCompat.from(context).cancel((40_000L + orderId).toInt())
    }

    fun showNewPrintOrderNotification(
        context: Context,
        orderId: Long,
        printTitle: String,
        details: String,
        address: String,
        totalPrice: Double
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
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TAB, "print")
        }
        val pi = PendingIntent.getActivity(
            context,
            (40_000L + orderId).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val amt = String.format(Locale.US, "%.0f", totalPrice)
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_save)
            .setContentTitle("नवीन प्रिंट ऑर्डर #$orderId • ₹$amt")
            .setContentText("$printTitle • $details → $address")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "$printTitle ($details)\nरक्कम: ₹$amt\nपत्ता: $address\nस्वीकारण्यासाठी येथे टॅप करा."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify((40_000L + orderId).toInt(), notif)
        } catch (_: SecurityException) {}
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
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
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
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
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
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (threadId > 0L) putExtra(EXTRA_CHAT_THREAD_ID, threadId)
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
            if (!granted) {
                android.util.Log.w("PartnerRideAlert", "POST_NOTIFICATIONS denied — incoming call $callId notification skipped")
                com.hingoli.core.telemetry.HingoliTelemetry.logEvent(
                    com.hingoli.core.telemetry.HingoliTelemetry.Events.NOTIFICATION_BLOCKED,
                    mapOf("kind" to "incoming_call", "call_id" to callId)
                )
                return
            }
        }
        ensureChannel(context)
        val notifId = (20_000L + callId).toInt()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(PartnerCallActionReceiver.EXTRA_CALL_ID, callId)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val acceptIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(PartnerCallActionReceiver.EXTRA_CALL_ID, callId)
            putExtra(PartnerCallActionReceiver.EXTRA_CALL_ACTION, "accept")
        }
        val acceptPi = PendingIntent.getActivity(
            context,
            notifId + 1000,
            acceptIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val declineIntent = Intent(context, PartnerCallActionReceiver::class.java).apply {
            action = PartnerCallActionReceiver.ACTION_DECLINE_CALL
            putExtra(PartnerCallActionReceiver.EXTRA_CALL_ID, callId)
        }
        val declinePi = PendingIntent.getBroadcast(
            context,
            notifId + 2000,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CALL_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("इनकमिंग कॉल: $callerName")
            .setContentText(listingTitle ?: "Hingoli Connect इन-ॲप व्हॉइस कॉल")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)
            .setOngoing(true)
            .setFullScreenIntent(contentPi, true)
            .setContentIntent(contentPi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "नाकारा", declinePi)
            .addAction(android.R.drawable.ic_menu_call, "स्वीकारा", acceptPi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notifId, notif)
        } catch (_: SecurityException) {}
    }
}
