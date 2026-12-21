package com.hingoli.core.deeplink

import android.net.Uri
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Unified Deep Link parser & shareable URL generator shared by
 * Hingoli Connect (:consumer-app) and Hingoli Connect Partner (:partner-app).
 *
 * Supported schemes:
 *   - https://hingoliconnect.in/...   (primary shareable App Links)
 *   - https://www.hingoliconnect.in/...
 *   - hingoliconnect://...
 *   - hingolihub://... (legacy)
 *   - hingolipartner://...
 */
sealed class HingoliDeepLinkTarget {
    // ---- Consumer App Targets ----
    data object Home : HingoliDeepLinkTarget()
    data class Services(val filter: String? = null) : HingoliDeepLinkTarget()
    data object AllServices : HingoliDeepLinkTarget()
    data class Market(val filter: String? = null, val condition: String? = null) : HingoliDeepLinkTarget()
    data class Transport(val vehicle: String? = null) : HingoliDeepLinkTarget()
    data class Businesses(val filter: String? = null) : HingoliDeepLinkTarget()
    data object Jobs : HingoliDeepLinkTarget()
    data class Reel(val reelId: Int? = null) : HingoliDeepLinkTarget()
    data class ListingDetail(val listingId: Long) : HingoliDeepLinkTarget()
    data class ListingsByCategory(
        val listingType: String,
        val categoryId: Int,
        val categoryName: String
    ) : HingoliDeepLinkTarget()
    data class OldProductsByCategory(val categoryId: Int, val categoryName: String) : HingoliDeepLinkTarget()
    data class ProductDetail(val productId: Long, val condition: String = "auto") : HingoliDeepLinkTarget()
    data object ChatList : HingoliDeepLinkTarget()
    data class Conversation(
        val conversationId: String,
        val title: String = "Chat",
        val prefill: String? = null
    ) : HingoliDeepLinkTarget()
    data class PostListing(val listingType: String = "services") : HingoliDeepLinkTarget()
    data class PostProduct(val listingType: String = "selling", val condition: String = "old") : HingoliDeepLinkTarget()
    data object MyListings : HingoliDeepLinkTarget()
    data object EditProfile : HingoliDeepLinkTarget()
    data object Notifications : HingoliDeepLinkTarget()
    data object CityHub : HingoliDeepLinkTarget()
    data object B2bWholesale : HingoliDeepLinkTarget()
    data object NearMe : HingoliDeepLinkTarget()
    data object FoodDelivery : HingoliDeepLinkTarget()
    data object HealthEmergency : HingoliDeepLinkTarget()
    data object Account : HingoliDeepLinkTarget()
    data object MyBookings : HingoliDeepLinkTarget()
    data object SavedFavorites : HingoliDeepLinkTarget()
    data object Cart : HingoliDeepLinkTarget()
    data class WebPage(val title: String, val url: String) : HingoliDeepLinkTarget()

    // ---- Partner App Targets ----
    data object PartnerHome : HingoliDeepLinkTarget()
    data object PartnerRequests : HingoliDeepLinkTarget()
    data object PartnerManage : HingoliDeepLinkTarget()
    data object PartnerInbox : HingoliDeepLinkTarget()
    data object PartnerAccount : HingoliDeepLinkTarget()
    data class PartnerRegister(val role: String? = null) : HingoliDeepLinkTarget()
    data object PartnerLogin : HingoliDeepLinkTarget()

    // ---- External HTTP(S) fallback ----
    data class ExternalUrl(val url: String) : HingoliDeepLinkTarget()
}

object HingoliDeepLink {
    const val BASE_WEB_URL = "https://hingoliconnect.in"
    const val SCHEME_CONNECT = "hingoliconnect"
    const val SCHEME_LEGACY = "hingolihub"
    const val SCHEME_PARTNER = "hingolipartner"

    private val INTERNAL_HOSTS = setOf("hingoliconnect.in", "www.hingoliconnect.in")

    private fun decode(v: String?): String {
        if (v.isNullOrBlank()) return ""
        return runCatching { URLDecoder.decode(v, "UTF-8") }.getOrDefault(v)
    }

    private fun encode(v: String): String {
        return runCatching { URLEncoder.encode(v, "UTF-8") }.getOrDefault(v)
    }

