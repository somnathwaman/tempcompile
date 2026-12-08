package com.hingoli.hub.ui.category

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.data.model.Category
import com.hingoli.hub.data.model.Listing
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.city.CitySelectionBottomSheet
import com.hingoli.hub.ui.city.CitySelectionViewModel
import com.hingoli.hub.ui.components.*
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import com.hingoli.hub.ui.theme.*

private data class QuickIconCategory(
    val id: Int,
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val listingType: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(
    listingType: String,
    onCategoryClick: (categoryId: Int, categoryName: String) -> Unit,
    onMenuClick: () -> Unit = {},
    onPostClick: () -> Unit = {},
    onSuperAppNavigate: (String) -> Unit = {},
    onListingClick: (Long) -> Unit = {},
    onBannerClick: (Banner) -> Unit = {},
    viewModel: CategoryViewModel = hiltViewModel(),
    cityViewModel: CitySelectionViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val cityUiState by cityViewModel.uiState.collectAsState()
    val superState by superAppViewModel.uiState.collectAsState()
    val context = LocalContext.current

    var showCityPicker by remember { mutableStateOf(false) }
    var showBookingCheckout by remember { mutableStateOf(false) }
    var selectedExpertFilter by remember { mutableStateOf("All") }
    var directoryTab by remember { mutableStateOf("Shops") }
    var directoryQuery by remember { mutableStateOf("") }

    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    LaunchedEffect(listingType) {
        viewModel.loadCategories(listingType)
        if (listingType == "services") {
            superAppViewModel.loadServiceExperts()
        } else if (listingType == "business") {
            superAppViewModel.loadFeaturedBusinesses()
        }
    }

    if (showCityPicker) {
        CitySelectionBottomSheet(
            onDismiss = { showCityPicker = false },
            onCitySelected = { /* handled in cityViewModel */ },
            isMarathi = isMarathi,
            viewModel = cityViewModel
        )
    }

    // Mockup 5 Phone 2: Full Service Booking & Checkout Bottom Sheet (Pay After Service)
    if (showBookingCheckout) {
        ServiceCheckoutBottomSheet(
            onDismiss = { showBookingCheckout = false },
            onConfirm = { selectedItems, dateStr, slotStr, total ->
                superAppViewModel.createBooking(
                    listingTitle = "Verified Hingoli Service Expert",
                    bookingType = "service",
                    selectedItems = selectedItems,
                    scheduledDate = dateStr,
                    timeSlot = slotStr,
                    estimatedAmount = total
                )
                showBookingCheckout = false
            }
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
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            text = when (listingType) {
                                "services" -> if (isMarathi) "हिंगोली कनेक्ट | सेवा" else "Hingoli Connect | City Services"
                                "business" -> if (isMarathi) "हिंगोली कनेक्ट | व्यवसाय" else "Hingoli Connect | Directory"
                                else -> "Hingoli Connect"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                            Text("$cityDisplayName, MH", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (listingType == "business") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White
                    ) {
                        TextField(
                            value = directoryQuery,
                            onValueChange = { directoryQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search 4,500+ Local Businesses in $cityDisplayName...", fontSize = 13.sp, color = TextSecondary) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Primary) },
                            trailingIcon = {
                                if (directoryQuery.isNotEmpty()) {
                                    IconButton(onClick = { directoryQuery = "" }) {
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
            when {
                uiState.isLoading && uiState.categorySections.isEmpty() -> ShimmerListScreen()
                uiState.error != null && uiState.categorySections.isEmpty() -> ErrorView(
                    message = uiState.error!!,
                    onRetry = { viewModel.loadCategories(listingType) }
                )
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 86.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        superState.statusMessage?.let { msg ->
                            item(key = "status_msg") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFECFDF5)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(msg, color = Color(0xFF065F46), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                        Text(
                                            text = "View Bookings →",
                                            color = PrimaryDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.clickable {
                                                superAppViewModel.clearStatusMessage()
                                                onSuperAppNavigate(Screen.MyBookings.route)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.topBanners.isNotEmpty()) {
                            item(key = "top_banners") {
                                Spacer(modifier = Modifier.height(6.dp))
                                BannerCarousel(banners = uiState.topBanners, onBannerClick = onBannerClick)
                            }
                        }

                        if (listingType == "services") {
                            // Mockup Sheet 1 Phone 2: 4x2 Service Categories Icon Grid
                            val quickServiceIcons = listOf(
                                QuickIconCategory(120017, "AC Repair", Icons.Default.AcUnit, Primary, "services"),
                                QuickIconCategory(120013, "Electricians", Icons.Default.ElectricBolt, WarningOrange, "services"),
                                QuickIconCategory(120014, "Plumbers", Icons.Default.Plumbing, Color(0xFF0284C7), "services"),
                                QuickIconCategory(120023, "Cleaning", Icons.Default.CleaningServices, SuccessGreen, "services"),
                                QuickIconCategory(120003, "Beauty & Salon", Icons.Default.Spa, Color(0xFFDB2777), "services"),
                                QuickIconCategory(120007, "Packers & Auto", Icons.Default.LocalShipping, PrimaryDark, "services"),
                                QuickIconCategory(120005, "Tutors & Edu", Icons.Default.School, Color(0xFF7C3AED), "services"),
                                QuickIconCategory(120002, "Mechanics", Icons.Default.Build, Color(0xFFEA580C), "services")
                            )

                            item(key = "services_4x2_grid") {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                    Text(
                                        text = if (isMarathi) "प्रमुख घरगुती सेवा" else "Categories",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    quickServiceIcons.chunked(4).forEach { row ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            row.forEach { cat ->
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { onCategoryClick(cat.id, cat.title) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = Color.White,
                                                    border = BorderStroke(1.dp, BorderLight)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ) {
                                                        IllustratedIconBadge(
                                                            mainIcon = cat.icon,
                                                            tint = cat.tint,
                                                            containerSize = 42.dp,
                                                            iconSize = 22.dp
                                                        )
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                        Text(
                                                            text = cat.title,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = TextPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Verified Local Experts horizontal strip (Mockup 1 Phone 2)
                            val filteredExperts = remember(superState.featuredServiceExperts, selectedExpertFilter) {
                                when (selectedExpertFilter) {
                                    "Verified" -> superState.featuredServiceExperts.filter { it.isVerified }
                                    "Top Rated" -> superState.featuredServiceExperts.filter { it.avgRating >= 4.0 }
                                    else -> superState.featuredServiceExperts
                                }
                            }
                            if (filteredExperts.isNotEmpty()) {
                                item(key = "verified_experts_header") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Verified Local Experts", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                        Row(
                                            modifier = Modifier.clickable { onCategoryClick(120001, "Home Services") },
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("See all", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Primary)
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Primary, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                                item(key = "verified_experts_row") {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(filteredExperts.take(12), key = { it.listingId }) { expert ->
                                            ExpertCard(listing = expert, onClick = { onListingClick(expert.listingId) })
                                        }
                                    }
                                }
                            }

                            // Quick Search Filters + Book Service in 1 Click CTA
                            item(key = "services_quick_book") {
                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    Text("Quick Search filters", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf("All", "Available Now", "Verified", "Top Rated").forEach { tag ->
                                            FilterChip(
                                                selected = selectedExpertFilter == tag,
                                                onClick = { selectedExpertFilter = tag },
                                                label = { Text(tag, fontSize = 11.sp) }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { showBookingCheckout = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                                    ) {
                                        Text("Book Service in 1 Click (Pay After Service)", fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        } else if (listingType == "business") {
                            // Mockup 2 Phone 1: Directory Tabs + 3x2 Popular Categories + Live Business Cards
                            item(key = "dir_tabs") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.White)
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    listOf("Shops", "Services", "Hospitals", "Hotels", "Schools & Edu").forEach { tab ->
                                        val isActive = directoryTab == tab
                                        Column(
                                            modifier = Modifier
                                                .clickable { directoryTab = tab }
                                                .padding(vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = tab,
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 13.sp,
                                                color = if (isActive) PrimaryDark else TextSecondary
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .width(36.dp)
                                                    .height(2.5.dp)
                                                    .background(if (isActive) Primary else Color.Transparent)
                                            )
                                        }
                                    }
                                }
                            }

                            val popularDirCats = listOf(
                                QuickIconCategory(150088, "Retail & Shopping", Icons.Default.Storefront, Primary, "business"),
                                QuickIconCategory(150086, "Food & Sweets", Icons.Default.Restaurant, Color(0xFFEA580C), "business"),
                                QuickIconCategory(150089, "Hospitals & Clinics", Icons.Default.LocalHospital, ErrorRed, "business"),
                                QuickIconCategory(150200, "Wholesale & B2B", Icons.Default.Inventory2, PrimaryDark, "b2b"),
                                QuickIconCategory(150093, "Hotels & Travel", Icons.Default.Hotel, WarningOrange, "business"),
                                QuickIconCategory(150091, "Auto & Garages", Icons.Default.DirectionsCar, Color(0xFF0284C7), "business")
                            )

                            item(key = "popular_dir_grid") {
                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    Text("Popular Categories", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    popularDirCats.chunked(3).forEach { row ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            row.forEach { cat ->
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable {
                                                            if (cat.listingType == "b2b") {
                                                                onSuperAppNavigate(Screen.B2bWholesale.route)
                                                            } else {
                                                                onCategoryClick(cat.id, cat.title)
                                                            }
                                                        },
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = Color.White,
                                                    border = BorderStroke(1.dp, BorderLight)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ) {
                                                        IllustratedIconBadge(
                                                            mainIcon = cat.icon,
                                                            tint = cat.tint,
                                                            containerSize = 40.dp,
                                                            iconSize = 20.dp
                                                        )
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                        Text(
                                                            text = cat.title,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = TextPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            val matchingDirListings = remember(superState.featuredBusinesses, directoryTab, directoryQuery) {
                                superState.featuredBusinesses.filter { b ->
                                    val tabOk = when (directoryTab) {
                                        "Hospitals" -> (b.categoryName ?: "").contains("Health", true) || b.categoryId == 150089
                                        "Hotels" -> (b.categoryName ?: "").contains("Hotel", true) || (b.categoryName ?: "").contains("Food", true) || b.categoryId in listOf(150086, 150093)
                                        "Schools & Edu" -> (b.categoryName ?: "").contains("Edu", true) || b.categoryId == 150090
                                        else -> true
                                    }
                                    val qOk = directoryQuery.isBlank() || b.title.contains(directoryQuery, true) || (b.location ?: "").contains(directoryQuery, true)
                                    tabOk && qOk
                                }.take(8)
                            }

                            if (matchingDirListings.isNotEmpty()) {
                                item(key = "featured_biz_header") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Featured Local Business Cards", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                        Text(
                                            text = "Partner ₹199/mo",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = WarningOrange,
                                            modifier = Modifier.clickable { onSuperAppNavigate(Screen.PartnerDashboard.route) }
                                        )
                                    }
                                }

                                items(matchingDirListings, key = { "dir_${it.listingId}" }) { biz ->
                                    DirectoryBusinessCard(
                                        listing = biz,
                                        onClick = { onListingClick(biz.listingId) },
                                        onDialClick = {
                                            val phone = biz.user?.phone?.filter { ch -> ch.isDigit() }?.takeLast(10)
                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone ?: "02456221144"}")))
                                        },
                                        onWhatsAppClick = {
                                            val phone = biz.user?.phone?.filter { ch -> ch.isDigit() }?.takeLast(10)
                                            val msg = Uri.encode("Hi ${biz.title}, found your business on Hingoli Connect!")
                                            val url = if (!phone.isNullOrBlank()) "https://wa.me/91$phone?text=$msg" else "https://wa.me/?text=$msg"
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        },
                                        onDirectionsClick = {
                                            val q = Uri.encode("${biz.title}, ${biz.location ?: biz.city ?: "Hingoli"}")
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$q")))
                                        }
                                    )
                                }
                            }

                            item(key = "list_business_cta") {
                                OutlinedButton(
                                    onClick = onPostClick,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Primary)
                                ) {
                                    Text("+ List Your Business in Hingoli (₹199/mo Plan)", fontWeight = FontWeight.Bold, color = PrimaryDark)
                                }
                            }
                        }

                        item(key = "all_db_cats_header") {
                            Text(
                                text = if (isMarathi) "सर्व उप-श्रेणी" else "Browse All Categories",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }

                        items(uiState.categorySections, key = { it.category.categoryId }) { section ->
                            CategorySectionCard(
                                section = section,
                                isMarathi = isMarathi,
                                onSubcategoryClick = { sub ->
                                    onCategoryClick(sub.categoryId, sub.getLocalizedName(isMarathi))
                                }
                            )
                        }

                        if (uiState.bottomBanners.isNotEmpty()) {
                            item(key = "bottom_banners") {
                                BannerCarousel(banners = uiState.bottomBanners, onBannerClick = onBannerClick)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpertCard(listing: Listing, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .width(134.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceVariantLight)
            ) {
                SmoothThumbImage(
                    url = listing.mainImageUrl,
                    contentDescription = listing.title,
                    modifier = Modifier.fillMaxSize(),
                    targetWidthPx = 260,
                    targetHeightPx = 190
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(listing.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(String.format("%.1f", listing.avgRating), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(modifier = Modifier.width(2.dp))
                Icon(Icons.Default.Star, contentDescription = null, tint = StarFilled, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(listing.city ?: "Hingoli", fontSize = 10.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun DirectoryBusinessCard(
    listing: Listing,
    onClick: () -> Unit,
    onDialClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onDirectionsClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            SmoothThumbImage(
                url = listing.mainImageUrl,
                contentDescription = listing.title,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(10.dp)),
                targetWidthPx = 180,
                targetHeightPx = 180
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(listing.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (listing.isVerified) Icon(Icons.Default.Verified, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(16.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = StarFilled, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("${String.format("%.1f", listing.avgRating)} (${listing.reviewCount} reviews)", fontSize = 11.sp, color = TextSecondary)
                }
                Text(listing.location ?: listing.city ?: "Gandhi Chowk, Hingoli", fontSize = 11.sp, color = TextSecondary, maxLines = 1)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Open", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                    Text("•", color = TextSecondary, fontSize = 11.sp)
                    Text("Call", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Primary, modifier = Modifier.clickable(onClick = onDialClick))
                    Text("•", color = TextSecondary, fontSize = 11.sp)
                    Text("WhatsApp", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15803D), modifier = Modifier.clickable(onClick = onWhatsAppClick))
                    Text("•", color = TextSecondary, fontSize = 11.sp)
                    Text("Map", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEA580C), modifier = Modifier.clickable(onClick = onDirectionsClick))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceCheckoutBottomSheet(
    onDismiss: () -> Unit,
    onConfirm: (selectedItems: String, dateStr: String, slotStr: String, total: Double) -> Unit
) {
    val options = remember {
        listOf(
            Triple("Ceiling Fan Installation / Repair", "1 Unit", 149.0),
            Triple("Switch & Socket Replacement", "2 Units", 98.0),
            Triple("Plumbing / Tap Leak Check", "1 Visit", 199.0),
            Triple("AC Jet Pump Cleaning", "1 Split/Window AC", 399.0)
        )
    }
    var selectedIndices by remember { mutableStateOf(setOf(0, 1)) }
    var selectedDate by remember { mutableStateOf("Today") }
    var selectedSlot by remember { mutableStateOf("12:00 PM - 02:00 PM") }

    val serviceTotal = options.withIndex().filter { it.index in selectedIndices }.sumOf { it.value.third }
    val visitFee = if (serviceTotal > 0) 49.0 else 0.0
    val discount = if (serviceTotal >= 200) 20.0 else 0.0
    val grandTotal = (serviceTotal + visitFee - discount).coerceAtLeast(0.0)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFECFDF5), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Verified Hingoli Expert • Pay After Service Guarantee", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF065F46))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Selected Services", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PrimaryDark)
            Spacer(modifier = Modifier.height(6.dp))

            options.forEachIndexed { idx, (name, unit, price) ->
                val checked = idx in selectedIndices
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clickable {
                            selectedIndices = if (checked && selectedIndices.size > 1) selectedIndices - idx else selectedIndices + idx
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = if (checked) SurfaceVariantLight else Color.White,
                    border = BorderStroke(1.dp, if (checked) Primary else BorderLight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Text(unit, fontSize = 10.5.sp, color = TextSecondary)
                        }
                        Text("₹${price.toInt()}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PrimaryDark)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Select Date & Time Slot", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PrimaryDark)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Today", "Tomorrow", "Next Day").forEach { d ->
                    FilterChip(selected = selectedDate == d, onClick = { selectedDate = d }, label = { Text(d, fontSize = 11.sp) })
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("09:00 AM - 11:00 AM", "12:00 PM - 02:00 PM", "03:00 PM - 05:00 PM").forEach { s ->
                    FilterChip(selected = selectedSlot == s, onClick = { selectedSlot = s }, label = { Text(s, fontSize = 11.sp) })
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFF8FAFC), border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Service Total + Inspection - Promo", fontSize = 11.5.sp, color = TextSecondary)
                        Text("₹${grandTotal.toInt()}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = PrimaryDark)
                    }
                    Text("Payment Mode: Pay After Service (Cash / Direct UPI on visit)", fontSize = 11.sp, color = SuccessGreen, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    val itemsSummary = options.withIndex().filter { it.index in selectedIndices }.joinToString(", ") { it.value.first }
                    onConfirm(itemsSummary, selectedDate, selectedSlot, grandTotal)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
            ) {
                Text("Confirm Booking • ₹${grandTotal.toInt()}", fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun CategorySectionCard(
    section: CategorySection,
    isMarathi: Boolean,
    onSubcategoryClick: (Category) -> Unit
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
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = section.category.getLocalizedName(isMarathi),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (section.category.listingCount > 0) {
                    Surface(shape = RoundedCornerShape(12.dp), color = Primary.copy(alpha = 0.1f)) {
                        Text(
                            text = "${section.category.listingCount}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (section.subcategories.isNotEmpty()) {
                section.subcategories.chunked(4).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { subcategory ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(4.dp)
                                    .clickable { onSubcategoryClick(subcategory) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SurfaceVariantLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (subcategory.imageUrl != null || subcategory.iconUrl != null) {
                                        SmoothThumbImage(
                                            url = subcategory.imageUrl ?: subcategory.iconUrl,
                                            contentDescription = subcategory.getLocalizedName(isMarathi),
                                            modifier = Modifier.fillMaxSize(),
                                            targetWidthPx = 150,
                                            targetHeightPx = 150
                                        )
                                    } else {
                                        Text(
                                            text = subcategory.getLocalizedName(isMarathi).take(2).uppercase(),
                                            color = Primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = subcategory.getLocalizedName(isMarathi),
                                    fontSize = 10.sp,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 12.sp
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
