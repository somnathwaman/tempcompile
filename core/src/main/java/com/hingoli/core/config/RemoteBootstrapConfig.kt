package com.hingoli.core.config

import android.content.Context
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RemoteBootstrapData(
    @SerializedName("support") val support: RemoteSupportConfig = RemoteSupportConfig(),
    @SerializedName("monetization") val monetization: RemoteMonetizationConfig = RemoteMonetizationConfig(),
    @SerializedName("assets") val assets: RemoteAssetsConfig = RemoteAssetsConfig(),
    @SerializedName("social_links") val socialLinks: List<RemoteSocialLink> = defaultSocialLinks(),
    @SerializedName("webrtc_ice_servers") val webrtcIceServers: List<RemoteIceServer> = defaultIceServers(),
    @SerializedName("ride_cancel_reasons") val rideCancelReasons: List<RemoteCancelReason> = defaultCancelReasons(),
    @SerializedName("landmarks") val landmarks: List<RemoteLandmark> = emptyList(),
    @SerializedName("transport_catalog") val transportCatalog: List<RemoteTransportItem> = emptyList()
) {
    companion object {
        fun defaultSocialLinks(): List<RemoteSocialLink> = listOf(
            RemoteSocialLink("instagram", "Instagram", "https://www.instagram.com/hingolihub", "${HingoliConfig.CDN_BASE_URL}assets/social/instagram.webp"),
            RemoteSocialLink("facebook", "Facebook", "https://www.facebook.com/hingolihub", "${HingoliConfig.CDN_BASE_URL}assets/social/facebook.webp"),
            RemoteSocialLink("playstore", "Play Store", "https://play.google.com/store/apps/details?id=com.hingoli.hub", "${HingoliConfig.CDN_BASE_URL}assets/social/playstore.webp"),
            RemoteSocialLink("whatsapp", "WhatsApp", "${HingoliConfig.SUPPORT_WHATSAPP_URL}?text=Hingoli%20Connect", "${HingoliConfig.CDN_BASE_URL}assets/social/whatsapp.webp")
        )

        fun defaultIceServers(): List<RemoteIceServer> = listOf(
            RemoteIceServer("stun:stun.l.google.com:19302"),
            RemoteIceServer("stun:stun1.l.google.com:19302"),
            RemoteIceServer("stun:stun.cloudflare.com:3478"),
            RemoteIceServer("turn:openrelay.metered.ca:80", "openrelayproject", "openrelayproject"),
            RemoteIceServer("turn:openrelay.metered.ca:443", "openrelayproject", "openrelayproject"),
            RemoteIceServer("turn:openrelay.metered.ca:443?transport=tcp", "openrelayproject", "openrelayproject")
        )

        fun defaultCancelReasons(): List<RemoteCancelReason> = listOf(
            RemoteCancelReason("Customer not responding", "ग्राहक प्रतिसाद देत नाही"),
            RemoteCancelReason("Customer asked to cancel", "ग्राहकाने रद्द करण्यास सांगितले"),
            RemoteCancelReason("Wrong pickup location", "चुकीचे पिकअप ठिकाण"),
            RemoteCancelReason("Vehicle / personal issue", "वाहन किंवा वैयक्तिक अडचण")
        )
    }
}

data class RemoteSupportConfig(
    @SerializedName("phone") val phone: String = HingoliConfig.SUPPORT_PHONE,
    @SerializedName("whatsapp") val whatsapp: String = HingoliConfig.SUPPORT_WHATSAPP_NUMBER,
    @SerializedName("email") val email: String = HingoliConfig.SUPPORT_EMAIL,
    @SerializedName("partner_play_store_url") val partnerPlayStoreUrl: String = "https://play.google.com/store/apps/details?id=com.hellohingoli.info",
    @SerializedName("play_store_url") val playStoreUrl: String = "https://play.google.com/store/apps/details?id=com.hingoli.hub",
    @SerializedName("chat_partner_id") val chatPartnerId: Long = 0L,
    @SerializedName("chat_name") val chatName: String = "Hingoli Connect Support",
    @SerializedName("chat_phone") val chatPhone: String = "",
    @SerializedName("chat_user_id") val chatUserId: Long = 0L
) {
    fun whatsappUrl(prefillText: String = "Hingoli%20Connect"): String {
        val digits = whatsapp.filter { it.isDigit() }
        return if (digits.isNotBlank()) "https://wa.me/$digits?text=$prefillText" else "${HingoliConfig.SUPPORT_WHATSAPP_URL}?text=$prefillText"
    }
}

data class RemoteMonetizationConfig(
    @SerializedName("plan_monthly_inr") val planMonthlyInr: Int = 199,
    @SerializedName("bid_step_inr") val bidStepInr: Int = 99,
    @SerializedName("old_listing_fee_inr") val oldListingFeeInr: Int = 0,
    @SerializedName("captain_daily_pass_enabled") val captainDailyPassEnabled: Boolean = false,
    @SerializedName("captain_daily_pass_amount_inr") val captainDailyPassAmountInr: Int = 20,
    @SerializedName("rider_reward_per_ride_inr") val riderRewardPerRideInr: Int = 5,
    @SerializedName("wallet_min_withdrawal_inr") val walletMinWithdrawalInr: Int = 100
)

data class RemoteAssetsConfig(
    @SerializedName("fallback_bazaar_hero_url") val fallbackBazaarHeroUrl: String = "${HingoliConfig.CDN_BASE_URL}assets/home/hero_bazaar.webp",
    @SerializedName("bazaar_festival_banner_url") val bazaarFestivalBannerUrl: String = "${HingoliConfig.CDN_BASE_URL}assets/bazaar/img_bazaar_festival_banner.webp",
    @SerializedName("bike_icon_url") val bikeIconUrl: String = "${HingoliConfig.CDN_BASE_URL}assets/travel/hc_bike.webp?v=2",
    @SerializedName("auto_icon_url") val autoIconUrl: String = "${HingoliConfig.CDN_BASE_URL}assets/travel/hc_auto.webp",
    @SerializedName("cab_icon_url") val cabIconUrl: String = "${HingoliConfig.CDN_BASE_URL}assets/travel/hc_cab.webp",
    @SerializedName("parcel_icon_url") val parcelIconUrl: String = "${HingoliConfig.CDN_BASE_URL}assets/travel/hc_parcel.webp",
    @SerializedName("map_bike_icon_url") val mapBikeIconUrl: String = "${HingoliConfig.CDN_BASE_URL}assets/travel/map_bike.webp",
    @SerializedName("map_auto_icon_url") val mapAutoIconUrl: String = "${HingoliConfig.CDN_BASE_URL}assets/travel/map_auto.webp",
    @SerializedName("map_cab_icon_url") val mapCabIconUrl: String = "${HingoliConfig.CDN_BASE_URL}assets/travel/map_cab.webp",
    @SerializedName("partner_delivery_icon_url") val partnerDeliveryIconUrl: String = "${HingoliConfig.CDN_BASE_URL}assets/partner/delivery_boy.webp",
    @SerializedName("partner_service_icon_url") val partnerServiceIconUrl: String = "${HingoliConfig.CDN_BASE_URL}assets/partner/electrician.webp",
    @SerializedName("partner_shop_icon_url") val partnerShopIconUrl: String = "${HingoliConfig.CDN_BASE_URL}assets/partner/shop.webp"
)

data class RemoteSocialLink(
    @SerializedName("key") val key: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("url") val url: String = "",
    @SerializedName("icon_url") val iconUrl: String = ""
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
