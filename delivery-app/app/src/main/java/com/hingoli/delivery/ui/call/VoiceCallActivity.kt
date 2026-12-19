package com.hingoli.delivery.ui.call

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Lightweight call handoff activity for Hingoli Connect Partner.
 * Replaced legacy dynamic ZegoCloud SDK dependency for Android 15/16 (API 36)
 * & 16 KB page-size Play Store compatibility.
 */
class VoiceCallActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_CUSTOMER_NAME = "customer_name"

        fun start(
            context: Context,
            orderId: Long,
            deliveryUserId: Long,
            deliveryUserName: String,
            customerName: String,
            customerUserId: Long
        ) {
            val intent = Intent(context, VoiceCallActivity::class.java).apply {
                putExtra(EXTRA_CUSTOMER_NAME, customerName)
                putExtra("order_id", orderId)
                putExtra("delivery_user_id", deliveryUserId)
                putExtra("delivery_user_name", deliveryUserName)
                putExtra("customer_user_id", customerUserId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val name = intent.getStringExtra(EXTRA_CUSTOMER_NAME) ?: "Customer"
        Toast.makeText(
            this,
            "Use Hingoli Connect Partner Inbox or phone dialer to contact $name",
            Toast.LENGTH_LONG
        ).show()
        finish()
    }
}
