package com.hingoli.hub.ui.old

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.data.model.OldProduct
import com.hingoli.hub.data.model.ShopProduct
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
 * Hingoli Bazaar Screen — Direct New & Old Products Grid
 * - New tab: displays shop_products directly with real ₹ prices + direct Chat Seller
 * - Old tab: displays old_products with NO price, just crisp "Buy Now" + direct Owner Chat
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OldCategoryScreen(
    onCategoryClick: (categoryId: Int, categoryName: String) -> Unit,
    onSubcategoryClick: (categoryId: Int, subcategoryId: Int, subcategoryName: String) -> Unit = { _, _, _ -> },
    onMenuClick: () -> Unit = {},
    onPostClick: () -> Unit = {},
    onSuperAppNavigate: (String) -> Unit = {},
    onProductClick: (productId: Long, condition: String) -> Unit = { _, _ -> },
    onChatOpen: (conversationId: String, ownerName: String) -> Unit = { _, _ -> },
    onBannerClick: (Banner) -> Unit = {},
    preselectedFilter: String? = null,
    onConsumePreselectedFilter: () -> Unit = {},
    viewModel: OldCategoryViewModel = hiltViewModel(),
    cityViewModel: CitySelectionViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val cityUiState by cityViewModel.uiState.collectAsState()
    val superState by superAppViewModel.uiState.collectAsState()
    val context = LocalContext.current

    var showCityPicker by remember { mutableStateOf(false) }
    var isOldMode by remember { mutableStateOf(false) }
    var bazaarQuery by remember { mutableStateOf("") }
    var showBottomPromo by remember { mutableStateOf(true) }

    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    LaunchedEffect(preselectedFilter) {
        if (!preselectedFilter.isNullOrBlank()) {
            if (preselectedFilter == MiniAppFilters.BAZAAR_OLD) {
                isOldMode = true
            }
            onConsumePreselectedFilter()
        }
    }

    LaunchedEffect(Unit) {
        superAppViewModel.loadMarketNewProducts()
        superAppViewModel.loadMarketOldProducts()
    }

    LaunchedEffect(superState.statusMessage) {
        superState.statusMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            superAppViewModel.clearStatusMessage()
        }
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

    val filteredNewProducts = remember(superState.marketNewProducts, bazaarQuery) {
        if (bazaarQuery.isBlank()) superState.marketNewProducts
        else superState.marketNewProducts.filter {
            it.productName.contains(bazaarQuery, true) ||
                (it.categoryName ?: "").contains(bazaarQuery, true) ||
                (it.businessName ?: "").contains(bazaarQuery, true)
        }
    }

    val filteredOldProducts = remember(superState.marketOldProducts, bazaarQuery) {
        if (bazaarQuery.isBlank()) superState.marketOldProducts
        else superState.marketOldProducts.filter {
            it.productName.contains(bazaarQuery, true) ||
                (it.categoryName ?: "").contains(bazaarQuery, true) ||
                (it.sellerName ?: "").contains(bazaarQuery, true)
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
                                text = if (isMarathi) "$cityDisplayName, MH • थेट वस्तू खरेदी" else "$cityDisplayName, MH • Direct Products",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 10.5.sp
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier.clickable { onSuperAppNavigate(Screen.ChatList.route) },
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Chats", tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isMarathi) "चॅट" else "Chats",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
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
                                text = if (isMarathi) "नवीन किंवा जुन्या वस्तू शोधा..." else "Search new or old products...",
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

                // Simple Clean New vs Old Toggle
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = CanvasLight,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ToggleModePill(
                            label = if (isMarathi) "नवीन (New)" else "New",
                            selected = !isOldMode,
                            onClick = { isOldMode = false },
                            modifier = Modifier.weight(1f)
                        )
                        ToggleModePill(
                            label = if (isMarathi) "जुने (Old)" else "Old",
                            selected = isOldMode,
                            onClick = { isOldMode = true },
                            modifier = Modifier.weight(1f)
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
                contentPadding = PaddingValues(top = 10.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isOldMode) {
                    if (superState.isLoading && filteredNewProducts.isEmpty()) {
                        item(key = "loading_new") {
                            Box(modifier = Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = BazaarThemeColor)
                            }
                        }
                    } else if (filteredNewProducts.isEmpty()) {
                        item(key = "empty_new") {
                            EmptyView(
                                message = if (isMarathi) "नवीन वस्तू उपलब्ध नाहीत" else "No new products found",
                                modifier = Modifier.fillMaxWidth().padding(28.dp)
                            )
                        }
                    } else {
                        val newRows = filteredNewProducts.chunked(2)
                        items(newRows, key = { row -> "new_${row.first().productId}" }) { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { prod ->
                                    NewBazaarProductCard(
                                        product = prod,
                                        isMarathi = isMarathi,
                                        modifier = Modifier.weight(1f),
                                        onCardClick = { onProductClick(prod.productId, "new") },
                                        onChatClick = {
                                            superAppViewModel.startDirectOwnerChat(
                                                productId = prod.productId,
                                                productName = prod.productName,
                                                productImage = prod.imageUrl,
                                                ownerUserId = prod.userId,
                                                ownerName = prod.businessName ?: "Seller",
                                                listingId = prod.listingId,
                                                onOpenChat = onChatOpen
                                            )
                                        }
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    if (superState.isLoading && filteredOldProducts.isEmpty()) {
                        item(key = "loading_old") {
                            Box(modifier = Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = BazaarThemeColor)
                            }
                        }
                    } else if (filteredOldProducts.isEmpty()) {
                        item(key = "empty_old") {
                            EmptyView(
                                message = if (isMarathi) "जुन्या वस्तू उपलब्ध नाहीत" else "No old items found",
                                modifier = Modifier.fillMaxWidth().padding(28.dp)
                            )
                        }
                    } else {
                        val oldRows = filteredOldProducts.chunked(2)
                        items(oldRows, key = { row -> "old_${row.first().productId}" }) { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { prod ->
                                    OldBazaarProductCard(
                                        product = prod,
                                        isMarathi = isMarathi,
                                        modifier = Modifier.weight(1f),
                                        onCardClick = { onProductClick(prod.productId, "old") },
                                        onBuyNowChatClick = {
                                            superAppViewModel.startDirectOwnerChat(
                                                productId = prod.productId,
                                                productName = prod.productName,
                                                productImage = prod.imageUrl,
                                                ownerUserId = prod.userId,
                                                ownerName = prod.sellerName ?: prod.seller?.name ?: "Owner",
                                                listingId = prod.productId,
                                                onOpenChat = onChatOpen
                                            )
                                        }
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (superState.isCreatingChat) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White)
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
                            text = if (isMarathi) "तुमची वस्तू विका • थेट मालक चॅट →" else "List Your Product • Direct Owner Chat →",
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
private fun ToggleModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) BazaarThemeColor else Color.Transparent
    ) {
        Box(
            modifier = Modifier.padding(vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else TextPrimary
            )
        }
    }
}

@Composable
private fun NewBazaarProductCard(
    product: ShopProduct,
    isMarathi: Boolean,
    modifier: Modifier = Modifier,
    onCardClick: () -> Unit,
    onChatClick: () -> Unit
) {
    val activePrice = product.discountedPrice?.takeIf { it > 0.0 && it < product.price } ?: product.price
    Surface(
        modifier = modifier.clickable(onClick = onCardClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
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
                    color = Color(0xFF16A34A)
                ) {
                    Text(
                        text = if (isMarathi) "नवीन" else "New",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 9.5.sp,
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
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = product.businessName ?: product.city ?: "Hingoli",
                    fontSize = 10.5.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "₹${String.format("%,.0f", activePrice)}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = PrimaryDark
                        )
                        if (product.discountedPrice != null && product.discountedPrice < product.price) {
                            Text(
                                text = "₹${String.format("%,.0f", product.price)}",
                                fontSize = 10.sp,
                                color = Color.Gray,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.clickable(onClick = onChatClick),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFFF7ED),
                        border = BorderStroke(1.dp, BazaarThemeColor.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = "Chat Owner",
                                tint = BazaarThemeColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (isMarathi) "चॅट" else "Chat",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BazaarThemeDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OldBazaarProductCard(
    product: OldProduct,
    isMarathi: Boolean,
    modifier: Modifier = Modifier,
    onCardClick: () -> Unit,
    onBuyNowChatClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onCardClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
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
                        text = if (isMarathi) "जुने" else "Old",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 9.5.sp,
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
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = product.sellerName ?: product.seller?.name ?: product.city ?: "Hingoli",
                    fontSize = 10.5.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onBuyNowChatClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BazaarThemeColor)
                ) {
                    Text(
                        text = if (isMarathi) "आता खरेदी करा" else "Buy Now",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
