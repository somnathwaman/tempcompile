package com.hingoli.hub.ui.superapp

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.model.Listing
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.IllustratedIconBadge
import com.hingoli.hub.ui.components.ListingCard
import com.hingoli.hub.ui.components.SmoothThumbImage
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.theme.*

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
    onBackClick: () -> Unit,
    viewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    var pickup by remember { mutableStateOf("Gandhi Chowk, Hingoli") }
    var drop by remember { mutableStateOf("Hingoli Railway Station") }
    var selectedVehicle by remember { mutableStateOf("Auto Rickshaw (Local)") }
    var fare by remember { mutableStateOf(50.0) }

    LaunchedEffect(Unit) {
        viewModel.loadBookings("transport")
    }

    val vehicles = listOf(
        Triple("Auto Rickshaw (Local)", "3 mins away • Fits 3", Triple(50.0, Icons.Default.ElectricRickshaw, SuccessGreen)),
        Triple("E-Rickshaw (Eco)", "5 mins away • Fits 4", Triple(35.0, Icons.Default.DirectionsCar, Primary)),
        Triple("Goods Mini-Truck (Chhota Hathi)", "Bulk items / shifting", Triple(250.0, Icons.Default.LocalShipping, WarningOrange)),
        Triple("Bike Taxi", "Quick solo city ride", Triple(25.0, Icons.Default.TwoWheeler, Color(0xFFEA580C)))
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hingoli Connect | Ride & Goods Transport 🛺", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            uiState.statusMessage?.let { msg ->
                item {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFECFDF5), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(12.dp), color = Color(0xFF065F46), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
            // Mockup 5 Phone 3: Visual Route Map Canvas
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFEAF2F8), border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            drawLine(Color.White, Offset(0f, h * 0.55f), Offset(w, h * 0.35f), strokeWidth = 12f)
                            drawLine(Color.White, Offset(w * 0.3f, 0f), Offset(w * 0.65f, h), strokeWidth = 10f)
                            val routePath = Path().apply {
                                moveTo(w * 0.2f, h * 0.65f)
                                quadraticBezierTo(w * 0.5f, h * 0.2f, w * 0.8f, h * 0.58f)
                            }
                            drawPath(
                                path = routePath,
                                color = PrimaryDark,
                                style = Stroke(width = 7f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f)))
                            )
                            drawCircle(Primary, 14f, Offset(w * 0.2f, h * 0.65f))
                            drawCircle(SuccessGreen, 14f, Offset(w * 0.8f, h * 0.58f))
                        }
                        Text(
                            text = "Hingoli Live Route Estimate",
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryDark
                        )
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(14.dp), color = Color.White, border = BorderStroke(1.dp, BorderLight)) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = pickup, onValueChange = { pickup = it }, label = { Text("Pickup") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = drop, onValueChange = { drop = it }, label = { Text("Drop") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        }
                        IconButton(onClick = { val tmp = pickup; pickup = drop; drop = tmp }) {
                            Icon(Icons.Default.SwapVert, contentDescription = "Swap Pickup & Drop", tint = Primary)
                        }
                    }
                }
            }
            items(vehicles) { (name, sub, meta) ->
                val (price, icon, tint) = meta
                val active = selectedVehicle == name
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedVehicle = name
                            fare = price
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) SurfaceVariantLight else Color.White,
                    border = BorderStroke(if (active) 2.dp else 1.dp, if (active) Primary else BorderLight)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IllustratedIconBadge(icon, tint, containerSize = 42.dp, iconSize = 22.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = TextPrimary)
                            Text(sub, fontSize = 11.sp, color = TextSecondary)
                        }
                        Text("₹${price.toInt()}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = PrimaryDark)
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        viewModel.createBooking(
                            listingTitle = selectedVehicle,
                            bookingType = "transport",
                            selectedItems = "$selectedVehicle ($pickup -> $drop)",
                            scheduledDate = "Now",
                            timeSlot = "Immediate",
                            pickupLocation = pickup,
                            dropLocation = drop,
                            vehicleType = selectedVehicle,
                            estimatedAmount = fare
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    Text("Book Ride Now • ₹${fare.toInt()} (Cash / Direct UPI)", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            if (uiState.bookings.isNotEmpty()) {
                item { Text("Recent Ride & Tempo Bookings", fontWeight = FontWeight.Bold, color = PrimaryDark, fontSize = 14.sp) }
                items(uiState.bookings, key = { it.bookingId }) { b ->
                    Surface(shape = RoundedCornerShape(10.dp), color = Color.White, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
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
