package com.hingoli.delivery.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Automatically restarts RiderLocationService after device reboot
 * if a rider session is persisted in SharedPreferences.
 */
class RiderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != "android.intent.action.QUICKBOOT_POWERON") {
            return
        }
        val prefs = context.getSharedPreferences(RiderLocationService.PREFS_NAME, Context.MODE_PRIVATE)
        val pid = prefs.getLong("partner_id", 0L)
        if (pid <= 0L) return
        val role = prefs.getString("role", "auto_rider") ?: "auto_rider"
        val vehicleType = prefs.getString("vehicle_type", "") ?: ""
        val rating = prefs.getFloat("rating", 4.8f).toDouble()
        val isOnline = prefs.getBoolean("is_online", false)
        val isMarathi = prefs.getBoolean("is_marathi", true)
        RiderLocationService.startOrUpdate(
            context = context,
            partnerId = pid,
            role = role,
            vehicleType = vehicleType,
            rating = rating,
            isOnline = isOnline,
            onActiveRide = false,
            isMarathi = isMarathi
        )
    }
}
