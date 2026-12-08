package com.hingoli.hub.ui.old

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.data.model.OldProduct
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.city.CitySelectionBottomSheet
import com.hingoli.hub.ui.city.CitySelectionViewModel
import com.hingoli.hub.ui.components.*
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
    viewModel: OldCategoryViewModel = hiltViewModel(),
    cityViewModel: CitySelectionViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val cityUiState by cityViewModel.uiState.collectAsState()
    val superState by superAppViewModel.uiState.collectAsState()

    var showCityPicker by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) } // 0 = Buy & Sell (Used Grid), 1 = Categories, 2 = B2B Wholesale
    var showBottomPromo by remember { mutableStateOf(true) }

    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    LaunchedEffect(Unit) {
        viewModel.loadCategories()
        superAppViewModel.loadMarketOldProducts()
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

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(PrimaryDark, Primary)))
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
                        Text(
                            text = if (isMarathi) "हिंगोली कनेक्ट | बाजार" else "Hingoli Connect | Market",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Surface(
                        modifier = Modifier.clickable { showCityPicker = true },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = WarningOrange, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(cityDisplayName, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Underline Tabs matching Mockup 1 Phone 3 (Adapted to Approved Revenue Model)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(
                        "Buy & Sell (Used)",
                        "All Categories",
                        "Wholesale / B2B"
                    ).forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (idx == 2) {
                                        onSuperAppNavigate(Screen.B2bWholesale.route)
                                    } else {
                                        selectedTab = idx
                                    }
                                }
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) PrimaryDark else TextSecondary,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.7f)
                                    .height(2.5.dp)
                                    .background(if (active) Primary else Color.Transparent)
                            )
                        }
                    }
                }
            }
        },
        containerColor = Color(0xFFF8FAFC)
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
                // Trust & Revenue Badges matching Mockup 1 Phone 3
                item(key = "trust_pills") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFDCFCE7)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Direct Local Seller", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF166534), maxLines = 1)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSuperAppNavigate(Screen.PartnerDashboard.route) },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFEF3C7)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.TrendingUp, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Bid Rank ₹99+", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E), maxLines = 1)
                            }
                        }
                    }
                }

                if (uiState.topBanners.isNotEmpty()) {
                    item(key = "top_banners") {
                        BannerCarousel(banners = uiState.topBanners, onBannerClick = onBannerClick)
                    }
                }

                if (selectedTab == 0) {
                    if (superState.isLoading && superState.marketOldProducts.isEmpty()) {
                        item(key = "loading_old") {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Primary)
                            }
                        }
                    } else {
                        val rows = superState.marketOldProducts.chunked(2)
                        items(rows, key = { row -> row.first().productId }) { pair ->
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
                } else {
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

            // Bottom floating Post Used Item (₹99 Fee) banner matching Mockup 1 Phone 3
            if (showBottomPromo) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .clickable { onPostClick() },
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, WarningOrange)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.LocalOffer, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMarathi) "जुनी वस्तू विका • ₹99 जाहिरात शुल्क" else "Sell Old Item in Hingoli • ₹99 Ad Fee →",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = Color(0xFF92400E),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showBottomPromo = false }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = Color(0xFF92400E), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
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
                Text(
                    text = section.category.getLocalizedName(isMarathi),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryDark
                )
                if (section.category.productCount > 0) {
                    Surface(shape = RoundedCornerShape(10.dp), color = SurfaceVariantLight) {
                        Text(
                            text = "${section.category.productCount} items",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                    }
                }
            }
            if (section.subcategories.isNotEmpty()) {
                section.subcategories.chunked(4).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { sub ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(4.dp)
                                    .clickable { onSubcategoryClick(sub) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SurfaceVariantLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (sub.imageUrl != null) {
                                        SmoothThumbImage(url = sub.imageUrl, contentDescription = sub.name, modifier = Modifier.fillMaxSize(), targetWidthPx = 140, targetHeightPx = 140)
                                    } else {
                                        Text(sub.getLocalizedName(isMarathi).take(2).uppercase(), color = Primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = sub.getLocalizedName(isMarathi),
                                    fontSize = 10.sp,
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
