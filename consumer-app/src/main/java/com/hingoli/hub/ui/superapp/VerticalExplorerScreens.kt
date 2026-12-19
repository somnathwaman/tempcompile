package com.hingoli.hub.ui.superapp

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import coil.compose.AsyncImage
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
    val sharedGps by HingoliLiveLocationStore.currentLocation.collectAsState()
    val nearMeTracker = rememberHingoliLocationTracker(autoStartIfGranted = true)
    val exactNearLabel = (sharedGps ?: nearMeTracker.currentLocation)?.label ?: "Hingoli City"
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
                        Text("$exactNearLabel • Live Hyperlocal Radar", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                            Text("Your Location: $exactNearLabel", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    onOpenMessages: () -> Unit = {},
    onOpenChat: (conversationId: String, title: String) -> Unit = { _, _ -> },
    viewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uiState by viewModel.uiState.collectAsState()
    val sharedGps by HingoliLiveLocationStore.currentLocation.collectAsState()
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = com.hingoli.hub.data.settings.AppLanguage.MARATHI)
        ?: remember { mutableStateOf(com.hingoli.hub.data.settings.AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == com.hingoli.hub.data.settings.AppLanguage.MARATHI

    var pickupPoint by remember { mutableStateOf(sharedGps ?: HINGOLI_LANDMARKS[0]) }
    var dropPoint by remember { mutableStateOf<HingoliGeoPoint?>(null) }
    var routePoints by remember { mutableStateOf<List<HingoliGeoPoint>>(emptyList()) }
    var routeDistanceKm by remember { mutableStateOf<Double?>(null) }
    var routeDurationMins by remember { mutableStateOf<Int?>(null) }
    var pickupText by remember {
        mutableStateOf(sharedGps?.let { if (isMarathi) it.labelMr else it.label } ?: "")
    }
    var dropText by remember { mutableStateOf("") }
    var activeField by remember { mutableStateOf("pickup") }
    var isEditingSearch by remember { mutableStateOf(false) }
    var searchSuggestions by remember { mutableStateOf<List<HingoliGeoPoint>>(emptyList()) }
    var selectedVehicleKey by remember { mutableStateOf("Auto") }
    var liveGpsPoint by remember { mutableStateOf<HingoliGeoPoint?>(sharedGps) }
    var hasAutoSnappedGps by remember { mutableStateOf(sharedGps != null) }
    var isPickupClearedByUser by remember { mutableStateOf(false) }
    var pendingGpsSnap by remember { mutableStateOf(false) }
    var temporaryFocusPickup by remember { mutableStateOf(false) }
    var gpsFocusNonce by remember { mutableIntStateOf(0) }
    var validationTip by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val autoContext = androidx.compose.ui.platform.LocalContext.current
    val autoPermsLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> /* Location tracker picks up granted permissions on next resume/focus */ }
    LaunchedEffect(Unit) {
        val prefs = autoContext.getSharedPreferences("hc_feature_perms", android.content.Context.MODE_PRIVATE)
        if (!prefs.getBoolean("auto_perms_prompted", false)) {
            val needed = mutableListOf(
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION,
                android.Manifest.permission.RECORD_AUDIO
            )
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                needed.add(android.Manifest.permission.POST_NOTIFICATIONS)
            }
            val missing = needed.filter {
                androidx.core.content.ContextCompat.checkSelfPermission(autoContext, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
            }
            prefs.edit().putBoolean("auto_perms_prompted", true).apply()
            if (missing.isNotEmpty()) {
                autoPermsLauncher.launch(missing.toTypedArray())
            }
        }
    }
    var driverInAppCall by remember { mutableStateOf<Triple<Long, String, Long>?>(null) }

    driverInAppCall?.let { (bookingId, driverName, partnerId) ->
        com.hingoli.hub.ui.call.WebRtcOutgoingCallDialog(
            calleeName = driverName,
            listingId = bookingId,
            listingTitle = "Ride #$bookingId",
            partnerId = partnerId,
            superAppViewModel = viewModel,
            onDismiss = { driverInAppCall = null }
        )
    }
    val pickupFocusRequester = remember { FocusRequester() }
    val dropFocusRequester = remember { FocusRequester() }

    val locationTracker = rememberHingoliLocationTracker(
        autoStartIfGranted = true,
        isMarathi = isMarathi
    ) { gpsPt ->
        liveGpsPoint = gpsPt
        // Strictly fill PICKUP only (never touch Drop), and skip if user cleared Pickup with X
        if ((!hasAutoSnappedGps && !isPickupClearedByUser) || pendingGpsSnap) {
            val isManualSnap = pendingGpsSnap
            hasAutoSnappedGps = true
            isPickupClearedByUser = false
            pendingGpsSnap = false
            pickupPoint = gpsPt
            pickupText = if (isMarathi) gpsPt.labelMr else gpsPt.label
            if (isManualSnap) {
                temporaryFocusPickup = true
                gpsFocusNonce++
            }
        }
    }

    LaunchedEffect(sharedGps) {
        val sg = sharedGps ?: return@LaunchedEffect
        liveGpsPoint = sg
        if (!hasAutoSnappedGps && !isPickupClearedByUser) {
            hasAutoSnappedGps = true
            pickupPoint = sg
            pickupText = if (isMarathi) sg.labelMr else sg.label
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
        // Defer background API load slightly so map & UI render instantaneously on frame 1
        delay(250)
        viewModel.loadBookings("transport")
        viewModel.loadTravelCatalog()
        if (!locationTracker.hasPermission && !HingoliLiveLocationStore.hasRequestedPermissionThisSession) {
            locationTracker.requestLocationPermission()
        } else if (locationTracker.hasPermission && !hasAutoSnappedGps && !isPickupClearedByUser) {
            locationTracker.detectNow { fresh ->
                if (fresh != null && !isPickupClearedByUser) {
                    liveGpsPoint = fresh
                    hasAutoSnappedGps = true
                    pickupPoint = fresh
                    pickupText = if (isMarathi) fresh.labelMr else fresh.label
                }
            }
        }
    }

    val activeSearchQuery = if (activeField == "pickup") pickupText else dropText
    LaunchedEffect(activeSearchQuery, isEditingSearch, activeField) {
        if (!isEditingSearch) {
            searchSuggestions = emptyList()
        } else if (activeSearchQuery.isBlank()) {
            searchSuggestions = HINGOLI_LANDMARKS.take(3)
        } else {
            delay(180)
            searchSuggestions = searchHingoliPlaces(context, activeSearchQuery).take(3)
        }
    }

    val distanceKm = remember(pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, routeDistanceKm) {
        val dpPt = dropPoint ?: return@remember 0.0
        routeDistanceKm ?: calculateDistanceKm(pickupPoint, dpPt)
    }
    val etaMins = remember(distanceKm, routeDurationMins) {
        if (distanceKm <= 0.0) 0 else routeDurationMins ?: kotlin.math.round(distanceKm * 3.4).toInt().coerceIn(4, 45)
    }
    val autoFare = remember(distanceKm, pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, uiState.rideFareConfig) {
        val baseFallback = if (distanceKm <= 0.0) 25.0 else calculateAutoFare(distanceKm)
        viewModel.calculateDynamicFare("auto", distanceKm, pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, baseFallback)
    }
    val cabFare = remember(distanceKm, pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, uiState.rideFareConfig) {
        val baseFallback = if (distanceKm <= 0.0) 60.0 else calculateCabFare(distanceKm)
        viewModel.calculateDynamicFare("cab", distanceKm, pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, baseFallback)
    }

    val showRates = pickupText.isNotBlank() && dropPoint != null

    val selectedFare = if (selectedVehicleKey == "Cab") cabFare else autoFare
    val selectedVehicleLabel = if (selectedVehicleKey == "Cab") {
        if (isMarathi) "कॅब" else "Cab"
    } else {
        if (isMarathi) "ऑटो" else "Auto"
    }

    val vehicles = listOf(
        Triple("Auto", if (isMarathi) "ऑटो" else "Auto", R.drawable.ic_rapido_auto) to Pair(autoFare, if (etaMins > 0) "$etaMins min" else "2 min"),
        Triple("Cab", if (isMarathi) "कॅब / कार" else "Cab", R.drawable.ic_rapido_cab) to Pair(cabFare, if (etaMins > 0) "${(etaMins + 2)} min" else "4 min")
    )

    val remoteCfgForTempo by com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState()
    val tempoOptions = remember(remoteCfgForTempo.transportCatalog) {
        val base = "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/"
        val remoteTempos = remoteCfgForTempo.transportCatalog.filter { it.catalogType == "tempo" }
        if (remoteTempos.isNotEmpty()) {
            remoteTempos.map { item ->
                val fallbackUrl = when (item.code) {
                    "TataAce" -> "${base}tempo_ace.png"
                    "BoleroPickup" -> "${base}tempo_pickup.png"
                    "Eicher" -> "${base}tempo_eicher.png"
                    "CargoAuto" -> "${base}tempo_cargo_auto.png"
                    else -> "${base}tempo_ace.png"
                }
                TransportCatalogOption(
                    key = item.code,
                    titleMr = item.nameMr,
                    titleEn = item.nameEn,
                    subtitleMr = item.subtitleMr,
                    subtitleEn = item.subtitleEn,
                    priceTag = item.flatPriceLabel.ifBlank { item.acRatePerKm?.let { "₹${it.toInt()}/km" } ?: "Call" },
                    bookingType = item.catalogType,
                    imageUrl = item.imageUrl?.takeIf { it.isNotBlank() } ?: fallbackUrl
                )
            }
        } else {
            listOf(
                TransportCatalogOption("TataAce", "छोटा हत्ती (Ace)", "Tata Ace", "750 kg • घर/दुकान", "750 kg • Mini Truck", "₹250+", "tempo", "${base}tempo_ace.png"),
                TransportCatalogOption("BoleroPickup", "बोलेरो पिकअप", "Bolero Pik-Up", "1,500 kg • मोठे सामान", "1,500 kg • Heavy", "₹450+", "tempo", "${base}tempo_pickup.png"),
                TransportCatalogOption("Eicher", "आयशर टेम्पो", "Eicher Container", "3,000 kg • कंटेनर", "3,000 kg • Container", "₹900+", "tempo", "${base}tempo_eicher.png"),
                TransportCatalogOption("CargoAuto", "लोडिंग ऑटो", "Ape Cargo Auto", "500 kg • शहर लोडिंग", "500 kg • City Cargo", "₹180+", "tempo", "${base}tempo_cargo_auto.png")
            )
        }
    }

    var selectedCatalogBooking by remember { mutableStateOf<TransportCatalogOption?>(null) }
    var activeTravelAgencyDetail by remember { mutableStateOf<Pair<TravelAgencyCatalog, TravelVehicleRate?>?>(null) }

    val bookAgencyAndOpenChat: (TravelAgencyCatalog, TravelVehicleRate, Boolean) -> Unit = { targetAgency, vehicle, isAc ->
        val agencyTitle = if (isMarathi) targetAgency.nameMr else targetAgency.nameEn
        val modeStr = if (isAc || vehicle.nonAcRatePerKm == null) "AC" else "Non-AC"
        val fareSummary = vehicle.flatPriceLabel ?: "₹${if (isAc || vehicle.nonAcRatePerKm == null) vehicle.acRatePerKm else vehicle.nonAcRatePerKm}/km"
        viewModel.createBooking(
            listingId = targetAgency.listingId,
            listingTitle = "$agencyTitle • ${vehicle.name}",
            bookingType = if (targetAgency.isTempoAgency) "tempo_rental" else "car_rental",
            selectedItems = "${vehicle.name} ($modeStr, $fareSummary)",
            scheduledDate = "Now",
            timeSlot = "On-demand",
            pickupLocation = pickupText.ifBlank { pickupPoint.label },
            dropLocation = dropText.ifBlank { "Outstation / Hingoli" },
            vehicleType = vehicle.name,
            estimatedAmount = (vehicle.acRatePerKm * vehicle.minKmPerDay).toDouble(),
            sendChatEnquiry = false
        )
        viewModel.startAgencyOwnerChat(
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
            pickupHint = pickupText.ifBlank { pickupPoint.label },
            dropHint = dropText,
            onDismiss = { activeTravelAgencyDetail = null },
            onBookRedirectChat = bookAgencyAndOpenChat
        )
    }

    selectedCatalogBooking?.let { itemOpt ->
        var dropNote by remember { mutableStateOf(dropText) }
        AlertDialog(
            onDismissRequest = { selectedCatalogBooking = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AsyncImage(
                        model = itemOpt.imageUrl,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Column {
                        Text(if (isMarathi) itemOpt.titleMr else itemOpt.titleEn, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DarkSlate)
                        Text("${if (isMarathi) itemOpt.subtitleMr else itemOpt.subtitleEn} • ${itemOpt.priceTag}", fontSize = 11.5.sp, color = PravasThemeColor, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (pickupText.isNotBlank()) {
                        Text(
                            text = "${if (isMarathi) "पिकअप:" else "Pickup:"} $pickupText",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                    OutlinedTextField(
                        value = dropNote,
                        onValueChange = { dropNote = it },
                        placeholder = { Text(if (isMarathi) "कोठे पाठवायचे / जायचे आहे?" else "Destination / details", fontSize = 12.5.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val numericBase = itemOpt.priceTag.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0
                        viewModel.createBooking(
                            listingTitle = if (isMarathi) itemOpt.titleMr else itemOpt.titleEn,
                            bookingType = itemOpt.bookingType,
                            selectedItems = "${itemOpt.titleEn} (${itemOpt.priceTag})",
                            scheduledDate = "Now",
                            timeSlot = "On-demand",
                            pickupLocation = pickupText.ifBlank { pickupPoint.label },
                            dropLocation = dropNote.ifBlank { dropPoint?.label ?: "Hingoli" },
                            vehicleType = itemOpt.key,
                            estimatedAmount = numericBase
                        )
                        selectedCatalogBooking = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PravasThemeColor)
                ) {
                    Text(if (isMarathi) "बुक करा" else "Book Now", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedCatalogBooking = null }) {
                    Text(if (isMarathi) "रद्द करा" else "Cancel")
                }
            }
        )
    }

    val triggerPickupGpsDetect = {
        isPickupClearedByUser = false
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
                        isPickupClearedByUser = false
                        temporaryFocusPickup = true
                        gpsFocusNonce++
                        validationTip = null
                        isEditingSearch = false
                        focusManager.clearFocus()
                    }
                }
            }
        }
    }

    val listState = rememberLazyListState()
    val density = LocalDensity.current

    val pickupDropTimelineCard: @Composable () -> Unit = {
        var cardWidthPx by remember { mutableIntStateOf(0) }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            border = BorderStroke(0.5.dp, Color(0xFFE5E7EB)),
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords -> cardWidthPx = coords.size.width }
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (!(isEditingSearch && activeField == "pickup" && searchSuggestions.isNotEmpty())) {
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 20.dp)
                            .width(2.dp)
                            .height(34.dp)
                    ) {
                        drawLine(
                            color = Color(0xFFCBD5E1),
                            start = Offset(size.width / 2f, 0f),
                            end = Offset(size.width / 2f, size.height),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    FloatingTimelineInputRow(
                        value = pickupText,
                        onValueChange = {
                            hasAutoSnappedGps = true
                            isPickupClearedByUser = it.isEmpty()
                            activeField = "pickup"
                            isEditingSearch = true
                            pickupText = it
                        },
                        placeholder = if (pickupText.isEmpty() && !isPickupClearedByUser && locationTracker.hasPermission && !hasAutoSnappedGps) {
                            if (isMarathi) "तुमचे अचूक लोकेशन शोधत आहे..." else "Detecting exact location..."
                        } else {
                            if (isMarathi) "पिकअप ठिकाण..." else "Pickup location"
                        },
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(SuccessGreen.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(SuccessGreen)
                                )
                            }
                        },
                        trailingIcon = if (pickupText.isNotEmpty()) Icons.Default.Close else Icons.Default.Search,
                        onTrailingClick = if (pickupText.isNotEmpty()) {
                            {
                                hasAutoSnappedGps = true
                                isPickupClearedByUser = true
                                pickupText = ""
                                activeField = "pickup"
                                isEditingSearch = true
                                pickupFocusRequester.requestFocus()
                            }
                        } else {
                            {
                                activeField = "pickup"
                                isEditingSearch = true
                                pickupFocusRequester.requestFocus()
                            }
                        },
                        focusRequester = pickupFocusRequester,
                        onFocused = { activeField = "pickup" },
                        suggestions = searchSuggestions,
                        isExpanded = isEditingSearch && activeField == "pickup",
                        popupWidthPx = cardWidthPx,
                        density = density,
                        onDismiss = { isEditingSearch = false },
                        onSelectSuggestion = { spot ->
                            val title = if (isMarathi) spot.labelMr else spot.label
                            hasAutoSnappedGps = true
                            isPickupClearedByUser = false
                            pickupPoint = spot
                            pickupText = title
                            validationTip = null
                            isEditingSearch = false
                            searchSuggestions = emptyList()
                            focusManager.clearFocus()
                        },
                        isMarathi = isMarathi
                    )

                    HorizontalDivider(
                        color = Color(0xFFE5E7EB),
                        thickness = 0.8.dp,
                        modifier = Modifier.padding(start = 42.dp, end = 12.dp)
                    )

                    FloatingTimelineInputRow(
                        value = dropText,
                        onValueChange = {
                            activeField = "drop"
                            temporaryFocusPickup = false
                            isEditingSearch = true
                            dropText = it
                        },
                        placeholder = if (isMarathi) "कोठे जायचे आहे?" else "Where to?",
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = if (dropText.isNotEmpty()) Icons.Default.Close else Icons.Default.Search,
                        onTrailingClick = if (dropText.isNotEmpty()) {
                            {
                                dropText = ""
                                dropPoint = null
                                routePoints = emptyList()
                                routeDistanceKm = null
                                routeDurationMins = null
                                temporaryFocusPickup = false
                                activeField = "drop"
                                isEditingSearch = true
                                dropFocusRequester.requestFocus()
                            }
                        } else {
                            {
                                activeField = "drop"
                                temporaryFocusPickup = false
                                isEditingSearch = true
                                dropFocusRequester.requestFocus()
                            }
                        },
                        focusRequester = dropFocusRequester,
                        onFocused = {
                            activeField = "drop"
                            temporaryFocusPickup = false
                            isEditingSearch = true
                        },
                        suggestions = searchSuggestions,
                        isExpanded = isEditingSearch && activeField == "drop",
                        popupWidthPx = cardWidthPx,
                        density = density,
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
    }

    LaunchedEffect(Unit) {
        viewModel.loadRideFareConfig()
        while (true) {
            viewModel.loadOnlineCaptains()
            kotlinx.coroutines.delay(30_000L)
        }
    }

    // Poll while searching (5s) and gently while ride is accepted/in_progress (12s) so Consumer auto-updates to in_progress & completed!
    val activeRide = uiState.activeRideBooking
    LaunchedEffect(activeRide?.bookingId, activeRide?.status) {
        val ride = activeRide ?: return@LaunchedEffect
        val intervalMs = when (ride.status) {
            "pending", "confirmed" -> 5_000L
            "accepted", "in_progress" -> 12_000L
            else -> return@LaunchedEffect
        }
        while (true) {
            kotlinx.coroutines.delay(intervalMs)
            viewModel.pollActiveRideBooking(ride.bookingId)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .background(Color(0xFFF8FAFC)),
        contentPadding = PaddingValues(bottom = 128.dp)
    ) {
        // TOP MOCKUP HERO: Full-bleed Map + Floating Pill + Floating Timeline Card + Overlapping White Sheet
        item(key = "hero_map_and_ride_sheet") {
            Box(modifier = Modifier.fillMaxWidth()) {
                // MAP CONTAINER (395.dp tall edge-to-edge)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(395.dp)
                ) {
                    val liveCaptainMarkers = remember(uiState.onlineCaptains) {
                        uiState.onlineCaptains.map { c ->
                            com.hingoli.hub.ui.components.NearbyMapVehicle(
                                id = "cap_${c.partnerId}",
                                point = HingoliGeoPoint(c.lat, c.lng, c.name),
                                isAuto = c.role == "auto_rider" || c.role == "captain_auto",
                                headingDeg = 0f,
                                label = c.businessName?.ifBlank { c.name } ?: c.name,
                                etaLabel = "Live • ${c.vehicleType ?: c.role.removePrefix("captain_").removeSuffix("_rider").removeSuffix("_driver").uppercase()} ★${c.rating}"
                            )
                        }
                    }
                    HingoliMapView(
                        modifier = Modifier.fillMaxSize(),
                        centerPoint = if (temporaryFocusPickup) pickupPoint else if (activeField == "drop" && dropPoint != null) dropPoint!! else pickupPoint,
                        pickupPoint = pickupPoint,
                        dropPoint = dropPoint,
                        routePoints = routePoints,
                        temporaryFocusPickup = temporaryFocusPickup,
                        focusTrigger = gpsFocusNonce,
                        liveUserLocation = liveGpsPoint,
                        hasLocationPermission = locationTracker.hasPermission,
                        accentColor = PravasThemeColor,
                        height = null,
                        cornerRadius = 0.dp,
                        mapContentPadding = PaddingValues(top = 185.dp, bottom = 36.dp),
                        centerPinColor = if (activeField == "drop") ErrorRed else SuccessGreen,
                        mapTypeSatellite = false,
                        enableCenterPinSelection = (dropPoint == null && !isEditingSearch),
                        showNearbyVehicles = true,
                        liveCaptains = liveCaptainMarkers,
                        pickModeHint = null,
                        onCenterPinSettled = { centerGeo ->
                            if (!isEditingSearch) {
                                coroutineScope.launch {
                                    val resolved = resolvePlaceName(context, centerGeo.lat, centerGeo.lng, isMarathi)
                                    if (activeField == "pickup") {
                                        hasAutoSnappedGps = true
                                        isPickupClearedByUser = false
                                        pickupPoint = resolved
                                        pickupText = if (isMarathi) resolved.labelMr else resolved.label
                                    } else if (activeField == "drop" && dropText.isNotBlank()) {
                                        dropPoint = resolved
                                        dropText = if (isMarathi) resolved.labelMr else resolved.label
                                        temporaryFocusPickup = false
                                    }
                                    validationTip = null
                                }
                            }
                        },
                        onMapCoordinateTap = { tapped ->
                            coroutineScope.launch {
                                val resolved = resolvePlaceName(context, tapped.lat, tapped.lng, isMarathi)
                                if (activeField == "pickup") {
                                    hasAutoSnappedGps = true
                                    isPickupClearedByUser = false
                                    pickupPoint = resolved
                                    pickupText = if (isMarathi) resolved.labelMr else resolved.label
                                } else {
                                    dropPoint = resolved
                                    dropText = if (isMarathi) resolved.labelMr else resolved.label
                                    temporaryFocusPickup = false
                                }
                                validationTip = null
                                isEditingSearch = false
                                focusManager.clearFocus()
                            }
                        },
                        onRequestGpsClick = null
                    )

                    // FLOATING TOP HEADER + TIMELINE PICKUP/DROP CARD + RIGHT GPS PILL
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = Color.White,
                                shadowElevation = 6.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (onBackClick != null) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = DarkSlate,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clickable { onBackClick() }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_rapido_auto),
                                        contentDescription = "Auto",
                                        modifier = Modifier.size(24.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val headerGpsLabel = (liveGpsPoint ?: sharedGps)?.let { pt ->
                                        if (isMarathi) pt.labelMr else pt.label
                                    }
                                    Column(modifier = Modifier.widthIn(max = 210.dp)) {
                                        Text(
                                            text = if (isMarathi) "हिंगोली ऑटो" else "Hingoli Auto",
                                            color = DarkSlate,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            lineHeight = 16.sp
                                        )
                                        if (!headerGpsLabel.isNullOrBlank()) {
                                            Text(
                                                text = headerGpsLabel,
                                                color = PravasThemeColor,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.5.sp,
                                                lineHeight = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable { onOpenMessages() },
                                shape = CircleShape,
                                color = Color.White,
                                shadowElevation = 6.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Chat,
                                        contentDescription = "Messages",
                                        tint = DarkSlate,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        pickupDropTimelineCard()

                        Spacer(modifier = Modifier.height(10.dp))

                        Box(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .clickable { triggerPickupGpsDetect() },
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                shadowElevation = 6.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = "GPS",
                                        tint = PravasThemeColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "GPS",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkSlate
                                    )
                                }
                            }
                        }
                    }
                }

                // OVERLAPPING ROUNDED RIDE SHEET (Seamless #F8FAFC canvas without bottom shadow break)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 370.dp),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = Color(0xFFF8FAFC),
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFFD1D5DB))
                            )
                        }

                        if (activeRide == null) {
                            val cleanStatus = uiState.statusMessage?.takeUnless {
                                it.contains("Searching for", ignoreCase = true) || it.contains("drivers alerted", ignoreCase = true)
                            }
                            (cleanStatus ?: validationTip)?.let { msg ->
                                Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFECFDF5), modifier = Modifier.fillMaxWidth()) {
                                    Text(msg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), color = Color(0xFF065F46), fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = activeRide?.let { "${it.bookingId}:${it.status}" } ?: "idle",
                            transitionSpec = {
                                (fadeIn(tween(300)) + scaleIn(initialScale = 0.96f, animationSpec = tween(300)))
                                    .togetherWith(fadeOut(tween(200)))
                            },
                            label = "ride_sheet_inline_state"
                        ) { sheetKey ->
                            val currentRide = activeRide
                            if (sheetKey == "idle" || currentRide == null) {
                                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                    vehicles.forEach { (headerTuple, meta) ->
                                        val (key, title, imgRes) = headerTuple
                                        val (fareAmt, badgeText) = meta
                                        val active = selectedVehicleKey == key
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedVehicleKey = key },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (active) Color(0xFFEEF0FF) else Color.White,
                                            border = BorderStroke(
                                                width = if (active) 1.5.dp else 1.dp,
                                                color = if (active) PravasThemeColor else Color(0xFFE5E7EB)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Image(
                                                    painter = painterResource(id = imgRes),
                                                    contentDescription = title,
                                                    modifier = Modifier.size(width = 46.dp, height = 34.dp),
                                                    contentScale = ContentScale.Fit
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = title,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.5.sp,
                                                        color = DarkSlate,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (showRates) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = if (active) Color(0xFFE0E7FF) else Color(0xFFF3F4F6)
                                                        ) {
                                                            Text(
                                                                text = "$badgeText • ${String.format(java.util.Locale.US, "%.1f km", distanceKm)}",
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                fontSize = 10.5.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = if (active) PravasThemeColor else TextSecondary
                                                            )
                                                        }
                                                    }
                                                }

                                                val maxPersons = if (key == "Cab") 4 else 3
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (active) Color(0xFFE0E7FF) else Color(0xFFF1F5F9),
                                                    border = BorderStroke(0.8.dp, if (active) PravasThemeColor.copy(alpha = 0.25f) else Color(0xFFE2E8F0))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Person,
                                                            contentDescription = "Max persons",
                                                            tint = if (active) PravasThemeColor else TextSecondary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = "$maxPersons person",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (active) PravasThemeColor else DarkSlate
                                                        )
                                                    }
                                                }

                                                if (showRates) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = "₹${fareAmt.toInt()}",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 16.sp,
                                                        color = PravasThemeColor
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Button(
                                        onClick = {
                                            val dpPt = dropPoint
                                            if (pickupText.isBlank()) {
                                                activeField = "pickup"
                                                isEditingSearch = true
                                                pickupFocusRequester.requestFocus()
                                                validationTip = if (isMarathi) "कृपया पिकअप ठिकाण निवडा" else "Enter pickup location"
                                            } else if (dpPt == null) {
                                                activeField = "drop"
                                                isEditingSearch = true
                                                dropFocusRequester.requestFocus()
                                                validationTip = if (isMarathi) "कृपया ड्रॉप ठिकाण निवडा" else "Select drop location"
                                            } else {
                                                validationTip = null
                                                val passengerCount = if (selectedVehicleKey == "Cab") 4 else 3
                                                viewModel.createBooking(
                                                    listingTitle = selectedVehicleLabel,
                                                    bookingType = "transport",
                                                    selectedItems = "$selectedVehicleLabel • $passengerCount ${if (isMarathi) "व्यक्ती" else "Persons"} (${pickupPoint.label} -> ${dpPt.label}, ${String.format(java.util.Locale.US, "%.1f", distanceKm)} km)",
                                                    scheduledDate = "Now",
                                                    timeSlot = "~$etaMins mins",
                                                    pickupLocation = pickupPoint.label,
                                                    dropLocation = dpPt.label,
                                                    vehicleType = selectedVehicleKey,
                                                    estimatedAmount = selectedFare,
                                                    pickupLat = pickupPoint.lat,
                                                    pickupLng = pickupPoint.lng,
                                                    dropLat = dpPt.lat,
                                                    dropLng = dpPt.lng,
                                                    distanceKm = distanceKm
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PravasThemeColor)
                                    ) {
                                        Text(
                                            text = when {
                                                showRates && isMarathi -> "$selectedVehicleLabel बुक करा • ₹${selectedFare.toInt()}"
                                                showRates -> "Book $selectedVehicleKey • ₹${selectedFare.toInt()}"
                                                isMarathi -> "$selectedVehicleLabel बुक करा"
                                                else -> "Book $selectedVehicleKey"
                                            },
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontSize = 14.5.sp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            } else {
                                InlineRideBookingStatusView(
                                    ride = currentRide,
                                    isMarathi = isMarathi,
                                    onCallDriver = { phone ->
                                        coroutineScope.launch {
                                            val mode = viewModel.resolveCallMode(
                                                listingId = 0L,
                                                ownerUserId = 0L,
                                                partnerId = currentRide.assignedPartnerId
                                            )
                                            if (mode.callMode == "inapp" && mode.partnerId > 0L) {
                                                driverInAppCall = Triple(
                                                    currentRide.bookingId,
                                                    currentRide.driverName ?: mode.ownerName,
                                                    mode.partnerId
                                                )
                                            } else {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                                }
                                            }
                                        }
                                    },
                                    onCancelWithReason = { reason ->
                                        viewModel.cancelActiveRideBooking(currentRide.bookingId, reason)
                                    },
                                    onDismissOrBookAgain = {
                                        viewModel.clearActiveRideBooking()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // SECTION 1 BELOW AUTO BOOK KARA: कार बुक करा (3D Cars -> Filtered Travel Agencies with Call + Book Now)
        item(key = "car_booking_section") {
            CarBookingCatalogSection(
                isMarathi = isMarathi,
                agencies = uiState.travelAgencies,
                onOpenAgency = { agency, vehicle ->
                    activeTravelAgencyDetail = agency to vehicle
                },
                onBookRedirectChat = bookAgencyAndOpenChat
            )
        }

        // SECTION 2: टेम्पो बुक करा (3D Tempos -> Filtered Tempo Agencies with Call + Book Now)
        item(key = "tempo_booking_section") {
            TempoBookingCatalogSection(
                isMarathi = isMarathi,
                agencies = uiState.tempoAgencies,
                onOpenAgency = { agency, tempo ->
                    activeTravelAgencyDetail = agency to tempo
                },
                onBookRedirectChat = bookAgencyAndOpenChat
            )
        }

        item(key = "tempo_bottom_clear") {
            Spacer(modifier = Modifier.height(48.dp))
        }
    }
    }
}

@Composable
private fun InlineRideBookingStatusView(
    ride: com.hingoli.hub.data.model.ServiceBooking,
    isMarathi: Boolean,
    onCallDriver: (String) -> Unit,
    onCancelWithReason: (String) -> Unit,
    onDismissOrBookAgain: () -> Unit
) {
    var showCancelDialog by remember(ride.bookingId) { mutableStateOf(false) }

    if (showCancelDialog) {
        val reasons = listOf(
            Triple("Booked by mistake", "चुकून बुक झाले", Icons.Default.Replay),
            Triple("Driver taking too long", "ड्रायव्हरला खूप वेळ लागत आहे", Icons.Default.Schedule),
            Triple("Changed my plan", "माझा प्लॅन बदलला", Icons.Default.EventBusy),
            Triple("Wrong pickup / drop", "चुकीचे पिकअप / ड्रॉप ठिकाण", Icons.Default.WrongLocation),
            Triple("Driver asked to cancel", "ड्रायव्हरने रद्द करण्यास सांगितले", Icons.Default.PhoneDisabled),
            Triple("Other", "इतर कारण", Icons.Default.EditNote)
        )
        var selectedReason by remember { mutableStateOf(reasons.first().first) }
        var customNote by remember { mutableStateOf("") }
        val isStarted = ride.status == "in_progress"

        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showCancelDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Punchy Header with Red Warning Icon Badge + Close X
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFEE2E2),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Cancel,
                                    contentDescription = null,
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMarathi) "राईड रद्द करायची का?" else "Cancel this trip?",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = if (isMarathi) "तुमचे कारण निवडून रद्द करा" else "Pick a quick reason below",
                                fontSize = 12.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                        IconButton(
                            onClick = { showCancelDialog = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (isStarted) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFFBEB),
                            border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isMarathi) {
                                        "ही राईड सुरू आहे — रद्द केल्यास ड्रायव्हरला लगेच सूचना जाईल."
                                    } else {
                                        "Trip is in progress — driver will be notified instantly."
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                    }

                    // Clean Selectable Reason Cards
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        reasons.forEach { (en, mr, icon) ->
                            val active = selectedReason == en
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) Color(0xFFFEF2F2) else Color(0xFFF8FAFC),
                                border = BorderStroke(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) Color(0xFFDC2626) else Color(0xFFE2E8F0)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedReason = en }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (active) Color(0xFFFEE2E2) else Color(0xFFE2E8F0).copy(alpha = 0.65f),
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (active) Color(0xFFDC2626) else Color(0xFF475569),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isMarathi) mr else en,
                                        fontSize = 13.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) Color(0xFF991B1B) else Color(0xFF1E293B),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(if (active) Color(0xFFDC2626) else Color.Transparent)
                                            .border(
                                                width = if (active) 0.dp else 1.5.dp,
                                                color = if (active) Color.Transparent else Color(0xFFCBD5E1),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (selectedReason == "Other") {
                        OutlinedTextField(
                            value = customNote,
                            onValueChange = { customNote = it },
                            placeholder = {
                                Text(
                                    text = if (isMarathi) "तुमचे कारण लिहा (ऐच्छिक)" else "Write reason (optional)",
                                    fontSize = 12.5.sp
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Bold Side-by-Side Footer Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCancelDialog = false },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, Color(0xFFCBD5E1)),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text(
                                text = if (isMarathi) "सुरू ठेवा" else "Keep Trip",
                                color = Color(0xFF0F172A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = {
                                val finalReason = if (selectedReason == "Other" && customNote.isNotBlank()) {
                                    "Other: ${customNote.trim()}"
                                } else selectedReason
                                showCancelDialog = false
                                onCancelWithReason(finalReason)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            shape = RoundedCornerShape(12.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text(
                                text = if (isMarathi) "रद्द करा" else "Cancel Ride",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    when (ride.status) {
        "pending", "confirmed" -> {
            val infinite = rememberInfiniteTransition(label = "radar_search")
            val pulse1 by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
                label = "p1"
            )
            val pulse2 by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1800, delayMillis = 600, easing = LinearEasing), RepeatMode.Restart),
                label = "p2"
            )
            val pulse3 by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1800, delayMillis = 1200, easing = LinearEasing), RepeatMode.Restart),
                label = "p3"
            )
            val iconScale by infinite.animateFloat(
                initialValue = 0.92f,
                targetValue = 1.08f,
                animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "ic_scale"
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, PravasThemeColor.copy(alpha = 0.35f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.size(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxR = size.minDimension / 2f
                            listOf(pulse1, pulse2, pulse3).forEach { p ->
                                drawCircle(
                                    color = PravasThemeColor.copy(alpha = (1f - p) * 0.45f),
                                    radius = maxR * (0.28f + 0.72f * p),
                                    center = center
                                )
                            }
                            drawCircle(
                                color = PravasThemeColor.copy(alpha = 0.14f),
                                radius = maxR * 0.40f,
                                center = center
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = PravasThemeColor,
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(46.dp).scale(iconScale)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (ride.vehicleType.equals("Cab", ignoreCase = true)) Icons.Default.DirectionsCar else Icons.Default.LocalTaxi,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isMarathi) "जवळील ड्रायव्हर शोधत आहोत..." else "Searching for nearby drivers...",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        color = DarkSlate,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isMarathi) "ड्रायव्हर स्वीकारताच नाव, गाडी नंबर व PIN येथे दिसेल" else "Driver name, vehicle number & PIN will appear right here",
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    LinearProgressIndicator(
                        color = PravasThemeColor,
                        trackColor = Color(0xFFE0E7FF),
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50))
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${ride.pickupLocation ?: "Pickup"} → ${ride.dropLocation ?: "Drop"}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DarkSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "₹${ride.estimatedAmount.toInt()}",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PravasThemeColor
                            )
                        }
                    }

                    TextButton(onClick = { showCancelDialog = true }) {
                        Text(
                            text = if (isMarathi) "राईड रद्द करा" else "Cancel Trip",
                            color = Color(0xFFDC2626),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }

        "accepted", "in_progress" -> {
            val isStarted = ride.status == "in_progress"
            val bounceScale = remember(ride.bookingId, ride.status) { Animatable(0.4f) }
            LaunchedEffect(ride.bookingId, ride.status) {
                bounceScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                )
            }
            val pinPulse = rememberInfiniteTransition(label = "pin_pulse")
            val pinGlow by pinPulse.animateFloat(
                initialValue = 0.96f,
                targetValue = 1.03f,
                animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "pin_g"
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Clean Header Row: soft status pill + bold dark fare
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFDCFCE7)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF16A34A),
                                    modifier = Modifier.size(18.dp).scale(bounceScale.value)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    }
                                }
                                Text(
                                    text = if (isStarted) {
                                        if (isMarathi) "राईड सुरू आहे" else "Ride In Progress"
                                    } else {
                                        if (isMarathi) "ड्रायव्हर येत आहे" else "Driver On The Way"
                                    },
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF166534)
                                )
                            }
                        }
                        Text(
                            text = "₹${ride.estimatedAmount.toInt()}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            color = Color(0xFF0F172A)
                        )
                    }

                    HorizontalDivider(thickness = 0.8.dp, color = Color(0xFFF1F5F9))

                    // Driver Info + Indian Number Plate Badge + Call Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFEFF6FF),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF1D4ED8), modifier = Modifier.size(24.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = ride.driverName?.takeIf { it.isNotBlank() } ?: (if (isMarathi) "हिंगोली कनेक्ट ड्रायव्हर" else "Hingoli Connect Driver"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFFEF9C3),
                                border = BorderStroke(1.dp, Color(0xFFEAB308))
                            ) {
                                Text(
                                    text = (ride.driverVehicleNumber?.takeIf { it.isNotBlank() }
                                        ?: ride.driverVehicle?.takeIf { it.isNotBlank() }
                                        ?: ride.vehicleType
                                        ?: "MH-38"),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF1E293B),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        ride.driverPhone?.takeIf { it.isNotBlank() }?.let { phone ->
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF16A34A),
                                modifier = Modifier.size(42.dp).clickable { onCallDriver(phone) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Call, contentDescription = "Call Driver", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    // Clean 4-Digit Boxed OTP Tiles
                    if (!isStarted && !ride.ridePin.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = if (isMarathi) "राईड PIN" else "Start PIN",
                                        color = Color(0xFF0F172A),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp
                                    )
                                    Text(
                                        text = if (isMarathi) "ड्रायव्हरला सांगा" else "Share with driver",
                                        color = Color(0xFF64748B),
                                        fontSize = 10.5.sp
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ride.ridePin.toCharArray().forEach { digit ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.2.dp, Color(0xFF16A34A)),
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = digit.toString(),
                                                    color = Color(0xFF14532D),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 16.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Compact Pickup -> Drop & Outlined Cancel Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${ride.pickupLocation ?: "Pickup"} → ${ride.dropLocation ?: "Drop"}",
                            fontSize = 11.5.sp,
                            color = Color(0xFF475569),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFFECACA)),
                            modifier = Modifier.clickable { showCancelDialog = true }
                        ) {
                            Text(
                                text = if (isMarathi) "रद्द करा" else "Cancel",
                                color = Color(0xFFDC2626),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        "completed" -> {
            val scalePop = remember(ride.bookingId) { Animatable(0.4f) }
            LaunchedEffect(ride.bookingId) {
                scalePop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFECFDF5),
                border = BorderStroke(1.5.dp, Color(0xFF16A34A)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF16A34A),
                        modifier = Modifier.size(54.dp).scale(scalePop.value)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                    }
                    Text(
                        text = if (isMarathi) "राईड पूर्ण झाली!" else "Ride Completed!",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = Color(0xFF14532D)
                    )
                    Text(
                        text = "₹${ride.estimatedAmount.toInt()} • ${ride.dropLocation ?: ""}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF166534)
                    )
                    Button(
                        onClick = onDismissOrBookAgain,
                        colors = ButtonDefaults.buttonColors(containerColor = PravasThemeColor),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Text(
                            text = if (isMarathi) "नवीन राईड बुक करा" else "Book New Ride",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        else -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFFEF2F2),
                border = BorderStroke(1.5.dp, Color(0xFFDC2626)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isMarathi) "सध्या ड्रायव्हर उपलब्ध नाही" else "No Driver Accepted",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = Color(0xFF991B1B)
                    )
                    Text(
                        text = if (isMarathi) "कृपया पुन्हा बुक करून प्रयत्न करा." else "Please tap below to notify nearby drivers again.",
                        fontSize = 12.sp,
                        color = Color(0xFF7F1D1D),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onDismissOrBookAgain,
                        colors = ButtonDefaults.buttonColors(containerColor = PravasThemeColor),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Text(if (isMarathi) "पुन्हा बुक करा" else "Try Again", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

private data class TransportCatalogOption(
    val key: String,
    val titleMr: String,
    val titleEn: String,
    val subtitleMr: String,
    val subtitleEn: String,
    val priceTag: String,
    val bookingType: String,
    val imageUrl: String
)

@Composable
private fun TransportServiceCarousel(
    headline: String,
    options: List<TransportCatalogOption>,
    isMarathi: Boolean,
    accentColor: Color,
    onOptionClick: (TransportCatalogOption) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
    ) {
        Text(
            text = headline,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            color = DarkSlate,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(options, key = { it.key }) { opt ->
                Surface(
                    modifier = Modifier
                        .width(142.dp)
                        .clickable { onOptionClick(opt) },
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    shadowElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = opt.imageUrl,
                                contentDescription = if (isMarathi) opt.titleMr else opt.titleEn,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isMarathi) opt.titleMr else opt.titleEn,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = DarkSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isMarathi) opt.subtitleMr else opt.subtitleEn,
                            fontSize = 10.5.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accentColor.copy(alpha = 0.1f)
                        ) {
                            Text(
                                text = "${opt.priceTag} • ${if (isMarathi) "बुक करा" else "Book"}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingTimelineInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingContent: @Composable () -> Unit,
    trailingIcon: ImageVector,
    onTrailingClick: () -> Unit,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    suggestions: List<HingoliGeoPoint>,
    isExpanded: Boolean,
    popupWidthPx: Int,
    density: androidx.compose.ui.unit.Density,
    onDismiss: () -> Unit,
    onSelectSuggestion: (HingoliGeoPoint) -> Unit,
    isMarathi: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(20.dp),
                contentAlignment = Alignment.Center
            ) {
                leadingContent()
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 13.5.sp,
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
                        fontSize = 13.5.sp,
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
            IconButton(
                onClick = onTrailingClick,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Inline suggestions expanding directly from the active input row with zero extra space below
        AnimatedVisibility(
            visible = isExpanded && suggestions.isNotEmpty(),
            enter = expandVertically(animationSpec = tween(120)),
            exit = shrinkVertically(animationSpec = tween(90))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFAFAFF))
            ) {
                HorizontalDivider(color = Color(0xFFE5E7EB), thickness = 0.7.dp)
                suggestions.take(3).forEachIndexed { idx, spot ->
                    val title = if (isMarathi) spot.labelMr else spot.label
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectSuggestion(spot) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (idx < suggestions.take(3).lastIndex) {
                        HorizontalDivider(
                            color = BorderLight,
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(start = 36.dp, end = 12.dp)
                        )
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
                        if (!b.ridePin.isNullOrBlank() && b.status in listOf("pending", "confirmed", "accepted")) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFEFF6FF),
                                border = BorderStroke(1.dp, Primary.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "Ride Start PIN: ${b.ridePin}  (Share with driver)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PrimaryDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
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
