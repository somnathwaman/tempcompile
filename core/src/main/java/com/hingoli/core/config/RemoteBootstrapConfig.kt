package com.hingoli.core.config

import android.content.Context
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RemoteBootstrapData(
    @SerializedName("maintenance") val maintenance: RemoteMaintenanceConfig = RemoteMaintenanceConfig(),
    @SerializedName("app_versions") val appVersions: RemoteAppVersionsConfig = RemoteAppVersionsConfig(),
    @SerializedName("features") val features: Map<String, Boolean> = emptyMap(),
    @SerializedName("helplines") val helplines: Map<String, RemoteHelplineItem> = emptyMap(),
    @SerializedName("ride_settings") val rideSettings: RemoteRideSettingsConfig = RemoteRideSettingsConfig(),
    @SerializedName("print_settings") val printSettings: RemotePrintSettingsConfig = RemotePrintSettingsConfig(),
    @SerializedName("app_settings") val appSettings: RemoteAppSettingsConfig = RemoteAppSettingsConfig(),
    @SerializedName("rapido_settings") val rapidoSettings: RemoteRapidoSettingsConfig = RemoteRapidoSettingsConfig(),
    @SerializedName("support") val support: RemoteSupportConfig = RemoteSupportConfig(),
    @SerializedName("monetization") val monetization: RemoteMonetizationConfig = RemoteMonetizationConfig(),
    @SerializedName("assets") val assets: RemoteAssetsConfig = RemoteAssetsConfig(),
    @SerializedName("social_links") val socialLinks: List<RemoteSocialLink> = emptyList(),
    @SerializedName("partner_auth_banners") val partnerAuthBanners: List<RemotePromoBanner> = emptyList(),
    @SerializedName("webrtc_ice_servers") val webrtcIceServers: List<RemoteIceServer> = emptyList(),
    @SerializedName("ride_cancel_reasons") val rideCancelReasons: List<RemoteCancelReason> = emptyList(),
    @SerializedName("landmarks") val landmarks: List<RemoteLandmark> = emptyList(),
    @SerializedName("transport_catalog") val transportCatalog: List<RemoteTransportItem> = emptyList()
) {
    fun isFeatureEnabled(key: String): Boolean = features[key] ?: true
    fun helplinePhone(key: String): String = helplines[key]?.phone.orEmpty()
    fun socialUrl(key: String): String = socialLinks.firstOrNull { it.key.equals(key, ignoreCase = true) }?.url.orEmpty()
}

data class RemoteMaintenanceConfig(
    @SerializedName("enabled") val enabled: Boolean = false,
    @SerializedName("message_en") val messageEn: String = "",
    @SerializedName("message_mr") val messageMr: String = ""
)

