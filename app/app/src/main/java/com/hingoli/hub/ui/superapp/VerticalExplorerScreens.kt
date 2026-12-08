package com.hingoli.hub.ui.superapp

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import coil.compose.AsyncImage
import com.hingoli.hub.data.model.Listing
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.ListingCard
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

    LaunchedEffect(filter) {
        viewModel.loadNearby(filter)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Hingoli Near Me Explorer", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Gandhi Chowk • 19.7173°N, 77.1489°E", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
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
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceVariantLight,
                    border = BorderStroke(1.dp, Primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, tint = ErrorRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gandhi Chowk, Station Road, Akola Road & Basmath Naka", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PrimaryDark)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Live hyperlocal radar sorted by rank bid & distance in km", fontSize = 11.sp, color = TextSecondary)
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
                        "top_rated" to "4.0+ Rated",
                        "services" to "Services",
                        "food" to "Food",
                        "health" to "Doctors",
                        "b2b" to "Wholesale"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
            }

            items(uiState.nearbyListings, key = { it.listingId }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onListingClick(item.listingId) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = item.mainImageUrl ?: "https://via.placeholder.com/100",
                            contentDescription = item.title,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("#${item.rankPosition} ${item.title}", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (item.isVerified) Icon(Icons.Default.Verified, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(16.dp))
                            }
                            Text("${item.location ?: "Hingoli"} • ${item.distanceKm} km away", fontSize = 12.sp, color = Primary, fontWeight = FontWeight.Medium)
                            Text("★ ${item.avgRating} (${item.reviewCount} reviews)", fontSize = 11.sp, color = TextSecondary)
                        }
                        IconButton(onClick = {
                            val q = Uri.encode("${item.latitude},${item.longitude}(${item.title})")
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${item.latitude},${item.longitude}?q=$q")))
                        }) {
                            Icon(Icons.Default.Directions, contentDescription = "Navigate", tint = PrimaryDark)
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
            TopAppBar(
                title = { Text("Hingoli Food & Dining", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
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
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search hotels, dhabas, thali, sweets...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Thali", "Misal", "Dhaba", "Sweet", "Biryani", "Veg").forEach { tag ->
                        FilterChip(selected = filterTag == tag, onClick = { filterTag = tag }, label = { Text(tag, fontSize = 12.sp) })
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

    LaunchedEffect(Unit) {
        viewModel.loadHealthListings()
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
            TopAppBar(
                title = { Text("Hingoli Health & Doctors", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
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
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:108"))) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                    ) { Text("Ambulance 108", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:104"))) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                    ) { Text("Blood / Health 104", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }
            uiState.statusMessage?.let { msg ->
                item {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFECFDF5), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(10.dp), color = Color(0xFF065F46), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            items(uiState.healthListings, key = { it.listingId }) { listing ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ListingCard(listing = listing, onClick = { onListingClick(listing.listingId) })
                    Button(
                        onClick = { bookingDoctor = listing },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                    ) {
                        Text("Book Clinic Visit / Lab Slot", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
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
        Triple("Auto Rickshaw (Local)", "3 mins away • Fits 3", 50.0),
        Triple("E-Rickshaw (Eco)", "5 mins away • Fits 4", 35.0),
        Triple("Goods Mini-Truck (Chhota Hathi)", "Bulk items / shifting", 250.0),
        Triple("Bike Taxi", "Quick solo city ride", 25.0)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hingoli Autos & Goods Transport", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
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
            item {
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, BorderLight)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = pickup, onValueChange = { pickup = it }, label = { Text("Pickup Point") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = drop, onValueChange = { drop = it }, label = { Text("Drop Point") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                }
            }
            items(vehicles) { (name, sub, price) ->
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
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = if (active) PrimaryDark else TextSecondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                            Text(sub, fontSize = 11.sp, color = TextSecondary)
                        }
                        Text("₹${price.toInt()}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrimaryDark)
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
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    Text("Book Ride Now (₹${fare.toInt()} • Pay Cash / UPI)", fontWeight = FontWeight.Bold, color = Color.White)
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
    viewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    var bidTargetId by remember { mutableStateOf<Long?>(null) }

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
            TopAppBar(
                title = { Text("Hingoli Business Partner Hub", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                navigationIcon = { IconButton(onClick = onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryDark)
            )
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
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PrimaryDark,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Revenue Engine Overview", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                        Text("₹${summary?.platformRevenue?.toInt() ?: 0} Tracked Plan + Bid Value", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("₹199/mo Subscription • ₹99/step Bid • ₹99 Old Ad Fee", color = WarningOrange, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricBox("Active ₹199 Plans", "${summary?.activePlans ?: 0}", Modifier.weight(1f))
                    MetricBox("Boosted Listings", "${summary?.boostedCount ?: 0}", Modifier.weight(1f))
                    MetricBox("Bookings", "${summary?.totalBookings ?: 0}", Modifier.weight(1f))
                }
            }
            item {
                Button(onClick = onPostClick, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Primary)) {
                    Text("+ Add New Business / Service / Used Ad", fontWeight = FontWeight.Bold)
                }
            }
            item { Text("Live Competitor Rankings", fontWeight = FontWeight.Bold, color = PrimaryDark, fontSize = 15.sp) }
            items(summary?.listings ?: emptyList(), key = { it.listingId }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onListingClick(item.listingId) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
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
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = Color.White, border = BorderStroke(1.dp, BorderLight)) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PrimaryDark)
            Text(label, fontSize = 10.sp, color = TextSecondary)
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
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, BorderLight)) {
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
