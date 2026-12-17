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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Notifications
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.hingoli.hub.ui.old.BazaarDealGreen
import com.hingoli.hub.ui.old.BazaarOrange
import com.hingoli.hub.ui.old.BazaarOrangeDark
import com.hingoli.hub.ui.old.bazaarDiscountPercent
import com.hingoli.hub.ui.old.bazaarPrices
import com.hingoli.hub.ui.theme.*
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Newspaper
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
    onBannerClick: (Banner) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
    cityViewModel: CitySelectionViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val cityUiState by cityViewModel.uiState.collectAsState()
    var showCityPicker by remember { mutableStateOf(false) }
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI) 
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI
    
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
    
    // Load data when city changes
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

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(HomeThemeDark, HomeThemeColor)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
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
                                fontSize = 16.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isMarathi) "तुमचे शहर • सर्व सेवा एकाच अ‍ॅपमध्ये" else "City Super App • Hingoli, MH",
                                fontSize = 10.5.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier
                                .widthIn(max = 112.dp)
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
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onNotificationsClick,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "City Notices",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    TextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.onSearchQueryChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = if (isMarathi) "सेवा, दुकान, B2B, डॉक्टर किंवा जुनी वस्तू शोधा..." else "Search services, shops, B2B, doctors, old items...",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = HomeThemeColor
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        viewModel.onSearchQueryChanged("")
                                        viewModel.searchListings()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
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
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "Voice Search",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { viewModel.searchListings() }
                        )
                    )
                }
            }
        },
        containerColor = CanvasLight
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // Banner Carousel from API (or illustrated Hingoli Hub promo fallback)
            item(key = "banner") {
                Spacer(modifier = Modifier.height(10.dp))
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

            // Mockup-matched Hero Split (बुक + बाजार) + 5-Column Quick Row (सेवा | शोध | डॉक्टर | हॉटेल्स | नोकरी)
            item(key = "super_app_grid") {
                SuperAppServiceGrid(
                    isMarathi = isMarathi,
                    onServicesClick = { onSwitchMiniAppTab(Screen.Services.route, MiniAppFilters.SEVA_ALL) },
                    onTransportClick = { onSwitchMiniAppTab(Screen.Transport.route, null) },
                    onBazaarClick = { onSwitchMiniAppTab(Screen.Old.route, null) },
                    onDirectoryClick = { onSuperAppNavigate(Screen.Businesses.route) },
                    onHealthClick = { onSwitchMiniAppTab(Screen.Services.route, MiniAppFilters.SEVA_HEALTH) },
                    onFoodClick = { onSuperAppNavigate(Screen.FoodDelivery.route) },
                    onJobsClick = { onSuperAppNavigate(Screen.Jobs.route) }
                )
            }

            // Blue Gradient Merchant Growth Banner ("हिंगोलीत व्यवसाय वाढवा • ₹199/महिना")
            item(key = "partner_promo_strip") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF0A4DA2), Color(0xFF1D74D8))
                            )
                        )
                        .clickable { onSuperAppNavigate(Screen.PartnerDashboard.route) }
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val path = Path().apply {
                            moveTo(w * 0.56f, h * 0.85f)
                            lineTo(w * 0.68f, h * 0.58f)
                            lineTo(w * 0.74f, h * 0.68f)
                            lineTo(w * 0.85f, h * 0.24f)
                        }
                        drawPath(
                            path = path,
                            color = Color.White.copy(alpha = 0.14f),
                            style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = h * 0.6f,
                            center = Offset(w * 0.92f, h * 0.5f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMarathi) "हिंगोलीत व्यवसाय वाढवा • ₹199/महिना" else "Grow in Hingoli • ₹199/mo Partner Plan",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isMarathi) "₹99 रँक बिड स्लायडर • ₹199/महिना" else "₹99/step Top Rank Bid • Featured Listing",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open Partner Hub",
                                tint = Color(0xFF0A4DA2),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            
            // Sleek Super-App Highlights Layout below "हिंगोलीत व्यवसाय वाढवा"
            item(key = "home_flash_utilities") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isMarathi) "शहर झटपट सेवा" else "Quick City Access",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        HomeFlashMiniCard(
                            emoji = "⚡",
                            title = if (isMarathi) "१२ मि. बाजार" else "12 Min Mart",
                            subtitle = if (isMarathi) "५०% पर्यंत सूट" else "Up to 50% OFF",
                            bgColor = Color(0xFFFFF7ED),
                            borderColor = Color(0xFFFED7AA),
                            titleColor = Color(0xFFC2410C),
                            onClick = { onSwitchMiniAppTab(Screen.Old.route, null) },
                            modifier = Modifier.weight(1f)
                        )
                        HomeFlashMiniCard(
                            emoji = "🛠️",
                            title = if (isMarathi) "तज्ञ कारागीर" else "Expert Pros",
                            subtitle = if (isMarathi) "घरी येऊन सेवा" else "Verified Visit",
                            bgColor = Color(0xFFF0FDFA),
                            borderColor = Color(0xFF99F6E4),
                            titleColor = Color(0xFF0F766E),
                            onClick = { onSwitchMiniAppTab(Screen.Services.route, MiniAppFilters.SEVA_ALL) },
                            modifier = Modifier.weight(1f)
                        )
                        HomeFlashMiniCard(
                            emoji = "🚕",
                            title = if (isMarathi) "कार व ट्रॅव्हल" else "Car & Auto",
                            subtitle = if (isMarathi) "₹११/किमी पासून" else "From ₹11/km",
                            bgColor = Color(0xFFEEF2FF),
                            borderColor = Color(0xFFC7D2FE),
                            titleColor = Color(0xFF3730A3),
                            onClick = { onSwitchMiniAppTab(Screen.Transport.route, null) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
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
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    shadowElevation = 1.dp
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(82.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFFF8FAFC))
                                        ) {
                                            AsyncImage(
                                                model = product.imageUrl,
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
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "₹${String.format("%,.0f", sellPrice)}",
                                            fontSize = 12.5.sp,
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

            // City Pulse 2x2 Utility Grid & Hingoli Emergency Helplines
            item(key = "home_city_pulse_hub") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        text = if (isMarathi) "माझा हिंगोली हब" else "My Hingoli Hub",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        HomeHubUtilityTile(
                            icon = Icons.Default.ConfirmationNumber,
                            title = if (isMarathi) "माझे बुकिंग्स" else "My Bookings",
                            subtitle = if (isMarathi) "ऑर्डर, ऑटो व सेवा" else "Orders, Rides & Pro",
                            tint = Color(0xFF0B63B8),
                            onClick = { onSuperAppNavigate(Screen.MyBookings.route) },
                            modifier = Modifier.weight(1f)
                        )
                        HomeHubUtilityTile(
                            icon = Icons.Default.NearMe,
                            title = if (isMarathi) "जवळपास शोधा" else "Near Me",
                            subtitle = if (isMarathi) "नकाशावर दुकाने" else "Nearby Shops",
                            tint = Color(0xFF0D9488),
                            onClick = { onSuperAppNavigate(Screen.NearMe.route) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        HomeHubUtilityTile(
                            icon = Icons.Default.Newspaper,
                            title = if (isMarathi) "हिंगोली बुलेटिन" else "City Bulletin",
                            subtitle = if (isMarathi) "बाजारभाव व सूचना" else "Mandi & Updates",
                            tint = Color(0xFF7C3AED),
                            onClick = { onSuperAppNavigate(Screen.CityHub.route) },
                            modifier = Modifier.weight(1f)
                        )
                        HomeHubUtilityTile(
                            icon = Icons.Default.Restaurant,
                            title = if (isMarathi) "खाद्य व पार्सल" else "Food Delivery",
                            subtitle = if (isMarathi) "स्थानिक हॉटेल्स" else "Hingoli Kitchens",
                            tint = Color(0xFFEA580C),
                            onClick = { onSuperAppNavigate(Screen.FoodDelivery.route) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Instant Hingoli Emergency Helpline Strip
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalPolice, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isMarathi) "हिंगोली आपत्कालीन मदत (१-टॅप कॉल)" else "Hingoli Emergency Helpline",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    Triple(if (isMarathi) "पोलीस 100" else "Police 100", "100", Color(0xFFDC2626)),
                                    Triple(if (isMarathi) "रुग्णवाहिका 108" else "Amb 108", "108", Color(0xFF16A34A)),
                                    Triple(if (isMarathi) "महावितरण 1912" else "MSEB 1912", "1912", Color(0xFF0B63B8))
                                ).forEach { (label, tel, tint) ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$tel")))
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = tint.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(Icons.Default.Call, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = label,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tint,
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

            item(key = "home_social_footer_compact") {
                Spacer(modifier = Modifier.height(4.dp))
                SocialMediaFooter(isMarathi = isMarathi)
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
            Image(
                painter = painterResource(id = R.drawable.img_home_banner_hingoli),
                contentDescription = if (isMarathi) "हिंगोली हब" else "Hingoli Hub",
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
                        fontSize = 11.5.sp,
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
                        fontSize = 11.5.sp,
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
                    .background(Color(0xFFCBD5E1))
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFCBD5E1))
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
                model = listing.mainImageUrl ?: "https://via.placeholder.com/140",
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
                model = product.imageUrl ?: "https://via.placeholder.com/140",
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
 * Social Media Footer with buttons for YouTube, Instagram, Facebook and Play Store
 */
@Composable
private fun SocialMediaFooter(
    isMarathi: Boolean = false
) {
    val context = LocalContext.current
    
    // URLs
    val youtubeUrl = "https://www.youtube.com/@hingolihub"
    val instagramUrl = "https://www.instagram.com/hingolihub"
    val facebookUrl = "https://www.facebook.com/hingolihub"
    val playStoreUrl = "https://play.google.com/store/apps/details?id=com.hingoli.hub"
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Title
        Text(
            text = if (isMarathi) "आम्हाला फॉलो करा" else "Follow Us",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = OnSurface,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        
        // First Row - YouTube & Instagram
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SocialMediaButton(
                modifier = Modifier.weight(1f),
                iconUrl = "https://cdn-icons-png.flaticon.com/512/1384/1384060.png",
                label = "YouTube",
                backgroundColor = Color(0xFFFF0000),
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(youtubeUrl))
                    context.startActivity(intent)
                }
            )
            
            SocialMediaButton(
                modifier = Modifier.weight(1f),
                iconUrl = "https://cdn-icons-png.flaticon.com/512/174/174855.png",
                label = "Instagram",
                backgroundColor = Color(0xFFE4405F),
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(instagramUrl))
                    context.startActivity(intent)
                }
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Second Row - Facebook & Play Store
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SocialMediaButton(
                modifier = Modifier.weight(1f),
                iconUrl = "https://cdn-icons-png.flaticon.com/512/124/124010.png",
                label = "Facebook",
                backgroundColor = Color(0xFF1877F2),
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(facebookUrl))
                    context.startActivity(intent)
                }
            )
            
            SocialMediaButton(
                modifier = Modifier.weight(1f),
                iconUrl = "https://cdn-icons-png.flaticon.com/512/300/300218.png",
                label = "Play Store",
                backgroundColor = Color(0xFF01875F),
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(playStoreUrl))
                    context.startActivity(intent)
                }
            )
        }
        
        // Bottom spacing for navigation bar
        Spacer(modifier = Modifier.height(80.dp))
    }
}

