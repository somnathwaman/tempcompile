package com.hingoli.hub.ui.old

import android.app.Activity
import android.util.Log
import com.razorpay.Checkout
import com.razorpay.PaymentData
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RazorpayCheckoutManager @Inject constructor() {

    companion object {
        // Fallback public Razorpay publishable Key ID; overridden dynamically by POST /api/v1/orders razorpay_key_id
        private const val RAZORPAY_PUBLIC_KEY_ID = "rzp_live_Tf9wdStc8EbrxZ"
        private const val TAG = "RazorpayCheckout"
    }

    private var onSuccessCallback: ((paymentId: String, signature: String) -> Unit)? = null
    private var onErrorCallback: ((message: String) -> Unit)? = null

    fun startCheckout(
        activity: Activity,
        razorpayOrderId: String,
        amountRupees: Double,
        orderNumber: String,
        customerName: String,
        customerPhone: String,
        razorpayKeyId: String? = null,
        onSuccess: (paymentId: String, signature: String) -> Unit,
        onError: (String) -> Unit
    ) {
        onSuccessCallback = onSuccess
        onErrorCallback = onError

        try {
            Checkout.preload(activity.applicationContext)
            val checkout = Checkout()
            val activeKeyId = razorpayKeyId?.trim()?.takeIf { it.startsWith("rzp_") } ?: RAZORPAY_PUBLIC_KEY_ID
            checkout.setKeyID(activeKeyId)

            val options = JSONObject().apply {
                put("name", "Hingoli Connect")
                put("description", "Order #$orderNumber")
                put("currency", "INR")
                put("order_id", razorpayOrderId)
                put("amount", (amountRupees * 100).toLong().coerceAtLeast(100L))
                put("theme", JSONObject().apply {
                    put("color", "#EA580C")
                })
                put("prefill", JSONObject().apply {
                    if (customerName.isNotBlank()) put("name", customerName)
                    val cleanPhone = customerPhone.filter { it.isDigit() }.takeLast(10)
                    if (cleanPhone.length == 10) put("contact", cleanPhone)
                })
            }

            checkout.open(activity, options)
        } catch (e: Exception) {
            Log.e(TAG, "Error launching Razorpay checkout: ${e.message}", e)
            val cb = onErrorCallback
            clearCallbacks()
            cb?.invoke(e.message ?: "Unable to launch Razorpay Checkout")
        }
    }

    fun dispatchSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        val paymentId = razorpayPaymentId ?: paymentData?.paymentId.orEmpty()
        val signature = paymentData?.signature
            ?: paymentData?.data?.optString("razorpay_signature")
            ?: ""
        val cb = onSuccessCallback
        clearCallbacks()
        if (paymentId.isNotBlank()) {
            cb?.invoke(paymentId, signature)
        } else {
            onErrorCallback?.invoke("Payment completed without payment ID")
        }
    }

    fun dispatchError(code: Int, description: String?) {
        Log.e(TAG, "Razorpay error ($code): $description")
        val msg = description?.takeIf { it.isNotBlank() } ?: "Payment cancelled or failed (code $code)"
        val cb = onErrorCallback
        clearCallbacks()
        cb?.invoke(msg)
    }

    private fun clearCallbacks() {
        onSuccessCallback = null
        onErrorCallback = null
    }
}