    /**
     * Parses any HTTPS Hingoli Connect URL or custom scheme URI into a strongly typed target.
     */
    fun parse(rawUrl: String?): HingoliDeepLinkTarget? {
        if (rawUrl.isNullOrBlank()) return null
        val trimmed = rawUrl.trim()
        return runCatching {
            parse(Uri.parse(trimmed))
        }.getOrNull() ?: if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            HingoliDeepLinkTarget.ExternalUrl(trimmed)
        } else null
    }

    fun parse(uri: Uri?): HingoliDeepLinkTarget? {
        if (uri == null) return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase().orEmpty()
        val rawSegments = uri.pathSegments.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }

        val isCustomConnect = scheme == SCHEME_CONNECT || scheme == SCHEME_LEGACY
        val isCustomPartner = scheme == SCHEME_PARTNER
        val isWebInternal = (scheme == "https" || scheme == "http") && host in INTERNAL_HOSTS

        // External non-Hingoli web link
        if ((scheme == "https" || scheme == "http") && !isWebInternal) {
            return HingoliDeepLinkTarget.ExternalUrl(uri.toString())
        }
        if (!isCustomConnect && !isCustomPartner && !isWebInternal) {
            return null
        }

        // Normalize path tokens:
        // - hingoliconnect://listing/123 -> ["listing", "123"]
        // - https://hingoliconnect.in/apiv5/reel/4 -> ["reel", "4"]
        // - https://hingoliconnect.in/partner/requests -> ["partner", "requests"]
        val tokens = when {
            isCustomPartner -> listOf("partner") + (if (host.isNotBlank()) listOf(host) else emptyList()) + rawSegments
            isCustomConnect -> (if (host.isNotBlank()) listOf(host) else emptyList()) + rawSegments
            else -> {
                if (rawSegments.firstOrNull()?.equals("apiv5", ignoreCase = true) == true) {
                    rawSegments.drop(1)
                } else {
                    rawSegments
                }
            }
        }

        val first = tokens.firstOrNull()?.lowercase().orEmpty()
        val second = tokens.getOrNull(1)
        val third = tokens.getOrNull(2)
        val fourth = tokens.getOrNull(3)

        if (first.isEmpty() || first == "home") {
            return HingoliDeepLinkTarget.Home
        }

        return when (first) {
            // Partner routes
            "partner" -> when (second?.lowercase()) {
                "requests", "rides", "orders", "deliveries", "bookings" -> HingoliDeepLinkTarget.PartnerRequests
                "manage", "fleet", "rates", "products", "business" -> HingoliDeepLinkTarget.PartnerManage
                "inbox", "chat", "chats", "messages" -> HingoliDeepLinkTarget.PartnerInbox
                "account", "wallet", "kyc", "profile" -> HingoliDeepLinkTarget.PartnerAccount
                "register", "join", "signup" -> HingoliDeepLinkTarget.PartnerRegister(uri.getQueryParameter("role"))
                "login", "signin" -> HingoliDeepLinkTarget.PartnerLogin
                else -> HingoliDeepLinkTarget.PartnerHome
            }

            // Consumer root tabs & features
            "services", "service", "seva" -> HingoliDeepLinkTarget.Services(
                filter = uri.getQueryParameter("filter") ?: uri.getQueryParameter("category") ?: second
            )
            "all-services", "all_services" -> HingoliDeepLinkTarget.AllServices
            "market", "bazaar", "old", "selling", "shop" -> HingoliDeepLinkTarget.Market(
                filter = uri.getQueryParameter("filter"),
                condition = uri.getQueryParameter("condition") ?: second?.takeIf { it == "new" || it == "old" }
            )
            "auto", "cab", "tempo", "ride", "rides", "transport", "pravas" -> HingoliDeepLinkTarget.Transport(
                vehicle = uri.getQueryParameter("vehicle") ?: second
            )
            "businesses", "business", "directory", "shodh" -> HingoliDeepLinkTarget.Businesses(
                filter = uri.getQueryParameter("filter") ?: second
            )
            "jobs", "job", "nokri" -> HingoliDeepLinkTarget.Jobs
            "reel", "reels" -> HingoliDeepLinkTarget.Reel(second?.toIntOrNull())
            "city-hub", "city_hub", "cityhub" -> HingoliDeepLinkTarget.CityHub
            "b2b", "b2b-wholesale", "b2b_wholesale", "wholesale" -> HingoliDeepLinkTarget.B2bWholesale
            "near-me", "near_me", "nearme" -> HingoliDeepLinkTarget.NearMe
            "food", "food-delivery", "food_delivery" -> HingoliDeepLinkTarget.FoodDelivery
            "health", "health-emergency", "health_emergency", "emergency" -> HingoliDeepLinkTarget.HealthEmergency
            "account", "profile" -> HingoliDeepLinkTarget.Account
            "bookings", "my-bookings", "my_bookings" -> HingoliDeepLinkTarget.MyBookings
            "favorites", "saved", "saved-favorites", "saved_favorites" -> HingoliDeepLinkTarget.SavedFavorites
            "cart", "bazaar-cart", "bazaar_cart" -> HingoliDeepLinkTarget.Cart
            "notifications", "notification", "alerts" -> HingoliDeepLinkTarget.Notifications
            "my-listings", "my_listings" -> HingoliDeepLinkTarget.MyListings
            "edit-profile", "edit_profile" -> HingoliDeepLinkTarget.EditProfile
            "chats", "chat-list", "chat_list", "messages" -> HingoliDeepLinkTarget.ChatList

            // Parameterized screens
            "listing" -> second?.toLongOrNull()?.let { HingoliDeepLinkTarget.ListingDetail(it) }
                ?: HingoliDeepLinkTarget.Businesses()
            "listings" -> {
                val type = second ?: "services"
                val catId = third?.toIntOrNull() ?: 0
                val name = decode(fourth ?: uri.getQueryParameter("name")).ifBlank { type.replaceFirstChar { it.uppercase() } }
                HingoliDeepLinkTarget.ListingsByCategory(type, catId, name)
            }
            "old-products", "old_products" -> {
                val catId = second?.toIntOrNull() ?: 0
                val name = decode(third ?: uri.getQueryParameter("name")).ifBlank { "Bazaar" }
                HingoliDeepLinkTarget.OldProductsByCategory(catId, name)
            }
            "product", "old-product", "old_product" -> second?.toLongOrNull()?.let {
                HingoliDeepLinkTarget.ProductDetail(
                    productId = it,
                    condition = uri.getQueryParameter("condition") ?: "auto"
                )
            } ?: HingoliDeepLinkTarget.Market()
            "chat", "conversation" -> {
                val convId = second
                if (!convId.isNullOrBlank()) {
                    HingoliDeepLinkTarget.Conversation(
                        conversationId = convId,
                        title = decode(third ?: uri.getQueryParameter("title")).ifBlank { "Chat" },
                        prefill = uri.getQueryParameter("prefill")?.let(::decode)
                    )
                } else HingoliDeepLinkTarget.ChatList
            }
            "post-listing", "post_listing" -> HingoliDeepLinkTarget.PostListing(second ?: "services")
            "post-product", "post_product" -> HingoliDeepLinkTarget.PostProduct(
                listingType = second ?: "selling",
                condition = third ?: uri.getQueryParameter("condition") ?: "old"
            )
            "web", "webpage" -> {
                val targetUrl = decode(uri.getQueryParameter("url"))
                if (targetUrl.startsWith("http://") || targetUrl.startsWith("https://")) {
                    HingoliDeepLinkTarget.WebPage(
                        title = decode(uri.getQueryParameter("title")).ifBlank { "Hingoli Connect" },
                        url = targetUrl
                    )
                } else null
            }

            else -> if (isWebInternal) HingoliDeepLinkTarget.ExternalUrl(uri.toString()) else HingoliDeepLinkTarget.Home
        }
    }

    // ---- Shareable HTTPS Link Builders ----
    fun homeUrl(): String = "$BASE_WEB_URL/home"
    fun servicesUrl(filter: String? = null): String =
        if (filter.isNullOrBlank()) "$BASE_WEB_URL/services" else "$BASE_WEB_URL/services?filter=${encode(filter)}"
    fun marketUrl(condition: String? = null): String =
        if (condition.isNullOrBlank()) "$BASE_WEB_URL/bazaar" else "$BASE_WEB_URL/bazaar?condition=${encode(condition)}"
    fun transportUrl(vehicle: String? = null): String =
        if (vehicle.isNullOrBlank()) "$BASE_WEB_URL/auto" else "$BASE_WEB_URL/auto?vehicle=${encode(vehicle)}"
    fun listingUrl(listingId: Long): String = "$BASE_WEB_URL/listing/$listingId"
    fun propertyUrl(propertyId: Long): String = "$BASE_WEB_URL/open?type=property&id=$propertyId"
    fun oldProductUrl(productId: Long): String = "$BASE_WEB_URL/product/$productId?condition=old"
    fun listingsCategoryUrl(type: String, categoryId: Int, name: String): String =
        "$BASE_WEB_URL/listings/${encode(type)}/$categoryId/${encode(name)}"
    fun productUrl(productId: Long, condition: String = "auto"): String =
        "$BASE_WEB_URL/product/$productId?condition=${encode(condition)}"
    fun reelUrl(reelId: Int): String = "$BASE_WEB_URL/reel/$reelId"
    fun jobsUrl(): String = "$BASE_WEB_URL/jobs"
    fun partnerUrl(tab: String = "home"): String = "$BASE_WEB_URL/partner/${encode(tab)}"
    fun partnerRegisterUrl(role: String? = null): String =
        if (role.isNullOrBlank()) "$BASE_WEB_URL/partner/register" else "$BASE_WEB_URL/partner/register?role=${encode(role)}"
}
