package com.hingoli.core.config

/**
 * Single source of truth for endpoints, domains, and Hingoli city defaults
 * shared across :consumer-app and :partner-app.
 */
object HingoliConfig {
    const val API_BASE_URL = "https://hingoliconnect.in/api/v1/"
    const val WEBSITE_URL = "https://hingoliconnect.in/"
    const val CDN_BASE_URL = "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/"
    const val SUPPORT_EMAIL = "support@hingoliconnect.in"
    const val SUPPORT_PHONE = "02456796460"
    const val SUPPORT_WHATSAPP_NUMBER = "+912456796460"
    const val SUPPORT_WHATSAPP_URL = "https://wa.me/912456796460"

    const val PRIVACY_POLICY_URL = "${API_BASE_URL}privacy-policy.html"
    const val TERMS_OF_SERVICE_URL = "${API_BASE_URL}terms-of-service.html"
    const val REFUND_POLICY_URL = "${API_BASE_URL}refund-policy.html"
    const val ABOUT_APP_URL = "${API_BASE_URL}about-app.html"
    const val DELETE_ACCOUNT_URL = "${API_BASE_URL}delete-account.html"

    const val CITY_NAME_EN = "Hingoli"
    const val CITY_NAME_MR = "हिंगोली"
    const val HINGOLI_LAT = 19.7173
    const val HINGOLI_LNG = 77.1489
}
