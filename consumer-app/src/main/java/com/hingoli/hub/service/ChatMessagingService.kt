package com.hingoli.hub.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.hingoli.hub.MainActivity
import com.hingoli.hub.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * In-process event bus so open Connect chat screens refresh immediately when a
 * Partner reply FCM arrives — and suppress duplicate top notifications for the open thread.
 */
object ConsumerChatBus {
    @Volatile
    var activeThreadId: Long = 0L

    private val _events = MutableSharedFlow<Map<String, String>>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    fun emit(data: Map<String, String>) {
        _events.tryEmit(data)
    }
}

class ChatMessagingService : FirebaseMessagingService() {
    
    companion object {
        private const val TAG = "ChatMessagingService"
        const val CHANNEL_ID = "chat_notifications"
        const val CHANNEL_NAME = "Chat Messages"
        const val LISTING_CHANNEL_ID = "listing_notifications"  // Must match admin.php channel_id
        const val LISTING_CHANNEL_NAME = "New Listings"
        const val CALL_CHANNEL_ID = "hc_consumer_incoming_calls"
        const val CALL_CHANNEL_NAME = "Incoming In-App Calls"

        fun cancelIncomingCallNotification(context: Context, callId: Long) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel((40_000L + callId).toInt())
        }

        fun cancelChatNotification(context: Context, threadId: Long) {
            if (threadId <= 0L) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel((50_000L + threadId).toInt())
            pendingMessages.remove("rtc_$threadId")
        }
        
        // Track active conversation to suppress notifications
        @Volatile
        var activeConversationId: String? = null
        
        // Track message history for grouped notifications (sender -> list of messages)
        private val pendingMessages = mutableMapOf<String, MutableList<String>>()
        
        fun setActiveConversation(conversationId: String?) {
            activeConversationId = conversationId
        }
        
