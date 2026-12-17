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
    viewModel: CategoryListingsViewModel = hiltViewModel(),
    cityViewModel: CitySelectionViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val cityUiState by cityViewModel.uiState.collectAsState()
    val superState by superAppViewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var selectedFilterTag by remember { mutableStateOf("All") }
    var bookingTargetListing by remember { mutableStateOf<Listing?>(null) }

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

    val filteredListings by remember(uiState.listings, searchQuery, selectedFilterTag) {
        derivedStateOf {
            uiState.listings.filter { listing ->
                val filterOk = when (selectedFilterTag) {
                    "Verified" -> listing.isVerified
                    "Top Rated" -> listing.avgRating >= 4.0
                    else -> true
                }
                val qOk = if (searchQuery.isBlank()) {
                    true
                } else {
                    val q = searchQuery.lowercase()
                    listing.title.lowercase().contains(q) ||
                        (listing.description?.lowercase()?.contains(q) == true) ||
                        (listing.location?.lowercase()?.contains(q) == true)
                }
                filterOk && qOk
            }
        }
    }

    val filteredShopProducts by remember(uiState.shopProducts, searchQuery) {
        derivedStateOf {
            if (searchQuery.isBlank()) {
                uiState.shopProducts
            } else {
                val queryLower = searchQuery.lowercase()
                uiState.shopProducts.filter { product ->
                    product.productName.lowercase().contains(queryLower) ||
                        (product.description?.lowercase()?.contains(queryLower) == true)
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

    LaunchedEffect(listingType, categoryId, cityUiState.selectedCity?.cityId) {
        viewModel.loadListings(listingType, categoryId, cityUiState.selectedCity?.name)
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
                            color = if (isServices) SevaEmeraldSoft else Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, if (isServices) SevaEmerald.copy(alpha = 0.25f) else BorderLight)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(cityName, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(15.dp))
                            }
                        }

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

                    Spacer(modifier = Modifier.height(6.dp))

                    // Pill Search Bar matching mockup
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp)
                            .height(44.dp),
                        shape = RoundedCornerShape(22.dp),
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
                                        fontSize = 12.5.sp,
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
                // Quick Service Category Pills (switches categories instantaneously)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val isAll = uiState.activeServiceRouteId == 0 || (uiState.activeServiceRouteId == null && uiState.selectedSubcategory == null)
                        Surface(
                            modifier = Modifier.clickable { viewModel.selectServiceFilter(0) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isAll) SevaEmeraldSoft else Color.White,
                            border = BorderStroke(if (isAll) 1.5.dp else 1.dp, if (isAll) SevaEmerald else Color(0xFFE2E8F0))
                        ) {
                            Text(
                                text = if (uiState.isMarathi) "सर्व सेवा" else "All Services",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isAll) SevaEmeraldDark else TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                    items(SERVICE_POPULAR_TILES, key = { it.routeId }) { tile ->
                        val selected = uiState.activeServiceRouteId == tile.routeId
                        Surface(
                            modifier = Modifier.clickable { viewModel.selectServiceFilter(tile.routeId) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) SevaEmeraldSoft else Color.White,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) SevaEmerald else tile.borderColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(tile.iconTintBg)
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = tile.iconRes),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.isMarathi) tile.titleMr else tile.titleEn,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (selected) SevaEmeraldDark else TextPrimary
                                )
                            }
                        }
                    }
                }

                // Filter Chips (Verified / Top Rated / Sibling DB Subcategory dropdown)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        "All" to (if (uiState.isMarathi) "सर्व" else "All"),
                        "Verified" to (if (uiState.isMarathi) "सत्यापित" else "Verified"),
                        "Top Rated" to (if (uiState.isMarathi) "टॉप रेटेड" else "Top Rated")
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = selectedFilterTag == key,
                            onClick = { selectedFilterTag = key },
                            label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SevaEmeraldSoft,
                                selectedLabelColor = SevaEmeraldDark
                            )
                        )
                    }

                    if (uiState.subcategories.isNotEmpty()) {
                        Spacer(modifier = Modifier.weight(1f))
                        Box {
                            Surface(
                                modifier = Modifier.clickable { dropdownExpanded = true },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = uiState.selectedSubcategory?.getLocalizedName(uiState.isMarathi)
                                            ?: if (uiState.isMarathi) "उप-श्रेणी" else "More",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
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
                                                color = if (subcategory.categoryId == uiState.selectedSubcategory?.categoryId) SevaEmeraldDark else OnSurface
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
                    color = Color(0xFFECFDF5)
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
                            if (listingType == "business" || isServices) {
                                item(key = "ranking_banner") {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isServices) SevaEmeraldSoft else Color(0xFFF0F9FF),
                                        border = BorderStroke(1.dp, if (isServices) SevaEmerald.copy(alpha = 0.25f) else Color(0xFFBAE6FD))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (uiState.isMarathi) "टॉप बिड सेवा नेहमी वर • सत्यापित कारागीर" else "Top Bid services stay on top • Verified Pros",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isServices) SevaEmeraldDark else Color(0xFF0369A1)
                                                )
                                                Text(
                                                    text = if (uiState.isMarathi) "व्यवसाय प्लॅन ₹199/महिना • रँक बिड ₹99/स्थान" else "Plan ₹199/mo • Rank Bid ₹99 per position",
                                                    fontSize = 10.5.sp,
                                                    color = TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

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
                                    Column {
                                        ServiceTopBidCard(
                                            listing = listing,
                                            rankIndex = index + 1,
                                            isMarathi = uiState.isMarathi,
                                            onCardClick = { onListingClick(listing.listingId) },
                                            onCallClick = {
                                                if (!dialPhone.isNullOrBlank()) {
                                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialPhone")))
                                                } else {
                                                    onListingClick(listing.listingId)
                                                }
                                            },
                                            onBookClick = { bookingTargetListing = listing }
                                        )
                                        TextButton(
                                            onClick = { viewModel.openBoostSheet(listing.listingId) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Icon(Icons.Default.TrendingUp, contentDescription = null, tint = SevaTopBidGold, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (uiState.isMarathi) "रँक बूस्ट करा (₹99)" else "Boost Rank (₹99)",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFB45309)
                                            )
                                        }
                                    }
                                } else {
                                    ListingCard(
                                        listing = listing,
                                        rankNumber = listing.rankPosition ?: (index + 1),
                                        onClick = { onListingClick(listing.listingId) },
                                        onBoostClick = { viewModel.openBoostSheet(listing.listingId) }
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
