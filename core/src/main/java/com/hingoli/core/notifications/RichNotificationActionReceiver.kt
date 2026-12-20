package com.hingoli.core.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast

/**
 * Handles COPY_CODE and DISMISS actions from rich notification RemoteViews buttons
 * across both Hingoli Connect and Hingoli Connect Partner.
 */
class RichNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val shouldDismiss = intent.getBooleanExtra(EXTRA_DISMISS, true)

        when (action) {
            ACTION_COPY_CODE -> {
                val code = intent.getStringExtra(EXTRA_COUPON_CODE).orEmpty().trim()
                if (code.isNotEmpty()) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Coupon Code", code))
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(context, "Code copied: $code", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            ACTION_DISMISS -> {
                if (notifId > 0) {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.cancel(notifId)
                }
                return
            }
        }

        if (shouldDismiss && notifId > 0) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notifId)
        }
    }

    companion object {
        const val ACTION_COPY_CODE = "com.hingoli.core.notifications.ACTION_COPY_CODE"
        const val ACTION_DISMISS = "com.hingoli.core.notifications.ACTION_DISMISS"
        const val EXTRA_NOTIFICATION_ID = "hc_notif_id"
        const val EXTRA_COUPON_CODE = "hc_coupon_code"
        const val EXTRA_DISMISS = "hc_dismiss"
    }
}
