package com.hingoli.hub.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.hingoli.hub.MainActivity
import com.hingoli.hub.data.repository.AuthRepository
import com.hingoli.hub.ui.account.AccountScreen
import com.hingoli.hub.ui.auth.LoginScreen
import com.hingoli.hub.ui.category.CategoryScreen
import com.hingoli.hub.ui.chat.ConversationsListScreen
import com.hingoli.hub.ui.chat.ConversationScreen
import com.hingoli.hub.ui.components.handleBannerNavigation
import com.hingoli.hub.ui.detail.ListingDetailScreen
import com.hingoli.hub.ui.product.ProductDetailScreen
import com.hingoli.hub.ui.home.HomeScreen
import com.hingoli.hub.ui.listings.CategoryListingsScreen
import com.hingoli.hub.ui.mylistings.MyListingsScreen
import com.hingoli.hub.ui.superapp.*
import com.hingoli.hub.data.settings.SettingsManager
import java.net.URLDecoder

/**
 * Extension function to find the Activity from a Context.
 * This properly handles ContextWrapper chains which is common in Compose.
 */
fun Context.findActivity(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}

@Composable
fun AppNavigation(
    navController: NavHostController,
    startDestination: String,
    onMenuClick: () -> Unit = {},
    settingsManager: SettingsManager? = null,
    authRepository: AuthRepository? = null,
    userName: String? = null,
    userPhone: String? = null,
    onLogoutClick: () -> Unit = {},
    sellingCondition: String = "old",
    sevaFilter: String? = null,
    onConsumeSevaFilter: () -> Unit = {},
    bazaarFilter: String? = null,
    onConsumeBazaarFilter: () -> Unit = {},
    shodhMode: String? = null,
    onConsumeShodhMode: () -> Unit = {},
    onSwitchMiniAppTab: (String, String?) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        // Login Screen
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }
        
        // Home Screen - Main landing page with filter chips
        composable(Screen.Home.route) {
            HomeScreen(
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                onOldProductClick = { productId ->
                    navController.navigate(Screen.OldProductDetail.createRoute(productId, "new"))
                },
                onMenuClick = onMenuClick,
                onPostClick = {
                    navController.navigate(Screen.PostListing.createRoute("services"))
                },
                onNotificationsClick = {
                    navController.navigate(Screen.Notifications.route)
                },
                onViewAllClick = { listingType ->
                    when (listingType) {
                        "services" -> onSwitchMiniAppTab(Screen.Services.route, MiniAppFilters.SEVA_ALL)
                        "selling", "old" -> onSwitchMiniAppTab(Screen.Old.route, MiniAppFilters.BAZAAR_OLD)
                        "business" -> navController.navigate(Screen.Businesses.route)
                        "jobs" -> navController.navigate(Screen.Jobs.route)
                    }
                },
                onSwitchMiniAppTab = onSwitchMiniAppTab,
                onSuperAppNavigate = { route ->
                    navController.navigate(route)
                },
                onOpenChat = { conversationId, title ->
                    navController.navigate(Screen.Conversation.createRoute(conversationId, title, "I want your service"))
                },
                onBannerClick = { banner ->
                    handleBannerNavigation(banner, navController, context)
                },
                settingsManager = settingsManager
            )
        }
        
        // Services Screen - using unified CategoryScreen
        composable(Screen.Services.route) {
            CategoryScreen(
                listingType = "services",
                onCategoryClick = { categoryId, categoryName ->
                    navController.navigate(
                        Screen.Listings.createRoute("services", categoryId, categoryName)
                    )
                },
                onMenuClick = onMenuClick,
                onPostClick = {
                    navController.navigate(Screen.PostListing.createRoute("services"))
                },
                onSuperAppNavigate = { route ->
                    navController.navigate(route)
                },
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                onBannerClick = { banner ->
                    handleBannerNavigation(banner, navController, context)
                },
                preselectedFilter = sevaFilter,
                onConsumePreselectedFilter = onConsumeSevaFilter,
                settingsManager = settingsManager
            )
        }
        
        // Reels Screen - Instagram Reels in app
        composable(Screen.Reels.route) {
            com.hingoli.hub.ui.reels.ReelsScreen(
                onMenuClick = onMenuClick,
                onBackClick = { navController.popBackStack() },
                settingsManager = settingsManager!!
            )
        }
        
        // Old Screen - Used/Old items with category browsing from old_categories
        composable(Screen.Old.route) {
            com.hingoli.hub.ui.old.OldCategoryScreen(
                onCategoryClick = { categoryId, categoryName ->
                    navController.navigate(
                        Screen.OldProducts.createRoute(categoryId, categoryName)
                    )
                },
                onSubcategoryClick = { categoryId, subcategoryId, subcategoryName ->
                    navController.navigate(
                        Screen.OldProducts.createRoute(subcategoryId, subcategoryName)
                    )
                },
                onMenuClick = onMenuClick,
                onPostClick = {
                    navController.navigate(Screen.PostListing.createRouteWithCondition("selling", "new"))
                },
                onSuperAppNavigate = { route ->
                    navController.navigate(route)
                },
                onProductClick = { productId, condition ->
                    navController.navigate(Screen.OldProductDetail.createRoute(productId, condition))
                },
                onBannerClick = { banner ->
                    handleBannerNavigation(banner, navController, context)
                },
                preselectedFilter = bazaarFilter,
                onConsumePreselectedFilter = onConsumeBazaarFilter,
                settingsManager = settingsManager
            )
        }
        
        // Old Products List Screen
        composable(
            route = Screen.OldProducts.route,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.IntType },
                navArgument("categoryName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getInt("categoryId") ?: 0
            val categoryName = java.net.URLDecoder.decode(
                backStackEntry.arguments?.getString("categoryName") ?: "",
                "UTF-8"
            )
            com.hingoli.hub.ui.old.OldProductListScreen(
                categoryId = categoryId,
                categoryName = categoryName,
                onBackClick = { navController.popBackStack() },
                onProductClick = { productId ->
                    navController.navigate(Screen.OldProductDetail.createRoute(productId, "new"))
                },
                onOpenCart = {
                    navController.navigate(Screen.Cart.route)
                },
                settingsManager = settingsManager
            )
        }
        
        // Product Detail Screen - supports both New shop products and Old second-hand items
        composable(
            route = Screen.OldProductDetail.route,
            arguments = listOf(
                navArgument("productId") { type = NavType.LongType },
                navArgument("condition") {
                    type = NavType.StringType
                    defaultValue = "auto"
                }
            )
        ) {
            ProductDetailScreen(
                onBack = { navController.popBackStack() },
                onChatClick = { conversationId, sellerName ->
                    navController.navigate(Screen.Conversation.createRoute(conversationId, sellerName))
                },
                onOpenCart = {
                    navController.navigate(Screen.Cart.route)
                }
            )
        }

        composable(Screen.Cart.route) {
            com.hingoli.hub.ui.old.BazaarCartScreen(
                onBackClick = { navController.popBackStack() },
                onViewOrdersClick = { navController.navigate(Screen.MyBookings.route) },
                settingsManager = settingsManager
            )
        }

        // Selling Screen (Bazaar)
        composable(Screen.Selling.route) {
            com.hingoli.hub.ui.old.OldCategoryScreen(
                onCategoryClick = { categoryId, categoryName ->
                    navController.navigate(
                        Screen.OldProducts.createRoute(categoryId, categoryName)
                    )
                },
                onSubcategoryClick = { _, subcategoryId, subcategoryName ->
                    navController.navigate(
                        Screen.OldProducts.createRoute(subcategoryId, subcategoryName)
                    )
                },
                onMenuClick = onMenuClick,
                onPostClick = {
                    navController.navigate(Screen.PostListing.createRouteWithCondition("selling", "new"))
                },
                onSuperAppNavigate = { route ->
                    navController.navigate(route)
                },
                onProductClick = { productId, condition ->
                    navController.navigate(Screen.OldProductDetail.createRoute(productId, condition))
                },
                onBannerClick = { banner ->
                    handleBannerNavigation(banner, navController, context)
                },
                settingsManager = settingsManager
            )
        }
        
        // Businesses / Shodh Screen (opened from Home Search)
        composable(Screen.Businesses.route) {
            CategoryScreen(
                listingType = "business",
                onCategoryClick = { categoryId, categoryName ->
                    navController.navigate(
                        Screen.Listings.createRoute("business", categoryId, categoryName)
                    )
                },
                onBackClick = { navController.popBackStack() },
                onPostClick = {
                    navController.navigate(Screen.PostListing.createRoute("business"))
                },
                onSuperAppNavigate = { route ->
                    navController.navigate(route)
                },
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                onBannerClick = { banner ->
                    handleBannerNavigation(banner, navController, context)
                },
                preselectedFilter = shodhMode,
                onConsumePreselectedFilter = onConsumeShodhMode,
                settingsManager = settingsManager
            )
        }

        // Account Tab Screen (5th Bottom Tab replacing side drawer)
        composable(Screen.Account.route) {
            AccountScreen(
                userName = userName,
                userPhone = userPhone,
                settingsManager = settingsManager,
                onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                onLogoutClick = onLogoutClick
            )
        }

        // Jobs Screen - Direct listings with filter chips (no category selection)
        composable(Screen.Jobs.route) {
            com.hingoli.hub.ui.jobs.JobsScreen(
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                onBackClick = { navController.popBackStack() },
                onPostClick = {
                    navController.navigate(Screen.PostListing.createRoute("jobs"))
                },
                settingsManager = settingsManager
            )
        }
        
        // Listings Screen
        composable(
            route = Screen.Listings.route,
            arguments = listOf(
                navArgument("listingType") { type = NavType.StringType },
                navArgument("categoryId") { type = NavType.IntType },
                navArgument("categoryName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val listingType = backStackEntry.arguments?.getString("listingType") ?: "services"
            val categoryId = backStackEntry.arguments?.getInt("categoryId") ?: 0
            val categoryName = backStackEntry.arguments?.getString("categoryName")?.let {
                URLDecoder.decode(it, "UTF-8")
            } ?: ""
            
            CategoryListingsScreen(
                listingType = listingType,
                categoryId = categoryId,
                categoryName = categoryName,
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                onProductClick = { productId ->
                    navController.navigate(Screen.OldProductDetail.createRoute(productId, "new"))
                },
                onBackClick = {
                    navController.popBackStack()
                },
                onPostClick = {
                    navController.navigate(Screen.PostListing.createRoute(listingType))
                },
                onOpenAllServices = {
                    navController.navigate(Screen.AllServices.route)
                },
                onOpenChat = { convId, title, prefill ->
                    navController.navigate(Screen.Conversation.createRoute(convId, title, prefill))
                }
            )
        }

        // Dedicated All Services Screen (opened when user clicks "सर्व सेवा" or grid-dots button)
        composable(Screen.AllServices.route) {
            com.hingoli.hub.ui.category.AllServicesCatalogScreen(
                onBackClick = { navController.popBackStack() },
                onSelectCategory = { catId, catName ->
                    navController.popBackStack()
                    navController.navigate(Screen.Listings.createRoute("services", catId, catName))
                },
                settingsManager = settingsManager
            )
        }
        
        // Listing Detail Screen
        composable(
            route = Screen.ListingDetail.route,
            arguments = listOf(
                navArgument("listingId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val listingId = backStackEntry.arguments?.getLong("listingId") ?: 0L
            
            ListingDetailScreen(
                listingId = listingId,
                onBackClick = {
                    navController.popBackStack()
                },
                onChatClick = { conversationId, listingTitle ->
                    navController.navigate(Screen.Conversation.createRoute(conversationId, listingTitle))
                },
                onBookChatClick = { conversationId, listingTitle, prefill ->
                    navController.navigate(Screen.Conversation.createRoute(conversationId, listingTitle, prefill))
                },
                onProfileIncomplete = { actionType ->
                    navController.navigate(Screen.EditProfileForAction.createRoute(actionType, listingId))
                },
                onProductClick = { productId ->
                    navController.navigate(Screen.OldProductDetail.createRoute(productId, "new"))
                },
                onBannerClick = { banner ->
                    handleBannerNavigation(banner, navController, context)
                },
                settingsManager = settingsManager
            )
        }
        
        // Chat List Screen
        composable(Screen.ChatList.route) {
            ConversationsListScreen(
                onBackClick = { navController.popBackStack() },
                onConversationClick = { conversationId, listingTitle ->
                    navController.navigate(Screen.Conversation.createRoute(conversationId, listingTitle))
                }
            )
        }
        
        // Conversation Screen
        composable(
            route = Screen.Conversation.route,
            arguments = listOf(
                navArgument("conversationId") { type = NavType.StringType },
                navArgument("listingTitle") { type = NavType.StringType },
                navArgument("prefill") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val conversationId = backStackEntry.arguments?.getString("conversationId") ?: ""
            val listingTitle = backStackEntry.arguments?.getString("listingTitle")?.let {
                URLDecoder.decode(it, "UTF-8")
            } ?: ""
            
            ConversationScreen(
                listingTitle = listingTitle,
                onBackClick = { navController.popBackStack() }
        )
        }
        
        // My Listings Screen
        composable(Screen.MyListings.route) {
            MyListingsScreen(
                onBackClick = { navController.popBackStack() },
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                onShopProductClick = { productId ->
                    navController.navigate(Screen.OldProductDetail.createRoute(productId, "auto"))
                },
                onEditClick = { listingId ->
                    navController.navigate(Screen.EditListing.createRoute(listingId))
                },
                onEditProductClick = { productId ->
                    navController.navigate(Screen.EditProduct.createRoute(productId))
                },
                onPostClick = { listingType ->
                    navController.navigate(Screen.PostListing.createRoute(listingType))
                },
                onPostProductClick = { listingType, condition ->
                    navController.navigate(Screen.PostProduct.createRoute(listingType, condition))
                }
            )
        }
        
        // Post Listing Screen (Unified Form - Create Mode)
        composable(
            route = "${Screen.PostListing.route}?condition={condition}",
            arguments = listOf(
                navArgument("listingType") { 
                    type = NavType.StringType
                    defaultValue = "services"
                },
                navArgument("condition") { 
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val listingType = backStackEntry.arguments?.getString("listingType") ?: "services"
            val condition = backStackEntry.arguments?.getString("condition")
            com.hingoli.hub.ui.listing.ListingFormScreen(
                listingType = listingType,
                listingId = null,
                condition = condition,
                onBackClick = { navController.popBackStack() },
                onSuccess = { navController.popBackStack() },
                settingsManager = settingsManager
            )
        }
        
        // Post Product Screen (with condition - for Sell Old / Sell New tabs)
        composable(
            route = Screen.PostProduct.route,
            arguments = listOf(
                navArgument("listingType") { 
                    type = NavType.StringType
                    defaultValue = "selling"
                },
                navArgument("condition") { 
                    type = NavType.StringType
                    defaultValue = "new"
                }
            )
        ) { backStackEntry ->
            val listingType = backStackEntry.arguments?.getString("listingType") ?: "selling"
            val condition = backStackEntry.arguments?.getString("condition") ?: "new"
            com.hingoli.hub.ui.listing.ListingFormScreen(
                listingType = listingType,
                listingId = null,
                condition = condition,
                onBackClick = { navController.popBackStack() },
                onSuccess = { navController.popBackStack() },
                settingsManager = settingsManager
            )
        }
        
        // Edit Listing Screen (Unified Form - Edit Mode)
        composable(
            route = Screen.EditListing.route,
            arguments = listOf(
                navArgument("listingId") { 
                    type = NavType.LongType
                }
            )
        ) { backStackEntry ->
            val listingId = backStackEntry.arguments?.getLong("listingId") ?: 0L
            com.hingoli.hub.ui.listing.ListingFormScreen(
                listingType = null,
                listingId = listingId,
                onBackClick = { navController.popBackStack() },
                onSuccess = { navController.popBackStack() },
                settingsManager = settingsManager
            )
        }
        
        // Edit Product Screen
        composable(
            route = Screen.EditProduct.route,
            arguments = listOf(
                navArgument("productId") { 
                    type = NavType.LongType
                }
            )
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getLong("productId") ?: 0L
            com.hingoli.hub.ui.product.ProductFormScreen(
                productId = productId,
                onBackClick = { navController.popBackStack() },
                onSuccess = { navController.popBackStack() }
            )
        }
        
        // Edit Profile Screen
        composable(Screen.EditProfile.route) {
            com.hingoli.hub.ui.profile.EditProfileScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        
        // Edit Profile Screen with pending action (for profile completion before Call/Chat)
        composable(
            route = Screen.EditProfileForAction.route,
            arguments = listOf(
                navArgument("pendingAction") { type = NavType.StringType },
                navArgument("listingId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val pendingAction = backStackEntry.arguments?.getString("pendingAction") ?: ""
            val listingId = backStackEntry.arguments?.getLong("listingId") ?: 0L
            
            com.hingoli.hub.ui.profile.EditProfileScreen(
                onBackClick = { navController.popBackStack() },
                pendingAction = pendingAction,
                listingId = listingId,
                onProfileCompleted = { action, lid ->
                    // Navigate back to listing detail - profile is now complete
                    // Pop back to listing detail and it will re-check profile status
                    navController.popBackStack(Screen.ListingDetail.createRoute(lid), inclusive = false)
                }
            )
        }
        
        // Notifications Screen
        composable(Screen.Notifications.route) {
            com.hingoli.hub.ui.notifications.NotificationsScreen(
                onBackClick = { navController.popBackStack() },
                onNotificationClick = { notification ->
                    // Navigate to listing if listing_id present
                    notification.listingId?.let { listingId ->
                        navController.navigate(Screen.ListingDetail.createRoute(listingId))
                    }
                }
            )
        }
        
        // WebPage Screen (for Privacy Policy, Terms of Service)
        composable(
            route = Screen.WebPage.route,
            arguments = listOf(
                navArgument("title") { type = NavType.StringType },
                navArgument("url") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val title = java.net.URLDecoder.decode(
                backStackEntry.arguments?.getString("title") ?: "",
                "UTF-8"
            )
            val url = java.net.URLDecoder.decode(
                backStackEntry.arguments?.getString("url") ?: "",
                "UTF-8"
            )
            com.hingoli.hub.ui.webpage.WebPageScreen(
                title = title,
                url = url,
                onBackClick = { navController.popBackStack() }
            )
        }

        // ==================== HINGOLI SUPER APP SCREENS ====================

        composable(Screen.CityHub.route) {
            CityHubScreen(
                onMenuClick = onMenuClick,
                onPostClick = {
                    navController.navigate(Screen.PostListing.createRouteWithCondition("selling", "old"))
                },
                onSuperAppNavigate = { route ->
                    navController.navigate(route)
                },
                settingsManager = settingsManager
            )
        }

        composable(Screen.B2bWholesale.route) {
            B2bWholesaleScreen(
                onBackClick = { navController.popBackStack() },
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                settingsManager = settingsManager
            )
        }

        composable(Screen.NearMe.route) {
            NearMeScreen(
                onBackClick = { navController.popBackStack() },
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                settingsManager = settingsManager
            )
        }

        composable(Screen.FoodDelivery.route) {
            FoodDeliveryScreen(
                onBackClick = { navController.popBackStack() },
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                settingsManager = settingsManager
            )
        }

        composable(Screen.HealthEmergency.route) {
            HealthEmergencyScreen(
                onBackClick = { navController.popBackStack() },
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                settingsManager = settingsManager
            )
        }

        composable(Screen.Transport.route) {
            CityTransportScreen(
                onMenuClick = onMenuClick,
                onOpenMessages = {
                    navController.navigate(Screen.ChatList.route)
                },
                onOpenChat = { conversationId, title ->
                    navController.navigate(Screen.Conversation.createRoute(conversationId, title, "I want your service"))
                },
                settingsManager = settingsManager
            )
        }

        composable(Screen.PartnerDashboard.route) {
            PartnerDashboardScreen(
                onBackClick = { navController.popBackStack() },
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                },
                onPostClick = {
                    navController.navigate(Screen.PostListing.createRoute("business"))
                },
                onSuperAppNavigate = { route ->
                    navController.navigate(route)
                },
                settingsManager = settingsManager
            )
        }

        composable(Screen.MyBookings.route) {
            MyBookingsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.SavedFavorites.route) {
            SavedFavoritesScreen(
                onBackClick = { navController.popBackStack() },
                onListingClick = { listingId ->
                    navController.navigate(Screen.ListingDetail.createRoute(listingId))
                }
            )
        }
    }
}

