package com.hingoli.hub.ui.category

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.ui.text.TextStyle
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
    onBackClick: (() -> Unit)? = null,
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
    var bookingTargetListing by remember { mutableStateOf<Listing?>(null) }
    var showAllServicesSheet by remember { mutableStateOf(false) }
    var showTopBidSortMenu by remember { mutableStateOf(false) }
    var showComplaintDialog by remember { mutableStateOf(false) }
    var selectedExpertFilter by remember { mutableStateOf("Nearby") }
    var sevaQuery by remember { mutableStateOf("") }
    var selectedServiceFilterKey by remember { mutableStateOf<String?>(null) }
    var showHealthMode by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val isScrolledDown by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }
    var directoryTab by remember { mutableStateOf("All") }
    var directoryQuery by remember { mutableStateOf("") }
    var shodhSection by remember { mutableStateOf(MiniAppFilters.SHODH_DIRECTORY) }
    var liveUserLocation by remember { mutableStateOf<HingoliGeoPoint?>(null) }

    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isAdminMode by settingsManager?.isAdminModeFlow?.collectAsState(initial = false)
        ?: remember { mutableStateOf(false) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                if (listingType == "services") sevaQuery = spoken else directoryQuery = spoken
            }
        }
    }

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
                if (showHealthMode) {
                    selectedServiceFilterKey = null
                    superAppViewModel.loadHealthListings()
                }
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
            onCitySelected = { city ->
                cityViewModel.selectCity(city)
                showCityPicker = false
            },
            isMarathi = isMarathi,
            viewModel = cityViewModel
        )
    }

    if (showBookingCheckout || bookingTargetListing != null) {
        QuickServiceBookingSheet(
            listing = bookingTargetListing,
            isMarathi = isMarathi,
            onDismiss = {
                showBookingCheckout = false
                bookingTargetListing = null
            },
            onConfirm = { selectedItems, dateStr, slotStr, total, notes ->
                val target = bookingTargetListing
                superAppViewModel.createBooking(
                    listingId = target?.listingId,
                    listingTitle = target?.title ?: if (showHealthMode) "Clinic / Lab Visit Booking" else "Home Service Booking",
                    bookingType = if (showHealthMode) "health" else "service",
                    selectedItems = selectedItems,
                    scheduledDate = dateStr,
                    timeSlot = slotStr,
                    estimatedAmount = total,
                    notes = notes
                )
                showBookingCheckout = false
                bookingTargetListing = null
            }
        )
    }

    if (showAllServicesSheet) {
        AllServicesCatalogSheet(
            sections = uiState.categorySections,
            isMarathi = isMarathi,
            onDismiss = { showAllServicesSheet = false },
            onSelectPopularTile = { tile ->
                showAllServicesSheet = false
                onCategoryClick(tile.routeId, if (isMarathi) tile.titleMr else tile.titleEn)
            },
            onSelectDbCategory = { cat ->
                showAllServicesSheet = false
                onCategoryClick(cat.categoryId, cat.getLocalizedName(isMarathi))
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
            if (isServices) {
                // Clean White + Emerald Teal Quick Header matching Service Mockup
                Surface(
                    color = Color.White,
                    shadowElevation = if (isScrolledDown) 3.dp else 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        AnimatedVisibility(
                            visible = !isScrolledDown,
                            enter = expandVertically(),
                            exit = shrinkVertically()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showCityPicker = true },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (onBackClick != null) {
                                        IconButton(onClick = onBackClick, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(SevaEmeraldSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = SevaEmerald,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "$cityDisplayName, MH",
                                                color = TextPrimary,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Select City",
                                                tint = TextPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = if (isMarathi) "गांधी चौक, $cityDisplayName • सेवा" else "Gandhi Chowk, $cityDisplayName • Services",
                                            color = TextSecondary,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(SevaEmeraldSoft)
                                        .clickable { onSuperAppNavigate(Screen.ChatList.route) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Chat,
                                        contentDescription = "Messages",
                                        tint = SevaEmeraldDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Emerald-Teal Bordered Pill Search Bar
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = Color.White,
                            border = BorderStroke(1.2.dp, SevaEmerald)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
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
                                    if (sevaQuery.isEmpty()) {
                                        Text(
                                            text = if (isMarathi) "प्लंबर, इलेक्ट्रिशियन, डॉक्टर किंवा सेवा शोधा..." else "Search plumber, electrician, doctor or lab...",
                                            color = TextSecondary,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = sevaQuery,
                                        onValueChange = { sevaQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = TextPrimary, fontSize = 13.5.sp),
                                        cursorBrush = SolidColor(SevaEmerald),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (sevaQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { sevaQuery = "" },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isMarathi) "mr-IN" else "en-IN")
                                            }
                                            runCatching { voiceSearchLauncher.launch(intent) }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Mic, contentDescription = "Voice Search", tint = SevaEmerald, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(themeDark, themeAccent)))
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    AnimatedVisibility(
                        visible = !isScrolledDown,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (onBackClick != null) {
                                    IconButton(onClick = onBackClick, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                                    }
                                }
                                HingoliConnectLogoMark(size = 28.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = when (listingType) {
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
                                        text = if (isMarathi) "हिंगोली नकाशा, व्यवसाय व शहर माहिती" else "Hingoli Map, Directory & Info",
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
                    }

                    val activeQuery = directoryQuery
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White
                    ) {
                        TextField(
                            value = activeQuery,
                            onValueChange = { directoryQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    text = if (isMarathi) "हिंगोलीत व्यवसाय, दुकान किंवा सेवा शोधा..." else "Search businesses, shops or services in Hingoli...",
                                    fontSize = 12.5.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = themeAccent) },
                            trailingIcon = {
                                if (activeQuery.isNotEmpty()) {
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
        containerColor = if (isServices) SevaCanvas else CanvasLight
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
                    val filteredExperts = remember(baseExperts, selectedServiceFilterKey, selectedExpertFilter, sevaQuery, liveUserLocation) {
                        val kws = if (selectedServiceFilterKey.isNullOrBlank()) {
                            emptyList()
                        } else {
                            SERVICE_POPULAR_TILES.firstOrNull { it.filterKey == selectedServiceFilterKey }?.keywords.orEmpty()
                        }
                        val origin = liveUserLocation ?: HingoliGeoPoint(19.7174, 77.1494, "Hingoli", "हिंगोली")
                        val filtered = baseExperts.filter { item ->
                            val prof = inferServiceProfession(item)
                            val catOk = kws.isEmpty() || run {
                                val hay = "${item.title} ${item.categoryName ?: ""} ${item.subcategoryName ?: ""} $prof ${item.description ?: ""}".lowercase()
                                kws.any { hay.contains(it) }
                            }
                            val filterOk = when (selectedExpertFilter) {
                                "Verified" -> item.isVerified
                                "Top Rated" -> item.avgRating >= 4.0
                                else -> true
                            }
                            val qOk = sevaQuery.isBlank() ||
                                item.title.contains(sevaQuery, true) ||
                                prof.contains(sevaQuery, true) ||
                                (item.categoryName ?: "").contains(sevaQuery, true)
                            catOk && filterOk && qOk
                        }
                        when (selectedExpertFilter) {
                            "Nearby" -> filtered.sortedWith(
                                compareByDescending<Listing> { it.bidAmount > 0 || it.isFeatured }
                                    .thenBy {
                                        val pt = if (it.latitude != null && it.longitude != null && it.latitude != 0.0) {
                                            HingoliGeoPoint(it.latitude, it.longitude, it.location ?: "Hingoli")
                                        } else {
                                            inferListingGeoPoint(it.title, it.location)
                                        }
                                        calculateDistanceKm(origin, pt)
                                    }
                            )
                            "Top Rated" -> filtered.sortedByDescending { it.avgRating }
                            else -> filtered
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

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (isServices) SevaCanvas else CanvasLight)
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                        superState.statusMessage?.let { msg ->
                            item(key = "status_msg") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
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

                        if (listingType == "services") {
                            if (sevaQuery.isNotBlank()) {
                                item(key = "seva_search_header") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isMarathi) "शोध परिणाम (${filteredExperts.size})" else "Search Results (${filteredExperts.size})",
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = if (isMarathi) "साफ करा ×" else "Clear ×",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SevaEmerald,
                                            modifier = Modifier.clickable { sevaQuery = "" }
                                        )
                                    }
                                }
                                if (filteredExperts.isEmpty()) {
                                    item(key = "seva_search_empty") {
                                        EmptyView(
                                            message = if (isMarathi) "या शोधाशी जुळणारी सेवा आढळली नाही" else "No matching services found",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(28.dp)
                                        )
                                    }
                                } else {
                                    items(
                                        count = filteredExperts.size,
                                        key = { idx -> "svc_search_${filteredExperts[idx].listingId}" }
                                    ) { index ->
                                        val listing = filteredExperts[index]
                                        val dialPhone = listing.user?.phone?.filter { it.isDigit() }?.takeLast(10)
                                        Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                                            ServiceTopBidCard(
                                                listing = listing,
                                                rankIndex = index + 1,
                                                isMarathi = isMarathi,
                                                userLocation = liveUserLocation,
                                                onCardClick = { onListingClick(listing.listingId) },
                                                onCallClick = {
                                                    if (!dialPhone.isNullOrBlank()) {
                                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialPhone")))
                                                    } else {
                                                        onListingClick(listing.listingId)
                                                    }
                                                },
                                                onBookClick = {
                                                    superAppViewModel.startProviderChat(
                                                        ownerUserId = listing.user?.userId ?: 0L,
                                                        listingId = listing.listingId,
                                                        providerTitle = listing.title,
                                                        listingImage = listing.mainImageUrl
                                                    ) { convId, chatTitle ->
                                                        onSuperAppNavigate(
                                                            Screen.Conversation.createRoute(
                                                                conversationId = convId,
                                                                listingTitle = chatTitle,
                                                                prefillMessage = "I want your service"
                                                            )
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            } else {
                                SERVICE_CATEGORY_GROUPS.forEach { group ->
                                    item(key = "seva_group_${group.key}") {
                                        val activeCardInGroup = remember(selectedServiceFilterKey, group) {
                                            group.cards.firstOrNull { it.filterKey == selectedServiceFilterKey }
                                        }
                                        val groupTitle = if (isMarathi) group.titleMr else group.titleEn
                                        val cardRows = remember(group) { group.cards.chunked(4) }

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = groupTitle,
                                                    fontSize = 15.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = TextPrimary
                                                )
                                                if (activeCardInGroup != null) {
                                                    Surface(
                                                        modifier = Modifier.clickable { selectedServiceFilterKey = null },
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = SevaEmerald.copy(alpha = 0.12f),
                                                        border = BorderStroke(1.dp, SevaEmerald.copy(alpha = 0.35f))
                                                    ) {
                                                        Text(
                                                            text = if (isMarathi) "बंद करा ×" else "Hide ×",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = SevaEmeraldDark,
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                cardRows.forEach { rowTiles ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        rowTiles.forEach { tile ->
                                                            val label = if (isMarathi) tile.titleMr else tile.titleEn
                                                            val selected = selectedServiceFilterKey == tile.filterKey
                                                            PopularServicePhotoCard(
                                                                title = label,
                                                                photoRes = tile.photoRes,
                                                                imageUrl = tile.imageUrl,
                                                                fallbackIconRes = tile.iconRes,
                                                                isSelected = selected,
                                                                onClick = {
                                                                    selectedServiceFilterKey = if (selected) null else tile.filterKey
                                                                },
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                        repeat(4 - rowTiles.size) {
                                                            Spacer(modifier = Modifier.weight(1f))
                                                        }
                                                    }
                                                }
                                            }

                                            // Inline downside expansion of available listings ONLY when a card in this group is tapped
                                            AnimatedVisibility(
                                                visible = activeCardInGroup != null,
                                                enter = expandVertically() + fadeIn(),
                                                exit = shrinkVertically() + fadeOut()
                                            ) {
                                                val cardLabel = activeCardInGroup?.let {
                                                    if (isMarathi) it.titleMr else it.titleEn
                                                }.orEmpty()
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = SevaEmeraldSoft,
                                                    border = BorderStroke(1.dp, SevaEmerald.copy(alpha = 0.28f))
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = if (isMarathi) "$cardLabel • उपलब्ध सेवा" else "$cardLabel • Available Pros",
                                                                    fontSize = 13.5.sp,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = SevaEmeraldDark
                                                                )
                                                                Text(
                                                                    text = if (isMarathi) "${filteredExperts.size} सेवा पुरवठादार सापडले" else "${filteredExperts.size} providers found",
                                                                    fontSize = 11.sp,
                                                                    color = TextSecondary,
                                                                    fontWeight = FontWeight.Medium
                                                                )
                                                            }
                                                            Box {
                                                                Surface(
                                                                    modifier = Modifier.clickable { showTopBidSortMenu = true },
                                                                    shape = RoundedCornerShape(8.dp),
                                                                    color = Color.White,
                                                                    border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                                        verticalAlignment = Alignment.CenterVertically
                                                                    ) {
                                                                        Text(
                                                                            text = when (selectedExpertFilter) {
                                                                                "Nearby" -> if (isMarathi) "नजीकचे" else "Nearby"
                                                                                "Verified" -> if (isMarathi) "सत्यापित" else "Verified"
                                                                                "Top Rated" -> if (isMarathi) "टॉप रेटेड" else "Top Rated"
                                                                                else -> if (isMarathi) "सर्व" else "All"
                                                                            },
                                                                            fontSize = 11.sp,
                                                                            fontWeight = FontWeight.SemiBold,
                                                                            color = TextPrimary
                                                                        )
                                                                        Icon(
                                                                            imageVector = Icons.Default.ArrowDropDown,
                                                                            contentDescription = "Sort",
                                                                            tint = TextPrimary,
                                                                            modifier = Modifier.size(15.dp)
                                                                        )
                                                                    }
                                                                }
                                                                DropdownMenu(
                                                                    expanded = showTopBidSortMenu,
                                                                    onDismissRequest = { showTopBidSortMenu = false },
                                                                    modifier = Modifier.background(Color.White)
                                                                ) {
                                                                    listOf(
                                                                        "Nearby" to (if (isMarathi) "नजीकचे" else "Nearby"),
                                                                        "All" to (if (isMarathi) "सर्व सेवा" else "All Services"),
                                                                        "Verified" to (if (isMarathi) "फक्त सत्यापित" else "Verified Only"),
                                                                        "Top Rated" to (if (isMarathi) "टॉप रेटेड" else "Top Rated")
                                                                    ).forEach { (key, label) ->
                                                                        DropdownMenuItem(
                                                                            text = {
                                                                                Text(
                                                                                    label,
                                                                                    fontWeight = if (selectedExpertFilter == key) FontWeight.Bold else FontWeight.Normal,
                                                                                    color = if (selectedExpertFilter == key) SevaEmeraldDark else TextPrimary
                                                                                )
                                                                            },
                                                                            onClick = {
                                                                                selectedExpertFilter = key
                                                                                showTopBidSortMenu = false
                                                                            }
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }

                                                        if (filteredExperts.isEmpty()) {
                                                            Surface(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                shape = RoundedCornerShape(12.dp),
                                                                color = Color.White
                                                            ) {
                                                                Text(
                                                                    text = if (isMarathi) "या श्रेणीत सध्या कोणतेही लिस्टिंग उपलब्ध नाही. लवकरच जोडले जातील." else "No active listings in this category yet.",
                                                                    fontSize = 12.sp,
                                                                    color = TextSecondary,
                                                                    modifier = Modifier.padding(14.dp)
                                                                )
                                                            }
                                                        } else {
                                                            filteredExperts.forEachIndexed { idx, listing ->
                                                                val dialPhone = listing.user?.phone?.filter { it.isDigit() }?.takeLast(10)
                                                                ServiceTopBidCard(
                                                                    listing = listing,
                                                                    rankIndex = idx + 1,
                                                                    isMarathi = isMarathi,
                                                                    userLocation = liveUserLocation,
                                                                    onCardClick = { onListingClick(listing.listingId) },
                                                                    onCallClick = {
                                                                        if (!dialPhone.isNullOrBlank()) {
                                                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialPhone")))
                                                                        } else {
                                                                            onListingClick(listing.listingId)
                                                                        }
                                                                    },
                                                                    onBookClick = {
                                                                        superAppViewModel.startProviderChat(
                                                                            ownerUserId = listing.user?.userId ?: 0L,
                                                                            listingId = listing.listingId,
                                                                            providerTitle = listing.title,
                                                                            listingImage = listing.mainImageUrl
                                                                        ) { convId, chatTitle ->
                                                                            onSuperAppNavigate(
                                                                                Screen.Conversation.createRoute(
                                                                                    conversationId = convId,
                                                                                    listingTitle = chatTitle,
                                                                                    prefillMessage = "I want your service"
                                                                                )
                                                                            )
                                                                        }
                                                                    }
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

                            // Provider Onboarding Strip - ONLY shown in Admin Mode
                            if (isAdminMode) {
                                item(key = "seva_provider_onboarding") {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp)
                                            .clickable { onPostClick() },
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, SevaEmerald.copy(alpha = 0.4f))
                                    ) {
                                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                            IllustratedIconBadge(Icons.Default.Handyman, SevaEmerald, containerSize = 40.dp, iconSize = 20.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isMarathi) "नवीन सेवा जोडा (Admin)" else "Add New Service (Admin)",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp,
                                                    color = SevaEmeraldDark
                                                )
                                                Text(
                                                    text = if (isMarathi) "थेट कॉल व बुकिंग मिळवा" else "Manage customer calls & slot bookings",
                                                    fontSize = 11.sp,
                                                    color = TextSecondary
                                                )
                                            }
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = SevaEmerald)
                                        }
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

                        if (shodhSection == MiniAppFilters.SHODH_DIRECTORY && !isServices) {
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
