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
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ChatMessagingService : FirebaseMessagingService() {
    
    companion object {
        private const val TAG = "ChatMessagingService"
        const val CHANNEL_ID = "chat_notifications"
        const val CHANNEL_NAME = "Chat Messages"
        const val LISTING_CHANNEL_ID = "listing_notifications"  // Must match admin.php channel_id
        const val LISTING_CHANNEL_NAME = "New Listings"
        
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

        // Handle incoming WebRTC voice call from Partner app
        if (type == "incoming_call") {
            val callId = message.data["call_id"]?.toLongOrNull() ?: 0L
            val callerName = message.data["caller_name"] ?: title
            val contextTitle = message.data["listing_title"] ?: body
            com.hingoli.hub.ui.call.ConsumerCallBus.notifyIncoming(callId, callerName, contextTitle)
            showNotification("Incoming Call: $callerName", contextTitle, null, null, null, "incoming_call")
            return
        }
        if (type == "call_ended") {
            com.hingoli.hub.ui.call.ConsumerCallBus.clear()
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
        // Check if user is currently viewing this conversation - suppress notification
        if (conversationId != null && conversationId == activeConversationId) {
            Log.d(TAG, "User is viewing this conversation - suppressing notification")
            return
        }
        
        // Show chat notification with grouping
        showGroupedChatNotification(title, body, conversationId, senderId)
    }
    
    private fun showGroupedChatNotification(
        title: String,
        body: String,
        conversationId: String?,
        senderId: String?
    ) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        // Use senderId or conversationId as the group key
        val groupKey = "chat_$senderId"
        val notificationId = (senderId ?: conversationId ?: System.currentTimeMillis().toString()).hashCode()
        
        // Add message to pending list for this sender
        val senderKey = senderId ?: "unknown"
        val messages = pendingMessages.getOrPut(senderKey) { mutableListOf() }
        messages.add(body)
        
        // Create intent to open chat
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            conversationId?.let { putExtra("conversationId", it) }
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
