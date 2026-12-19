package com.hingoli.core.ads

import android.content.Context
import com.google.gson.annotations.SerializedName
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PopupAdItem(
    @SerializedName("ad_id") val adId: Long = 0L,
    val title: String = "",
    @SerializedName("target_app") val targetApp: String = "both",
    @SerializedName("media_type") val mediaType: String = "image",
    @SerializedName("portrait_url") val portraitUrl: String? = null,
    @SerializedName("landscape_url") val landscapeUrl: String? = null,
    @SerializedName("cta_text") val ctaText: String = "पहा",
    @SerializedName("cta_color") val ctaColor: String = "#116DB6",
    @SerializedName("deeplink_url") val deeplinkUrl: String = "https://hingoliconnect.in/home",
    @SerializedName("trigger_type") val triggerType: String = "app_open",
    @SerializedName("target_screens") val targetScreens: String = "*",
    @SerializedName("show_frequency") val showFrequency: String = "once_per_day",
    @SerializedName("max_impressions_per_user") val maxImpressionsPerUser: Int = 0,
    @SerializedName("auto_dismiss_seconds") val autoDismissSeconds: Int = 0,
    @SerializedName("dismiss_on_video_end") val dismissOnVideoEnd: Boolean = true,
    @SerializedName("mute_video_by_default") val muteVideoByDefault: Boolean = false,
    @SerializedName("delay_seconds") val delaySeconds: Int = 0,
    val priority: Int = 100
) {
    val isVideo: Boolean get() = mediaType.equals("video", ignoreCase = true)

    /** Picks portrait/landscape asset matching current device orientation with safe fallback. */
    fun pickMediaUrl(isLandscape: Boolean): String? {
        return if (isLandscape) {
            landscapeUrl?.takeIf { it.isNotBlank() } ?: portraitUrl?.takeIf { it.isNotBlank() }
        } else {
            portraitUrl?.takeIf { it.isNotBlank() } ?: landscapeUrl?.takeIf { it.isNotBlank() }
        }
    }

    /** Returns true if this ad targets the given normalized screen route key. */
    fun matchesScreen(screenKey: String): Boolean {
        val raw = targetScreens.trim()
        if (raw.isEmpty() || raw == "*") return true
        val normalized = screenKey.substringBefore("/").substringBefore("?").lowercase()
        val allowed = raw.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        return allowed.contains("*") || allowed.contains(normalized) || allowed.contains(screenKey.lowercase())
    }
}

data class PopupAdsResponse(
    val success: Boolean = false,
    val data: List<PopupAdItem>? = null
)

data class PopupAdEventRequest(
    @SerializedName("event_type") val eventType: String,
    val app: String,
    @SerializedName("screen_key") val screenKey: String? = null,
    @SerializedName("user_id") val userId: Long? = null
)

data class PopupAdEventResponse(
    val success: Boolean = false
)

/**
 * Shared client-side frequency cap & trigger tracker for Popup Ads.
 * Enforces: once_ever, once_per_day, once_per_session, every_visit, and max_impressions_per_user.
 */
class PopupAdPreferenceStore(context: Context, prefsName: String) {
    private val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    private val sessionShownAdIds = mutableSetOf<Long>()
    private val sessionTriggeredScreens = mutableSetOf<String>()
    private var appOpenConsumedThisSession = false

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    @Synchronized
    fun canShow(ad: PopupAdItem, screenKey: String, isAppOpenEvent: Boolean): Boolean {
        // Trigger rule check
        when (ad.triggerType.lowercase()) {
            "app_open" -> if (!isAppOpenEvent || appOpenConsumedThisSession) return false
            "screen_visit" -> if (!ad.matchesScreen(screenKey)) return false
            "always" -> if (!ad.matchesScreen(screenKey)) return false
        }
        if (!ad.matchesScreen(screenKey)) return false

        // Lifetime impression cap
        val totalCount = prefs.getInt("ad_${ad.adId}_count", 0)
        if (ad.maxImpressionsPerUser > 0 && totalCount >= ad.maxImpressionsPerUser) {
            return false
        }

        // Frequency policy
        return when (ad.showFrequency.lowercase()) {
            "once_ever" -> totalCount == 0
            "once_per_day" -> prefs.getString("ad_${ad.adId}_day", null) != todayKey()
            "once_per_session" -> !sessionShownAdIds.contains(ad.adId)
            "every_visit" -> {
                val visitKey = "${ad.adId}:$screenKey"
                !sessionTriggeredScreens.contains(visitKey)
            }
            else -> prefs.getString("ad_${ad.adId}_day", null) != todayKey()
        }
    }

    @Synchronized
    fun markShown(ad: PopupAdItem, screenKey: String, isAppOpenEvent: Boolean) {
        val totalCount = prefs.getInt("ad_${ad.adId}_count", 0)
        prefs.edit()
            .putInt("ad_${ad.adId}_count", totalCount + 1)
            .putString("ad_${ad.adId}_day", todayKey())
            .apply()
        sessionShownAdIds.add(ad.adId)
        sessionTriggeredScreens.add("${ad.adId}:$screenKey")
        if (ad.triggerType.equals("app_open", ignoreCase = true) || isAppOpenEvent) {
            appOpenConsumedThisSession = true
        }
    }

    @Synchronized
    fun clearScreenVisitLock(screenKey: String) {
        sessionTriggeredScreens.removeAll { it.endsWith(":$screenKey") }
    }
}
