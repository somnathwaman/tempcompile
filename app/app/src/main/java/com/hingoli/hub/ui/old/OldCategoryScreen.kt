package com.hingoli.hub.ui.old

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.city.CitySelectionBottomSheet
import com.hingoli.hub.ui.city.CitySelectionViewModel
import com.hingoli.hub.ui.components.*
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import com.hingoli.hub.ui.theme.*

private data class BazaarMainCategory(
    val key: String,
    val labelEn: String,
    val labelMr: String,
    val keywords: List<String>
)

private val BAZAAR_MAIN_CATEGORIES = listOf(
    BazaarMainCategory("all", "All", "सर्व", emptyList()),
    BazaarMainCategory("electronics", "Electronics", "इलेक्ट्रॉनिक्स", listOf("electr", "appli", "fridge", "ac ", "wash", "tv", "mixer", "laptop", "computer")),
    BazaarMainCategory("mobiles", "Mobiles", "मोबाईल", listOf("mobil", "phone", "iphone", "samsung", "redmi", "oneplus", "vivo", "oppo")),
    BazaarMainCategory("furniture", "Furniture", "फर्निचर", listOf("furn", "home", "kitchen", "table", "sofa", "bed", "chair", "almirah")),
    BazaarMainCategory("vehicles", "Vehicles", "वाहने", listOf("vehic", "bike", "car", "scooter", "activa", "pulsar", "splendor", "auto")),
    BazaarMainCategory("grocery", "Grocery", "किराणा", listOf("groc", "fruit", "veg", "kirana", "dairy", "atta", "rice", "dal", "masala", "snack", "beverage")),
    BazaarMainCategory("books", "Books", "पुस्तके", listOf("book", "station", "sport", "hobbi", "पुस्तक", "संभाजी", "अग्निपंख", "अंत")),
    BazaarMainCategory("fashion", "Fashion", "फॅशन", listOf("fash", "cloth", "apparel", "shirt", "saree", "shoe", "watch")),
    BazaarMainCategory("business", "Business", "व्यवसाय", listOf("business", "industrial", "agro", "whole", "machine", "mill"))
)

private data class UnifiedBazaarProduct(
    val uniqueKey: String,
    val productId: Long,
    val listingId: Long,
    val productName: String,
    val categoryName: String?,
    val sellerName: String?,
    val city: String?,
    val imageUrl: String?,
    val price: Double,
    val discountedPrice: Double?,
    val ownerUserId: Long?,
    val isOld: Boolean
)

