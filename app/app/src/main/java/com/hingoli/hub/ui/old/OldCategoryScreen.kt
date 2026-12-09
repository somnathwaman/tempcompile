package com.hingoli.hub.ui.old

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.R
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.data.model.Listing
import com.hingoli.hub.data.model.OldProduct
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.city.CitySelectionBottomSheet
import com.hingoli.hub.ui.city.CitySelectionViewModel
import com.hingoli.hub.ui.components.*
import com.hingoli.hub.ui.navigation.MiniAppFilters
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import com.hingoli.hub.ui.theme.*

/**
 * Marketplace Screen matching Mockup Sheet 1 Phone 3 (2-col Used Products Grid + B2B Wholesale + Categories + ₹99 Ad Banner)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OldCategoryScreen(
    onCategoryClick: (categoryId: Int, categoryName: String) -> Unit,
    onSubcategoryClick: (categoryId: Int, subcategoryId: Int, subcategoryName: String) -> Unit = { _, _, _ -> },
    onMenuClick: () -> Unit = {},
    onPostClick: () -> Unit = {},
    onSuperAppNavigate: (String) -> Unit = {},
    onProductClick: (Long) -> Unit = {},
    onBannerClick: (Banner) -> Unit = {},
    preselectedFilter: String? = null,
    onConsumePreselectedFilter: () -> Unit = {},
    viewModel: OldCategoryViewModel = hiltViewModel(),
    cityViewModel: CitySelectionViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val cityUiState by cityViewModel.uiState.collectAsState()
    val superState by superAppViewModel.uiState.collectAsState()

    var showCityPicker by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(MiniAppFilters.BAZAAR_ALL) }
    var bazaarQuery by remember { mutableStateOf("") }
    var showBottomPromo by remember { mutableStateOf(true) }

    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    LaunchedEffect(preselectedFilter) {
        if (!preselectedFilter.isNullOrBlank()) {
            activeFilter = preselectedFilter
            onConsumePreselectedFilter()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadCategories()
        superAppViewModel.loadMarketOldProducts()
        superAppViewModel.loadLocalShops()
        superAppViewModel.loadFoodListings()
        superAppViewModel.loadB2bHub()
    }

    if (showCityPicker) {
        CitySelectionBottomSheet(
            onDismiss = { showCityPicker = false },
            onCitySelected = { },
            isMarathi = isMarathi,
            viewModel = cityViewModel
        )
    }

    val cityDisplayName = cityUiState.selectedCity?.getLocalizedName(isMarathi)
        ?: if (isMarathi) "हिंगोली" else "Hingoli"

    val filteredOldProducts = remember(superState.marketOldProducts, bazaarQuery) {
        if (bazaarQuery.isBlank()) superState.marketOldProducts
        else superState.marketOldProducts.filter {
            it.productName.contains(bazaarQuery, true) || (it.categoryName ?: "").contains(bazaarQuery, true)
        }
    }
    val filteredShops = remember(superState.localShops, bazaarQuery) {
        if (bazaarQuery.isBlank()) superState.localShops
        else superState.localShops.filter {
            it.title.contains(bazaarQuery, true) || (it.categoryName ?: "").contains(bazaarQuery, true)
        }
    }
    val filteredFood = remember(superState.foodListings, bazaarQuery) {
        if (bazaarQuery.isBlank()) superState.foodListings
        else superState.foodListings.filter {
            it.title.contains(bazaarQuery, true) || (it.categoryName ?: "").contains(bazaarQuery, true)
        }
    }
    val filteredB2b = remember(superState.b2bSuppliers, bazaarQuery) {
        if (bazaarQuery.isBlank()) superState.b2bSuppliers
        else superState.b2bSuppliers.filter {
            it.title.contains(bazaarQuery, true) || (it.categoryName ?: "").contains(bazaarQuery, true)
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(BazaarThemeDark, BazaarThemeColor)))
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onMenuClick, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.White)
                        }
                        HingoliConnectLogoMark(size = 28.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isMarathi) "हिंगोली बाजार" else "Hingoli Bazaar",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = if (isMarathi) "$cityDisplayName, MH • थेट स्थानिक बाजार" else "$cityDisplayName, MH • Local Commerce",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 10.5.sp
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier.clickable { onSuperAppNavigate(Screen.SavedFavorites.route) },
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = "Saved", tint = Color.White, modifier = Modifier.size(16.dp))
                                if (superState.favoritesCount > 0 || filteredOldProducts.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${filteredOldProducts.size}",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier.clickable { showCityPicker = true },
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = WarningOrange, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(cityDisplayName, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Orange Bazaar Search Bar
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White
                ) {
                    TextField(
                        value = bazaarQuery,
                        onValueChange = { bazaarQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = if (isMarathi) "किराणा, खाद्य, होलसेल किंवा जुन्या वस्तू शोधा..." else "Search grocery, food, wholesale, used items...",
                                fontSize = 12.5.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = BazaarThemeColor) },
                        trailingIcon = {
                            if (bazaarQuery.isNotEmpty()) {
                                IconButton(onClick = { bazaarQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        singleLine = true
                    )
                }

                // Spec 3.3 Horizontal Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        MiniAppFilters.BAZAAR_ALL to if (isMarathi) "सर्व बाजार" else "All Bazaar",
                        MiniAppFilters.BAZAAR_SHOPS to if (isMarathi) "किराणा व दुकाने" else "Grocery & Shops",
                        MiniAppFilters.BAZAAR_FOOD to if (isMarathi) "खाद्य व हॉटेल्स" else "Food & Hotels",
                        MiniAppFilters.BAZAAR_B2B to if (isMarathi) "होलसेल व B2B" else "Wholesale & B2B",
                        MiniAppFilters.BAZAAR_OLD to if (isMarathi) "जुने वस्तू" else "Used Items"
                    ).forEach { (key, label) ->
                        val selected = activeFilter == key
                        FilterChip(
                            selected = selected,
                            onClick = { activeFilter = key },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BazaarThemeColor,
                                selectedLabelColor = Color.White,
                                containerColor = CanvasLight,
                                labelColor = TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = BorderLight
                            )
                        )
                    }
                }
            }
        },
        containerColor = CanvasLight
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Spec 3.3 Local Commerce Banner
                item(key = "local_commerce_banner") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFFF7ED),
                        border = BorderStroke(1.dp, BazaarThemeColor.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IllustratedIconBadge(Icons.Default.Storefront, BazaarThemeColor, containerSize = 40.dp, iconSize = 20.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isMarathi) "हिंगोली लोकल बाजार - थेट स्थानिक दुकानातून खरेदी करा" else "Hingoli Local Market - Shop Direct from Local Stores",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = Color(0xFF9A3412),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Spec 3.3: 4-Column Core Market Categories
                item(key = "core_market_4col") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val coreCats = listOf(
                            Triple(if (isMarathi) "स्थानिक दुकाने" else "Local Shops", R.drawable.ic_bz_grocery to Color(0xFFDCFCE7), MiniAppFilters.BAZAAR_SHOPS),
                            Triple(if (isMarathi) "खाद्य व हॉटेल्स" else "Food & Hotels", R.drawable.ic_color_food to Color(0xFFFFEDD5), MiniAppFilters.BAZAAR_FOOD),
                            Triple(if (isMarathi) "होलसेल व B2B" else "Wholesale", R.drawable.ic_bz_wholesale to Color(0xFFFEF3C7), MiniAppFilters.BAZAAR_B2B),
                            Triple(if (isMarathi) "जुने वस्तू" else "Used Ads", R.drawable.ic_color_bag to Color(0xFFFFFBEB), MiniAppFilters.BAZAAR_OLD)
                        )
                        coreCats.forEach { (label, iconPair, targetKey) ->
                            val isAct = activeFilter == targetKey
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeFilter = targetKey },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isAct) Color(0xFFFFF7ED) else Color.White,
                                border = BorderStroke(if (isAct) 1.5.dp else 1.dp, if (isAct) BazaarThemeColor else BorderLight)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    ColorfulSvgBadge(
                                        iconRes = iconPair.first,
                                        contentDescription = label,
                                        bgColor = iconPair.second,
                                        containerSize = 44.dp,
                                        iconSize = 28.dp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Filter-specific content sections
                if (activeFilter in listOf(MiniAppFilters.BAZAAR_ALL, MiniAppFilters.BAZAAR_SHOPS) && filteredShops.isNotEmpty()) {
                    item(key = "bazaar_shops_hdr") {
                        BazaarSectionHeader(
                            title = if (isMarathi) "स्थानिक दुकाने व किराणा" else "Local Shops & Grocery",
                            actionText = if (isMarathi) "सर्व पहा" else "See All",
                            onAction = { onSuperAppNavigate(Screen.Listings.createRoute("business", 150088, "Retail & Shopping")) }
                        )
                    }
                    item(key = "bazaar_shops_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredShops.take(10), key = { "shop_${it.listingId}" }) { shop ->
                                BazaarListingThumbCard(listing = shop) {
                                    onSuperAppNavigate(Screen.ListingDetail.createRoute(shop.listingId))
                                }
                            }
                        }
                    }
                }

                if (activeFilter in listOf(MiniAppFilters.BAZAAR_ALL, MiniAppFilters.BAZAAR_FOOD) && filteredFood.isNotEmpty()) {
                    item(key = "bazaar_food_hdr") {
                        BazaarSectionHeader(
                            title = if (isMarathi) "खाद्य, धाबे व हॉटेल्स" else "Food & Local Hotels",
                            actionText = if (isMarathi) "सर्व हॉटेल्स" else "All Dining",
                            onAction = { onSuperAppNavigate(Screen.FoodDelivery.route) }
                        )
                    }
                    item(key = "bazaar_food_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredFood.take(10), key = { "food_${it.listingId}" }) { food ->
                                BazaarListingThumbCard(listing = food) {
                                    onSuperAppNavigate(Screen.ListingDetail.createRoute(food.listingId))
                                }
                            }
                        }
                    }
                }

                if (activeFilter == MiniAppFilters.BAZAAR_B2B) {
                    item(key = "b2b_post_cta") {
                        Button(
                            onClick = { onSuperAppNavigate(Screen.B2bWholesale.route) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BazaarThemeColor)
                        ) {
                            Text(
                                text = if (isMarathi) "होलसेल मागणी पोस्ट करा / पुरवठादार पहा →" else "Post Bulk Requirement / Full B2B Hub →",
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    items(filteredB2b.take(10), key = { "b2b_${it.listingId}" }) { sup ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            ListingCard(listing = sup, onClick = { onSuperAppNavigate(Screen.ListingDetail.createRoute(sup.listingId)) })
                        }
                    }
                }

                if (activeFilter in listOf(MiniAppFilters.BAZAAR_ALL, MiniAppFilters.BAZAAR_OLD)) {
                    item(key = "used_offers_hdr") {
                        BazaarSectionHeader(
                            title = if (isMarathi) "स्थानिक ऑफर्स व नवीन वस्तू" else "Local Offers & Used Items",
                            actionText = if (isMarathi) "₹99 जाहिरात टाका" else "Post ₹99 Ad",
                            onAction = onPostClick
                        )
                    }
                    if (superState.isLoading && filteredOldProducts.isEmpty()) {
                        item(key = "loading_old") {
                            Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = BazaarThemeColor)
                            }
                        }
                    } else {
                        val rows = filteredOldProducts.chunked(2)
                        items(rows, key = { row -> "old_${row.first().productId}" }) { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { prod ->
                                    MarketGridProductCard(
                                        product = prod,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onProductClick(prod.productId) }
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Merchant Storefront Onboarding Strip (Spec 3.3)
                item(key = "merchant_storefront_strip") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clickable { onSuperAppNavigate(Screen.PostListing.createRoute("business")) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BazaarThemeColor.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ColorfulSvgBadge(R.drawable.ic_color_bag, "Hingoli Bazaar", Color(0xFFFFEDD5), containerSize = 44.dp, iconSize = 28.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMarathi) "तुमचे दुकान बाजारात जोडा • ₹199/महिना" else "Add Your Store to Hingoli Bazaar • ₹199/mo",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = BazaarThemeDark
                                )
                                Text(
                                    text = if (isMarathi) "₹99 रँक बूस्टसह टॉपवर दिसा" else "Get featured orders + ₹99 rank boost",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BazaarThemeColor)
                        }
                    }
                }

                // Used Categories directory breakdown
                if (activeFilter in listOf(MiniAppFilters.BAZAAR_ALL, MiniAppFilters.BAZAAR_OLD) && uiState.categorySections.isNotEmpty()) {
                    item(key = "old_cats_hdr") {
                        Text(
                            text = if (isMarathi) "जुन्या वस्तू श्रेणी" else "Browse Used Categories",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    items(uiState.categorySections, key = { it.category.id }) { section ->
                        OldCategorySectionCard(
                            section = section,
                            isMarathi = isMarathi,
                            onCategoryClick = { onCategoryClick(section.category.id, section.category.getLocalizedName(isMarathi)) },
                            onSubcategoryClick = { sub -> onSubcategoryClick(section.category.id, sub.id, sub.getLocalizedName(isMarathi)) }
                        )
                    }
                }

                if (uiState.bottomBanners.isNotEmpty()) {
                    item(key = "bottom_banners") {
                        BannerCarousel(banners = uiState.bottomBanners, onBannerClick = onBannerClick)
                    }
                }
            }

            if (showBottomPromo) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .clickable { onPostClick() },
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFF7ED),
                    border = BorderStroke(1.dp, BazaarThemeColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.LocalOffer, contentDescription = null, tint = BazaarThemeColor, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMarathi) "जुनी वस्तू विका • ₹99 जाहिरात शुल्क →" else "Sell Old Item in Hingoli • ₹99 Ad Fee →",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = BazaarThemeDark,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showBottomPromo = false }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = BazaarThemeDark, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BazaarSectionHeader(title: String, actionText: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = TextPrimary)
        Text(
            text = actionText,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = BazaarThemeColor,
            modifier = Modifier.clickable(onClick = onAction)
        )
    }
}

@Composable
private fun BazaarListingThumbCard(listing: Listing, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .width(150.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            SmoothThumbImage(
                url = listing.mainImageUrl,
                contentDescription = listing.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(10.dp)),
                targetWidthPx = 280,
                targetHeightPx = 190
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(listing.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listing.location ?: listing.city ?: "Hingoli", fontSize = 10.5.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MarketGridProductCard(
    product: OldProduct,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(Color(0xFFF1F5F9))
            ) {
                SmoothThumbImage(
                    url = product.imageUrl,
                    contentDescription = product.productName,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                    targetWidthPx = 320,
                    targetHeightPx = 280
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = PrimaryDark.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = product.categoryName ?: "Used",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = product.productName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "₹${String.format("%,.0f", product.price)}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = PrimaryDark
                )
                Text(
                    text = product.city ?: "Hingoli",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun OldCategorySectionCard(
    section: OldCategorySection,
    isMarathi: Boolean,
    onCategoryClick: () -> Unit,
    onSubcategoryClick: (com.hingoli.hub.data.model.OldCategory) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCategoryClick)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    val (catRes, catBg) = bazaarCategorySvgRes(section.category.name, section.category.id)
                    ColorfulSvgBadge(catRes, section.category.name, catBg, containerSize = 36.dp, iconSize = 22.dp, cornerRadius = 10.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = section.category.getLocalizedName(isMarathi),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BazaarThemeDark
                    )
                }
                if (section.category.productCount > 0) {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFFFF7ED)) {
                        Text(
                            text = "${section.category.productCount} items",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BazaarThemeColor
                        )
                    }
                }
            }
            if (section.subcategories.isNotEmpty()) {
                section.subcategories.chunked(4).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { sub ->
                            val (subRes, subBg) = bazaarCategorySvgRes("${section.category.name} ${sub.name}", sub.id)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(4.dp)
                                    .clickable { onSubcategoryClick(sub) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ColorfulSvgBadge(
                                    iconRes = subRes,
                                    contentDescription = sub.getLocalizedName(isMarathi),
                                    bgColor = subBg,
                                    containerSize = 50.dp,
                                    iconSize = 30.dp,
                                    cornerRadius = 14.dp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = sub.getLocalizedName(isMarathi),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        repeat(4 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
