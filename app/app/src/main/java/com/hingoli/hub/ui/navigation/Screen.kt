package com.hingoli.hub.ui.navigation

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.hingoli.hub.R
import com.hingoli.hub.ui.theme.*

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Home : Screen("home")
    object Services : Screen("services")
    object AllServices : Screen("all_services")
    object Old : Screen("old")             // Old items (condition=old)
    object OldProducts : Screen("old_products/{categoryId}/{categoryName}") {
        fun createRoute(categoryId: Int, categoryName: String): String {
            val encodedName = java.net.URLEncoder.encode(categoryName, "UTF-8")
            return "old_products/$categoryId/$encodedName"
        }
    }
    object OldProductDetail : Screen("old_product/{productId}?condition={condition}") {
        fun createRoute(productId: Long, condition: String = "auto"): String {
            return "old_product/$productId?condition=$condition"
        }
    }
    object Selling : Screen("selling")     // Legacy - redirects based on condition
    object Businesses : Screen("businesses")
    object Jobs : Screen("jobs")           // Now in drawer menu
    object Reels : Screen("reels")         // Instagram Reels - center of bottom nav
    object Listings : Screen("listings/{listingType}/{categoryId}/{categoryName}") {
        fun createRoute(listingType: String, categoryId: Int, categoryName: String): String {
            val encodedName = java.net.URLEncoder.encode(categoryName, "UTF-8")
            return "listings/$listingType/$categoryId/$encodedName"
        }
    }
    object ListingDetail : Screen("listing/{listingId}") {
        fun createRoute(listingId: Long): String {
            return "listing/$listingId"
        }
    }
    object ChatList : Screen("chat_list")
    object Conversation : Screen("conversation/{conversationId}/{listingTitle}?prefill={prefill}") {
        fun createRoute(conversationId: String, listingTitle: String, prefillMessage: String? = null): String {
            val encTitle = java.net.URLEncoder.encode(listingTitle, "UTF-8")
            val encPrefill = prefillMessage?.takeIf { it.isNotBlank() }?.let {
                "?prefill=${java.net.URLEncoder.encode(it, "UTF-8")}"
            } ?: ""
            return "conversation/$conversationId/$encTitle$encPrefill"
        }
    }
    object PostListing : Screen("post_listing/{listingType}") {
        fun createRoute(listingType: String = "services"): String {
            return "post_listing/$listingType"
        }
        fun createRouteWithCondition(listingType: String, condition: String): String {
            return "post_listing/$listingType?condition=$condition"
        }
    }
    object PostProduct : Screen("post_product/{listingType}/{condition}") {
        fun createRoute(listingType: String = "selling", condition: String = "old"): String {
            return "post_product/$listingType/$condition"
        }
    }
    object EditListing : Screen("edit_listing/{listingId}") {
        fun createRoute(listingId: Long): String {
            return "edit_listing/$listingId"
        }
    }
    object EditProduct : Screen("edit_product/{productId}") {
        fun createRoute(productId: Long): String {
            return "edit_product/$productId"
        }
    }
    object MyListings : Screen("my_listings")
    object EditProfile : Screen("edit_profile")
    object EditProfileForAction : Screen("edit_profile_for_action/{pendingAction}/{listingId}") {
        fun createRoute(pendingAction: String, listingId: Long): String {
            return "edit_profile_for_action/$pendingAction/$listingId"
        }
    }
    object Notifications : Screen("notifications")
    object WebPage : Screen("webpage/{title}/{url}") {
        fun createRoute(title: String, url: String): String {
            return "webpage/${java.net.URLEncoder.encode(title, "UTF-8")}/${java.net.URLEncoder.encode(url, "UTF-8")}"
        }
    }
    object CityHub : Screen("city_hub")
    object B2bWholesale : Screen("b2b_wholesale")
    object NearMe : Screen("near_me")
    object FoodDelivery : Screen("food_delivery")
    object HealthEmergency : Screen("health_emergency")
    object Transport : Screen("transport")
    object Account : Screen("account")
    object PartnerDashboard : Screen("partner_dashboard")
    object MyBookings : Screen("my_bookings")
    object SavedFavorites : Screen("saved_favorites")
    object Cart : Screen("bazaar_cart")
}

data class BottomNavItem(
    val title: String,
    val titleMr: String,
    val screen: Screen,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    @DrawableRes val colorIconRes: Int,
    val accentColor: Color
)

object MiniAppFilters {
    const val SEVA_ALL = "seva_all"
    const val SEVA_HEALTH = "seva_health"
    const val BAZAAR_ALL = "bazaar_all"
    const val BAZAAR_SHOPS = "bazaar_shops"
    const val BAZAAR_FOOD = "bazaar_food"
    const val BAZAAR_B2B = "bazaar_b2b"
    const val BAZAAR_OLD = "bazaar_old"
    const val SHODH_DIRECTORY = "shodh_directory"
    const val SHODH_JOBS = "shodh_jobs"
    const val SHODH_BULLETIN = "shodh_bulletin"
}

// Color-coded 5-Tab Super App Navigation with Custom Colorful Icons
val bottomNavItems = listOf(
    BottomNavItem(
        title = "Home",
        titleMr = "होम",
        screen = Screen.Home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        colorIconRes = R.drawable.ic_color_home,
        accentColor = HomeThemeColor
    ),
    BottomNavItem(
        title = "Services",
        titleMr = "सेवा",
        screen = Screen.Services,
        selectedIcon = Icons.Filled.Handyman,
        unselectedIcon = Icons.Outlined.Handyman,
        colorIconRes = R.drawable.ic_color_mechanic,
        accentColor = SevaThemeColor
    ),
    BottomNavItem(
        title = "Market",
        titleMr = "बाजार",
        screen = Screen.Old,
        selectedIcon = Icons.Filled.ShoppingBag,
        unselectedIcon = Icons.Outlined.ShoppingBag,
        colorIconRes = R.drawable.ic_color_bag,
        accentColor = BazaarThemeColor
    ),
    BottomNavItem(
        title = "Auto",
        titleMr = "ऑटो",
        screen = Screen.Transport,
        selectedIcon = Icons.Filled.DirectionsCar,
        unselectedIcon = Icons.Outlined.DirectionsCar,
        colorIconRes = R.drawable.ic_rapido_auto,
        accentColor = Color(0xFFEAB308)
    ),
    BottomNavItem(
        title = "Account",
        titleMr = "खाते",
        screen = Screen.Account,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        colorIconRes = R.drawable.ic_color_account,
        accentColor = ShodhThemeColor
    )
)

// Drawer menu items (Jobs moved here)
data class DrawerMenuItem(
    val title: String,
    val titleMr: String,
    val screen: Screen,
    val icon: ImageVector
)

val drawerMenuItems = listOf(
    DrawerMenuItem(
        title = "Jobs",
        titleMr = "नोकरी",
        screen = Screen.Jobs,
        icon = Icons.Filled.BusinessCenter
    )
)
