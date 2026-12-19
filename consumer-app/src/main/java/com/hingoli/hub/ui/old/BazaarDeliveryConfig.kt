package com.hingoli.hub.ui.old

import com.google.gson.annotations.SerializedName
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.model.ShopProduct
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.TimeZone

data class BazaarDeliveryConfigDto(
    @SerializedName("eta_en") val etaEn: String = "Arriving by 5 PM",
    @SerializedName("eta_mr") val etaMr: String = "संध्याकाळी 5 वाजेपर्यंत डिलिव्हरी",
    @SerializedName("cutoff_time") val cutoffTime: String? = "17:00",
    @SerializedName("fee_label_en") val feeLabelEn: String = "Free Delivery",
    @SerializedName("fee_label_mr") val feeLabelMr: String = "मोफत डिलिव्हरी",
    @SerializedName("resolved_label_en") val resolvedLabelEn: String = "",
    @SerializedName("resolved_label_mr") val resolvedLabelMr: String = "",
    @SerializedName("is_today") val isToday: Boolean = true
) {
    /** Computes smart Today vs Tomorrow IST label if backend cutoff_time (e.g. "17:00") is configured. */
    fun displayLabel(isMarathi: Boolean): String {
        val serverResolved = if (isMarathi) resolvedLabelMr else resolvedLabelEn
        if (serverResolved.isNotBlank()) return serverResolved
        return formatCutoffOrFallback(cutoffTime, etaEn, etaMr, isMarathi)
    }

    fun feeLabel(isMarathi: Boolean): String = if (isMarathi) feeLabelMr else feeLabelEn
}

/**
 * In-memory reactive store for backend-managed Bazaar delivery timeframes.
 * Change `app_config` (`bazaar_delivery_*`) or `shop_products` (`delivery_eta_*` / `delivery_cutoff_time`)
 * anytime — zero app rebuild needed!
 */
object BazaarDeliveryConfigStore {
    private val _config = MutableStateFlow(BazaarDeliveryConfigDto())
    val config: StateFlow<BazaarDeliveryConfigDto> = _config.asStateFlow()

    @Volatile
    private var fetched = false

    suspend fun refresh(apiService: ApiService, force: Boolean = false) {
        if (fetched && !force) return
        runCatching {
            val res = apiService.getBazaarDeliveryConfig()
            val body = res.body()?.data
            if (res.isSuccessful && body != null) {
                _config.value = body
                fetched = true
            }
        }
    }
}

fun formatCutoffOrFallback(
    cutoffTime: String?,
    fallbackEn: String?,
    fallbackMr: String?,
    isMarathi: Boolean
): String {
    val cleanCutoff = cutoffTime?.trim().orEmpty()
    if (Regex("^\\d{1,2}:\\d{2}$").matches(cleanCutoff)) {
        val parts = cleanCutoff.split(":")
        val hour = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: 17
        val min = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: 0
        val tz = TimeZone.getTimeZone("Asia/Kolkata")
        val now = Calendar.getInstance(tz)
        val cutoffCal = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, min)
            set(Calendar.SECOND, 0)
        }
        val isToday = now.before(cutoffCal)
        val h12 = if (hour % 12 == 0) 12 else hour % 12
        val ampm = if (hour >= 12) "PM" else "AM"
        val timeEn = if (min > 0) String.format("%d:%02d %s", h12, min, ampm) else "$h12 $ampm"
        val slotMr = when {
            hour < 12 -> "सकाळी"
            hour < 16 -> "दुपारी"
            hour < 20 -> "संध्याकाळी"
            else -> "रात्री"
        }
        val timeMr = if (min > 0) String.format("%s %d:%02d वाजेपर्यंत", slotMr, h12, min) else "$slotMr $h12 वाजेपर्यंत"
        return if (isMarathi) {
            "${if (isToday) "आज" else "उद्या"} $timeMr डिलिव्हरी"
        } else {
            "Arriving by $timeEn ${if (isToday) "Today" else "Tomorrow"}"
        }
    }
    return if (isMarathi) {
        fallbackMr?.takeIf { it.isNotBlank() } ?: fallbackEn?.takeIf { it.isNotBlank() } ?: "संध्याकाळी 5 वाजेपर्यंत डिलिव्हरी"
    } else {
        fallbackEn?.takeIf { it.isNotBlank() } ?: fallbackMr?.takeIf { it.isNotBlank() } ?: "Arriving by 5 PM"
    }
}

fun ShopProduct.resolvedDeliveryEta(isMarathi: Boolean, globalConfig: BazaarDeliveryConfigDto = BazaarDeliveryConfigStore.config.value): String {
    val serverLabel = if (isMarathi) deliveryLabelMr else deliveryLabelEn
    if (!serverLabel.isNullOrBlank()) return serverLabel
    if (!deliveryCutoffTime.isNullOrBlank() || !deliveryEtaEn.isNullOrBlank() || !deliveryEtaMr.isNullOrBlank()) {
        return formatCutoffOrFallback(deliveryCutoffTime, deliveryEtaEn, deliveryEtaMr, isMarathi)
    }
    return globalConfig.displayLabel(isMarathi)
}
