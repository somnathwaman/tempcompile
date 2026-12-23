package com.hingoli.hub.ui.home

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material.icons.filled.Mic
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalPrintshop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Work
import com.hingoli.hub.R
import com.hingoli.hub.ui.navigation.MiniAppFilters
import com.hingoli.hub.ui.navigation.Screen
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.text.input.ImeAction
import coil.compose.AsyncImage
import com.hingoli.hub.data.model.AppStats
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.data.model.Listing
import com.hingoli.hub.data.model.ShopProduct
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.city.CitySelectionBottomSheet
import com.hingoli.hub.ui.city.CitySelectionViewModel
import com.hingoli.hub.ui.components.*
import com.hingoli.hub.ui.old.BAZAAR_SHOPPING_CATEGORIES
import com.hingoli.hub.ui.old.BazaarCategoryTile
import com.hingoli.hub.ui.old.BazaarDealGreen
import com.hingoli.hub.ui.old.BazaarOrange
import com.hingoli.hub.ui.old.BazaarOrangeDark
import com.hingoli.hub.ui.old.bazaarDiscountPercent
import com.hingoli.hub.ui.old.bazaarPrices
import com.hingoli.hub.ui.superapp.CarBookingCatalogSection
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import com.hingoli.hub.ui.superapp.TempoBookingCatalogSection
import com.hingoli.hub.ui.superapp.TravelAgencyCatalog
import com.hingoli.hub.ui.superapp.TravelAgencyDetailSubScreen
import com.hingoli.hub.ui.superapp.TravelVehicleRate
import com.hingoli.hub.ui.theme.*
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onListingClick: (listingId: Long) -> Unit,
    onOldProductClick: (productId: Long) -> Unit = {},
    onMenuClick: () -> Unit = {},
    onPostClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onViewAllClick: (listingType: String) -> Unit = {},
    onSearchClick: (query: String, filter: CategoryFilter) -> Unit = { _, _ -> },
    onSwitchMiniAppTab: (route: String, filter: String?) -> Unit = { _, _ -> },
    onSuperAppNavigate: (route: String) -> Unit = {},
    onOpenChat: (conversationId: String, title: String) -> Unit = { _, _ -> },
    onBannerClick: (Banner) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
    cityViewModel: CitySelectionViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val superState by superAppViewModel.uiState.collectAsState()
    val cityUiState by cityViewModel.uiState.collectAsState()
    var showCityPicker by remember { mutableStateOf(false) }
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    // Pre-fetch user's exact Hingoli city GPS location silently in background while on Home
    val homeLocationTracker = rememberHingoliLocationTracker(autoStartIfGranted = true, isMarathi = isMarathi)
    val homePickupHint = (HingoliLiveLocationStore.currentLocation.collectAsState().value
        ?: homeLocationTracker.currentLocation)?.let {
        if (isMarathi) it.labelMr else it.label
    } ?: if (isMarathi) "हिंगोली" else "Hingoli"

    var activeTravelAgencyDetail by remember { mutableStateOf<Pair<TravelAgencyCatalog, TravelVehicleRate?>?>(null) }

    val bookAgencyFromHomeAndOpenChat: (TravelAgencyCatalog, TravelVehicleRate, Boolean) -> Unit =
        { targetAgency, vehicle, isAc ->
            val agencyTitle = if (isMarathi) targetAgency.nameMr else targetAgency.nameEn
            val modeStr = if (isAc || vehicle.nonAcRatePerKm == null) "AC" else "Non-AC"
            val fareSummary = vehicle.flatPriceLabel
                ?: "₹${if (isAc || vehicle.nonAcRatePerKm == null) vehicle.acRatePerKm else vehicle.nonAcRatePerKm}/km"
            superAppViewModel.createBooking(
                listingId = targetAgency.listingId,
                listingTitle = "$agencyTitle • ${vehicle.name}",
                bookingType = if (targetAgency.isTempoAgency) "tempo_rental" else "car_rental",
                selectedItems = "${vehicle.name} ($modeStr, $fareSummary)",
                scheduledDate = "Now",
                timeSlot = "On-demand",
                pickupLocation = homePickupHint,
                dropLocation = "Outstation / Hingoli",
                vehicleType = vehicle.name,
                estimatedAmount = (vehicle.acRatePerKm * vehicle.minKmPerDay).toDouble(),
                sendChatEnquiry = false
            )
            superAppViewModel.startAgencyOwnerChat(
                ownerUserId = targetAgency.ownerUserId,
                listingId = targetAgency.listingId,
                agencyName = agencyTitle,
                initialMessage = "Book Now: $agencyTitle • ${vehicle.name} ($modeStr, $fareSummary)"
            ) { convId, chatTitle ->
                activeTravelAgencyDetail = null
                onOpenChat(convId, chatTitle)
            }
        }

    activeTravelAgencyDetail?.let { (agency, initialVehicle) ->
        TravelAgencyDetailSubScreen(
            agency = agency,
            initialVehicle = initialVehicle,
            isMarathi = isMarathi,
            pickupHint = homePickupHint,
            dropHint = "",
            onDismiss = { activeTravelAgencyDetail = null },
            onBookRedirectChat = bookAgencyFromHomeAndOpenChat
        )
    }
    
    // City selection bottom sheet
    if (showCityPicker) {
        CitySelectionBottomSheet(
            onDismiss = { showCityPicker = false },
            onCitySelected = { city ->
                viewModel.onCityChanged(city.name)
            },
            isMarathi = isMarathi,
            viewModel = cityViewModel
        )
    }
    
    // Load data when city changes (deduped in HomeViewModel to avoid double startup calls)
    LaunchedEffect(cityUiState.selectedCity?.cityId) {
        viewModel.loadHomeData(cityUiState.selectedCity?.name)
    }
    
    val context = LocalContext.current
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                viewModel.onSearchQueryChanged(spoken)
                viewModel.searchListings()
            }
        }
    }

    val cityDisplayName = cityUiState.selectedCity?.getLocalizedName(isMarathi) ?: if (isMarathi) "हिंगोली" else "Hingoli"
    val homeListState = rememberLazyListState()
    var isScrolledDown by remember { mutableStateOf(false) }
    LaunchedEffect(homeListState) {
        snapshotFlow {
            homeListState.firstVisibleItemIndex to homeListState.firstVisibleItemScrollOffset
        }.collect { (idx, off) ->
            // Hysteresis prevents header collapse/expand feedback-loop stutter around a single threshold
            val shouldCollapse = idx > 0 || off > 120
            val shouldExpand = idx == 0 && off < 10
            if (shouldCollapse && !isScrolledDown) {
                isScrolledDown = true
            } else if (shouldExpand && isScrolledDown) {
                isScrolledDown = false
            }
        }
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                val hasTicker = uiState.liveTickerItems.isNotEmpty()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (hasTicker) Modifier
                            else Modifier.clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                        )
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(HomeThemeDark, HomeThemeColor, Color(0xFF1E78D6))
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                AnimatedVisibility(
                    visible = !isScrolledDown,
                    enter = expandVertically(animationSpec = tween(160)) + fadeIn(animationSpec = tween(140)),
                    exit = shrinkVertically(animationSpec = tween(140)) + fadeOut(animationSpec = tween(100))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                HingoliConnectLogoMark(size = 32.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isMarathi) "हिंगोली कनेक्ट" else "Hingoli Connect",
                                        fontSize = 15.sp,
                                        lineHeight = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isMarathi) "तुमचे शहर • सर्व सेवा एकाच अ‍ॅपमध्ये" else "Your City • All Services in One App",
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.86f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .widthIn(max = 156.dp)
                                    .clickable { showCityPicker = true },
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = "City",
                                        tint = WarningOrange,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$cityDisplayName, MH",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f, fill = false),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Change city",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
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
                            contentDescription = "Search",
                            tint = HomeThemeColor,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (uiState.searchQuery.isEmpty()) {
                                Text(
                                    text = if (isMarathi) "सेवा, दुकान, B2B, डॉक्टर किंवा वस्तू शोधा..." else "Search services, shops, B2B, doctors...",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = uiState.searchQuery,
                                onValueChange = { viewModel.onSearchQueryChanged(it) },
                                singleLine = true,
                                textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp),
                                cursorBrush = SolidColor(HomeThemeColor),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { viewModel.searchListings() }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    viewModel.onSearchQueryChanged("")
                                    viewModel.searchListings()
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    try {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isMarathi) "mr-IN" else "en-IN")
                                        }
                                        voiceLauncher.launch(intent)
                                    } catch (_: Exception) {
                                    }
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Voice Search",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                }

                // Pinned Edge-to-edge Multi-Color Stats Marquee Bar (flush beneath header; NEVER stops while scrolling!)
                if (hasTicker) {
                    HomeLivePulseBar(
                        items = uiState.liveTickerItems,
                        isMarathi = isMarathi,
                        onClick = { onSuperAppNavigate(Screen.CityPulse.route) }
                    )
                }
            }
        },
        containerColor = CanvasLight
    ) { paddingValues ->
        LazyColumn(
            state = homeListState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // Banner Carousel from API (or illustrated Hingoli Hub promo fallback)
            item(key = "banner") {
                Spacer(modifier = Modifier.height(8.dp))
                if (uiState.banners.isNotEmpty()) {
                    BannerCarousel(
                        banners = uiState.banners,
                        onBannerClick = { banner ->
                            if (banner.linkType != null || !banner.linkUrl.isNullOrBlank()) {
                                onBannerClick(banner)
                            } else {
                                banner.linkId?.let { onListingClick(it) }
                            }
                        }
                    )
                } else {
                    DefaultPromotionalBanner(
                        isMarathi = isMarathi,
                        onBannerAction = { onSwitchMiniAppTab(Screen.Old.route, null) }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Mockup-matched Hero Split (बुक + बाजार) -> Home Services Photo Cards -> 5-Column Clean Punchy Quick Row
            item(key = "super_app_grid") {
                SuperAppServiceGrid(
                    isMarathi = isMarathi,
                    onServicesClick = { onSwitchMiniAppTab(Screen.Services.route, MiniAppFilters.SEVA_ALL) },
                    onServiceCardClick = { routeId, _ ->
                        onSwitchMiniAppTab(Screen.Services.route, "svc_expand:$routeId")
                    },
                    onTransportClick = { onSwitchMiniAppTab(Screen.Transport.route, null) },
                    onBazaarClick = { onSwitchMiniAppTab(Screen.Old.route, null) },
                    onDirectoryClick = { onSuperAppNavigate(Screen.Businesses.route) },
                    onHealthClick = { onSwitchMiniAppTab(Screen.Services.route, MiniAppFilters.SEVA_HEALTH) },
                    onSuperAppNavigate = onSuperAppNavigate
                )
            }

            // Compact Bazaar Hot Deals Strip
            if (uiState.shopProducts.isNotEmpty()) {
                item(key = "home_bazaar_deals_strip") {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isMarathi) "आजच्या हॉट डील्स • बाजार" else "Today's Hot Deals • Bazaar",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSwitchMiniAppTab(Screen.Old.route, null) }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isMarathi) "सर्व पहा" else "See all",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BazaarOrange
                                )
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = BazaarOrange, modifier = Modifier.size(16.dp))
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(uiState.shopProducts.take(8), key = { "home_deal_${it.productId}" }) { product ->
                                val (sellPrice, _) = product.bazaarPrices()
                                val pct = product.bazaarDiscountPercent()
                                Surface(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .clickable { onOldProductClick(product.productId) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, InputBorder),
                                    shadowElevation = 0.dp
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(82.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(CanvasLight)
                                        ) {
                                            AsyncImage(
                                                model = coil.request.ImageRequest.Builder(LocalContext.current)
                                                    .data(product.imageUrl)
                                                    .size(280, 200)
                                                    .crossfade(false)
                                                    .build(),
                                                contentDescription = product.productName,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                            if (pct > 0) {
                                                Surface(
                                                    modifier = Modifier.align(Alignment.TopStart),
                                                    shape = RoundedCornerShape(topStart = 10.dp, bottomEnd = 8.dp),
                                                    color = BazaarDealGreen
                                                ) {
                                                    Text(
                                                        text = "$pct% सूट",
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = product.productName,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "₹${String.format("%,.0f", sellPrice)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = BazaarOrangeDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tour Car Booking & Shifting Tempo Booking (backed by Database API & Cloudflare R2)
            item(key = "home_tour_car_booking") {
                CarBookingCatalogSection(
                    isMarathi = isMarathi,
                    agencies = superState.travelAgencies,
                    onOpenAgency = { agency, vehicle ->
                        activeTravelAgencyDetail = agency to vehicle
                    },
                    onBookRedirectChat = bookAgencyFromHomeAndOpenChat
                )
            }

            item(key = "home_shifting_tempo_booking") {
                TempoBookingCatalogSection(
                    isMarathi = isMarathi,
                    agencies = superState.tempoAgencies,
                    onOpenAgency = { agency, tempo ->
                        activeTravelAgencyDetail = agency to tempo
                    },
                    onBookRedirectChat = bookAgencyFromHomeAndOpenChat
                )
            }

            if (uiState.sellOldItems.isNotEmpty()) {
                item(key = "home_sell_old_section") {
                    Spacer(modifier = Modifier.height(10.dp))
                    SellOldHomeSection(
                        items = uiState.sellOldItems,
                        isMarathi = isMarathi,
                        onItemClick = { onViewAllClick("sell_old") },
                        onViewAllClick = { onViewAllClick("sell_old") }
                    )
                }
            }

            if (uiState.featuredPlots.isNotEmpty()) {
                item(key = "home_real_estate_plots_section") {
                    Spacer(modifier = Modifier.height(10.dp))
                    RealEstatePlotsHomeSection(
                        plots = uiState.featuredPlots.take(4),
                        isMarathi = isMarathi,
                        onPlotClick = { onViewAllClick("real_estate") },
                        onViewAllClick = { onViewAllClick("real_estate") }
                    )
                }
            }

            if (uiState.popularBusinesses.isNotEmpty()) {
                item(key = "home_popular_hingoli_shops") {
                    Spacer(modifier = Modifier.height(10.dp))
                    PopularHingoliShopsSection(
                        shops = uiState.popularBusinesses,
                        isMarathi = isMarathi,
                        onShopClick = onListingClick,
                        onViewAllClick = { onViewAllClick("business") }
                    )
                }
            }

            if (uiState.bottomBanners.isNotEmpty()) {
                item(key = "home_dynamic_ad_banners") {
                    Spacer(modifier = Modifier.height(10.dp))
                    HomeDynamicAdBanners(
                        banners = uiState.bottomBanners,
                        onBannerClick = onBannerClick
                    )
                }
            }

            item(key = "home_social_footer_compact") {
                Spacer(modifier = Modifier.height(10.dp))
                SocialMediaFooter(isMarathi = isMarathi)
            }

            item(key = "home_partner_app_promo_card") {
                Spacer(modifier = Modifier.height(6.dp))
                PartnerAppPromoBannerCard(isMarathi = isMarathi)
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }
}

@Composable
private fun PartnerAppPromoBannerCard(isMarathi: Boolean) {
    val context = LocalContext.current
    val openPartnerPlayStore: () -> Unit = {
        val pkg = "com.hellohingoli.info"
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
        runCatching { context.startActivity(marketIntent) }
            .onFailure { runCatching { context.startActivity(webIntent) } }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 8.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = openPartnerPlayStore)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(Color(0xFF072B54), Color(0xFF0F4C81), Color(0xFF0D7A72))
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Hero Header with Partner Logo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(58.dp)
                    ) {
                        val partnerLogoUrl = com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState().value.assets.partnerAppLogoUrl
                        AsyncImage(
                            model = partnerLogoUrl.ifBlank { R.drawable.img_partner_app_logo },
                            contentDescription = "Hingoli Connect Partner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (isMarathi) {
                                "तुम्हाला पण हिंगोली कनेक्टमध्ये काम करायचे आहे का?"
                            } else {
                                "Want to work & earn with Hingoli Connect?"
                            },
                            color = Color.White,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 20.sp
                        )
                        Text(
                            text = if (isMarathi) {
                                "तुमचा व्यवसाय, सेवा किंवा वाहन जोडून थेट ग्राहक मिळवा!"
                            } else {
                                "Add your business, service or vehicle & get direct customers!"
                            },
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Clean 2-column dot + heading layout (no rounded-corner pill buttons)
                val promoRoles = if (isMarathi) {
                    listOf(
                        Color(0xFFFDE047) to "ऑटो व कॅब चालक",
                        Color(0xFF4ADE80) to "टेम्पो व ट्रॅव्हल्स",
                        Color(0xFF7DD3FC) to "प्लंबर / AC / सेवा",
                        Color(0xFFFDBA74) to "दुकान व व्यवसाय",
                        Color(0xFFF9A8D4) to "प्लॉट / घर / शेत",
                        Color(0xFFA7F3D0) to "जुन्या वस्तू विका",
                        Color(0xFFC4B5FD) to "डिलिव्हरी पार्टनर",
                        Color(0xFFFCA5A5) to "नोकरी जाहिरात"
                    )
                } else {
                    listOf(
                        Color(0xFFFDE047) to "Auto & Cab Driver",
                        Color(0xFF4ADE80) to "Tempo & Travels",
                        Color(0xFF7DD3FC) to "Services & Repairs",
                        Color(0xFFFDBA74) to "Shop & Business",
                        Color(0xFFF9A8D4) to "Plots / Homes / Farms",
                        Color(0xFFA7F3D0) to "Sell Old Items",
                        Color(0xFFC4B5FD) to "Delivery Partner",
                        Color(0xFFFCA5A5) to "Post Local Jobs"
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    promoRoles.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { (dotColor, label) ->
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = label,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // High-CTR White CTA Button
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_google_play_store),
                            contentDescription = "Google Play",
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMarathi) {
                                "आत्ताच मोफत जॉईन करा • Play Store"
                            } else {
                                "Join Free • Download Hingoli Partner"
                            },
                            color = Color(0xFF072B54),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = BazaarThemeColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySectionHeader(
    title: String,
    onViewAllClick: () -> Unit,
    accentColor: Color = Primary,
    isMarathi: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = OnSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        // Clean minimalist pill button
        Surface(
            modifier = Modifier.clickable { onViewAllClick() },
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight)
        ) {
            Text(
                text = if (isMarathi) "सर्व पहा" else "View All",
                style = MaterialTheme.typography.bodySmall,
                color = OnSurface,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun HorizontalListingRow(
    listings: List<Listing>,
    onListingClick: (Long) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = listings,
            key = { it.listingId }
        ) { listing ->
            HomeListingCard(
                listing = listing,
                onClick = { onListingClick(listing.listingId) }
            )
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun DefaultPromotionalBanner(
    isMarathi: Boolean = true,
    onBannerAction: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(146.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFFFF4E0))
                .clickable(onClick = onBannerAction)
        ) {
            val bannerUrl = com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState().value.assets.homeBannerHingoliUrl
            AsyncImage(
                model = bannerUrl.ifBlank { R.drawable.img_home_banner_hingoli },
                contentDescription = if (isMarathi) "हिंगोली कनेक्ट" else "Hingoli Connect",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF451A03).copy(alpha = 0.25f),
                                Color.Transparent,
                                Color(0xFF451A03).copy(alpha = 0.12f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFFFBEB).copy(alpha = 0.92f)
                ) {
                    Text(
                        text = if (isMarathi) "स्थानिक खरेदी-विक्री" else "Shop Local in Hingoli",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF78350F)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFFFBEB).copy(alpha = 0.92f)
                ) {
                    Text(
                        text = if (isMarathi) "हिंगोली हब" else "Hingoli Hub",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFB45309)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(HomeThemeColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(DisabledButton)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(DisabledButton)
            )
        }
    }
}

@Composable
private fun HomeListingCard(
    listing: Listing,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column {
            AsyncImage(
                model = listing.mainImageUrl ?: com.hingoli.core.config.HingoliRemoteConfigStore.current.assets.fallbackBazaarHeroUrl,
                contentDescription = listing.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
                contentScale = ContentScale.Crop
            )
            
            Column(
                modifier = Modifier.padding(8.dp)
            ) {
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = OnSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) { index ->
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (index < listing.avgRating.toInt()) StarFilled else Color(0xFFE0E0E0),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "(${String.format("%.1f", listing.avgRating)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant
                    )
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = when {
                        listing.listingType == "jobs" -> {
                            val min = listing.salaryMin
                            val max = listing.salaryMax
                            when {
                                min != null && max != null -> "₹ ${String.format("%,.0f", min)} - ${String.format("%,.0f", max)}"
                                min != null -> "₹ ${String.format("%,.0f", min)}+"
                                max != null -> "Up to ₹ ${String.format("%,.0f", max)}"
                                else -> "Contact"
                            }
                        }
                        listing.price != null -> "₹ ${String.format("%,.0f", listing.price)}"
                        else -> "Contact"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = SuccessGreen
                )
            }
        }
    }
}

@Composable
private fun HorizontalShopProductRow(
    products: List<ShopProduct>,
    onProductClick: (Long) -> Unit,
    accentColor: Color = Primary // Default
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = products,
            key = { it.productId }
        ) { product ->
            HomeShopProductCard(
                product = product,
                onClick = { onProductClick(product.productId) },
                accentColor = accentColor
            )
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun HomeShopProductCard(
    product: ShopProduct,
    onClick: () -> Unit,
    accentColor: Color = SuccessGreen
) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.3f))
    ) {
        Column {
            AsyncImage(
                model = product.imageUrl ?: com.hingoli.core.config.HingoliRemoteConfigStore.current.assets.fallbackBazaarHeroUrl,
                contentDescription = product.productName,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
                contentScale = ContentScale.Crop
            )
            
            Column(
                modifier = Modifier.padding(8.dp)
            ) {
                Text(
                    text = product.productName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = OnSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                // Show discounted price if available
                if (product.discountedPrice != null && product.discountedPrice < product.price) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "₹${String.format("%,.0f", product.discountedPrice)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "₹${String.format("%,.0f", product.price)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurfaceVariant,
                            textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                        )
                    }
                } else {
                    Text(
                        text = "₹${String.format("%,.0f", product.price)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
                
                // Business name
                if (!product.businessName.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = product.businessName,
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// Grid Layout Components for better vertical scrolling

@Composable
private fun GridListingSection(
    listings: List<Listing>,
    onListingClick: (Long) -> Unit,
    accentColor: Color = Primary // Default
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Display in 3-column grid (2 rows of 3)
        listings.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { listing ->
                    GridListingCard(
                        listing = listing,
                        onClick = { onListingClick(listing.listingId) },
                        modifier = Modifier.weight(1f),
                        accentColor = accentColor
                    )
                }
                // Fill empty space for incomplete rows
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun GridListingCard(
    listing: Listing,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = SuccessGreen
) {
    // Clean flat design using Surface with border
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Image - square
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF0F0F0)),
                contentAlignment = Alignment.Center
            ) {
                if (listing.mainImageUrl != null) {
                    SmoothThumbImage(
                        url = listing.mainImageUrl,
                        contentDescription = listing.title,
                        modifier = Modifier.fillMaxSize(),
                        targetWidthPx = 280,
                        targetHeightPx = 280
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFBDBDBD),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(6.dp))
            
            // Title
            Text(
                text = listing.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = OnSurface,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            
            // Compact Rating Pill
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = StarFilled,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = String.format("%.1f", listing.avgRating),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            
            Spacer(modifier = Modifier.height(2.dp))
            
            // Price
            Text(
                text = when {
                    listing.listingType == "jobs" -> {
                        val min = listing.salaryMin
                        val max = listing.salaryMax
                        when {
                            min != null && max != null -> "₹${String.format("%,.0f", min)} - ${String.format("%,.0f", max)}"
                            min != null -> "₹${String.format("%,.0f", min)}+"
                            max != null -> "Up to ₹${String.format("%,.0f", max)}"
                            else -> "Contact"
                        }
                    }
                    else -> if (listing.price != null) "₹${String.format("%,.0f", listing.price)}" else "Contact"
                },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = OnSurface,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun GridShopProductSection(
    products: List<ShopProduct>,
    onProductClick: (Long) -> Unit,
    accentColor: Color = Primary // Default
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Display in 3-column grid
        products.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { product ->
                    GridShopProductCard(
                        product = product,
                        onClick = { onProductClick(product.productId) },
                        modifier = Modifier.weight(1f),
                        accentColor = accentColor
                    )
                }
                // Fill empty space for incomplete rows
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun GridShopProductCard(
    product: ShopProduct,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = SuccessGreen
) {
    // Clean flat design using Surface with border
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Product image - square with "Old" tag
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF0F0F0)),
                contentAlignment = Alignment.Center
            ) {
                if (product.imageUrl != null) {
                    SmoothThumbImage(
                        url = product.imageUrl,
                        contentDescription = product.productName,
                        modifier = Modifier.fillMaxSize(),
                        targetWidthPx = 280,
                        targetHeightPx = 280
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFBDBDBD),
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                // Show condition tag for products
                if (product.condition == "old") {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .background(
                                color = Color(0xFFFF6B35),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Old",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 9.sp
                        )
                    }
                } else if (product.condition == "new") {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .background(
                                color = Color(0xFF4CAF50),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "New",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 9.sp
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(6.dp))
            
            // Product name
            Text(
                text = product.productName,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = OnSurface,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(2.dp))
            
            // Show ₹ Price cleanly with product name
            Text(
                text = if (product.discountedPrice != null && product.discountedPrice < product.price) {
                    "₹${String.format("%,.0f", product.discountedPrice)}"
                } else {
                    "₹${String.format("%,.0f", product.price)}"
                },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = OnSurface
            )
        }
    }
}

/**
 * Photo-first horizontal row for Used/Old products ("जुन्या वस्तू खरेदी करा")
 */
@Composable
private fun SellOldHomeSection(
    items: List<com.hingoli.hub.data.model.SellOldItem>,
    isMarathi: Boolean,
    onItemClick: (com.hingoli.hub.data.model.SellOldItem) -> Unit,
    onViewAllClick: () -> Unit
) {
    val amberDark = Color(0xFF92400E)
    val amber = Color(0xFFD97706)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isMarathi) "जुन्या वस्तू खरेदी करा" else "Buy Used Items",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isMarathi) "थेट मालकाकडून • फोटो आणि किंमतीसह" else "Direct from owners with real photos",
                    fontSize = 11.sp,
                    color = SlateGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onViewAllClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isMarathi) "सर्व पहा →" else "View All →",
                    color = amber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items, key = { "home_old_${it.productId}" }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .width(152.dp)
                        .clickable { onItemClick(item) }
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(118.dp)
                                .background(Color(0xFFFEF3C7))
                        ) {
                            SmoothThumbImage(
                                url = item.imageUrl,
                                contentDescription = item.productName,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                                targetWidthPx = 320,
                                targetHeightPx = 240
                            )
                        }
                        val distLabel = item.formattedDistance(isMarathi)
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "₹${String.format(java.util.Locale.US, "%,.0f", item.price)}",
                                color = amberDark,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = item.productName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = amber,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = item.city.ifBlank { "Hingoli" },
                                    fontSize = 10.5.sp,
                                    color = SlateGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (!distLabel.isNullOrBlank()) {
                                    Text(
                                        text = "• $distLabel",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = amberDark,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Fixed 2x2 Grid of 4 Plot Listings ("हिंगोलीमध्ये प्लॉट खरेदी करा")
 */
@Composable
private fun RealEstatePlotsHomeSection(
    plots: List<com.hingoli.hub.data.model.RealEstateListingItem>,
    isMarathi: Boolean,
    onPlotClick: (com.hingoli.hub.data.model.RealEstateListingItem) -> Unit,
    onViewAllClick: () -> Unit
) {
    val realtyForest = Color(0xFF065F46)
    val saleBadge = Color(0xFFEA580C)
    val rentBadge = Color(0xFF1D4ED8)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isMarathi) "हिंगोलीमध्ये प्लॉट खरेदी करा" else "Buy Plots in Hingoli",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isMarathi) "प्लॉट, घर, शेत जमीन व दुकान • विक्री / किराया" else "Plots, houses, farms & shops • Sale / Rent",
                    fontSize = 11.sp,
                    color = SlateGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onViewAllClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isMarathi) "सर्व पहा →" else "View All →",
                    color = realtyForest,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            plots.take(4).chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { plot ->
                        val isRent = plot.dealType == "rent"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, BorderLight),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onPlotClick(plot) }
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(106.dp)
                                        .background(Color(0xFFECFDF5))
                                ) {
                                    SmoothThumbImage(
                                        url = plot.mainImageUrl,
                                        contentDescription = plot.title,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                                        targetWidthPx = 360,
                                        targetHeightPx = 240
                                    )
                                    if (isRent) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = rentBadge,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(6.dp)
                                        ) {
                                            Text(
                                                text = plot.dealTypeLabel(isMarathi),
                                                color = Color.White,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (plot.priceLabel.isNotBlank()) {
                                        Text(
                                            text = plot.priceLabel,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = realtyForest,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = plot.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (plot.areaText.isNotBlank()) {
                                        Text(
                                            text = plot.areaText,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = realtyForest,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = SlateGray,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = plot.location.ifBlank { plot.city },
                                            fontSize = 10.sp,
                                            color = SlateGray,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * 2-row horizontal scrollable grid of popular Hingoli businesses across balanced categories.
 */
@Composable
private fun PopularHingoliShopsSection(
    shops: List<com.hingoli.hub.data.model.BusinessDirectoryItem>,
    isMarathi: Boolean,
    onShopClick: (Long) -> Unit,
    onViewAllClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isMarathi) "हिंगोली मध्ये सर्च करा" else "Search in Hingoli",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isMarathi) "स्थानिक व्यवसाय, हॉटेल्स व संस्था" else "Local businesses, hotels & stores",
                    fontSize = 11.sp,
                    color = SlateGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onViewAllClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isMarathi) "सर्व पहा →" else "View All →",
                    color = DirectoryIndigo,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        LazyHorizontalGrid(
            rows = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(174.dp)
        ) {
            gridItems(shops, key = { "pop_biz_${it.listingId}" }) { shop ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .width(214.dp)
                        .fillMaxHeight()
                        .clickable { onShopClick(shop.listingId) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(DirectoryIndigoSoft)
                        ) {
                            SmoothThumbImage(
                                url = shop.mainImageUrl,
                                contentDescription = shop.title,
                                modifier = Modifier.fillMaxSize(),
                                targetWidthPx = 200,
                                targetHeightPx = 200
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = shop.title,
                                color = TextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = shop.displayCategory(isMarathi),
                                color = DirectoryIndigo,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (shop.avgRating > 0.0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFECFDF5)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = SuccessGreen,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            text = String.format(java.util.Locale.US, "%.1f", shop.avgRating),
                                            color = Color(0xFF065F46),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Punchy Hero Social Media Cards: 1. Instagram, 2. Facebook, 3. Play Store, 4. WhatsApp
 */
@Composable
private fun SocialMediaFooter(
    isMarathi: Boolean = false
) {
    val context = LocalContext.current

    val remoteCfg by com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState()
    val socialMap = remember(remoteCfg.socialLinks) { remoteCfg.socialLinks.associateBy { it.key.lowercase() } }
    val instagramUrl = socialMap["instagram"]?.url.orEmpty()
    val facebookUrl = socialMap["facebook"]?.url.orEmpty()
    val playStoreUrl = socialMap["playstore"]?.url?.takeIf { it.isNotBlank() } ?: remoteCfg.support.playStoreUrl
    val whatsappUrl = socialMap["whatsapp"]?.url?.takeIf { it.isNotBlank() } ?: remoteCfg.support.whatsappUrl()
    val instaIcon = socialMap["instagram"]?.iconUrl.orEmpty()
    val fbIcon = socialMap["facebook"]?.iconUrl.orEmpty()
    val psIcon = socialMap["playstore"]?.iconUrl.orEmpty()
    val waIcon = socialMap["whatsapp"]?.iconUrl.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isMarathi) "हिंगोली कनेक्टशी जोडा" else "Connect With Hingoli",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = StatusSkyBg
            ) {
                Text(
                    text = if (isMarathi) "लाइव्ह समुदाय" else "Community",
                    color = HomeThemeDark,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        // Row 1: 1. Instagram & 2. Facebook
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SocialHeroCard(
                modifier = Modifier.weight(1f),
                iconUrl = instaIcon,
                title = "Instagram",
                subtitle = if (isMarathi) "रील्स, ऑफर्स व स्टोरीज" else "Reels, Deals & Stories",
                ctaText = if (isMarathi) "फॉलो करा" else "Follow",
                gradientColors = listOf(Color(0xFF833AB4), Color(0xFFE1306C), Color(0xFFF77737)),
                ctaAccentColor = Color(0xFFC13584),
                onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(instagramUrl))) }
                }
            )
            SocialHeroCard(
                modifier = Modifier.weight(1f),
                iconUrl = fbIcon,
                title = "Facebook",
                subtitle = if (isMarathi) "हिंगोली समुदाय पेज" else "Hingoli Community",
                ctaText = if (isMarathi) "जोडा" else "Join",
                gradientColors = listOf(Color(0xFF1E3A8A), Color(0xFF1877F2), Color(0xFF3B82F6)),
                ctaAccentColor = Color(0xFF1D4ED8),
                onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(facebookUrl))) }
                }
            )
        }

        // Row 2: 3. Play Store & 4. WhatsApp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SocialHeroCard(
                modifier = Modifier.weight(1f),
                iconUrl = psIcon,
                title = "Play Store",
                subtitle = if (isMarathi) "५★ रेटिंग व अभिप्राय द्या" else "Rate 5★ & Review",
                ctaText = if (isMarathi) "रेट करा ★" else "Rate ★",
                gradientColors = listOf(Color(0xFF064E3B), Color(0xFF059669), Color(0xFF10B981)),
                ctaAccentColor = Color(0xFF047857),
                onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(playStoreUrl))) }
                }
            )
            SocialHeroCard(
                modifier = Modifier.weight(1f),
                iconUrl = waIcon,
                title = "WhatsApp",
                subtitle = if (isMarathi) "चॅनेल व थेट संपर्क" else "Updates & Support",
                ctaText = if (isMarathi) "संदेश" else "Chat",
                gradientColors = listOf(Color(0xFF075E54), Color(0xFF128C7E), Color(0xFF25D366)),
                ctaAccentColor = Color(0xFF075E54),
                onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))) }
                }
            )
        }
    }
}