        fun clearPendingMessages(senderId: String) {
            pendingMessages.remove(senderId)
        }
    }
    
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM token: $token")
        
        // Save token to Firebase for the current user
        // This will be called when token is refreshed
        saveTokenToFirebase(token)
    }
    
    private fun saveTokenToFirebase(token: String) {
        // We'll update this when user logs in
        // For now, store in SharedPreferences
        getSharedPreferences("fcm_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("fcm_token", token)
            .apply()
        
        Log.d(TAG, "FCM token saved locally")
    }
    
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.d(TAG, "=== FCM MESSAGE RECEIVED ===")
        Log.d(TAG, "From: ${message.from}")
        Log.d(TAG, "Data: ${message.data}")
        Log.d(TAG, "Notification: ${message.notification?.title} - ${message.notification?.body}")
        
        // Extract notification data
        val title = message.notification?.title 
            ?: message.data["title"] 
            ?: "New Message"
        val body = message.notification?.body 
            ?: message.data["body"] 
            ?: "You have a new message"
        val conversationId = message.data["conversationId"]
        val senderId = message.data["senderId"] ?: conversationId
        
        val type = message.data["type"]
        Log.d(TAG, "Notification type: $type")

        // Handle Rich Custom Notification Templates (9 templates in :core)
        if (com.hingoli.core.notifications.RichNotificationPayload.isRichPayload(message.data)) {
            val payload = com.hingoli.core.notifications.RichNotificationPayload.fromFcmData(message.data)
            com.hingoli.core.notifications.RichNotificationRenderer.show(
                context = this,
                payload = payload,
                targetActivityClass = MainActivity::class.java,
                smallIconRes = R.mipmap.ic_launcher
            )
            return
        }

        // Handle incoming WebRTC voice call from Partner app
        // Foreground -> show ONLY the in-app popup overlay (no duplicate top banner!)
        // Background/killed -> show single ringtone call notification with Accept/Decline
        if (type == "incoming_call") {
            val callId = message.data["call_id"]?.toLongOrNull() ?: 0L
            val callerName = message.data["caller_name"] ?: title
            val contextTitle = message.data["listing_title"] ?: body
            com.hingoli.hub.ui.call.ConsumerCallBus.notifyIncoming(callId, callerName, contextTitle)
            if (callId > 0L && !isAppInForeground()) {
                showIncomingCallNotification(callId, callerName, contextTitle)
            }
            return
        }
        if (type == "call_ended") {
            val endedId = message.data["call_id"]?.toLongOrNull() ?: 0L
            if (endedId > 0L) cancelIncomingCallNotification(this, endedId)
            com.hingoli.hub.ui.call.ConsumerCallBus.clear()
            return
        }

        // Handle live ride lifecycle alerts (never group them into chat notifications!)
        if (type == "ride_cancelled" || type == "ride_accepted" || type == "ride_started" || type == "ride_completed") {
            showNotification(title, body, null, null, null, type)
            return
        }
        
        // Handle listing/broadcast notifications with deep linking
        if (type == "listing_approved" || type == "admin_broadcast") {
            val listingId = message.data["listing_id"]
            val deepLink = message.data["deep_link"]
            Log.d(TAG, "LISTING/BROADCAST: listingId=$listingId, deepLink=$deepLink")
            
            showNotification(title, body, null, listingId, deepLink, type)
            return
        }
        
        // Handle admin panel push notifications
        if (type == "admin_notification") {
            Log.d(TAG, "ADMIN NOTIFICATION: $title - $body")
            showNotification(title, body, null, null, null, "admin_notification")
            return
        }
        
        // CHAT MESSAGE HANDLING
        val threadId = message.data["thread_id"]?.toLongOrNull() ?: 0L
        val effectiveConvId = conversationId ?: if (threadId > 0L) "rtc_$threadId" else null
        val chatBody = message.data["message_text"]?.takeIf { it.isNotBlank() } ?: body
        val senderName = message.data["sender_name"]?.takeIf { it.isNotBlank() }
        val listingTitle = message.data["listing_title"]?.takeIf { it.isNotBlank() }
        val chatTitle = when {
            type == "new_chat" && senderName != null && listingTitle != null -> "$senderName • $listingTitle"
            type == "new_chat" && senderName != null -> senderName
            else -> title
        }

        // Always notify open chat UI immediately so messages appear promptly
        ConsumerChatBus.emit(message.data)

        // Check if user is currently viewing this exact conversation/thread - suppress top banner!
        val viewingThisRtcThread = threadId > 0L && threadId == ConsumerChatBus.activeThreadId
        val viewingThisConv = effectiveConvId != null && effectiveConvId == activeConversationId
        if (viewingThisRtcThread || viewingThisConv) {
            Log.d(TAG, "User is viewing this chat ($effectiveConvId / thread=$threadId) - suppressing notification")
            return
        }

        // Show chat notification with grouping
        showGroupedChatNotification(
            title = chatTitle,
            body = chatBody,
            conversationId = effectiveConvId,
            senderId = effectiveConvId ?: senderId,
            threadId = threadId,
            senderName = senderName ?: chatTitle
        )
    }
    
    private fun isAppInForeground(): Boolean {
        return try {
            val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            if (!pm.isInteractive) return false
            val km = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
            if (km.isKeyguardLocked) return false
            val am = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val procs = am.runningAppProcesses ?: return false
            procs.any {
                it.processName == packageName &&
                    it.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun showIncomingCallNotification(
        callId: Long,
        callerName: String,
        contextTitle: String
    ) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CALL_CHANNEL_ID) == null) {
            val ringUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val attrs = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val ch = NotificationChannel(
                CALL_CHANNEL_ID,
                CALL_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Incoming Hingoli Connect voice calls"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 400, 600, 400, 600)
                setSound(ringUri, attrs)
            }
            nm.createNotificationChannel(ch)
        }

        val notifId = (40_000L + callId).toInt()
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notificationType", "incoming_call")
            putExtra("call_id", callId)
            putExtra("caller_name", callerName)
            putExtra("listing_title", contextTitle)
        }
        val contentPi = PendingIntent.getActivity(
            this, notifId, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val acceptIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notificationType", "incoming_call")
            putExtra("call_id", callId)
            putExtra("caller_name", callerName)
            putExtra("listing_title", contextTitle)
            putExtra("call_action", "accept")
        }
        val acceptPi = PendingIntent.getActivity(
            this, notifId + 1000, acceptIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notificationType", "incoming_call")
            putExtra("call_id", callId)
            putExtra("caller_name", callerName)
            putExtra("listing_title", contextTitle)
            putExtra("call_action", "decline")
        }
        val declinePi = PendingIntent.getActivity(
            this, notifId + 2000, declineIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, CALL_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Incoming Call: $callerName")
            .setContentText(contextTitle.ifBlank { "Hingoli Connect In-App Voice Call" })
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)
            .setOngoing(true)
            .setFullScreenIntent(contentPi, true)
            .setContentIntent(contentPi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Decline", declinePi)
            .addAction(android.R.drawable.ic_menu_call, "Accept", acceptPi)
            .build()

        runCatching { nm.notify(notifId, notif) }
    }

    private fun showGroupedChatNotification(
        title: String,
        body: String,
        conversationId: String?,
        senderId: String?,
        threadId: Long = 0L,
        senderName: String? = null
    ) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        // Use senderId or conversationId as the group key
        val groupKey = "chat_${senderId ?: conversationId ?: "general"}"
        val notificationId = if (threadId > 0L) {
            (50_000L + threadId).toInt()
        } else {
            (senderId ?: conversationId ?: System.currentTimeMillis().toString()).hashCode()
        }
        
        // Add message to pending list for this sender
        val senderKey = if (threadId > 0L) "rtc_$threadId" else (senderId ?: "unknown")
        val messages = pendingMessages.getOrPut(senderKey) { mutableListOf() }
        messages.add(body)
        
        // Create intent to open the exact chat thread cleanly without destroying backstack
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            conversationId?.let { putExtra("conversationId", it) }
            if (threadId > 0L) putExtra("thread_id", threadId)
            senderName?.let { putExtra("sender_name", it) }
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this,
            notificationId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        
        // Create notification channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val chatChannel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Chat message notifications"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(chatChannel)
        }
        
        // Build notification with inbox style for multiple messages
        val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setAutoCancel(true)
            .setSound(defaultSoundUri)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setGroup(groupKey)
        
        if (messages.size > 1) {
            // Multiple messages - use Inbox style
            val inboxStyle = NotificationCompat.InboxStyle()
                .setBigContentTitle(title)
                .setSummaryText("${messages.size} messages")
            
            // Add last 5 messages
            messages.takeLast(5).forEach { msg ->
                inboxStyle.addLine(msg)
            }
            
            notificationBuilder
                .setStyle(inboxStyle)
                .setContentText("${messages.size} messages")
                .setNumber(messages.size)
        } else {
            // Single message
            notificationBuilder.setContentText(body)
        }
        
        notificationManager.notify(notificationId, notificationBuilder.build())
    }
    
    private fun showNotification(title: String, body: String, conversationId: String?, listingId: String? = null, deepLink: String? = null, type: String? = null) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            conversationId?.let { putExtra("conversationId", it) }
            listingId?.let { putExtra("listingId", it) }
            deepLink?.let { putExtra("deepLink", it) }
            type?.let { putExtra("notificationType", it) }
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        
        // Choose channel based on type
        val channelId = when (type) {
            "listing_approved", "admin_broadcast", "admin_notification" -> LISTING_CHANNEL_ID
            else -> CHANNEL_ID
        }
        
        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setSound(defaultSoundUri)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
        
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        // Create notification channels for Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Chat channel
            val chatChannel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Chat message notifications"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(chatChannel)
            
            // Listing/broadcast channel - use HIGH importance for heads-up display
            val listingChannel = NotificationChannel(
                LISTING_CHANNEL_ID,
                LISTING_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH  // Changed to HIGH for heads-up display
            ).apply {
                description = "New listings and announcements"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(listingChannel)
        }
        
        // Use unique notification ID
        val notificationId = (conversationId ?: listingId ?: System.currentTimeMillis().toString()).hashCode()
        notificationManager.notify(notificationId, notificationBuilder.build())
    }
}
