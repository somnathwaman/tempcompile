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
import com.hingoli.hub.R
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.data.model.Category
import com.hingoli.hub.data.model.Listing
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.city.CitySelectionBottomSheet
import com.hingoli.hub.ui.city.CitySelectionViewModel
import com.hingoli.hub.ui.components.*
import com.hingoli.hub.ui.navigation.MiniAppFilters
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
    preselectedFilter: String? = null,
    onConsumePreselectedFilter: () -> Unit = {},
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
    var showComplaintDialog by remember { mutableStateOf(false) }
    var selectedExpertFilter by remember { mutableStateOf("All") }
    var sevaQuery by remember { mutableStateOf("") }
    var showHealthMode by remember { mutableStateOf(false) }
    var selectedLiveSlot by remember { mutableStateOf("Electrician Available") }
    var directoryTab by remember { mutableStateOf("All") }
    var directoryQuery by remember { mutableStateOf("") }
    var shodhSection by remember { mutableStateOf(MiniAppFilters.SHODH_DIRECTORY) }
    var liveUserLocation by remember { mutableStateOf<HingoliGeoPoint?>(null) }

    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    val locationTracker = rememberHingoliLocationTracker(autoStartIfGranted = true) { pt ->
        liveUserLocation = pt
    }

    val isServices = listingType == "services"
    val themeAccent = if (isServices) SevaThemeColor else ShodhThemeColor
    val themeDark = if (isServices) SevaThemeDark else ShodhThemeDark

    LaunchedEffect(preselectedFilter, listingType) {
        if (!preselectedFilter.isNullOrBlank()) {
            if (isServices) {
                showHealthMode = (preselectedFilter == MiniAppFilters.SEVA_HEALTH)
                if (showHealthMode) superAppViewModel.loadHealthListings()
            } else if (listingType == "business") {
                shodhSection = if (preselectedFilter == MiniAppFilters.SHODH_BULLETIN) {
                    MiniAppFilters.SHODH_BULLETIN
                } else {
                    MiniAppFilters.SHODH_DIRECTORY
                }
                if (shodhSection == MiniAppFilters.SHODH_BULLETIN) {
                    superAppViewModel.loadSuperAppHub()
                }
            }
            onConsumePreselectedFilter()
        }
    }

    LaunchedEffect(listingType) {
        viewModel.loadCategories(listingType)
        if (listingType == "services") {
            superAppViewModel.loadServiceExperts()
            superAppViewModel.loadHealthListings()
        } else if (listingType == "business") {
            superAppViewModel.loadFeaturedBusinesses()
            superAppViewModel.loadSuperAppHub()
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

    if (showBookingCheckout) {
        ServiceCheckoutBottomSheet(
            onDismiss = { showBookingCheckout = false },
            onConfirm = { selectedItems, dateStr, slotStr, total ->
                superAppViewModel.createBooking(
                    listingTitle = if (showHealthMode) "Clinic / Lab Visit Booking" else selectedLiveSlot,
                    bookingType = if (showHealthMode) "health" else "service",
                    selectedItems = selectedItems,
                    scheduledDate = dateStr,
                    timeSlot = slotStr,
                    estimatedAmount = total
                )
                showBookingCheckout = false
            }
        )
    }

    if (showComplaintDialog) {
        var cat by remember { mutableStateOf("Roads & Traffic") }
        var title by remember { mutableStateOf("") }
        var locality by remember { mutableStateOf("Gandhi Chowk, Hingoli") }
        AlertDialog(
            onDismissRequest = { showComplaintDialog = false },
            title = { Text(if (isMarathi) "नगरपालिका तक्रार नोंदवा" else "Register Civic Complaint", fontWeight = FontWeight.Bold, color = themeDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Issue Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = locality, onValueChange = { locality = it }, label = { Text("Ward / Area") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            superAppViewModel.submitComplaint(cat, title, locality, "")
                            showComplaintDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShodhThemeColor)
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showComplaintDialog = false }) { Text("Cancel") } }
        )
    }

    val cityDisplayName = cityUiState.selectedCity?.getLocalizedName(isMarathi)
        ?: if (isMarathi) "हिंगोली" else "Hingoli"

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(themeDark, themeAccent)))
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
                        Column {
                            Text(
                                text = when (listingType) {
                                    "services" -> if (isMarathi) "हिंगोली सेवा" else "Hingoli Seva"
                                    "business" -> if (isMarathi) "हिंगोली शोध" else "Hingoli Search"
                                    else -> "Hingoli Connect"
                                },
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when (listingType) {
                                    "services" -> if (isMarathi) "घरगुती सेवा, डॉक्टर व लॅब बुकिंग" else "On-Demand Services & Clinics"
                                    else -> if (isMarathi) "हिंगोली नकाशा, व्यवसाय व शहर माहिती" else "Hingoli Map, Directory & Info"
                                },
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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

                Spacer(modifier = Modifier.height(10.dp))
                val activeQuery = if (isServices) sevaQuery else directoryQuery
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White
                ) {
                    TextField(
                        value = activeQuery,
                        onValueChange = { if (isServices) sevaQuery = it else directoryQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = if (isServices) {
                                    if (isMarathi) "प्लंबर, इलेक्ट्रिशियन, डॉक्टर किंवा लॅब शोधा..." else "Search plumber, electrician, doctor or lab..."
                                } else {
                                    if (isMarathi) "हिंगोलीत व्यवसाय, दुकान किंवा सेवा शोधा..." else "Search businesses, shops or services in Hingoli..."
                                },
                                fontSize = 12.5.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = themeAccent) },
                        trailingIcon = {
                            if (activeQuery.isNotEmpty()) {
                                IconButton(onClick = { if (isServices) sevaQuery = "" else directoryQuery = "" }) {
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
        },
        containerColor = CanvasLight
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
                    val baseExperts = if (showHealthMode && superState.healthListings.isNotEmpty()) {
                        superState.healthListings
                    } else {
                        superState.featuredServiceExperts
                    }
                    val filteredExperts = remember(baseExperts, selectedExpertFilter, sevaQuery) {
                        baseExperts.filter { item ->
                            val filterOk = when (selectedExpertFilter) {
                                "Verified" -> item.isVerified
                                "Top Rated" -> item.avgRating >= 4.0
                                else -> true
                            }
                            val qOk = sevaQuery.isBlank() || item.title.contains(sevaQuery, true) || (item.categoryName ?: "").contains(sevaQuery, true)
                            filterOk && qOk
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
                        }.take(10)
                    }
                    val matchingJobs = remember(superState.jobListings, directoryQuery) {
                        superState.jobListings.filter {
                            directoryQuery.isBlank() || it.title.contains(directoryQuery, true) || (it.location ?: "").contains(directoryQuery, true)
                        }
                    }
                    val matchingNotices = remember(superState.notices, directoryQuery) {
                        superState.notices.filter {
                            directoryQuery.isBlank() ||
                                it.title.contains(directoryQuery, true) ||
                                (it.titleMr ?: "").contains(directoryQuery, true) ||
                                (it.subtitle ?: "").contains(directoryQuery, true) ||
                                (it.body ?: "").contains(directoryQuery, true)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 92.dp),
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
                                            text = if (isMarathi) "बुकिंग पहा →" else "View Bookings →",
                                            color = themeAccent,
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

                        if (uiState.topBanners.isNotEmpty() && isServices) {
                            item(key = "top_banners") {
                                Spacer(modifier = Modifier.height(6.dp))
                                BannerCarousel(banners = uiState.topBanners, onBannerClick = onBannerClick)
                            }
                        }

                        if (listingType == "services") {
                            // Spec 3.2 Promo Strip
                            item(key = "seva_promo_strip") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF0FDFA),
                                    border = BorderStroke(1.dp, SevaThemeColor.copy(alpha = 0.35f))
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = SevaThemeColor, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isMarathi) "घरपोच दर्जेदार सेवा • खात्रीशीर कामगार" else "Trusted Doorstep Services • Verified Local Pros",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = SevaThemeDark,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (showHealthMode) {
                                            Text(
                                                text = if (isMarathi) "सर्व सेवा" else "All Seva",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                color = SevaThemeColor,
                                                modifier = Modifier.clickable { showHealthMode = false }
                                            )
                                        }
                                    }
                                }
                            }

                            // Spec 3.2 Service Vertical 3x2 Grid
                            val sevaVerticals = listOf(
                                QuickIconCategory(120001, if (isMarathi) "घरगुती दुरुस्ती" else "Home Repair", Icons.Default.Plumbing, SevaThemeColor, "services"),
                                QuickIconCategory(150089, if (isMarathi) "डॉक्टर व लॅब" else "Doctor & Lab", Icons.Default.LocalHospital, ErrorRed, "health"),
                                QuickIconCategory(120003, if (isMarathi) "सलून व ब्युटी" else "Salon & Beauty", Icons.Default.Spa, Color(0xFFDB2777), "services"),
                                QuickIconCategory(120018, if (isMarathi) "इलेक्ट्रॉनिक्स दुरुस्ती" else "Appliance Repair", Icons.Default.Tv, Color(0xFF0284C7), "services"),
                                QuickIconCategory(120023, if (isMarathi) "सफाई व स्वच्छता" else "Home Cleaning", Icons.Default.CleaningServices, SuccessGreen, "services"),
                                QuickIconCategory(120002, if (isMarathi) "इतर व्यावसायिक सेवा" else "Pro Services", Icons.Default.Build, WarningOrange, "services")
                            )

                            item(key = "seva_vertical_grid") {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                    Text(
                                        text = if (isMarathi) "सेवा विभाग" else "Service Verticals",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    sevaVerticals.chunked(3).forEach { row ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            row.forEach { cat ->
                                                val activeHealth = cat.listingType == "health" && showHealthMode
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable {
                                                            if (cat.listingType == "health") {
                                                                showHealthMode = true
                                                                superAppViewModel.loadHealthListings()
                                                            } else {
                                                                onCategoryClick(cat.id, cat.title)
                                                            }
                                                        },
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = if (activeHealth) Color(0xFFFEF2F2) else Color.White,
                                                    border = BorderStroke(if (activeHealth) 1.5.dp else 1.dp, if (activeHealth) ErrorRed else BorderLight)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ) {
                                                        val (svgRes, svgBg) = serviceCategorySvgRes(cat.title, cat.id)
                                                        ColorfulSvgBadge(
                                                            iconRes = svgRes,
                                                            contentDescription = cat.title,
                                                            bgColor = svgBg,
                                                            containerSize = 46.dp,
                                                            iconSize = 30.dp
                                                        )
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                        Text(
                                                            text = cat.title,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = TextPrimary,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            textAlign = TextAlign.Center,
                                                            lineHeight = 13.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Spec 3.2: Live Slot Booking Widget
                            item(key = "live_slot_booking_widget") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, SevaThemeColor.copy(alpha = 0.35f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isMarathi) "आजचे स्लॉट उपलब्ध • Live" else "Today's Slots Available • Live",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = SevaThemeDark
                                            )
                                            Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFDCFCE7)) {
                                                Text("LIVE", modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF15803D))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(
                                                if (isMarathi) "इलेक्ट्रिशियन उपलब्ध" else "Electrician Available",
                                                if (isMarathi) "प्लंबर ३० मिनिटांत" else "Plumber in 30 mins",
                                                if (isMarathi) "AC तंत्रज्ञ आज" else "AC Technician Today",
                                                if (isMarathi) "डॉक्टर / रक्त तपासणी" else "Clinic / Blood Test"
                                            ).forEach { slot ->
                                                FilterChip(
                                                    selected = selectedLiveSlot == slot,
                                                    onClick = { selectedLiveSlot = slot },
                                                    label = { Text(slot, fontSize = 11.sp) }
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = { showBookingCheckout = true },
                                            modifier = Modifier.fillMaxWidth().height(46.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = SevaThemeColor)
                                        ) {
                                            Text(
                                                text = if (isMarathi) "आता बुक करा (Pay After Service)" else "Book Now (Pay After Service)",
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            // Verified Local Experts or Health Clinics horizontal strip
                            if (filteredExperts.isNotEmpty()) {
                                item(key = "verified_experts_header") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (showHealthMode) {
                                                if (isMarathi) "डॉक्टर, क्लिनिक आणि लॅब" else "Doctors, Clinics & Labs"
                                            } else {
                                                if (isMarathi) "खात्रीशीर स्थानिक कामगार" else "Verified Local Experts"
                                            },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            color = TextPrimary
                                        )
                                        Row(
                                            modifier = Modifier.clickable {
                                                if (showHealthMode) onSuperAppNavigate(Screen.HealthEmergency.route)
                                                else onCategoryClick(120001, "Home Services")
                                            },
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(if (isMarathi) "सर्व पहा" else "See all", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SevaThemeColor)
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = SevaThemeColor, modifier = Modifier.size(14.dp))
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

                            // Spec 3.2: Provider Onboarding Strip
                            item(key = "seva_provider_onboarding") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .clickable { onPostClick() },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, SevaThemeColor.copy(alpha = 0.4f))
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        IllustratedIconBadge(Icons.Default.Handyman, SevaThemeColor, containerSize = 40.dp, iconSize = 20.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isMarathi) "हिंगोलीत सेवा पुरवता? • आजच नोंदणी करा (₹199/महिना)" else "Provide Services in Hingoli? Register (₹199/mo)",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                                color = SevaThemeDark
                                            )
                                            Text(
                                                text = if (isMarathi) "थेट कॉल व बुकिंग मिळवा" else "Get direct customer calls & slot bookings",
                                                fontSize = 11.sp,
                                                color = TextSecondary
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = SevaThemeColor)
                                    }
                                }
                            }
                        } else if (listingType == "business") {
                            // Tab 5 (शोध): Compact Hingoli Map right below Search bar, then Filter Chips immediately below Map
                            item(key = "shodh_hingoli_map") {
                                val mapPins = remember(matchingDirListings) {
                                    matchingDirListings.map { biz ->
                                        HingoliMapPin(
                                            id = biz.listingId,
                                            point = inferListingGeoPoint(biz.title, biz.location),
                                            title = biz.title,
                                            subtitle = biz.location ?: biz.city ?: "Hingoli"
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                    HingoliMapView(
                                        centerPoint = liveUserLocation ?: HINGOLI_CENTER,
                                        liveUserLocation = liveUserLocation,
                                        pins = mapPins,
                                        hasLocationPermission = locationTracker.hasPermission,
                                        accentColor = ShodhThemeColor,
                                        height = 148.dp,
                                        onPinClick = { pin -> onListingClick(pin.id) },
                                        onRequestGpsClick = {
                                            if (!locationTracker.hasPermission) {
                                                locationTracker.requestLocationPermission()
                                            }
                                        }
                                    )
                                }
                            }

                            item(key = "shodh_filters_bar") {
                                val filterOptions = listOf(
                                    "All" to if (isMarathi) "सर्व" else "All",
                                    "Shops" to if (isMarathi) "दुकाने" else "Shops",
                                    "Services" to if (isMarathi) "सेवा" else "Services",
                                    "Hospitals" to if (isMarathi) "हॉस्पिटल" else "Hospitals",
                                    "Hotels" to if (isMarathi) "हॉटेल्स" else "Hotels",
                                    "Schools & Edu" to if (isMarathi) "शाळा व कॉलेज" else "Schools",
                                    "Bulletin" to if (isMarathi) "शहर सूचना" else "City Info"
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    filterOptions.forEach { (key, label) ->
                                        val isAct = if (shodhSection == MiniAppFilters.SHODH_BULLETIN) {
                                            key == "Bulletin"
                                        } else {
                                            directoryTab == key
                                        }
                                        FilterChip(
                                            selected = isAct,
                                            onClick = {
                                                if (key == "Bulletin") {
                                                    shodhSection = MiniAppFilters.SHODH_BULLETIN
                                                    superAppViewModel.loadSuperAppHub()
                                                } else {
                                                    shodhSection = MiniAppFilters.SHODH_DIRECTORY
                                                    directoryTab = key
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = label,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = if (isAct) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ShodhThemeColor,
                                                selectedLabelColor = Color.White,
                                                containerColor = Color.White,
                                                labelColor = TextPrimary
                                            )
                                        )
                                    }
                                }
                            }

                            if (shodhSection == MiniAppFilters.SHODH_DIRECTORY) {
                                val popularDirCats = listOf(
                                    QuickIconCategory(150088, if (isMarathi) "दुकाने व किराणा" else "Retail & Shopping", Icons.Default.Storefront, ShodhThemeColor, "business"),
                                    QuickIconCategory(150086, if (isMarathi) "खाद्य व मिठाई" else "Food & Sweets", Icons.Default.Restaurant, BazaarThemeColor, "business"),
                                    QuickIconCategory(150089, if (isMarathi) "हॉस्पिटल व क्लिनिक" else "Hospitals & Clinics", Icons.Default.LocalHospital, ErrorRed, "business"),
                                    QuickIconCategory(150200, if (isMarathi) "होलसेल व B2B" else "Wholesale & B2B", Icons.Default.Inventory2, ShodhThemeDark, "b2b"),
                                    QuickIconCategory(150093, if (isMarathi) "हॉटेल व प्रवास" else "Hotels & Travel", Icons.Default.Hotel, WarningOrange, "business"),
                                    QuickIconCategory(150091, if (isMarathi) "ऑटो व गॅरेज" else "Auto & Garages", Icons.Default.DirectionsCar, HomeThemeColor, "business")
                                )

                                item(key = "popular_dir_grid") {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        Text(
                                            text = if (isMarathi) "लोकप्रिय व्यवसाय विभाग" else "Popular Business Categories",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = TextPrimary
                                        )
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

                                if (matchingDirListings.isNotEmpty()) {
                                    item(key = "featured_biz_header") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(if (isMarathi) "प्रमुख स्थानिक व्यवसाय" else "Featured Local Businesses", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                            Text(
                                                text = if (isMarathi) "₹199/महिना बूस्ट" else "Boost ₹199/mo",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ShodhThemeColor,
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
                            } else if (shodhSection == MiniAppFilters.SHODH_JOBS) {
                                // Spec 3.5: Local Jobs Portal ("नोकरी व भरती")
                                item(key = "jobs_portal_hdr") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isMarathi) "नोकरी व भरती • हिंगोली" else "Local Jobs & Recruitment",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = ShodhThemeDark
                                        )
                                        TextButton(onClick = { onSuperAppNavigate(Screen.Jobs.route) }) {
                                            Text(if (isMarathi) "सर्व नोकऱ्या →" else "Full Portal →", color = ShodhThemeColor, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                items(matchingJobs, key = { "shodh_job_${it.listingId}" }) { job ->
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        ListingCard(listing = job, onClick = { onListingClick(job.listingId) })
                                    }
                                }
                                item(key = "post_job_btn") {
                                    Button(
                                        onClick = { onSuperAppNavigate(Screen.PostListing.createRoute("jobs")) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ShodhThemeColor)
                                    ) {
                                        Text(if (isMarathi) "+ नोकरी जाहिरात पोस्ट करा" else "+ Post a Job Opening", fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            } else {
                                // Spec 3.5: City Bulletin ("शहर सूचना")
                                item(key = "bulletin_helplines") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(
                                            Triple("Police 100", Icons.Default.LocalPolice, ErrorRed),
                                            Triple("Ambulance 108", Icons.Default.LocalHospital, SuccessGreen),
                                            Triple("Citizen Help", Icons.Default.SupportAgent, ShodhThemeColor)
                                        ).forEach { (label, icon, tint) ->
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable {
                                                        val tel = when {
                                                            label.contains("100") -> "100"
                                                            label.contains("108") -> "108"
                                                            else -> "02456221144"
                                                        }
                                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$tel")))
                                                    },
                                                shape = RoundedCornerShape(12.dp),
                                                color = Color.White,
                                                border = BorderStroke(1.dp, BorderLight)
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }

                                item(key = "bulletin_grievance_btn") {
                                    Button(
                                        onClick = { showComplaintDialog = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ShodhThemeDark)
                                    ) {
                                        Text(
                                            text = if (isMarathi) "नगरपालिका तक्रार नोंदवा (रस्ते / लाईट / स्वच्छता)" else "Register Municipal Complaint",
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                items(matchingNotices, key = { "notice_${it.noticeId}" }) { notice ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, BorderLight)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Surface(shape = RoundedCornerShape(6.dp), color = ShodhThemeColor.copy(alpha = 0.12f)) {
                                                    Text(
                                                        text = notice.category.uppercase(),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ShodhThemeColor
                                                    )
                                                }
                                                Text(notice.badgeText ?: "", fontSize = 10.5.sp, color = WarningOrange, fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = if (isMarathi && !notice.titleMr.isNullOrBlank()) notice.titleMr else notice.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = TextPrimary
                                            )
                                            val descText = notice.body?.takeIf { it.isNotBlank() } ?: notice.subtitle.orEmpty()
                                            if (descText.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(descText, fontSize = 12.sp, color = TextSecondary)
                                            }
                                        }
                                    }
                                }
                            }

                            // Spec 3.5 Free / Paid Business Listing CTA
                            item(key = "list_business_cta") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .clickable { onPostClick() },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFF5F3FF),
                                    border = BorderStroke(1.dp, ShodhThemeColor.copy(alpha = 0.45f))
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        IllustratedIconBadge(Icons.Default.AddBusiness, ShodhThemeColor, containerSize = 40.dp, iconSize = 20.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isMarathi) "मोफत व्यवसाय जोडा / ₹199/महिना बूस्ट" else "Add Business Free / ₹199/mo Top Boost",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                                color = ShodhThemeDark
                                            )
                                            Text(
                                                text = if (isMarathi) "हिंगोलीतील हजारो ग्राहकांपर्यंत पोहोचा" else "Verified badge, WhatsApp chat & rank booster",
                                                fontSize = 11.sp,
                                                color = TextSecondary
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ShodhThemeColor)
                                    }
                                }
                            }
                        }

                        if (isServices || shodhSection == MiniAppFilters.SHODH_DIRECTORY) {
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
                val (mainSvgRes, mainSvgBg) = serviceCategorySvgRes(
                    section.category.name,
                    section.category.categoryId
                )
                ColorfulSvgBadge(
                    iconRes = mainSvgRes,
                    contentDescription = section.category.name,
                    bgColor = mainSvgBg,
                    containerSize = 36.dp,
                    iconSize = 24.dp,
                    cornerRadius = 10.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = section.category.getLocalizedName(isMarathi),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (section.category.listingCount > 0) {
                    Surface(shape = RoundedCornerShape(12.dp), color = SevaThemeColor.copy(alpha = 0.12f)) {
                        Text(
                            text = "${section.category.listingCount}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = SevaThemeDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (section.subcategories.isNotEmpty()) {
                section.subcategories.chunked(4).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { subcategory ->
                            val (subSvgRes, subSvgBg) = serviceCategorySvgRes(
                                name = subcategory.name,
                                id = subcategory.categoryId,
                                fallbackParentName = section.category.name
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(4.dp)
                                    .clickable { onSubcategoryClick(subcategory) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ColorfulSvgBadge(
                                    iconRes = subSvgRes,
                                    contentDescription = subcategory.getLocalizedName(isMarathi),
                                    bgColor = subSvgBg,
                                    containerSize = 48.dp,
                                    iconSize = 30.dp,
                                    cornerRadius = 14.dp
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = subcategory.getLocalizedName(isMarathi),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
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
