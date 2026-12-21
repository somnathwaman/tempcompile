package com.hingoli.hub.ui.listings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import coil.compose.AsyncImage
import com.hingoli.hub.data.model.Listing
import com.hingoli.hub.ui.category.*
import com.hingoli.hub.ui.city.CitySelectionBottomSheet
import com.hingoli.hub.ui.city.CitySelectionViewModel
import com.hingoli.hub.ui.components.*
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import kotlinx.coroutines.launch
import com.hingoli.hub.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryListingsScreen(
    listingType: String,
    categoryId: Int,
    categoryName: String,
    onListingClick: (listingId: Long) -> Unit,
    onProductClick: (productId: Long) -> Unit = {},
    onBackClick: () -> Unit,
    onPostClick: () -> Unit,
    onOpenAllServices: () -> Unit = {},
    onOpenChat: (conversationId: String, title: String, prefill: String) -> Unit = { _, _, _ -> },
    viewModel: CategoryListingsViewModel = hiltViewModel(),
    cityViewModel: CitySelectionViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel(),
    categoryViewModel: CategoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val categoryUiState by categoryViewModel.uiState.collectAsState()
    val cityUiState by cityViewModel.uiState.collectAsState()
    val superState by superAppViewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showAllServicesSheet by remember { mutableStateOf(false) }
    var bookingTargetListing by remember { mutableStateOf<Listing?>(null) }
    val callScope = rememberCoroutineScope()
    var inAppCallTarget by remember { mutableStateOf<Pair<Listing, com.hingoli.hub.data.model.CallModeResponse>?>(null) }

    inAppCallTarget?.let { (targetListing, mode) ->
        com.hingoli.hub.ui.call.WebRtcOutgoingCallDialog(
            calleeName = mode.ownerName,
            listingId = targetListing.listingId,
            listingTitle = targetListing.title,
            partnerId = mode.partnerId,
            superAppViewModel = superAppViewModel,
            onDismiss = { inAppCallTarget = null }
        )
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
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

    val filteredListings by remember(uiState.listings, searchQuery) {
        derivedStateOf {
            if (searchQuery.isBlank()) {
                uiState.listings
            } else {
                val q = searchQuery.lowercase()
                uiState.listings.filter { listing ->
                    listing.title.lowercase().contains(q) ||
                        (listing.description?.lowercase()?.contains(q) == true) ||
                        (listing.location?.lowercase()?.contains(q) == true)
                }
            }
        }
    }

    val filteredShopProducts by remember(uiState.shopProducts, searchQuery) {
        derivedStateOf {
            if (searchQuery.isBlank()) {
                uiState.shopProducts
            } else {
                uiState.shopProducts.filter { product ->
                    com.hingoli.core.search.BilingualSearch.matches(
                        searchQuery,
                        product.productName,
                        product.description,
                        product.categoryName
                    )
                }
            }
        }
    }

    if (showCityPicker) {
        CitySelectionBottomSheet(
            onDismiss = { showCityPicker = false },
            onCitySelected = { city ->
                cityViewModel.selectCity(city)
                viewModel.onCityChanged(city.name)
                showCityPicker = false
            },
            isMarathi = uiState.isMarathi,
            viewModel = cityViewModel
        )
    }

    if (bookingTargetListing != null) {
        val target = bookingTargetListing!!
        QuickServiceBookingSheet(
            listing = target,
            isMarathi = uiState.isMarathi,
            onDismiss = { bookingTargetListing = null },
            onConfirm = { selectedItems, dateStr, slotStr, total, notes ->
                val isHealth = target.categoryName?.contains("Health", ignoreCase = true) == true
                superAppViewModel.createBooking(
                    listingId = target.listingId,
                    listingTitle = target.title,
                    bookingType = if (isHealth) "health" else "service",
                    selectedItems = selectedItems,
                    scheduledDate = dateStr,
                    timeSlot = slotStr,
                    estimatedAmount = total,
                    notes = notes
                )
                bookingTargetListing = null
            }
        )
    }

    if (showAllServicesSheet) {
        AllServicesCatalogSheet(
            sections = categoryUiState.categorySections,
            isMarathi = uiState.isMarathi,
            onDismiss = { showAllServicesSheet = false },
            onSelectPopularTile = { tile ->
                showAllServicesSheet = false
                viewModel.selectServiceFilter(tile.routeId)
            },
            onSelectDbCategory = { cat ->
                showAllServicesSheet = false
                viewModel.onSubcategorySelected(cat)
            }
        )
    }

    LaunchedEffect(listingType, categoryId, cityUiState.selectedCity?.cityId) {
        viewModel.loadListings(listingType, categoryId, cityUiState.selectedCity?.name)
        if (listingType == "services") {
            categoryViewModel.loadCategories("services")
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = listState.layoutInfo.totalItemsCount
            lastVisibleItem >= totalItems - 3
        }.collect { shouldLoadMore ->
            if (shouldLoadMore && !uiState.isLoading && !uiState.isLoadingMore) {
                viewModel.loadMoreListings()
            }
        }
    }

    val isServices = listingType == "services"
    val accent = if (isServices) SevaEmerald else Primary
    val cityName = cityUiState.selectedCity?.getLocalizedName(uiState.isMarathi)
        ?: if (uiState.isMarathi) "हिंगोली" else "Hingoli"
    val headerTitle = remember(uiState.selectedSubcategory, uiState.activeServiceRouteId, categoryName, uiState.isMarathi) {
        uiState.selectedSubcategory?.getLocalizedName(uiState.isMarathi)
            ?: SERVICE_DIVISIONS.firstOrNull { it.routeId == uiState.activeServiceRouteId }?.let {
                if (uiState.isMarathi) it.titleMr else it.titleEn
            }
            ?: SERVICE_POPULAR_TILES.firstOrNull { it.routeId == uiState.activeServiceRouteId }?.let {
                if (uiState.isMarathi) it.titleMr else it.titleEn
            }
            ?: categoryName
    }

    Scaffold(
        topBar = {
            Surface(color = Color.White, shadowElevation = 2.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headerTitle,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (uiState.isMarathi) {
                                    "${filteredListings.size} सेवा पुरवठादार उपलब्ध"
                                } else {
                                    "${filteredListings.size} verified pros available"
                                },
                                fontSize = 11.sp,
                                color = if (isServices) SevaEmeraldDark else TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Surface(
                            modifier = Modifier.clickable { showCityPicker = true },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isServices) SevaEmeraldSoft else SurfaceMuted,
                            border = BorderStroke(1.dp, if (isServices) SevaEmerald.copy(alpha = 0.25f) else BorderLight)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(cityName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(15.dp))
                            }
                        }

                        if (uiState.isAdminMode) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                onClick = onPostClick,
                                modifier = Modifier.size(36.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isServices) SevaEmerald else AccentOrange
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Add, contentDescription = "Add Listing", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Pill Search Bar matching mockup
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp)
                            .height(44.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.2.dp, accent)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = if (uiState.isMarathi) "$headerTitle मध्ये शोधा..." else "Search $headerTitle...",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp),
                                    cursorBrush = SolidColor(accent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (uiState.isMarathi) "mr-IN" else "en-IN")
                                        }
                                        runCatching { voiceSearchLauncher.launch(intent) }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = "Voice Search", tint = accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        containerColor = if (isServices) SevaCanvas else CanvasLight
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isServices) {
                // Single Horizontal Row: Square Grid-Dots button + Punchy Bazaar-style Service Category Cards
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    item {
                        val isAll = uiState.activeServiceRouteId == 0 || (uiState.activeServiceRouteId == null && uiState.selectedSubcategory == null)
                        Column(
                            modifier = Modifier
                                .width(58.dp)
                                .clickable { onOpenAllServices() },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isAll) SevaEmeraldSoft else Color.White,
                                border = BorderStroke(
                                    width = if (isAll) 2.dp else 1.2.dp,
                                    color = if (isAll) SevaEmerald else DisabledButton
                                ),
                                shadowElevation = 1.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Apps,
                                        contentDescription = if (uiState.isMarathi) "सर्व श्रेण्या" else "All Categories",
                                        tint = SevaEmeraldDark,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (uiState.isMarathi) "सर्व" else "All",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SevaEmeraldDark,
                                maxLines = 1
                            )
                        }
                    }
                    items(SERVICE_POPULAR_TILES, key = { it.routeId }) { tile ->
                        val selected = uiState.activeServiceRouteId == tile.routeId
                        PopularServiceIconCard(
                            tile = tile,
                            isMarathi = uiState.isMarathi,
                            isSelected = selected,
                            onClick = { viewModel.selectServiceFilter(tile.routeId) },
                            modifier = Modifier.width(66.dp)
                        )
                    }
                }
            } else {
                // Non-services subcategory dropdown bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { dropdownExpanded = true },
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = uiState.selectedSubcategory?.getLocalizedName(uiState.isMarathi) ?: categoryName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnSurface,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Select subcategory", tint = OnSurfaceVariant)
                            }
                        }
                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.background(Color.White)
                        ) {
                            uiState.subcategories.forEach { subcategory ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = subcategory.getLocalizedName(uiState.isMarathi),
                                            fontWeight = if (subcategory.categoryId == uiState.selectedSubcategory?.categoryId) FontWeight.Bold else FontWeight.Normal,
                                            color = if (subcategory.categoryId == uiState.selectedSubcategory?.categoryId) PrimaryBlue else OnSurface
                                        )
                                    },
                                    onClick = {
                                        viewModel.onSubcategorySelected(subcategory)
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            superState.statusMessage?.let { msg ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = StatusSuccessBg
                ) {
                    Text(
                        text = msg,
                        color = Color(0xFF065F46),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when {
                    uiState.isLoading -> ShimmerListScreen()
                    uiState.error != null && filteredListings.isEmpty() && filteredShopProducts.isEmpty() -> {
                        ErrorView(message = uiState.error!!, onRetry = { viewModel.retry() })
                    }
                    uiState.isSellingType -> {
                        if (filteredShopProducts.isEmpty()) {
                            EmptyView(message = if (uiState.isMarathi) "कोणतीही उत्पादने आढळली नाहीत" else "No products found")
                        } else {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filteredShopProducts, key = { it.productId }) { product ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onProductClick(product.productId) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                    ) {
                                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            AsyncImage(
                                                model = product.imageUrl,
                                                contentDescription = product.productName,
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(product.productName, fontWeight = FontWeight.Bold, maxLines = 2)
                                                Text("₹${String.format("%,.0f", product.price)}", color = PrimaryBlue, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    filteredListings.isEmpty() -> {
                        EmptyView(
                            message = if (uiState.isMarathi) "या विभागात सेवा आढळली नाही" else "No listings found in $headerTitle"
                        )
                    }
                    else -> {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (uiState.topBanners.isNotEmpty()) {
                                item {
                                    BannerCarousel(
                                        banners = uiState.topBanners,
                                        onBannerClick = { banner -> banner.linkId?.let(onListingClick) }
                                    )
                                }
                            }

                            items(
                                count = filteredListings.size,
                                key = { index -> filteredListings[index].listingId }
                            ) { index ->
                                val listing = filteredListings[index]
                                if (isServices) {
                                    val dialPhone = listing.user?.phone?.filter { it.isDigit() }?.takeLast(10)
                                    ServiceTopBidCard(
                                        listing = listing,
                                        rankIndex = index + 1,
                                        isMarathi = uiState.isMarathi,
                                        onCardClick = { onListingClick(listing.listingId) },
                                        onCallClick = {
                                            callScope.launch {
                                                val mode = superAppViewModel.resolveCallMode(listing.listingId, listing.user?.userId ?: 0L)
                                                if (mode.callMode == "inapp") {
                                                    inAppCallTarget = listing to mode
                                                } else if (!dialPhone.isNullOrBlank()) {
                                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialPhone")))
                                                } else {
                                                    onListingClick(listing.listingId)
                                                }
                                            }
                                        },
                                        onBookClick = {
                                            superAppViewModel.startProviderChat(
                                                ownerUserId = listing.user?.userId ?: 0L,
                                                listingId = listing.listingId,
                                                providerTitle = listing.title,
                                                listingImage = listing.mainImageUrl
                                            ) { convId, chatTitle ->
                                                onOpenChat(convId, chatTitle, "I want your service")
                                            }
                                        }
                                    )
                                } else {
                                    ListingCard(
                                        listing = listing,
                                        rankNumber = listing.rankPosition ?: (index + 1),
                                        onClick = { onListingClick(listing.listingId) },
                                        onBoostClick = null
                                    )
                                }
                            }

                            if (uiState.isLoadingMore) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(32.dp), color = accent)
                                    }
                                }
                            }

                            item { Spacer(modifier = Modifier.height(60.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (uiState.showBoostSheet) {
        CompetitorBidBottomSheet(
            competitorsData = uiState.competitorsData,
            isLoading = uiState.isLoadingCompetitors,
            isSubmitting = uiState.isSubmittingBoost,
            actionMessage = uiState.boostMessage,
            onDismiss = { viewModel.dismissBoostSheet() },
            onSubscribeClick = { id -> viewModel.subscribeListing(id) },
            onBidClick = { id, positionsUp -> viewModel.bidListingPosition(id, positionsUp) }
        )
    }
}
