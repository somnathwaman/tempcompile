package com.hingoli.delivery.ui.partner

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject

/**
 * Handles background notification actions (e.g. "Decline" on an incoming WebRTC call)
 * without opening the app UI.
 */
@AndroidEntryPoint
class PartnerCallActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var tokenManager: com.hingoli.delivery.di.TokenManager

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val callId = intent.getLongExtra(EXTRA_CALL_ID, 0L)
        if (callId <= 0L) return

        when (action) {
            ACTION_DECLINE_CALL -> {
                PartnerRideAlertHelper.cancelIncomingCallNotification(context, callId)
                PartnerPushBus.emit("call_ended", mapOf("call_id" to callId.toString()))
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val token = tokenManager.getAccessToken()
                        val base = com.hingoli.core.config.HingoliConfig.API_BASE_URL.trimEnd('/')
                        val url = URL("$base/calls/$callId/end")
                        val conn = (url.openConnection() as HttpURLConnection).apply {
                            requestMethod = "POST"
                            connectTimeout = 5000
                            readTimeout = 5000
                            doOutput = true
                            setRequestProperty("Content-Type", "application/json")
                            if (!token.isNullOrBlank()) {
                                setRequestProperty("Authorization", "Bearer $token")
                            }
                        }
                        val payload = JSONObject().put("status", "rejected").toString().toByteArray()
                        conn.outputStream.use { it.write(payload) }
                        conn.responseCode
                        conn.disconnect()
                    } catch (_: Exception) {
                        // Best-effort remote hangup
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_DECLINE_CALL = "com.hingoli.delivery.ACTION_DECLINE_CALL"
        const val EXTRA_CALL_ID = "extra_call_id"
        const val EXTRA_CALL_ACTION = "extra_call_action"
    }
}