data class RemoteAppVersionSpec(
    @SerializedName("latest_version") val latestVersion: String = "",
    @SerializedName("min_version") val minVersion: String = "",
    @SerializedName("force_update") val forceUpdate: Boolean = false,
    @SerializedName("message_en") val messageEn: String = "",
    @SerializedName("message_mr") val messageMr: String = "",
    @SerializedName("play_store_url") val playStoreUrl: String = ""
) {
    fun requiresUpdate(installedVersion: String): Boolean {
        if (minVersion.isBlank() || installedVersion.isBlank()) return false
        return compareSemVer(installedVersion, minVersion) < 0
    }

    private fun compareSemVer(a: String, b: String): Int {
        val pa = a.split(".").map { it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        val n = maxOf(pa.size, pb.size)
        for (i in 0 until n) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}

data class RemoteAppVersionsConfig(
    @SerializedName("consumer") val consumer: RemoteAppVersionSpec = RemoteAppVersionSpec(),
    @SerializedName("partner") val partner: RemoteAppVersionSpec = RemoteAppVersionSpec()
)

data class RemoteHelplineItem(
    @SerializedName("label_en") val labelEn: String = "",
    @SerializedName("label_mr") val labelMr: String = "",
    @SerializedName("phone") val phone: String = ""
)

data class RemoteFareFormula(
    @SerializedName("base") val base: Double = 0.0,
    @SerializedName("base_km") val baseKm: Double = 0.0,
    @SerializedName("per_km") val perKm: Double = 0.0,
    @SerializedName("round_to") val roundTo: Int = 1
) {
    fun estimate(distanceKm: Double): Double {
        if (base <= 0.0) return 0.0
        val extra = (distanceKm - baseKm).coerceAtLeast(0.0)
        val raw = base + extra * perKm
        val step = roundTo.coerceAtLeast(1).toDouble()
        return kotlin.math.round(raw / step) * step
    }
}

data class RemoteRideSettingsConfig(
    @SerializedName("center_lat") val centerLat: Double = HingoliConfig.HINGOLI_LAT,
    @SerializedName("center_lng") val centerLng: Double = HingoliConfig.HINGOLI_LNG,
    @SerializedName("service_radius_km") val serviceRadiusKm: Double = 11.5,
    @SerializedName("max_rider_zoom_radius_km") val maxRiderZoomRadiusKm: Double = 5.0,
    @SerializedName("default_zoom") val defaultZoom: Float = 15.5f,
    @SerializedName("focus_zoom") val focusZoom: Float = 16.5f,
    @SerializedName("map_bike_height_dp") val mapBikeHeightDp: Float = 38f,
    @SerializedName("map_auto_height_dp") val mapAutoHeightDp: Float = 36f,
    @SerializedName("map_cab_height_dp") val mapCabHeightDp: Float = 42f,
    @SerializedName("bike_eta_offset_mins") val bikeEtaOffsetMins: Int = -1,
    @SerializedName("auto_eta_offset_mins") val autoEtaOffsetMins: Int = 0,
    @SerializedName("cab_eta_offset_mins") val cabEtaOffsetMins: Int = 2,
    @SerializedName("bike_fixed_pax") val bikeFixedPax: Int = 1,
    @SerializedName("auto_fixed_pax") val autoFixedPax: Int = 3,
    @SerializedName("cab_fixed_pax") val cabFixedPax: Int = 4,
    @SerializedName("bike_cta_bg_hex") val bikeCtaBgHex: String = "#FACC15",
    @SerializedName("bike_cta_text_hex") val bikeCtaTextHex: String = "#0F172A",
    @SerializedName("default_cta_bg_hex") val defaultCtaBgHex: String = "#116DB6",
    @SerializedName("fallback_fares") val fallbackFares: Map<String, RemoteFareFormula> = emptyMap()
)

data class RemotePrintSettingsConfig(
    @SerializedName("max_upload_mb") val maxUploadMb: Int = 50
)

data class RemoteAppSettingsConfig(
    @SerializedName("upload_max_width") val uploadMaxWidth: Int = 1920,
    @SerializedName("upload_max_height") val uploadMaxHeight: Int = 1080,
    @SerializedName("upload_quality") val uploadQuality: Int = 80,
    @SerializedName("banner_cache_hours") val bannerCacheHours: Int = 24,
    @SerializedName("memory_cache_mins") val memoryCacheMins: Int = 30,
    @SerializedName("silent_refresh_mins") val silentRefreshMins: Int = 2
)

data class RemoteTagItem(
    @SerializedName("key") val key: String = "",
    @SerializedName("en") val en: String = "",
    @SerializedName("mr") val mr: String = ""
)

data class RemoteRapidoSettingsConfig(
    @SerializedName("glide_duration_ms") val glideDurationMs: Int = 1600,
    @SerializedName("free_wait_seconds") val freeWaitSeconds: Int = 180,
    @SerializedName("retry_tip_options_inr") val retryTipOptionsInr: List<Int> = emptyList(),
    @SerializedName("sos_phone_key") val sosPhoneKey: String = "police",
    @SerializedName("share_base_url") val shareBaseUrl: String = "",
    @SerializedName("customer_cancel_reasons") val customerCancelReasons: List<RemoteCancelReason> = emptyList(),
    @SerializedName("rating_tags") val ratingTags: List<RemoteTagItem> = emptyList(),
    @SerializedName("quick_reply_chips") val quickReplyChips: List<RemoteCancelReason> = emptyList(),
    @SerializedName("driver_quick_reply_chips") val driverQuickReplyChips: List<RemoteCancelReason> = emptyList(),
    @SerializedName("daily_target_rides") val dailyTargetRides: Int = 5,
    @SerializedName("daily_target_bonus_inr") val dailyTargetBonusInr: Int = 50,
    @SerializedName("wave_first_count") val waveFirstCount: Int = 3,
    @SerializedName("wave_delay_seconds") val waveDelaySeconds: Int = 15,
    @SerializedName("allow_scheduled_rides") val allowScheduledRides: Boolean = true,
    @SerializedName("allow_coupons") val allowCoupons: Boolean = true
)

data class RemoteSupportConfig(
    @SerializedName("phone") val phone: String = "",
    @SerializedName("whatsapp") val whatsapp: String = "",
    @SerializedName("email") val email: String = "",
    @SerializedName("partner_play_store_url") val partnerPlayStoreUrl: String = "",
    @SerializedName("play_store_url") val playStoreUrl: String = "",
    @SerializedName("chat_partner_id") val chatPartnerId: Long = 0L,
    @SerializedName("chat_name") val chatName: String = "Hingoli Connect Support",
    @SerializedName("chat_phone") val chatPhone: String = "",
    @SerializedName("chat_user_id") val chatUserId: Long = 0L
) {
    fun whatsappUrl(prefillText: String = "Hingoli%20Connect"): String {
        val digits = whatsapp.filter { it.isDigit() }
        return if (digits.isNotBlank()) "https://wa.me/$digits?text=$prefillText" else ""
    }
}

data class RemoteMonetizationConfig(
    @SerializedName("plan_monthly_inr") val planMonthlyInr: Int = 0,
    @SerializedName("bid_step_inr") val bidStepInr: Int = 0,
    @SerializedName("old_listing_fee_inr") val oldListingFeeInr: Int = 0,
    @SerializedName("captain_daily_pass_enabled") val captainDailyPassEnabled: Boolean = false,
    @SerializedName("captain_daily_pass_amount_inr") val captainDailyPassAmountInr: Int = 0,
    @SerializedName("rider_reward_per_ride_inr") val riderRewardPerRideInr: Int = 0,
    @SerializedName("wallet_min_withdrawal_inr") val walletMinWithdrawalInr: Int = 0
)

data class RemoteAssetsConfig(
    @SerializedName("fallback_bazaar_hero_url") val fallbackBazaarHeroUrl: String = "",
    @SerializedName("bazaar_festival_banner_url") val bazaarFestivalBannerUrl: String = "",
    @SerializedName("home_banner_hingoli_url") val homeBannerHingoliUrl: String = "",
    @SerializedName("home_hero_auto_url") val homeHeroAutoUrl: String = "",
    @SerializedName("home_hero_bazaar_url") val homeHeroBazaarUrl: String = "",
    @SerializedName("partner_app_logo_url") val partnerAppLogoUrl: String = "",
    @SerializedName("bike_icon_url") val bikeIconUrl: String = "",
    @SerializedName("auto_icon_url") val autoIconUrl: String = "",
    @SerializedName("cab_icon_url") val cabIconUrl: String = "",
    @SerializedName("parcel_icon_url") val parcelIconUrl: String = "",
    @SerializedName("map_bike_icon_url") val mapBikeIconUrl: String = "",
    @SerializedName("map_auto_icon_url") val mapAutoIconUrl: String = "",
    @SerializedName("map_cab_icon_url") val mapCabIconUrl: String = "",
    @SerializedName("partner_delivery_icon_url") val partnerDeliveryIconUrl: String = "",
    @SerializedName("partner_service_icon_url") val partnerServiceIconUrl: String = "",
    @SerializedName("partner_shop_icon_url") val partnerShopIconUrl: String = "",
    @SerializedName("bazaar_category_icons") val bazaarCategoryIcons: Map<String, String> = emptyMap(),
    @SerializedName("live_rate_icons") val liveRateIcons: Map<String, String> = emptyMap()
)

data class RemoteSocialLink(
    @SerializedName("key") val key: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("url") val url: String = "",
    @SerializedName("icon_url") val iconUrl: String = ""
)

data class RemotePromoBanner(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("title_mr") val titleMr: String = "",
    @SerializedName("title_en") val titleEn: String = "",
    @SerializedName("image_url") val imageUrl: String = "",
    @SerializedName("link_url") val linkUrl: String = ""
)

data class RemoteIceServer(
    @SerializedName("urls") val urls: String = "",
    @SerializedName("username") val username: String? = null,
    @SerializedName("credential") val credential: String? = null
)

data class RemoteCancelReason(
    @SerializedName("en") val en: String = "",
    @SerializedName("mr") val mr: String = ""
)

data class RemoteLandmark(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name_en") val nameEn: String = "",
    @SerializedName("name_mr") val nameMr: String = "",
    @SerializedName("landmark_type") val landmarkType: String = "other",
    @SerializedName("latitude") val latitude: Double = HingoliConfig.HINGOLI_LAT,
    @SerializedName("longitude") val longitude: Double = HingoliConfig.HINGOLI_LNG,
    @SerializedName("is_popular") val isPopular: Boolean = true
)

data class RemoteTransportItem(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("code") val code: String = "",
    @SerializedName("catalog_type") val catalogType: String = "tempo",
    @SerializedName("name_mr") val nameMr: String = "",
    @SerializedName("name_en") val nameEn: String = "",
    @SerializedName("subtitle_mr") val subtitleMr: String = "",
    @SerializedName("subtitle_en") val subtitleEn: String = "",
    @SerializedName("flat_price_label") val flatPriceLabel: String = "",
    @SerializedName("ac_rate_per_km") val acRatePerKm: Double? = null,
    @SerializedName("non_ac_rate_per_km") val nonAcRatePerKm: Double? = null,
    @SerializedName("min_km") val minKm: Int? = null,
    @SerializedName("image_url") val imageUrl: String? = null
)

/**
 * Shared in-memory + SharedPreferences-backed remote config store.
 * Populated once on launch from `GET /api/v1/config/bootstrap` (~2.2 KB gzipped).
 */
object HingoliRemoteConfigStore {
    private const val PREFS_NAME = "hc_remote_config_prefs"
    private const val KEY_JSON = "bootstrap_json_v2"
    private val gson = Gson()

    private val _state = MutableStateFlow(RemoteBootstrapData())
    val state: StateFlow<RemoteBootstrapData> = _state.asStateFlow()

    val current: RemoteBootstrapData
        get() = _state.value

    fun hydrateFromPrefs(context: Context) {
        runCatching {
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_JSON, null)
            if (!raw.isNullOrBlank()) {
                val parsed = gson.fromJson(raw, RemoteBootstrapData::class.java)
                if (parsed != null) {
                    _state.value = parsed
                }
            }
        }
    }

    fun updateAndPersist(context: Context, data: RemoteBootstrapData) {
        _state.value = data
        runCatching {
            val json = gson.toJson(data)
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_JSON, json)
                .apply()
        }
    }
}