@Composable
private fun SocialHeroCard(
    modifier: Modifier = Modifier,
    iconUrl: String,
    title: String,
    subtitle: String,
    ctaText: String,
    gradientColors: List<Color>,
    ctaAccentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(106.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(colors = gradientColors))
        ) {
            // Decorative ambient glow orbs
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 18.dp, y = (-16).dp)
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-10).dp, y = 20.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        shadowElevation = 2.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .padding(5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = iconUrl,
                                contentDescription = title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }

                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = ctaText,
                            color = ctaAccentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = ctaAccentColor,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * App Statistics Section - Simple text format with animated numbers
 */
@Composable
private fun AppStatsSection(
    stats: AppStats,
    isMarathi: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Stats in 2 columns, 3 rows - centered
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                StatText(
                    label = if (isMarathi) "वापरकर्ते" else "Users",
                    value = stats.users
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatText(
                    label = if (isMarathi) "सेवा" else "Services",
                    value = stats.services
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatText(
                    label = if (isMarathi) "जुने प्रोडक्ट्स" else "Old Products",
                    value = stats.oldProducts
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                StatText(
                    label = if (isMarathi) "व्यवसाय" else "Businesses",
                    value = stats.businesses
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatText(
                    label = if (isMarathi) "नोकरी" else "Jobs",
                    value = stats.jobs
                )
            }
        }
    }
}

@Composable
private fun BusinessShowcaseSection(
    listings: List<com.hingoli.hub.data.model.Listing>,
    onListingClick: (Long) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            count = listings.size,
            key = { index -> listings[index].listingId }
        ) { index ->
            val listing = listings[index]
            val rank = listing.rankPosition ?: (index + 1)
            val isBoosted = listing.bidAmount > 0 || listing.isFeatured
            Card(
                modifier = Modifier
                    .width(236.dp)
                    .clickable { onListingClick(listing.listingId) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isBoosted) WarningOrange else BorderLight
                )
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(124.dp)
                    ) {
                        SmoothThumbImage(
                            url = listing.mainImageUrl,
                            contentDescription = listing.title,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                            targetWidthPx = 480,
                            targetHeightPx = 280
                        )
                        Surface(
                            modifier = Modifier
                                .padding(8.dp)
                                .align(Alignment.TopStart),
                            shape = RoundedCornerShape(8.dp),
                            color = if (rank == 1) StatusWarning else Color(0xCC0F172A)
                        ) {
                            Text(
                                text = "#$rank",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = listing.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (listing.isVerified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified",
                                    tint = VerifiedGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val sub = listOfNotNull(listing.categoryName, listing.city ?: listing.location).joinToString(" • ")
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFB400),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = String.format("%.1f", listing.avgRating),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = OnSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "(${listing.reviewCount} reviews)",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}

/**
 * Simple stat text with animated counter: "Label: value"
 */
@Composable
private fun StatText(
    label: String,
    value: Int
) {
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Bold,
        color = OnSurface
    )
}

private data class HomeServicePhotoItem(
    val routeId: Int,
    val titleMr: String,
    val titleEn: String,
    val imageUrl: String
)

@Composable
private fun SuperAppServiceGrid(
    isMarathi: Boolean,
    onServicesClick: () -> Unit,
    onServiceCardClick: (routeId: Int, title: String) -> Unit,
    onTransportClick: () -> Unit,
    onBazaarClick: () -> Unit,
    onDirectoryClick: () -> Unit,
    onHealthClick: () -> Unit,
    onSuperAppNavigate: (String) -> Unit
) {
    val shoppingCategoryColumns = remember { BAZAAR_SHOPPING_CATEGORIES.chunked(2) }

    val homeServiceCards = remember {
        listOf(
            HomeServicePhotoItem(-203, "AC रिपेअर\nव सर्व्हिस", "AC REPAIR\n& SERVICE", "https://hingoliconnect.in/uploads/categories/ac_repair_service.webp"),
            HomeServicePhotoItem(-209, "पेंटर्स", "PAINTERS", "https://hingoliconnect.in/uploads/r2_webp/category_images/painter.webp"),
            HomeServicePhotoItem(-207, "पेस्ट\nकंट्रोल", "PEST\nCONTROL", "https://hingoliconnect.in/uploads/r2_webp/categories/categories_bf6691d48e9878.webp"),
            HomeServicePhotoItem(-202, "प्लंबर्स", "PLUMBERS", "https://hingoliconnect.in/uploads/r2_webp/category_images/plumber.webp")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isMarathi) "सर्व सेवा विभाग" else "Explore Hingoli",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary
            )
            Text(
                text = if (isMarathi) "हिंगोली सुपर अ‍ॅप" else "City Super App",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = HomeThemeColor
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        // Top 2 Clean Illustrated Hero Split Cards ("ऑटो बुक करा" + "खरेदी करा")
        val heroAssets = com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState().value.assets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeHeroSplitCard(
                title = if (isMarathi) "ऑटो बुक करा" else "Book Auto",
                imageUrl = heroAssets.homeHeroAutoUrl,
                fallbackRes = R.drawable.img_home_hero_auto,
                bgColors = listOf(Color(0xFFF3FDF8), Color(0xFFDFF7EC)),
                borderColor = Color(0xFFC5EEDF),
                onClick = onTransportClick,
                modifier = Modifier.weight(1f)
            )
            HomeHeroSplitCard(
                title = if (isMarathi) "खरेदी करा" else "Shop Now",
                imageUrl = heroAssets.homeHeroBazaarUrl,
                fallbackRes = R.drawable.img_home_hero_bazaar,
                bgColors = listOf(Color(0xFFFFFAF4), Color(0xFFFEEAD6)),
                borderColor = Color(0xFFFAD3B0),
                onClick = onBazaarClick,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Horizontal Xerox & Print Order Card — designed to match the Print & Xerox Ad Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(min = 122.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF0B3A8A), Color(0xFF0C689F), Color(0xFF0D9488))
                    )
                )
                .clickable { onSuperAppNavigate(Screen.PrintOrder.route) }
        ) {
            // Decorative translucent circles on the right (matching banner)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 24.dp, y = (-26).dp)
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF14A598).copy(alpha = 0.40f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 10.dp, y = 30.dp)
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2DD4BF).copy(alpha = 0.25f))
            )

            // Right side: stacked white printed sheet + CMYK color dots mini badge
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 14.dp)
                    .width(92.dp)
                    .height(80.dp)
            ) {
                // Back sheet
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.90f),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(width = 58.dp, height = 68.dp)
                ) {}
                // Front printed sheet with blue header, lines & amber pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .size(width = 58.dp, height = 70.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF0B63B8))
                        )
                        repeat(4) { i ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (i % 2 == 0) 0.9f else 0.65f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFFCBD5E1))
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(7.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFFF59E0B))
                        )
                    }
                }
                // Mini CMYK color-dots card overlapping bottom-right
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(width = 36.dp, height = 38.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(5.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                            Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFF59E0B)))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF22C55E)))
                            Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF0B63B8)))
                        }
                    }
                }
            }

            // Left content matching the banner hierarchy (unclipped on all font scales)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 114.dp, top = 11.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFFF59E0B)
                ) {
                    Text(
                        text = if (isMarathi) "HOME DELIVERY" else "HOME DELIVERY",
                        color = Color(0xFF0F172A),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = if (isMarathi) "झेरॉक्स प्रिंट ऑर्डर करा" else "PRINT & XEROX ONLINE",
                    color = Color.White,
                    fontSize = 14.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isMarathi) "PDF • फोटो • बुक • कार्ड • बॅनर" else "PDF • Photos • Books • Cards • Banners",
                    color = Color(0xFFFDE047),
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Text(
                        text = if (isMarathi) "ऑर्डर करा  →" else "ORDER NOW  →",
                        color = Color(0xFF0B63B8),
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // HOME SERVICES PHOTO SECTION (Just below Booking & Bazaar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onServicesClick)
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isMarathi) "घरगुती सेवा" else "Home Services",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextHeading
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "All Home Services",
                tint = Color(0xFF334155),
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            homeServiceCards.forEach { card ->
                val label = if (isMarathi) card.titleMr else card.titleEn
                val singleLineTitle = label.replace("\n", " ")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(114.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onServiceCardClick(card.routeId, singleLineTitle) }
                ) {
                    AsyncImage(
                        model = coil.request.ImageRequest.Builder(LocalContext.current)
                            .data(card.imageUrl)
                            .size(280, 320)
                            .crossfade(false)
                            .build(),
                        contentDescription = singleLineTitle,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(InputBorder),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        Color(0xBB0F172A)
                                    )
                                )
                            )
                    )
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 10.sp,
                        lineHeight = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 6.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Shopping Shrenya 2-Row Grid (same layout & categories as Bazaar main screen)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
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
                        onSuperAppNavigate(
                            Screen.OldProducts.createRoute(
                                -1,
                                if (isMarathi) "सर्व उत्पादने" else "All Products"
                            )
                        )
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
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(shoppingCategoryColumns, key = { pair -> pair.first().id }) { pair ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    pair.forEach { cat ->
                        BazaarCategoryTile(
                            category = cat,
                            isMarathi = isMarathi,
                            isSelected = false,
                            onClick = {
                                onSuperAppNavigate(
                                    Screen.OldProducts.createRoute(
                                        cat.id,
                                        if (isMarathi) cat.titleMr else cat.titleEn
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeLivePulseBar(
    items: List<com.hingoli.hub.data.model.CityLiveRateItem>,
    isMarathi: Boolean,
    onClick: () -> Unit
) {
    val labelPalette = listOf(
        Color(0xFFFCD34D), // Turmeric Amber
        Color(0xFF86EFAC), // Soyabean Green
        Color(0xFF7DD3FC), // Cotton Sky
        Color(0xFFFDE047), // Gold
        Color(0xFFE2E8F0), // Silver
        Color(0xFF67E8F9), // Weather Cyan
        Color(0xFFF9A8D4)  // Custom Pink
    )
    val tickerAnnotated = remember(items, isMarathi) {
        buildAnnotatedString {
            items.forEachIndexed { idx, item ->
                if (idx > 0) {
                    withStyle(SpanStyle(color = Color(0xFF64748B), fontWeight = FontWeight.Normal)) {
                        append("    ◆    ")
                    }
                }
                val factColor = when (item.code.lowercase()) {
                    "halad" -> Color(0xFFFBBF24)
                    "soyabean" -> Color(0xFFA3E635)
                    "kapus" -> Color(0xFF7DD3FC)
                    "chana" -> Color(0xFFFDBA74)
                    "toor" -> Color(0xFFFCA5A5)
                    "gold_24k", "gold_22k" -> Color(0xFFFDE047)
                    "silver_1kg" -> Color(0xFFE2E8F0)
                    "hingoli_weather" -> Color(0xFF67E8F9)
                    else -> labelPalette[idx % labelPalette.size]
                }
                val lbl = if (isMarathi) item.labelMr else item.labelEn
                withStyle(SpanStyle(color = factColor, fontWeight = FontWeight.ExtraBold)) {
                    append("$lbl ")
                }
                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                    append(item.priceText)
                }
                val chg = item.changeText?.takeIf { it.isNotBlank() && it != "स्थिर" }
                if (chg != null) {
                    val chgColor = when (item.changeDir) {
                        "up" -> Color(0xFF4ADE80)
                        "down" -> Color(0xFFF87171)
                        else -> Color(0xFF38BDF8)
                    }
                    withStyle(SpanStyle(color = chgColor, fontWeight = FontWeight.Bold)) {
                        append(" ($chg)")
                    }
                }
            }
        }
    }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var isLifecycleResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, _ ->
            isLifecycleResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .background(Color(0xFF0F172A))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = tickerAnnotated,
            fontSize = 11.5.sp,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isLifecycleResumed) {
                        Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            animationMode = MarqueeAnimationMode.Immediately,
                            initialDelayMillis = 0,
                            repeatDelayMillis = 0,
                            spacing = MarqueeSpacing(36.dp),
                            velocity = 26.dp
                        )
                    } else Modifier
                )
        )
    }
}

@Composable
private fun HomeDynamicAdBanners(
    banners: List<Banner>,
    onBannerClick: (Banner) -> Unit
) {
    if (banners.isEmpty()) return
    if (banners.size == 1) {
        val b = banners.first()
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .aspectRatio(2.56f)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onBannerClick(b) }
        ) {
            AsyncImage(
                model = b.imageUrl,
                contentDescription = b.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(banners, key = { "home_ad_${it.bannerId}" }) { b ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    modifier = Modifier
                        .width(308.dp)
                        .height(120.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onBannerClick(b) }
                ) {
                    AsyncImage(
                        model = b.imageUrl,
                        contentDescription = b.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHeroSplitCard(
    title: String,
    imageUrl: String,
    fallbackRes: Int,
    bgColors: List<Color>,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(bgColors))
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = imageUrl.ifBlank { fallbackRes },
            contentDescription = title,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 2.dp, bottom = 2.dp)
                .size(width = 76.dp, height = 74.dp),
            contentScale = ContentScale.Fit
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 12.dp, end = 66.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = title,
                fontSize = 15.5.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