/**
 * Hingoli Bazaar Screen — 3-Column Direct Product Grid + Main Product Categories
 * - No New/Old toggle; displays main product categories (Electronics, Mobiles, Vehicles, etc.)
 * - New items show actual ₹ price + Chat button
 * - Old items hide price completely and show crisp "Buy Now" opening direct owner chat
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
    var selectedCategoryKey by remember { mutableStateOf("all") }
    var bazaarQuery by remember { mutableStateOf("") }
    var showBottomPromo by remember { mutableStateOf(true) }

    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    LaunchedEffect(preselectedFilter) {
        if (!preselectedFilter.isNullOrBlank()) {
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

    val allProducts = remember(superState.marketNewProducts, superState.marketOldProducts) {
        val newMapped = superState.marketNewProducts.map { prod ->
            UnifiedBazaarProduct(
                uniqueKey = "new_${prod.productId}",
                productId = prod.productId,
                listingId = prod.listingId,
                productName = prod.productName,
                categoryName = prod.categoryName,
                sellerName = prod.businessName,
                city = prod.city,
                imageUrl = prod.imageUrl,
                price = prod.price,
                discountedPrice = prod.discountedPrice,
                ownerUserId = prod.userId,
                isOld = false
            )
        }
        val oldMapped = superState.marketOldProducts.map { prod ->
            UnifiedBazaarProduct(
                uniqueKey = "old_${prod.productId}",
                productId = prod.productId,
                listingId = prod.productId,
                productName = prod.productName,
                categoryName = prod.categoryName,
                sellerName = prod.sellerName ?: prod.seller?.name,
                city = prod.city,
                imageUrl = prod.imageUrl,
                price = prod.price,
                discountedPrice = null,
                ownerUserId = prod.userId,
                isOld = true
            )
        }
        newMapped + oldMapped
    }

    val filteredProducts = remember(allProducts, selectedCategoryKey, bazaarQuery) {
        val catDef = BAZAAR_MAIN_CATEGORIES.firstOrNull { it.key == selectedCategoryKey }
        allProducts.filter { item ->
            val matchesQuery = bazaarQuery.isBlank() ||
                item.productName.contains(bazaarQuery, ignoreCase = true) ||
                (item.categoryName ?: "").contains(bazaarQuery, ignoreCase = true) ||
                (item.sellerName ?: "").contains(bazaarQuery, ignoreCase = true)
            val matchesCat = catDef == null || catDef.key == "all" || run {
                val haystack = "${item.categoryName ?: ""} ${item.productName}".lowercase()
                catDef.keywords.any { kw -> haystack.contains(kw) }
            }
            matchesQuery && matchesCat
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
                                text = if (isMarathi) "इलेक्ट्रॉनिक्स, मोबाईल, वस्तू शोधा..." else "Search electronics, mobiles, products...",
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

                // Main Product Categories Bar (replaces New/Old toggle)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(vertical = 8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(BAZAAR_MAIN_CATEGORIES, key = { it.key }) { category ->
                        val selected = selectedCategoryKey == category.key
                        val label = if (isMarathi) category.labelMr else category.labelEn
                        val (catIconRes, catBgColor) = bazaarCategorySvgRes(category.labelEn)
                        Surface(
                            modifier = Modifier.clickable { selectedCategoryKey = category.key },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) Color(0xFFFFF7ED) else CanvasLight,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) BazaarThemeColor else BorderLight
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ColorfulSvgBadge(
                                    iconRes = catIconRes,
                                    contentDescription = label,
                                    bgColor = if (selected) BazaarThemeColor.copy(alpha = 0.14f) else catBgColor,
                                    containerSize = 26.dp,
                                    iconSize = 18.dp,
                                    cornerRadius = 8.dp
                                )
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) BazaarThemeDark else TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (superState.isLoading && filteredProducts.isEmpty()) {
                    item(key = "loading_products") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = BazaarThemeColor)
                        }
                    }
                } else if (filteredProducts.isEmpty()) {
                    item(key = "empty_products") {
                        EmptyView(
                            message = if (isMarathi) "या श्रेणीत वस्तू उपलब्ध नाहीत" else "No products found in this category",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp)
                        )
                    }
                } else {
                    val rows = filteredProducts.chunked(3)
                    items(rows, key = { row -> row.first().uniqueKey }) { triple ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            triple.forEach { prod ->
                                BazaarThreeGridProductCard(
                                    product = prod,
                                    isMarathi = isMarathi,
                                    modifier = Modifier.weight(1f),
                                    onCardClick = {
                                        onProductClick(prod.productId, if (prod.isOld) "old" else "new")
                                    },
                                    onActionChatClick = {
                                        superAppViewModel.startDirectOwnerChat(
                                            productId = prod.productId,
                                            productName = prod.productName,
                                            productImage = prod.imageUrl,
                                            ownerUserId = prod.ownerUserId,
                                            ownerName = prod.sellerName ?: if (prod.isOld) "Owner" else "Seller",
                                            listingId = prod.listingId,
                                            onOpenChat = onChatOpen
                                        )
                                    }
                                )
                            }
                            repeat(3 - triple.size) {
                                Spacer(modifier = Modifier.weight(1f))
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
private fun BazaarThreeGridProductCard(
    product: UnifiedBazaarProduct,
    isMarathi: Boolean,
    modifier: Modifier = Modifier,
    onCardClick: () -> Unit,
    onActionChatClick: () -> Unit
) {
    val activePrice = product.discountedPrice?.takeIf { it > 0.0 && it < product.price } ?: product.price
    Surface(
        modifier = modifier.clickable(onClick = onCardClick),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column {
            SmoothThumbImage(
                url = product.imageUrl,
                contentDescription = product.productName,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp)
                    .background(Color(0xFFF1F5F9))
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
                targetWidthPx = 240,
                targetHeightPx = 220
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 7.dp)
            ) {
                Text(
                    text = product.productName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    color = TextPrimary,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                if (!product.isOld) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "₹${String.format("%,.0f", activePrice)}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp,
                                color = PrimaryDark,
                                maxLines = 1
                            )
                            if (product.discountedPrice != null && product.discountedPrice < product.price) {
                                Text(
                                    text = "₹${String.format("%,.0f", product.price)}",
                                    fontSize = 9.sp,
                                    color = Color.Gray,
                                    textDecoration = TextDecoration.LineThrough,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.clickable(onClick = onActionChatClick),
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFFF7ED),
                            border = BorderStroke(1.dp, BazaarThemeColor.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = "Chat Seller",
                                tint = BazaarThemeColor,
                                modifier = Modifier
                                    .padding(5.dp)
                                    .size(13.dp)
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onActionChatClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(7.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BazaarThemeColor)
                    ) {
                        Text(
                            text = if (isMarathi) "बाय नाऊ" else "Buy Now",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
