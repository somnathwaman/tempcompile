package com.hingoli.hub.ui.old

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.hingoli.hub.R
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.EmptyView
import com.hingoli.hub.ui.components.HingoliGeoPoint
import com.hingoli.hub.ui.components.HingoliLiveLocationStore
import com.hingoli.hub.ui.components.HingoliLocationPickerSheet
import com.hingoli.hub.ui.components.rememberHingoliLocationTracker
import com.hingoli.hub.ui.navigation.MiniAppFilters
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import com.hingoli.hub.ui.theme.*

/**
 * Tab 3: हिंगोली बाजार (Hingoli Bazaar Mini-App)
 * Quick-commerce layout matching the orange Hingoli Bazaar architecture with
 * horizontal 2-row 3D shopping category cards (without Auto/Bill Pay),
 * Super Saver Festival banner, Hot Deals carousel, live Product Grid & Cart checkout.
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
    onBannerClick: (Banner) -> Unit = {},
    preselectedFilter: String? = null,
    onConsumePreselectedFilter: () -> Unit = {},
    onOpenCart: () -> Unit = { onSuperAppNavigate(com.hingoli.hub.ui.navigation.Screen.Cart.route) },
    viewModel: OldCategoryViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel(),
    cartViewModel: BazaarCartViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val superState by superAppViewModel.uiState.collectAsState()
    val sharedGpsLocation by HingoliLiveLocationStore.currentLocation.collectAsState()
    val cartItems by cartViewModel.items.collectAsState()
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isAdminMode by settingsManager?.isAdminModeFlow?.collectAsState(initial = false)
        ?: remember { mutableStateOf(false) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var showPartnerStrip by remember { mutableStateOf(true) }
    var liveUserLocation by remember { mutableStateOf<HingoliGeoPoint?>(sharedGpsLocation) }
    var showLocationPicker by remember { mutableStateOf(false) }
    var selectedQuickCategory by remember { mutableStateOf<BazaarShoppingCategory?>(null) }

    LaunchedEffect(sharedGpsLocation) {
        if (sharedGpsLocation != null) {
            liveUserLocation = sharedGpsLocation
        }
    }

    val locationTracker = rememberHingoliLocationTracker(
        autoStartIfGranted = true,
        isMarathi = isMarathi
    ) { pt ->
        liveUserLocation = pt
    }
    val listState = rememberLazyListState()
    val isScrolledDown by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                searchQuery = spoken
            }
        }
    }

    LaunchedEffect(Unit) {
        superAppViewModel.loadMarketNewProducts()
        if (!locationTracker.hasPermission && !HingoliLiveLocationStore.hasRequestedPermissionThisSession) {
            locationTracker.requestLocationPermissionDirect()
        } else if (locationTracker.hasPermission && liveUserLocation == null) {
            locationTracker.detectNow { fresh ->
                if (fresh != null) liveUserLocation = fresh
            }
        }
    }

    LaunchedEffect(preselectedFilter) {
        when (preselectedFilter) {
            MiniAppFilters.BAZAAR_SHOPS, MiniAppFilters.BAZAAR_FOOD -> {
                selectedQuickCategory = BAZAAR_SHOPPING_CATEGORIES.firstOrNull { it.id == -2 }
                onConsumePreselectedFilter()
            }
            MiniAppFilters.BAZAAR_B2B -> {
                selectedQuickCategory = BAZAAR_SHOPPING_CATEGORIES.firstOrNull { it.id == -4 }
                onConsumePreselectedFilter()
            }
            MiniAppFilters.BAZAAR_ALL, MiniAppFilters.BAZAAR_OLD -> {
                selectedQuickCategory = null
                onConsumePreselectedFilter()
            }
        }
    }

    val resolvedLocation = if (HingoliLiveLocationStore.isManualOverride) {
        locationTracker.currentLocation ?: liveUserLocation ?: sharedGpsLocation
    } else {
        liveUserLocation ?: locationTracker.currentLocation ?: sharedGpsLocation
    }
    val exactBazaarLocationText = when {
        resolvedLocation != null -> if (isMarathi) resolvedLocation.labelMr else resolvedLocation.label
        locationTracker.hasPermission -> if (isMarathi) "हिंगोली • लोकेशन शोधत आहे..." else "Hingoli • Detecting location..."
        else -> if (isMarathi) "हिंगोली • अचूक लोकेशनसाठी टॅप करा" else "Hingoli • Tap for exact location"
    }

    val totalCartItems = cartItems.sumOf { it.quantity }
    val totalCartAmount = cartItems.sumOf { (p, q) -> p.bazaarPrices().first * q }
    val cartQtyMap = remember(cartItems) { cartItems.associate { it.product.productId to it.quantity } }

    val allProducts = superState.marketNewProducts
    val filteredProducts = remember(allProducts, searchQuery, selectedQuickCategory) {
        val catFiltered = selectedQuickCategory?.let { cat ->
            val exact = allProducts.filter { it.matchesBazaarCategory(cat) }
            exact.ifEmpty { allProducts }
        } ?: allProducts

        if (searchQuery.isBlank()) {
            catFiltered
        } else {
            catFiltered.filter {
                com.hingoli.core.search.BilingualSearch.matches(
                    searchQuery,
                    it.productName,
                    it.description,
                    it.categoryName,
                    it.subcategoryName,
                    it.businessName
                )
            }
        }
    }

    val hotDealProducts = remember(allProducts) {
        allProducts
            .sortedByDescending { it.bazaarDiscountPercent() }
            .take(10)
    }

    val categoryColumns = remember { BAZAAR_SHOPPING_CATEGORIES.chunked(2) }
    val categorySections = remember(allProducts) {
        BAZAAR_SHOPPING_CATEGORIES.mapNotNull { cat ->
            val items = allProducts.filter { it.matchesBazaarCategory(cat) }.take(10)
            if (items.isNotEmpty()) cat to items else null
        }
    }
    val productRows = remember(filteredProducts) { filteredProducts.chunked(3) }
    val displayProductRows = remember(productRows, searchQuery, selectedQuickCategory) {
        if (searchQuery.isBlank() && selectedQuickCategory == null) {
            productRows.take(3)
        } else {
            productRows
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BazaarCanvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Orange Quick-Commerce Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(BazaarOrangeDark, BazaarOrange, BazaarOrangeBright)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AnimatedVisibility(
                        visible = !isScrolledDown,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("⚡", fontSize = 16.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        val deliveryCfg by BazaarDeliveryConfigStore.config.collectAsState()
                                        Text(
                                            text = deliveryCfg.displayLabel(isMarathi),
                                            color = Color.White,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { showLocationPicker = true }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MyLocation,
                                            contentDescription = "Exact Location",
                                            tint = Color.White.copy(alpha = 0.94f),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = exactBazaarLocationText,
                                            color = Color.White.copy(alpha = 0.96f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Change Hingoli Location",
                                            tint = Color.White.copy(alpha = 0.92f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                BazaarCartBadgeButton(
                                    itemCount = totalCartItems,
                                    onClick = onOpenCart
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    // White Pill Search Bar (sticks to top when scrolled down like Service screen)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 2.dp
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
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = if (isMarathi) "किराणा, मोबाईल, फॅशन, औषधे शोधा..." else "Search grocery, mobile, fashion...",
                                        color = TextSecondary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp),
                                    cursorBrush = SolidColor(BazaarOrange),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(17.dp))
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
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = "Voice Search", tint = BazaarOrange, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = if (totalCartItems > 0) 156.dp else 96.dp)
            ) {
                if (searchQuery.isBlank()) {
                    // Super Saver Festival Banner
                    item {
                        SuperSaverFestivalBanner(
                            isMarathi = isMarathi,
                            onShopNow = {
                                onCategoryClick(-1, if (isMarathi) "हॉट डील्स" else "Hot Deals")
                            }
                        )
                    }

                    // Shopping Categories Header
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 14.dp, top = 6.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isMarathi) "शॉपिंग श्रेण्या" else "Shop by Category",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onCategoryClick(-1, if (isMarathi) "सर्व उत्पादने" else "All Products")
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isMarathi) "सर्व पहा" else "View All",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BazaarOrange
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = BazaarOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Horizontal Scrollable 2-Row Pastel Category Cards (No Auto / No Bill Pay)
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(categoryColumns, key = { pair -> pair.first().id }) { pair ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    pair.forEach { cat ->
                                        BazaarCategoryTile(
                                            category = cat,
                                            isMarathi = isMarathi,
                                            isSelected = selectedQuickCategory?.id == cat.id,
                                            onClick = {
                                                onCategoryClick(
                                                    cat.id,
                                                    if (isMarathi) cat.titleMr else cat.titleEn
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Hot Deals Horizontal Section
                    if (hotDealProducts.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isMarathi) "हॉट डील्स • ५०% पर्यंत सूट" else "Hot Deals • Up to 50% OFF",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onCategoryClick(-1, if (isMarathi) "हॉट डील्स • ५०% पर्यंत सूट" else "Hot Deals")
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isMarathi) "सर्व पहा" else "See all",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BazaarOrange
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = BazaarOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(hotDealProducts, key = { "deal_${it.productId}" }) { product ->
                                    val qty = cartQtyMap[product.productId] ?: 0
                                    BazaarProductQuickCard(
                                        product = product,
                                        quantityInCart = qty,
                                        isMarathi = isMarathi,
                                        compactThreeGrid = true,
                                        modifier = Modifier.width(114.dp),
                                        onCardClick = { onProductClick(product.productId, "new") },
                                        onAddClick = { cartViewModel.addProduct(product) },
                                        onIncrementClick = { cartViewModel.increment(product.productId) },
                                        onDecrementClick = { cartViewModel.decrement(product.productId) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    // Per-Category Horizontal Showcase Sections with "सर्व पहा" -> Sub-screen auto-filtered
                    items(categorySections, key = { "bazaar_sec_${it.first.id}" }) { (cat, sectionProducts) ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isMarathi) cat.titleMr else cat.titleEn,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TextPrimary
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onCategoryClick(
                                                cat.id,
                                                if (isMarathi) cat.titleMr else cat.titleEn
                                            )
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isMarathi) "सर्व पहा" else "See all",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BazaarOrange
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = BazaarOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(sectionProducts, key = { "sec_${cat.id}_${it.productId}" }) { product ->
                                    val qty = cartQtyMap[product.productId] ?: 0
                                    BazaarProductQuickCard(
                                        product = product,
                                        quantityInCart = qty,
                                        isMarathi = isMarathi,
                                        compactThreeGrid = true,
                                        modifier = Modifier.width(114.dp),
                                        onCardClick = { onProductClick(product.productId, "new") },
                                        onAddClick = { cartViewModel.addProduct(product) },
                                        onIncrementClick = { cartViewModel.increment(product.productId) },
                                        onDecrementClick = { cartViewModel.decrement(product.productId) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }

                // Active quick filter badge or section title for browseable grid (3 rows on main Bazaar)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                searchQuery.isNotBlank() -> if (isMarathi) "शोध परिणाम (${filteredProducts.size})" else "Results (${filteredProducts.size})"
                                selectedQuickCategory != null -> {
                                    val qc = selectedQuickCategory
                                    if (qc == null) "New on Hingoli Bazaar" else if (isMarathi) qc.titleMr else qc.titleEn
                                }
                                else -> "New on Hingoli Bazaar"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        if (selectedQuickCategory != null) {
                            TextButton(onClick = { selectedQuickCategory = null }) {
                                Text(
                                    text = if (isMarathi) "सर्व दाखवा" else "Show All",
                                    color = BazaarOrange,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else if (searchQuery.isBlank()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onCategoryClick(-1, "New on Hingoli Bazaar")
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isMarathi) "सर्व पहा" else "See all",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BazaarOrange
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = BazaarOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (superState.isLoading && allProducts.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = BazaarOrange)
                        }
                    }
                } else if (filteredProducts.isEmpty()) {
                    item {
                        EmptyView(
                            message = if (isMarathi) "या शोधासाठी उत्पादने आढळली नाहीत" else "No products found",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp)
                        )
                    }
                } else {
                    items(displayProductRows, key = { row -> row.joinToString("_") { it.productId.toString() } }) { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { product ->
                                val qty = cartQtyMap[product.productId] ?: 0
                                BazaarProductQuickCard(
                                    product = product,
                                    quantityInCart = qty,
                                    isMarathi = isMarathi,
                                    compactThreeGrid = true,
                                    modifier = Modifier.weight(1f),
                                    onCardClick = { onProductClick(product.productId, "new") },
                                    onAddClick = { cartViewModel.addProduct(product) },
                                    onIncrementClick = { cartViewModel.increment(product.productId) },
                                    onDecrementClick = { cartViewModel.decrement(product.productId) }
                                )
                            }
                            repeat(3 - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Merchant Onboarding Strip - ONLY shown in Admin mode
                if (isAdminMode && showPartnerStrip && searchQuery.isBlank()) {
                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .clickable(onClick = onPostClick),
                            shape = RoundedCornerShape(14.dp),
                            color = BazaarOrangeSoft,
                            border = BorderStroke(1.dp, BazaarOrange.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Storefront, contentDescription = null, tint = BazaarOrange, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isMarathi) "तुमची नवीन उत्पादने जोडा (Admin) →" else "Add New Shop Products (Admin) →",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BazaarOrangeDark
                                    )
                                }
                                IconButton(
                                    onClick = { showPartnerStrip = false },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = BazaarOrangeDark, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Floating Cart Bar -> cleared safely above the 68dp bottom navigation menu
        BazaarFloatingCartBar(
            itemCount = totalCartItems,
            totalAmount = totalCartAmount,
            isMarathi = isMarathi,
            onViewCartClick = onOpenCart,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 72.dp)
        )

        if (showLocationPicker) {
            HingoliLocationPickerSheet(
                isMarathi = isMarathi,
                currentLocation = resolvedLocation,
                accentColor = BazaarOrange,
                locationTracker = locationTracker,
                onSelectLocation = { pt -> liveUserLocation = pt },
                onDismiss = { showLocationPicker = false }
            )
        }
    }
}

@Composable
private fun SuperSaverFestivalBanner(
    isMarathi: Boolean,
    onShopNow: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .clickable(onClick = onShopNow),
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(BazaarThemeDark, BazaarThemeColor, WarningOrange)
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.25f)) {
                    Text(
                        text = if (isMarathi) "सुपर सेव्हर फेस्टिव्हल" else "Super Saver Festival",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 22.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isMarathi) "महा बचत उत्सव • ५०% पर्यंत सूट!" else "Mega Savings • Up to 50% OFF!",
                        color = Color(0xFFFEF08A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isMarathi) "किराणा, मोबाईल व सर्व शॉपिंगवर बंपर सूट" else "Bumper offers on grocery, electronics & more",
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.clickable(onClick = onShopNow),
                        shape = RoundedCornerShape(50),
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isMarathi) "आता खरेदी करा" else "Shop Now",
                                color = BazaarOrangeDark,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = BazaarOrangeDark,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                AsyncImage(
                    model = com.hingoli.core.config.HingoliRemoteConfigStore.current.assets.bazaarFestivalBannerUrl,
                    contentDescription = "Super Saver Festival",
                    modifier = Modifier
                        .weight(0.95f)
                        .height(114.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

@Composable
fun BazaarCategoryTile(
    category: BazaarShoppingCategory,
    isMarathi: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(70.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(width = 66.dp, height = 60.dp),
            shape = RoundedCornerShape(14.dp),
            border = if (isSelected) BorderStroke(2.dp, BazaarOrangeDark) else null,
            shadowElevation = if (isSelected) 3.dp else 0.5.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(category.gradientTop, category.gradientBottom)
                        )
                    )
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                coil.compose.AsyncImage(
                    model = category.resolvedIconUrl().ifBlank { category.iconRes },
                    contentDescription = if (isMarathi) category.titleMr else category.titleEn,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (isMarathi) category.titleMr else category.titleEn,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) BazaarOrangeDark else TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
