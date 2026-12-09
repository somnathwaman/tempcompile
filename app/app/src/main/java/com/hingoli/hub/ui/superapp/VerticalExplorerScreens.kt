package com.hingoli.hub.ui.superapp

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.R
import com.hingoli.hub.data.model.Listing
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.*
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.theme.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearMeScreen(
    onBackClick: () -> Unit,
    onListingClick: (Long) -> Unit,
    viewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var filter by remember { mutableStateOf("all") }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(filter) {
        viewModel.loadNearby(filter)
    }

    val filteredList = remember(uiState.nearbyListings, search) {
        if (search.isBlank()) uiState.nearbyListings
        else uiState.nearbyListings.filter {
            it.title.contains(search, true) || (it.location ?: "").contains(search, true) || (it.categoryName ?: "").contains(search, true)
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PrimaryDark)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column {
                        Text("Hingoli Connect | Near Me", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Gandhi Chowk • Live Hyperlocal Radar", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = Color.White) {
                    TextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Find shops, ATMs, mechanics, or doctors near me...", fontSize = 12.5.sp, color = TextSecondary) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Primary) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Mockup 4 Phone 1: Interactive Hingoli City Map Preview Canvas
            item(key = "nearme_map_canvas") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                                .background(Color(0xFFEAF2F8))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                // Stylized Hingoli road grid: Station Rd, Akola Rd, Nanded Rd
                                val roadColor = Color.White
                                drawLine(roadColor, Offset(0f, h * 0.48f), Offset(w, h * 0.45f), strokeWidth = 14f)
                                drawLine(roadColor, Offset(w * 0.46f, 0f), Offset(w * 0.52f, h), strokeWidth = 14f)
                                drawLine(roadColor, Offset(w * 0.15f, h), Offset(w * 0.85f, h * 0.15f), strokeWidth = 10f)
                                drawCircle(Primary.copy(alpha = 0.12f), radius = 110f, center = Offset(w * 0.5f, h * 0.48f))
                                drawCircle(Primary.copy(alpha = 0.35f), radius = 110f, center = Offset(w * 0.5f, h * 0.48f), style = Stroke(width = 3f))
                            }
                            // Landmark Pins matching Mockup 4 Phone 1
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .clickable { filter = "all" },
                                shape = RoundedCornerShape(10.dp),
                                color = PrimaryDark
                            ) {
                                Text("📍 Gandhi Chowk", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(14.dp)
                                    .clickable { filter = "all" },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White
                            ) {
                                Text("🛍️ Shopping", modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(14.dp)
                                    .clickable { filter = "services" },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White
                            ) {
                                Text("🔧 Mechanics", modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp)
                                    .clickable { filter = "food" },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White
                            ) {
                                Text("🍽️ Food", modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(14.dp)
                                    .clickable { filter = "health" },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White
                            ) {
                                Text("🏥 Medical", modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, tint = Primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Your Location: Gandhi Chowk, Hingoli", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryDark)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "all" to "All",
                        "verified" to "Verified",
                        "top_rated" to "Top Rated 4.0+",
                        "services" to "Services",
                        "food" to "Food",
                        "health" to "Doctors",
                        "b2b" to "Wholesale"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label, fontSize = 11.5.sp) }
                        )
                    }
                }
            }

            items(filteredList, key = { it.listingId }) { item ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onListingClick(item.listingId) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        SmoothThumbImage(
                            url = item.mainImageUrl,
                            contentDescription = item.title,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            targetWidthPx = 180,
                            targetHeightPx = 180
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("#${item.rankPosition} ${item.title}", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (item.isVerified) Icon(Icons.Default.Verified, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(16.dp))
                            }
                            Text("${item.location ?: "Hingoli"} • ${item.distanceKm} km away", fontSize = 12.sp, color = Primary, fontWeight = FontWeight.Medium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("★ ${item.avgRating}", fontSize = 11.sp, color = TextSecondary)
                                Text("•", color = TextSecondary, fontSize = 11.sp)
                                Text("Open", fontSize = 11.sp, color = SuccessGreen, fontWeight = FontWeight.Bold)
                                Text("•", color = TextSecondary, fontSize = 11.sp)
                                Text("Navigate", fontSize = 11.sp, color = Color(0xFFEA580C), fontWeight = FontWeight.Bold, modifier = Modifier.clickable {
                                    val q = Uri.encode("${item.latitude},${item.longitude}(${item.title})")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${item.latitude},${item.longitude}?q=$q")))
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDeliveryScreen(
    onBackClick: () -> Unit,
    onListingClick: (Long) -> Unit,
    viewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    var query by remember { mutableStateOf("") }
    var filterTag by remember { mutableStateOf("All") }

    LaunchedEffect(Unit) {
        viewModel.loadFoodListings()
    }

    val filtered = remember(uiState.foodListings, query, filterTag) {
        uiState.foodListings.filter { l ->
            val qOk = query.isBlank() || l.title.contains(query, ignoreCase = true) || (l.description ?: "").contains(query, ignoreCase = true)
            val tOk = filterTag == "All" || l.title.contains(filterTag, ignoreCase = true) || (l.description ?: "").contains(filterTag, ignoreCase = true)
            qOk && tOk
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PrimaryDark)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text("Hingoli Connect | Food & Dining 🍽️", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = Color.White) {
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search dishes, restaurants, dhabas...", fontSize = 13.sp, color = TextSecondary) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Primary) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFF7ED),
                    border = BorderStroke(1.dp, Color(0xFFFED7AA)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        IllustratedIconBadge(Icons.Default.Restaurant, Color(0xFFEA580C), containerSize = 46.dp, iconSize = 24.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Hingoli's Favorite Food & Hotels", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF9A3412))
                            Text("Verified Local Restaurants, Dhabas & Sweets", fontSize = 11.sp, color = Color(0xFFC2410C))
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Categories", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                    listOf("All", "Thali", "Misal", "Biryani", "Dhaba", "Sweet").chunked(3).forEach { rowTags ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowTags.forEach { tag ->
                                FilterChip(
                                    selected = filterTag == tag,
                                    onClick = { filterTag = tag },
                                    label = { Text(tag, fontSize = 11.sp, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
            items(filtered, key = { it.listingId }) { listing ->
                ListingCard(listing = listing, onClick = { onListingClick(listing.listingId) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthEmergencyScreen(
    onBackClick: () -> Unit,
    onListingClick: (Long) -> Unit,
    viewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var bookingDoctor by remember { mutableStateOf<Listing?>(null) }
    var search by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("All") }

    LaunchedEffect(Unit) {
        viewModel.loadHealthListings()
    }

    val filtered = remember(uiState.healthListings, search, specialty) {
        uiState.healthListings.filter { l ->
            val qOk = search.isBlank() || l.title.contains(search, true) || (l.description ?: "").contains(search, true)
            val sOk = specialty == "All" || l.title.contains(specialty, true) || (l.description ?: "").contains(specialty, true)
            qOk && sOk
        }
    }

    bookingDoctor?.let { doc ->
        var slot by remember { mutableStateOf("05:00 PM - 07:00 PM") }
        var patientNote by remember { mutableStateOf("OPD Clinic Visit") }
        AlertDialog(
            onDismissRequest = { bookingDoctor = null },
            title = { Text("Book Clinic Visit • ${doc.title}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pay at Clinic / After Consultation", color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = patientNote, onValueChange = { patientNote = it }, label = { Text("Patient Symptoms / Notes") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = slot, onValueChange = { slot = it }, label = { Text("Time Slot") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createBooking(
                            listingId = doc.listingId,
                            listingTitle = doc.title,
                            bookingType = "doctor",
                            selectedItems = patientNote,
                            scheduledDate = "Today",
                            timeSlot = slot
                        )
                        bookingDoctor = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                ) { Text("Confirm Visit") }
            },
            dismissButton = { TextButton(onClick = { bookingDoctor = null }) { Text("Cancel") } }
        )
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PrimaryDark)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text("Hingoli Connect | Health & Emergency 🏥", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = Color.White) {
                    TextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search doctors, hospitals, labs...", fontSize = 13.sp, color = TextSecondary) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Primary) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Mockup 4 Phone 3: 3-Tile Emergency Strip
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    EmergencyQuickTile("Ambulance", "24x7 • 108", Icons.Default.LocalHospital, ErrorRed, Modifier.weight(1f)) {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:108")))
                    }
                    EmergencyQuickTile("Blood Bank", "Helpline • 104", Icons.Default.Bloodtype, Color(0xFFDC2626), Modifier.weight(1f)) {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:104")))
                    }
                    EmergencyQuickTile("Civil Hospital", "Hingoli OPD", Icons.Default.MedicalServices, Primary, Modifier.weight(1f)) {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:02456221008")))
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Specialties & Labs", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                    listOf("All", "Physician", "Child", "Dental", "Lab", "Medical").chunked(3).forEach { rowSpecs ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowSpecs.forEach { spec ->
                                FilterChip(
                                    selected = specialty == spec,
                                    onClick = { specialty = spec },
                                    label = { Text(spec, fontSize = 11.sp, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            uiState.statusMessage?.let { msg ->
                item {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFECFDF5), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(10.dp), color = Color(0xFF065F46), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            items(filtered, key = { it.listingId }) { listing ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ListingCard(listing = listing, onClick = { onListingClick(listing.listingId) })
                    Button(
                        onClick = { bookingDoctor = listing },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                    ) {
                        Text("Book Clinic Visit / Lab Slot", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmergencyQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = TextPrimary, maxLines = 1)
            Text(subtitle, fontSize = 9.5.sp, color = tint, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityTransportScreen(
    onBackClick: (() -> Unit)? = null,
    onMenuClick: (() -> Unit)? = null,
    viewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uiState by viewModel.uiState.collectAsState()
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = com.hingoli.hub.data.settings.AppLanguage.MARATHI)
        ?: remember { mutableStateOf(com.hingoli.hub.data.settings.AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == com.hingoli.hub.data.settings.AppLanguage.MARATHI

    var pickupPoint by remember { mutableStateOf(HINGOLI_LANDMARKS[0]) }
    var dropPoint by remember { mutableStateOf<HingoliGeoPoint?>(null) }
    var routePoints by remember { mutableStateOf<List<HingoliGeoPoint>>(emptyList()) }
    var routeDistanceKm by remember { mutableStateOf<Double?>(null) }
    var routeDurationMins by remember { mutableStateOf<Int?>(null) }
    var pickupText by remember { mutableStateOf("") }
    var dropText by remember { mutableStateOf("") }
    var activeField by remember { mutableStateOf("pickup") }
    var isEditingSearch by remember { mutableStateOf(false) }
    var searchSuggestions by remember { mutableStateOf<List<HingoliGeoPoint>>(emptyList()) }
    var selectedVehicleKey by remember { mutableStateOf("Auto") }
    var liveGpsPoint by remember { mutableStateOf<HingoliGeoPoint?>(null) }
    var hasAutoSnappedGps by remember { mutableStateOf(false) }
    var pendingGpsSnap by remember { mutableStateOf(false) }
    var temporaryFocusPickup by remember { mutableStateOf(false) }
    var gpsFocusNonce by remember { mutableIntStateOf(0) }
    var validationTip by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()

    val locationTracker = rememberHingoliLocationTracker(autoStartIfGranted = true) { gpsPt ->
        liveGpsPoint = gpsPt
        if (!hasAutoSnappedGps || pendingGpsSnap) {
            val isManualSnap = pendingGpsSnap
            hasAutoSnappedGps = true
            pendingGpsSnap = false
            coroutineScope.launch {
                val resolved = resolvePlaceName(context, gpsPt.lat, gpsPt.lng, isMarathi)
                pickupPoint = resolved
                pickupText = if (isMarathi) resolved.labelMr else resolved.label
                if (isManualSnap) {
                    temporaryFocusPickup = true
                    gpsFocusNonce++
                }
            }
        }
    }

    LaunchedEffect(pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng) {
        val dpPt = dropPoint
        if (dpPt == null) {
            routePoints = emptyList()
            routeDistanceKm = null
            routeDurationMins = null
        } else {
            val res = fetchRoadRoute(pickupPoint, dpPt)
            routePoints = res.points
            routeDistanceKm = res.distanceKm
            routeDurationMins = res.durationMins
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadBookings("transport")
        if (!locationTracker.hasPermission) {
            locationTracker.requestLocationPermission()
        }
        pickupText = if (isMarathi) pickupPoint.labelMr else pickupPoint.label
    }

    val activeSearchQuery = if (activeField == "pickup") pickupText else dropText
    LaunchedEffect(activeSearchQuery, isEditingSearch, activeField) {
        if (!isEditingSearch) {
            searchSuggestions = emptyList()
        } else if (activeSearchQuery.isBlank()) {
            searchSuggestions = HINGOLI_LANDMARKS
        } else {
            delay(180)
            searchSuggestions = searchHingoliPlaces(context, activeSearchQuery)
        }
    }

    val distanceKm = remember(pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, routeDistanceKm) {
        val dpPt = dropPoint ?: return@remember 0.0
        routeDistanceKm ?: calculateDistanceKm(pickupPoint, dpPt)
    }
    val etaMins = remember(distanceKm, routeDurationMins) {
        if (distanceKm <= 0.0) 0 else routeDurationMins ?: kotlin.math.round(distanceKm * 3.4).toInt().coerceIn(4, 45)
    }
    val autoFare = remember(distanceKm) { if (distanceKm <= 0.0) 30.0 else calculateAutoFare(distanceKm) }
    val cabFare = remember(distanceKm) { if (distanceKm <= 0.0) 99.0 else calculateCabFare(distanceKm) }
    val parcelFare = remember(distanceKm) { if (distanceKm <= 0.0) 45.0 else calculateParcelFare(distanceKm) }

    val selectedFare = when (selectedVehicleKey) {
        "Cab" -> cabFare
        "Parcel" -> parcelFare
        else -> autoFare
    }
    val selectedVehicleLabel = when (selectedVehicleKey) {
        "Cab" -> if (isMarathi) "कार / कॅब" else "Cab"
        "Parcel" -> if (isMarathi) "पार्सल / टेम्पो" else "Parcel"
        else -> if (isMarathi) "ऑटो" else "Auto"
    }

    val vehicles = listOf(
        Triple("Auto", if (isMarathi) "ऑटो" else "Auto", R.drawable.ic_rapido_auto) to Pair(autoFare, Color(0xFFFEF9C3)),
        Triple("Cab", if (isMarathi) "कॅब / कार" else "Cab", R.drawable.ic_rapido_cab) to Pair(cabFare, Color(0xFFE0E7FF)),
        Triple("Parcel", if (isMarathi) "पार्सल / टेम्पो" else "Parcel", R.drawable.ic_rapido_parcel) to Pair(parcelFare, Color(0xFFFFEDD5))
    )

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(PravasThemeDark, PravasThemeColor)))
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBackClick != null) {
                        IconButton(onClick = onBackClick, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Image(
                        painter = painterResource(id = R.drawable.ic_rapido_auto),
                        contentDescription = "Auto",
                        modifier = Modifier.size(30.dp),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isMarathi) "हिंगोली ऑटो" else "Hingoli Auto",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                }
            }
        },
        containerColor = CanvasLight
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            (uiState.statusMessage ?: validationTip)?.let { msg ->
                item {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFECFDF5), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(10.dp), color = Color(0xFF065F46), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }

            // COMPACT TOP: Pickup & Drop Inputs (No Labels, Minimal Padding, Exact Below Dropdown)
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, PravasThemeColor.copy(alpha = 0.22f))
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LocationDropdownField(
                            value = pickupText,
                            onValueChange = {
                                hasAutoSnappedGps = true
                                activeField = "pickup"
                                isEditingSearch = true
                                pickupText = it
                            },
                            placeholder = if (isMarathi) "पिकअप ठिकाण..." else "Pickup location",
                            leadingIcon = Icons.Default.MyLocation,
                            leadingTint = SuccessGreen,
                            isActive = activeField == "pickup",
                            onFocused = {
                                activeField = "pickup"
                            },
                            onClear = {
                                hasAutoSnappedGps = true
                                pickupText = ""
                                activeField = "pickup"
                                isEditingSearch = true
                            },
                            onGpsClick = {
                                if (!locationTracker.hasPermission) {
                                    pendingGpsSnap = true
                                    locationTracker.requestLocationPermission()
                                } else {
                                    locationTracker.detectNow { freshGps ->
                                        val gps = freshGps ?: liveGpsPoint
                                        if (gps != null) {
                                            coroutineScope.launch {
                                                val resolved = resolvePlaceName(context, gps.lat, gps.lng, isMarathi)
                                                pickupPoint = resolved
                                                pickupText = if (isMarathi) resolved.labelMr else resolved.label
                                                activeField = "pickup"
                                                hasAutoSnappedGps = true
                                                temporaryFocusPickup = true
                                                gpsFocusNonce++
                                                validationTip = null
                                                isEditingSearch = false
                                                focusManager.clearFocus()
                                            }
                                        }
                                    }
                                }
                            },
                            hasLocationPermission = locationTracker.hasPermission,
                            suggestions = searchSuggestions,
                            isExpanded = isEditingSearch && activeField == "pickup",
                            onDismiss = { isEditingSearch = false },
                            onSelectSuggestion = { spot ->
                                val title = if (isMarathi) spot.labelMr else spot.label
                                hasAutoSnappedGps = true
                                pickupPoint = spot
                                pickupText = title
                                validationTip = null
                                isEditingSearch = false
                                searchSuggestions = emptyList()
                                focusManager.clearFocus()
                            },
                            isMarathi = isMarathi
                        )

                        LocationDropdownField(
                            value = dropText,
                            onValueChange = {
                                activeField = "drop"
                                temporaryFocusPickup = false
                                isEditingSearch = true
                                dropText = it
                            },
                            placeholder = if (isMarathi) "कोठे जायचे आहे?" else "Drop location",
                            leadingIcon = Icons.Default.LocationOn,
                            leadingTint = ErrorRed,
                            isActive = activeField == "drop",
                            onFocused = {
                                activeField = "drop"
                                temporaryFocusPickup = false
                                isEditingSearch = true
                            },
                            onClear = {
                                dropText = ""
                                dropPoint = null
                                routePoints = emptyList()
                                routeDistanceKm = null
                                routeDurationMins = null
                                temporaryFocusPickup = false
                                activeField = "drop"
                                isEditingSearch = true
                            },
                            suggestions = searchSuggestions,
                            isExpanded = isEditingSearch && activeField == "drop",
                            onDismiss = { isEditingSearch = false },
                            onSelectSuggestion = { spot ->
                                val title = if (isMarathi) spot.labelMr else spot.label
                                dropPoint = spot
                                dropText = title
                                temporaryFocusPickup = false
                                validationTip = null
                                isEditingSearch = false
                                searchSuggestions = emptyList()
                                focusManager.clearFocus()
                            },
                            isMarathi = isMarathi
                        )
                    }
                }
            }

            // EXACTLY BELOW: Satellite Google Map (Road Route & Auto-Fit Bounds)
            item {
                HingoliMapView(
                    centerPoint = if (temporaryFocusPickup) pickupPoint else if (activeField == "drop" && dropPoint != null) dropPoint!! else pickupPoint,
                    pickupPoint = pickupPoint,
                    dropPoint = dropPoint,
                    routePoints = routePoints,
                    temporaryFocusPickup = temporaryFocusPickup,
                    focusTrigger = gpsFocusNonce,
                    liveUserLocation = liveGpsPoint,
                    hasLocationPermission = locationTracker.hasPermission,
                    accentColor = PravasThemeColor,
                    height = 240.dp,
                    mapTypeSatellite = true,
                    enableCenterPinSelection = (dropPoint == null),
                    pickModeHint = null,
                    onCenterPinSettled = { centerGeo ->
                        coroutineScope.launch {
                            val resolved = resolvePlaceName(context, centerGeo.lat, centerGeo.lng, isMarathi)
                            if (activeField == "pickup") {
                                hasAutoSnappedGps = true
                                pickupPoint = resolved
                                pickupText = if (isMarathi) resolved.labelMr else resolved.label
                            } else {
                                dropPoint = resolved
                                dropText = if (isMarathi) resolved.labelMr else resolved.label
                                temporaryFocusPickup = false
                            }
                            validationTip = null
                            isEditingSearch = false
                        }
                    },
                    onMapCoordinateTap = { tapped ->
                        coroutineScope.launch {
                            val resolved = resolvePlaceName(context, tapped.lat, tapped.lng, isMarathi)
                            if (activeField == "pickup") {
                                hasAutoSnappedGps = true
                                pickupPoint = resolved
                                pickupText = if (isMarathi) resolved.labelMr else resolved.label
                            } else {
                                dropPoint = resolved
                                dropText = if (isMarathi) resolved.labelMr else resolved.label
                                temporaryFocusPickup = false
                            }
                            validationTip = null
                            isEditingSearch = false
                        }
                    },
                    onRequestGpsClick = null
                )
            }

            items(vehicles) { (headerTuple, meta) ->
                val (key, title, imgRes) = headerTuple
                val (fareAmt, bgTint) = meta
                val active = selectedVehicleKey == key
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedVehicleKey = key },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) Color(0xFFF5F7FF) else Color.White,
                    border = BorderStroke(if (active) 2.dp else 1.dp, if (active) PravasThemeColor else BorderLight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, color = DarkSlate)
                                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFEEF2FF)) {
                                    Text(
                                        text = "₹${fareAmt.toInt()}",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = PravasThemeColor
                                    )
                                }
                            }
                            if (distanceKm > 0.0) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = String.format(java.util.Locale.US, "%.1f km • ~%d min", distanceKm, etaMins),
                                    fontSize = 11.sp,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(width = 88.dp, height = 54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgTint.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = imgRes),
                                contentDescription = title,
                                modifier = Modifier.fillMaxSize().padding(3.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        val dpPt = dropPoint
                        if (dpPt == null) {
                            activeField = "drop"
                            isEditingSearch = true
                            validationTip = if (isMarathi) "कृपया ड्रॉप ठिकाण निवडा" else "Select drop location"
                        } else {
                            validationTip = null
                            viewModel.createBooking(
                                listingTitle = selectedVehicleLabel,
                                bookingType = "transport",
                                selectedItems = "$selectedVehicleLabel (${pickupPoint.label} -> ${dpPt.label}, ${String.format(java.util.Locale.US, "%.1f", distanceKm)} km)",
                                scheduledDate = "Now",
                                timeSlot = "~$etaMins mins",
                                pickupLocation = pickupPoint.label,
                                dropLocation = dpPt.label,
                                vehicleType = selectedVehicleKey,
                                estimatedAmount = selectedFare
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PravasThemeColor)
                ) {
                    Text(
                        text = if (isMarathi) "$selectedVehicleLabel बुक करा • ₹${selectedFare.toInt()}" else "Book $selectedVehicleKey • ₹${selectedFare.toInt()}",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 14.5.sp
                    )
                }
            }

            if (uiState.bookings.isNotEmpty()) {
                item { Text(if (isMarathi) "मागील राईड व पार्सल बुकिंग" else "Recent Ride & Parcel Bookings", fontWeight = FontWeight.Bold, color = PravasThemeDark, fontSize = 14.sp) }
                items(uiState.bookings, key = { it.bookingId }) { b ->
                    Surface(shape = RoundedCornerShape(12.dp), color = Color.White, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(b.listingTitle, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${b.pickupLocation ?: "Hingoli"} → ${b.dropLocation ?: "Destination"}", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationDropdownField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    leadingTint: Color,
    isActive: Boolean,
    onFocused: () -> Unit,
    onClear: () -> Unit,
    onGpsClick: (() -> Unit)? = null,
    hasLocationPermission: Boolean = false,
    suggestions: List<HingoliGeoPoint>,
    isExpanded: Boolean,
    onDismiss: () -> Unit,
    onSelectSuggestion: (HingoliGeoPoint) -> Unit,
    isMarathi: Boolean
) {
    var fieldWidthPx by remember { mutableIntStateOf(0) }
    val focusRequester = remember { FocusRequester() }
    val density = LocalDensity.current
    val belowAnchorProvider = remember(density) {
        val gapPx = with(density) { 4.dp.roundToPx() }
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val x = anchorBounds.left.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
                val y = anchorBounds.bottom + gapPx
                return IntOffset(x, y)
            }
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isActive) Color(0xFFF8FAFF) else Color(0xFFF8FAFC))
                .border(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color = if (isActive) PravasThemeColor else BorderLight,
                    shape = RoundedCornerShape(10.dp)
                )
                .onGloballyPositioned { coords -> fieldWidthPx = coords.size.width }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = leadingTint,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 13.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    ),
                    cursorBrush = SolidColor(PravasThemeColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) onFocused()
                        }
                )
            }
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = {
                        onClear()
                        focusRequester.requestFocus()
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            onGpsClick?.let { onGps ->
                IconButton(
                    onClick = onGps,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Detect Current Location",
                        tint = if (hasLocationPermission) SuccessGreen else PravasThemeColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (isExpanded && suggestions.isNotEmpty()) {
            Popup(
                popupPositionProvider = belowAnchorProvider,
                onDismissRequest = onDismiss,
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, PravasThemeColor.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .then(
                            if (fieldWidthPx > 0) {
                                Modifier.width(with(density) { fieldWidthPx.toDp() })
                            } else {
                                Modifier.fillMaxWidth(0.9f)
                            }
                        )
                        .heightIn(max = 185.dp)
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        suggestions.forEachIndexed { idx, spot ->
                            val title = if (isMarathi) spot.labelMr else spot.label
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectSuggestion(spot) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = null,
                                    tint = PravasThemeColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = title,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (idx < suggestions.lastIndex) {
                                HorizontalDivider(color = BorderLight, thickness = 0.6.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartnerDashboardScreen(
    onBackClick: () -> Unit,
    onListingClick: (Long) -> Unit,
    onPostClick: () -> Unit,
    onSuperAppNavigate: (String) -> Unit = {},
    viewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    var bidTargetId by remember { mutableStateOf<Long?>(null) }
    var onlineAccepting by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        viewModel.loadPartnerSummary()
    }

    bidTargetId?.let { id ->
        var steps by remember { mutableFloatStateOf(1f) }
        AlertDialog(
            onDismissRequest = { bidTargetId = null },
            title = { Text("Competitor Rank Bid Slider", fontWeight = FontWeight.Bold, color = PrimaryDark) },
            text = {
                Column {
                    Text("Slide up positions at ₹99 per position step:")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${steps.toInt()} Position(s) Up = ₹${steps.toInt() * 99}", fontWeight = FontWeight.Bold, color = Primary, fontSize = 16.sp)
                    Slider(value = steps, onValueChange = { steps = it }, valueRange = 1f..5f, steps = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.bidListingFromPartner(id, steps.toInt())
                        bidTargetId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                ) { Text("Pay ₹${steps.toInt() * 99} & Boost") }
            },
            dismissButton = { TextButton(onClick = { bidTargetId = null }) { Text("Cancel") } }
        )
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PrimaryDark)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text("Hingoli Connect | Business Partner", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Balaji Traders & City Partners", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(if (onlineAccepting) "Online / Accepting Enquiries" else "Offline", color = Color(0xFF4ADE80), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Switch(checked = onlineAccepting, onCheckedChange = { onlineAccepting = it })
                }
            }
        },
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        val summary = uiState.partnerSummary
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            uiState.statusMessage?.let { msg ->
                item {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFECFDF5), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(12.dp), color = Color(0xFF065F46), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
            item {
                Text("Overview", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrimaryDark)
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricBox("Tracked Revenue", "₹${summary?.platformRevenue?.toInt() ?: 0}", Modifier.weight(1f))
                        MetricBox("Active ₹199 Plans", "${summary?.activePlans ?: 0}", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricBox("Enquiries & Views", "${summary?.totalViews ?: 0}", Modifier.weight(1f))
                        MetricBox("Pending Bookings", "${summary?.totalBookings ?: 0}", Modifier.weight(1f))
                    }
                }
            }
            item {
                Text("Quick Actions", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrimaryDark)
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PartnerQuickActionButton("Add Listing", Icons.Default.AddBusiness, Primary, Modifier.weight(1f), onPostClick)
                        PartnerQuickActionButton("My Listings", Icons.Default.Inventory2, PrimaryDark, Modifier.weight(1f)) {
                            onSuperAppNavigate(Screen.MyListings.route)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PartnerQuickActionButton("Bookings", Icons.Default.EventAvailable, SuccessGreen, Modifier.weight(1f)) {
                            onSuperAppNavigate(Screen.MyBookings.route)
                        }
                        PartnerQuickActionButton("B2B Quotes", Icons.Default.LocalShipping, WarningOrange, Modifier.weight(1f)) {
                            onSuperAppNavigate(Screen.B2bWholesale.route)
                        }
                    }
                }
            }
            item { Text("Live Competitor Rankings (₹199/mo + ₹99/step Bid)", fontWeight = FontWeight.Bold, color = PrimaryDark, fontSize = 15.sp) }
            items(summary?.listings ?: emptyList(), key = { it.listingId }) { item ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onListingClick(item.listingId) },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("#${item.rankPosition} ${item.title}", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text("Bid ₹${item.bidAmount.toInt()}", fontWeight = FontWeight.Bold, color = WarningOrange, fontSize = 12.sp)
                        }
                        Text("${item.location ?: "Hingoli"} • ${item.viewCount} views", fontSize = 11.sp, color = TextSecondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.subscribeListingFromPartner(item.listingId) },
                                modifier = Modifier.weight(1f)
                            ) { Text(if (item.subscriptionStatus == "active") "Plan Active" else "Activate ₹199/mo", fontSize = 11.sp) }
                            Button(
                                onClick = { bidTargetId = item.listingId },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                            ) { Text("Bid ₹99+ Up", fontSize = 11.sp) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnerQuickActionButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = TextPrimary)
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = Color.White, border = BorderStroke(1.dp, BorderLight)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, fontSize = 11.sp, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = PrimaryDark)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookingsScreen(
    onBackClick: () -> Unit,
    viewModel: SuperAppViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadBookings() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Hingoli Bookings & Quotes", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                navigationIcon = { IconButton(onClick = onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryDark)
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(uiState.bookings, key = { it.bookingId }) { b ->
                Surface(shape = RoundedCornerShape(12.dp), color = Color.White, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(b.bookingType.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Primary)
                            Text(b.status.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(b.listingTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        b.selectedItems?.let { Text(it, fontSize = 12.sp, color = TextSecondary) }
                        Text("${b.scheduledDate ?: "Today"} • ${b.timeSlot ?: ""} • Pay After Service", fontSize = 11.sp, color = PrimaryDark)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedFavoritesScreen(
    onBackClick: () -> Unit,
    onListingClick: (Long) -> Unit,
    viewModel: SuperAppViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadFavorites() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Saved Hingoli Businesses", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                navigationIcon = { IconButton(onClick = onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryDark)
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (uiState.favoriteListings.isEmpty()) {
                item {
                    Text("Tap Save on any business or clinic profile to bookmark it here.", color = TextSecondary, fontSize = 13.sp)
                }
            }
            items(uiState.favoriteListings, key = { it.listingId }) { listing ->
                ListingCard(listing = listing, onClick = { onListingClick(listing.listingId) })
            }
        }
    }
}
