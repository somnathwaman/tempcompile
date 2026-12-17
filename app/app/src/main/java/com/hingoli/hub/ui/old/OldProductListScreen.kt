package com.hingoli.hub.ui.old

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.EmptyView
import com.hingoli.hub.ui.components.ErrorView
import com.hingoli.hub.ui.theme.*

/**
 * Bazaar Category / Hot Deals Product List Sub-Screen
 * Redesigned in cohesive Orange Quick-Commerce style with horizontal category switcher,
 * sort/hot-deal filters, 2-column ShopProduct cards with live Cart stepper, and floating Cart checkout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OldProductListScreen(
    categoryId: Int,
    categoryName: String,
    onBackClick: () -> Unit,
    onProductClick: (Long) -> Unit,
    viewModel: OldProductListViewModel = hiltViewModel(),
    cartViewModel: BazaarCartViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val cartItems by cartViewModel.items.collectAsState()
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI
    val context = LocalContext.current

    var showCartSheet by remember { mutableStateOf(false) }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                viewModel.updateSearchQuery(spoken)
            }
        }
    }

    LaunchedEffect(categoryId, categoryName) {
        viewModel.loadProducts(categoryId, categoryName)
    }

    val totalCartItems = cartItems.sumOf { it.quantity }
    val totalCartAmount = cartItems.sumOf { (p, q) -> p.bazaarPrices().first * q }
    val cartQtyMap = remember(cartItems) { cartItems.associate { it.product.productId to it.quantity } }

    val activeCategoryTitle = remember(uiState.selectedCategoryId, categoryName, isMarathi) {
        val cat = findBazaarCategoryByIdOrName(uiState.selectedCategoryId, "")
        when {
            cat != null -> if (isMarathi) cat.titleMr else cat.titleEn
            uiState.selectedCategoryId == -1 -> if (isMarathi) "हॉट डील्स व सर्व वस्तू" else "Hot Deals & All Products"
            else -> categoryName
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BazaarCanvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Cohesive Orange Quick-Commerce Top Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(BazaarOrangeDark, BazaarOrange, BazaarOrangeBright)
                        )
                    )
                    .statusBarsPadding()
                    .padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 12.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeCategoryTitle,
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isMarathi) {
                                    "⚡ १२ मिनिटांत डिलिव्हरी • ${uiState.filteredProducts.size} वस्तू"
                                } else {
                                    "⚡ 12 Mins Delivery • ${uiState.filteredProducts.size} items"
                                },
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        BazaarCartBadgeButton(
                            itemCount = totalCartItems,
                            onClick = { showCartSheet = true }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Inline Pill Search Bar
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp)
                            .height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (uiState.searchQuery.isEmpty()) {
                                    Text(
                                        text = if (isMarathi) "$activeCategoryTitle मध्ये शोधा..." else "Search in $activeCategoryTitle...",
                                        color = TextSecondary,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = uiState.searchQuery,
                                    onValueChange = viewModel::updateSearchQuery,
                                    singleLine = true,
                                    textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp),
                                    cursorBrush = SolidColor(BazaarOrange),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { viewModel.updateSearchQuery("") },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isMarathi) "mr-IN" else "en-IN")
                                        }
                                        runCatching { voiceLauncher.launch(intent) }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = "Voice Search", tint = BazaarOrange, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Horizontal Category Switcher Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val isAllSelected = uiState.selectedCategoryId == -1
                    Surface(
                        modifier = Modifier.clickable { viewModel.selectCategory(-1) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isAllSelected) BazaarOrangeSoft else Color.White,
                        border = BorderStroke(
                            width = if (isAllSelected) 1.5.dp else 1.dp,
                            color = if (isAllSelected) BazaarOrange else Color(0xFFE5E7EB)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalOffer,
                                contentDescription = null,
                                tint = if (isAllSelected) BazaarOrange else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isMarathi) "सर्व वस्तू" else "All Items",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isAllSelected) BazaarOrangeDark else TextPrimary
                            )
                        }
                    }
                }

                items(BAZAAR_SHOPPING_CATEGORIES, key = { it.id }) { cat ->
                    val selected = uiState.selectedCategoryId == cat.id
                    Surface(
                        modifier = Modifier.clickable { viewModel.selectCategory(cat.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) BazaarOrangeSoft else Color.White,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) BazaarOrange else Color(0xFFE5E7EB)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Brush.verticalGradient(listOf(cat.gradientTop, cat.gradientBottom)))
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = cat.iconRes),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMarathi) cat.titleMr else cat.titleEn,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (selected) BazaarOrangeDark else TextPrimary
                            )
                        }
                    }
                }
            }

            // Sort & Deals Filter Bar
            LazyRow(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.hotDealsOnly,
                        onClick = viewModel::toggleHotDealsOnly,
                        label = {
                            Text(
                                text = if (isMarathi) "फक्त सूट / डील्स" else "Hot Deals Only",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFDCFCE7),
                            selectedLabelColor = Color(0xFF15803D)
                        )
                    )
                }

                items(BazaarSortOption.entries) { option ->
                    val selected = uiState.sortOption == option
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.updateSortOption(option) },
                        label = {
                            Text(
                                text = if (isMarathi) option.labelMr else option.labelEn,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BazaarOrangeSoft,
                            selectedLabelColor = BazaarOrangeDark
                        )
                    )
                }
            }

            // Products Content
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BazaarOrange)
                    }
                }
                uiState.error != null -> {
                    ErrorView(
                        message = uiState.error!!,
                        onRetry = { viewModel.loadProducts(categoryId, categoryName) }
                    )
                }
                uiState.filteredProducts.isEmpty() -> {
                    EmptyView(
                        message = if (isMarathi) "या श्रेणीत सध्या उत्पादने उपलब्ध नाहीत" else "No products found in this category"
                    )
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 4.dp,
                            bottom = if (totalCartItems > 0) 94.dp else 24.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (uiState.isShowingFallbackCatalog) {
                            item(span = { GridItemSpan(2) }) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BazaarOrangeSoft,
                                    border = BorderStroke(1.dp, BazaarOrange.copy(alpha = 0.25f))
                                ) {
                                    Text(
                                        text = if (isMarathi) {
                                            "या श्रेणीतील इतर लोकप्रिय हिंगोली उत्पादने खाली दाखवली आहेत"
                                        } else {
                                            "Showing popular Hingoli Bazaar products across categories"
                                        },
                                        fontSize = 11.5.sp,
                                        color = BazaarOrangeDark,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        items(uiState.filteredProducts, key = { it.productId }) { product ->
                            val qty = cartQtyMap[product.productId] ?: 0
                            BazaarProductQuickCard(
                                product = product,
                                quantityInCart = qty,
                                isMarathi = isMarathi,
                                modifier = Modifier.fillMaxWidth(),
                                onCardClick = { onProductClick(product.productId) },
                                onAddClick = { cartViewModel.addProduct(product) },
                                onIncrementClick = { cartViewModel.increment(product.productId) },
                                onDecrementClick = { cartViewModel.decrement(product.productId) }
                            )
                        }
                    }
                }
            }
        }

        BazaarFloatingCartBar(
            itemCount = totalCartItems,
            totalAmount = totalCartAmount,
            isMarathi = isMarathi,
            onViewCartClick = { showCartSheet = true },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }

    if (showCartSheet) {
        BazaarCartBottomSheet(
            onDismiss = { showCartSheet = false },
            isMarathi = isMarathi,
            viewModel = cartViewModel,
            onOrderPlaced = { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        )
    }
}
