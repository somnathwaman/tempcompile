package com.hingoli.delivery.ui.partner

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class PartnerPushEvent(
    val type: String,
    val data: Map<String, String>
)

/**
 * In-process event bus linking FirebaseMessagingService to active Compose UI.
 * Lets Partner app run with ZERO idle call/chat polling and minimal ride fallback polling.
 */
object PartnerPushBus {
    @Volatile
    var activeChatThreadId: Long = 0L

    @Volatile
    private var pendingIncomingCallId: Long = 0L

    fun markPendingIncomingCall(callId: Long) {
        if (callId > 0L) pendingIncomingCallId = callId
    }

    fun consumePendingIncomingCall(): Long {
        val id = pendingIncomingCallId
        pendingIncomingCallId = 0L
        return id
    }

    fun clearPendingIncomingCall(callId: Long) {
        if (callId <= 0L || pendingIncomingCallId == callId) pendingIncomingCallId = 0L
    }

    private val dismissedRideIds = java.util.Collections.synchronizedSet(mutableSetOf<Long>())

    private val _events = MutableSharedFlow<PartnerPushEvent>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    private val _tokenUpdates = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val tokenUpdates = _tokenUpdates.asSharedFlow()

    fun markRideDismissed(bookingId: Long) {
        if (bookingId <= 0L) return
        if (dismissedRideIds.size > 200) {
            dismissedRideIds.clear()
        }
        dismissedRideIds.add(bookingId)
    }

    fun isRideDismissed(bookingId: Long): Boolean = bookingId > 0L && dismissedRideIds.contains(bookingId)

    fun emit(type: String, data: Map<String, String>) {
        _events.tryEmit(PartnerPushEvent(type, data))
    }

    fun emitToken(token: String) {
        _tokenUpdates.tryEmit(token)
    }
}

class PartnerFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        PartnerPushBus.emitToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val type = data["type"] ?: if (!data["template"].isNullOrBlank()) "rich_notification" else return
        com.hingoli.core.telemetry.HingoliTelemetry.logEvent(
            com.hingoli.core.telemetry.HingoliTelemetry.Events.FCM_RECEIVED,
            mapOf("type" to type)
        )

        // Handle Rich Custom Notification Templates (9 templates in :core)
        if (com.hingoli.core.notifications.RichNotificationPayload.isRichPayload(data)) {
            val payload = com.hingoli.core.notifications.RichNotificationPayload.fromFcmData(data)
            com.hingoli.core.notifications.RichNotificationRenderer.show(
                context = this,
                payload = payload,
                targetActivityClass = com.hingoli.delivery.MainActivity::class.java,
                smallIconRes = android.R.drawable.ic_dialog_info
            )
            return
        }

        when (type) {
            "incoming_call" -> {
                val callId = data["call_id"]?.toLongOrNull() ?: 0L
                val caller = data["caller_name"] ?: "Hingoli Customer"
                val title = data["listing_title"]
                PartnerPushBus.markPendingIncomingCall(callId)
                if (!isAppInForeground()) {
                    PartnerRideAlertHelper.showIncomingCallNotification(this, callId, caller, title)
                }
            }
            "call_ended" -> {
                val callId = data["call_id"]?.toLongOrNull() ?: 0L
                PartnerPushBus.clearPendingIncomingCall(callId)
                if (callId > 0L) PartnerRideAlertHelper.cancelIncomingCallNotification(this, callId)
            }
            "new_chat" -> {
                val threadId = data["thread_id"]?.toLongOrNull() ?: 0L
                val sender = data["sender_name"] ?: "Hingoli Customer"
                val listing = data["listing_title"]
                val text = data["message_text"] ?: data["body"] ?: "New message"
                // Suppress top notification if Partner already has this exact chat thread open!
                if (threadId <= 0L || threadId != PartnerPushBus.activeChatThreadId) {
                    PartnerRideAlertHelper.showNewChatNotification(this, threadId, sender, listing, text)
                }
            }
            "new_delivery" -> {
                val orderId = data["order_id"]?.toLongOrNull() ?: 0L
                val orderNum = data["order_number"] ?: orderId.toString()
                val fee = data["delivery_fee"]?.toDoubleOrNull() ?: 40.0
                PartnerRideAlertHelper.showNearbyDeliveryNotification(
                    context = this,
                    orderId = orderId,
                    orderNumber = orderNum,
                    shopName = data["shop_name"] ?: "Hingoli Bazaar Shop",
                    dropAddress = data["body"] ?: "Hingoli",
                    deliveryFee = fee
                )
            }
            "new_print_order" -> {
                val orderId = data["order_id"]?.toLongOrNull() ?: 0L
                val title = data["print_title"] ?: "Xerox / Print"
                val color = data["color_mode"] ?: "B&W"
                val pages = data["pages"] ?: "1"
                val copies = data["copies"] ?: "1"
                val total = data["total_price"]?.toDoubleOrNull() ?: 0.0
                val addr = data["address"] ?: data["body"] ?: "Hingoli"
                PartnerRideAlertHelper.showNewPrintOrderNotification(
                    context = this,
                    orderId = orderId,
                    printTitle = title,
                    details = "$color, ${pages}p×$copies",
                    address = addr,
                    totalPrice = total
                )
            }
            "print_order_taken" -> {
                val orderId = data["order_id"]?.toLongOrNull() ?: 0L
                if (orderId > 0L) PartnerRideAlertHelper.cancelPrintOrderNotification(this, orderId)
            }
            "new_ride" -> {
                val bid = data["booking_id"]?.toLongOrNull() ?: 0L
                if (bid > 0L && PartnerPushBus.isRideDismissed(bid)) return
                val item = com.hingoli.delivery.data.model.PartnerRequestItem(
                    bookingId = bid,
                    pickupLocation = data["pickup"],
                    dropLocation = data["drop"],
                    distanceKm = data["distance_km"]?.toDoubleOrNull(),
                    estimatedAmount = data["fare"]?.toDoubleOrNull() ?: 0.0
                )
                PartnerRideAlertHelper.showNearbyRideNotification(this, item)
            }
            "ride_taken", "ride_cancelled_by_customer" -> {
                val bid = data["booking_id"]?.toLongOrNull() ?: 0L
                if (bid > 0L) {
                    PartnerPushBus.markRideDismissed(bid)
                    PartnerRideAlertHelper.cancelRideNotification(this, bid)
                }
            }
        }
        // Always notify foreground UI so it fetches the fresh event immediately
        PartnerPushBus.emit(type, data)
    }

    private fun isAppInForeground(): Boolean {
        return try {
            val pm = getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
            if (!pm.isInteractive) return false
            val km = getSystemService(android.content.Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
            if (km.isKeyguardLocked) return false
            val am = getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val procs = am.runningAppProcesses ?: return false
            procs.any {
                it.processName == packageName &&
                    it.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            }
        } catch (_: Exception) {
            false
        }
    }
}