/**
 * Social media button with icon from URL and name
 */
@Composable
private fun SocialMediaButton(
    modifier: Modifier = Modifier,
    iconUrl: String,
    label: String,
    backgroundColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = backgroundColor,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon from URL
            AsyncImage(
                model = iconUrl,
                contentDescription = label,
                modifier = Modifier.size(22.dp),
                contentScale = ContentScale.Fit
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            // Label
            Text(
                text = label,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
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
                    if (isBoosted) Color(0xFFF59E0B) else BorderLight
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
                            color = if (rank == 1) Color(0xFFD97706) else Color(0xCC0F172A)
                        ) {
                            Text(
                                text = "#$rank",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (listing.bidAmount > 0 || listing.subscriptionStatus == "active") {
                            Surface(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .align(Alignment.TopEnd),
                                shape = RoundedCornerShape(8.dp),
                                color = if (listing.bidAmount > 0) Color(0xFFD97706) else Color(0xFF15803D)
                            ) {
                                Text(
                                    text = if (listing.bidAmount > 0) "TOP BID" else "PRO",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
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

private data class SuperAppTile(
    val titleEn: String,
    val titleMr: String,
    val iconRes: Int,
    val bgTint: Color,
    val noCardBox: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun SuperAppServiceGrid(
    isMarathi: Boolean,
    onServicesClick: () -> Unit,
    onTransportClick: () -> Unit,
    onBazaarClick: () -> Unit,
    onDirectoryClick: () -> Unit,
    onHealthClick: () -> Unit,
    onFoodClick: () -> Unit,
    onJobsClick: () -> Unit
) {
    val quickRowTiles = listOf(
        SuperAppTile("Service", "सेवा", R.drawable.ic_color_mechanic, Color(0xFFFEF3C7), false, onServicesClick),
        SuperAppTile("Search", "शोध", R.drawable.ic_color_shodh, Color(0xFFEDE9FE), false, onDirectoryClick),
        SuperAppTile("Doctors", "डॉक्टर", R.drawable.ic_svc_doctor, Color(0xFFFEE2E2), false, onHealthClick),
        SuperAppTile("Hotels", "हॉटेल्स", R.drawable.ic_color_food, Color(0xFFFFEDD5), false, onFoodClick),
        SuperAppTile("Jobs", "नोकरी", R.drawable.ic_color_jobs, Color(0xFFDBEAFE), false, onJobsClick)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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

        // Top 2 Illustrated Hero Split Cards ("बुक" Auto + "बाजार" Local Market)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeHeroSplitCard(
                title = if (isMarathi) "बुक" else "Book Ride",
                subtitle = if (isMarathi) "ऑटो व राइड बुकिंग" else "Auto & Cab Rides",
                pillLabel = if (isMarathi) "जलद बुक करा" else "Quick Book",
                imageRes = R.drawable.img_home_hero_auto,
                bgColors = listOf(Color(0xFFF3FDF8), Color(0xFFDFF7EC)),
                borderColor = Color(0xFFC5EEDF),
                pillBg = Color(0xFFD1FAE5),
                pillBorder = Color(0xFF86EFAC),
                pillTextColor = Color(0xFF15803D),
                onClick = onTransportClick,
                modifier = Modifier.weight(1f)
            )
            HomeHeroSplitCard(
                title = if (isMarathi) "बाजार" else "Bazaar",
                subtitle = if (isMarathi) "स्थानिक बाजारपेठ" else "Local Marketplace",
                pillLabel = if (isMarathi) "स्थानिक दुकाने" else "Local Shops",
                imageRes = R.drawable.img_home_hero_bazaar,
                bgColors = listOf(Color(0xFFFFFAF4), Color(0xFFFEEAD6)),
                borderColor = Color(0xFFFAD3B0),
                pillBg = Color(0xFFFFEDD5),
                pillBorder = Color(0xFFFDBA74),
                pillTextColor = Color(0xFFC2410C),
                onClick = onBazaarClick,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 5-Column Compact Service Row (सेवा | शोध | डॉक्टर | हॉटेल्स | नोकरी)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            quickRowTiles.forEach { tile ->
                SuperAppTileItem(
                    tile = tile,
                    isMarathi = isMarathi,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HomeHeroSplitCard(
    title: String,
    subtitle: String,
    pillLabel: String,
    imageRes: Int,
    bgColors: List<Color>,
    borderColor: Color,
    pillBg: Color,
    pillBorder: Color,
    pillTextColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(114.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(bgColors))
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = title,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 2.dp, bottom = 2.dp)
                .size(width = 86.dp, height = 84.dp),
            contentScale = ContentScale.Fit
        )
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 12.dp, top = 12.dp, end = 64.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = pillBg,
                border = BorderStroke(1.dp, pillBorder)
            ) {
                Text(
                    text = pillLabel,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = pillTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeFlashMiniCard(
    emoji: String,
    title: String,
    subtitle: String,
    bgColor: Color,
    borderColor: Color,
    titleColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 9.5.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeHubUtilityTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SuperAppTileItem(
    tile: SuperAppTile,
    isMarathi: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = tile.onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ColorfulSvgBadge(
                iconRes = tile.iconRes,
                contentDescription = if (isMarathi) tile.titleMr else tile.titleEn,
                bgColor = tile.bgTint,
                containerSize = 42.dp,
                iconSize = 26.dp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isMarathi) tile.titleMr else tile.titleEn,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


