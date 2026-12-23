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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.input.pointer.pointerInput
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
import com.hingoli.hub.data.settings.AppLanguage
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
            val qOk = search.isBlank() || com.hingoli.core.search.BilingualSearch.matches(search, l.title, l.description, l.location, l.categoryName)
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
        containerColor = CanvasLight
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
                    EmergencyQuickTile("Ambulance", "24x7 • ${com.hingoli.core.config.HingoliRemoteConfigStore.current.helplinePhone("ambulance")}", Icons.Default.LocalHospital, ErrorRed, Modifier.weight(1f)) {
                        val ph = com.hingoli.core.config.HingoliRemoteConfigStore.current.helplinePhone("ambulance")
                        if (ph.isNotBlank()) context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$ph")))
                    }
                    EmergencyQuickTile("Blood Bank", "Helpline • ${com.hingoli.core.config.HingoliRemoteConfigStore.current.helplinePhone("blood_bank")}", Icons.Default.Bloodtype, StatusError, Modifier.weight(1f)) {
                        val ph = com.hingoli.core.config.HingoliRemoteConfigStore.current.helplinePhone("blood_bank")
                        if (ph.isNotBlank()) context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$ph")))
                    }
                    EmergencyQuickTile("Civil Hospital", "Hingoli OPD", Icons.Default.MedicalServices, Primary, Modifier.weight(1f)) {
                        val ph = com.hingoli.core.config.HingoliRemoteConfigStore.current.helplinePhone("civil_hospital")
                        if (ph.isNotBlank()) context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$ph")))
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
                    Surface(shape = RoundedCornerShape(10.dp), color = StatusSuccessBg, modifier = Modifier.fillMaxWidth()) {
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
            Text(subtitle, fontSize = 10.sp, color = tint, fontWeight = FontWeight.SemiBold, maxLines = 1)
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
    var selectedVehicleKey by remember { mutableStateOf("Bike") }
    val rideSettingsRemote = com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState().value.rideSettings
    val bikeFixedPax = rideSettingsRemote.bikeFixedPax.coerceAtLeast(1)
    val autoFixedPax = rideSettingsRemote.autoFixedPax.coerceAtLeast(1)
    val cabFixedPax = rideSettingsRemote.cabFixedPax.coerceAtLeast(1)
    var isUserInteractingWithMap by remember { mutableStateOf(false) }
    var liveGpsPoint by remember { mutableStateOf<HingoliGeoPoint?>(sharedGps) }
    var hasAutoSnappedGps by remember { mutableStateOf(sharedGps != null) }
    var isPickupClearedByUser by remember { mutableStateOf(false) }
    var pendingGpsSnap by remember { mutableStateOf(false) }
    var temporaryFocusPickup by remember { mutableStateOf(false) }
    var gpsFocusNonce by remember { mutableIntStateOf(0) }
    var validationTip by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    // Just-in-time permissions: never blast location/mic/notification prompts on Ride tab entry.
    // Location is requested softly only when user taps GPS/pickup location; Mic only on in-app call.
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
        isMarathi = isMarathi,
        continuousTracking = true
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
            searchSuggestions = HINGOLI_LANDMARKS.take(12)
        } else {
            delay(180)
            searchSuggestions = searchHingoliPlaces(context, activeSearchQuery).take(12)
        }
    }

    val distanceKm = remember(pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, routeDistanceKm) {
        val dpPt = dropPoint ?: return@remember 0.0
        routeDistanceKm ?: calculateDistanceKm(pickupPoint, dpPt)
    }
    val etaMins = remember(distanceKm, routeDurationMins) {
        if (distanceKm <= 0.0) 0 else routeDurationMins ?: kotlin.math.round(distanceKm * 3.4).toInt().coerceIn(4, 45)
    }
    val bikeFare = remember(distanceKm, pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, uiState.rideFareConfig) {
        val baseFallback = if (distanceKm <= 0.0) 15.0 else calculateBikeFare(distanceKm)
        viewModel.calculateDynamicFare("bike", distanceKm, pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, baseFallback, bikeFixedPax)
    }
    val autoFare = remember(distanceKm, pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, uiState.rideFareConfig) {
        val baseFallback = if (distanceKm <= 0.0) 20.0 else calculateAutoFare(distanceKm)
        viewModel.calculateDynamicFare("auto", distanceKm, pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, baseFallback, autoFixedPax)
    }
    val cabFare = remember(distanceKm, pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, uiState.rideFareConfig) {
        val baseFallback = if (distanceKm <= 0.0) 60.0 else calculateCabFare(distanceKm)
        viewModel.calculateDynamicFare("cab", distanceKm, pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, dropPoint?.lng, baseFallback, cabFixedPax)
    }

    val showRates = pickupText.isNotBlank() && dropPoint != null

    val selectedFare = when (selectedVehicleKey) {
        "Bike" -> bikeFare
        "Cab" -> cabFare
        else -> autoFare
    }
    val selectedVehicleLabel = when (selectedVehicleKey) {
        "Bike" -> if (isMarathi) "बाईक" else "Bike"
        "Cab" -> if (isMarathi) "कॅब" else "Cab"
        else -> if (isMarathi) "ऑटो" else "Auto"
    }

    val formatDropEta: (Int) -> String = { minsAhead ->
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.MINUTE, minsAhead.coerceAtLeast(1))
        val dropStr = java.text.SimpleDateFormat("h:mm a", java.util.Locale.US).format(cal.time).lowercase(java.util.Locale.US)
        if (isMarathi) "$minsAhead मि. • ड्रॉप $dropStr" else "$minsAhead mins • Drop $dropStr"
    }
    val bikeEtaText = if (etaMins > 0) formatDropEta((etaMins + rideSettingsRemote.bikeEtaOffsetMins).coerceAtLeast(2)) else formatDropEta(4)
    val autoEtaText = if (etaMins > 0) formatDropEta((etaMins + rideSettingsRemote.autoEtaOffsetMins).coerceAtLeast(3)) else formatDropEta(5)
    val cabEtaText = if (etaMins > 0) formatDropEta((etaMins + rideSettingsRemote.cabEtaOffsetMins).coerceAtLeast(4)) else formatDropEta(6)

    val vehicles = listOf(
        Triple("Bike", if (isMarathi) "बाईक" else "Bike", R.drawable.ic_hc_bike) to Pair(bikeFare, bikeEtaText),
        Triple("Auto", if (isMarathi) "ऑटो" else "Auto", R.drawable.ic_hc_auto) to Pair(autoFare, autoEtaText),
        Triple("Cab", if (isMarathi) "कॅब / कार" else "Cab", R.drawable.ic_hc_cab) to Pair(cabFare, cabEtaText)
    )

    val remoteCfgForTempo by com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState()
    val tempoOptions = remember(remoteCfgForTempo.transportCatalog) {
        val base = "https://hingoliconnect.in/uploads/r2_webp/assets/travel/"
        val remoteTempos = remoteCfgForTempo.transportCatalog.filter { it.catalogType == "tempo" }
        if (remoteTempos.isNotEmpty()) {
            remoteTempos.map { item ->
                val fallbackUrl = when (item.code) {
                    "TataAce" -> "${base}tempo_ace.webp"
                    "BoleroPickup" -> "${base}tempo_pickup.webp"
                    "Eicher" -> "${base}tempo_eicher.webp"
                    "CargoAuto" -> "${base}tempo_cargo_auto.webp"
                    else -> "${base}tempo_ace.webp"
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
                TransportCatalogOption("TataAce", "छोटा हत्ती (Ace)", "Tata Ace", "750 kg • घर/दुकान", "750 kg • Mini Truck", "₹250+", "tempo", "${base}tempo_ace.webp"),
                TransportCatalogOption("BoleroPickup", "बोलेरो पिकअप", "Bolero Pik-Up", "1,500 kg • मोठे सामान", "1,500 kg • Heavy", "₹450+", "tempo", "${base}tempo_pickup.webp"),
                TransportCatalogOption("Eicher", "आयशर टेम्पो", "Eicher Container", "3,000 kg • कंटेनर", "3,000 kg • Container", "₹900+", "tempo", "${base}tempo_eicher.webp"),
                TransportCatalogOption("CargoAuto", "लोडिंग ऑटो", "Ape Cargo Auto", "500 kg • शहर लोडिंग", "500 kg • City Cargo", "₹180+", "tempo", "${base}tempo_cargo_auto.webp")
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
                        Text("${if (isMarathi) itemOpt.subtitleMr else itemOpt.subtitleEn} • ${itemOpt.priceTag}", fontSize = 11.sp, color = PravasThemeColor, fontWeight = FontWeight.SemiBold)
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
                        placeholder = { Text(if (isMarathi) "कोठे पाठवायचे / जायचे आहे?" else "Destination / details", fontSize = 12.sp) },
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
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            border = BorderStroke(0.5.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 20.dp)
                        .width(2.dp)
                        .height(34.dp)
                ) {
                    drawLine(
                        color = DisabledButton,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width / 2f, size.height),
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    // Pickup row — tap anywhere or pencil icon opens exclusive full-screen location search
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeField = "pickup"
                                isEditingSearch = true
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = pickupText.ifBlank {
                                if (!isPickupClearedByUser && locationTracker.hasPermission && !hasAutoSnappedGps) {
                                    if (isMarathi) "तुमचे अचूक लोकेशन शोधत आहे..." else "Detecting exact location..."
                                } else {
                                    if (isMarathi) "पिकअप ठिकाण निवडा..." else "Pickup location..."
                                }
                            },
                            fontSize = 13.5.sp,
                            fontWeight = if (pickupText.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (pickupText.isNotBlank()) DarkSlate else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit pickup",
                            tint = TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    HorizontalDivider(
                        color = BorderLight,
                        thickness = 0.8.dp,
                        modifier = Modifier.padding(start = 42.dp, end = 12.dp)
                    )

                    // Drop row — tap anywhere or pencil icon opens exclusive full-screen location search
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeField = "drop"
                                temporaryFocusPickup = false
                                isEditingSearch = true
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = dropText.ifBlank {
                                if (isMarathi) "कोठे जायचे आहे?" else "Where to?"
                            },
                            fontSize = 13.5.sp,
                            fontWeight = if (dropText.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (dropText.isNotBlank()) DarkSlate else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit drop",
                            tint = TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadRideFareConfig()
    }

    // Live Firebase RTDB captain pins (pure RTDB — zero REST polling!)
    DisposableEffect(Unit) {
        val detach = com.hingoli.hub.ui.call.ConsumerRtdbLive.observeOnlineCaptains(
            onUpdate = { list -> viewModel.setOnlineCaptainsFromRtdb(list) }
        )
        onDispose { detach() }
    }

    // Live Firebase RTDB ride status listener (pure RTDB — zero REST polling!)
    val activeRide = uiState.activeRideBooking
    DisposableEffect(activeRide?.bookingId, activeRide?.status) {
        val ride = activeRide ?: return@DisposableEffect onDispose {}
        if (ride.status !in listOf("pending", "confirmed", "accepted", "in_progress")) {
            return@DisposableEffect onDispose {}
        }
        var lastSeen = ride.status
        var detach: () -> Unit = {}
        val job = coroutineScope.launch {
            if (viewModel.ensureRtdbSignedIn()) {
                detach = com.hingoli.hub.ui.call.ConsumerRtdbLive.observeRideStatus(ride.bookingId) { newStatus ->
                    if (newStatus != lastSeen) {
                        lastSeen = newStatus
                        viewModel.pollActiveRideBooking(ride.bookingId)
                    }
                }
            }
        }
        onDispose {
            job.cancel()
            detach()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        userScrollEnabled = !isUserInteractingWithMap,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .background(CanvasLight),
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
                                isBike = c.role == "bike_rider" || c.role == "captain_bike",
                                headingDeg = c.heading,
                                label = c.businessName?.ifBlank { c.name } ?: c.name,
                                etaLabel = "Live • ${c.vehicleType ?: c.role.removePrefix("captain_").removeSuffix("_rider").removeSuffix("_driver").uppercase()} ★${c.rating}"
                            )
                        }
                    }
                    // Live Captain -> Pickup approach route + ETA badge when ride is accepted (plus polyline trim during in_progress)
                    var captainApproachPoints by remember { mutableStateOf<List<HingoliGeoPoint>>(emptyList()) }
                    var captainApproachEtaMins by remember { mutableIntStateOf(0) }
                    var captainApproachDistKm by remember { mutableDoubleStateOf(0.0) }
                    val activeRideForMap = uiState.activeRideBooking
                    val assignedCapForMap = remember(activeRideForMap?.assignedPartnerId, uiState.onlineCaptains) {
                        val pid = activeRideForMap?.assignedPartnerId ?: return@remember null
                        uiState.onlineCaptains.firstOrNull { it.partnerId == pid }
                    }
                    LaunchedEffect(activeRideForMap?.status, assignedCapForMap?.lat, assignedCapForMap?.lng, pickupPoint.lat, pickupPoint.lng) {
                        if (activeRideForMap?.status == "accepted" && assignedCapForMap != null) {
                            val r = runCatching {
                                fetchRoadRoute(
                                    HingoliGeoPoint(assignedCapForMap.lat, assignedCapForMap.lng, "Captain"),
                                    pickupPoint
                                )
                            }.getOrNull()
                            captainApproachPoints = r?.points.orEmpty()
                            captainApproachEtaMins = r?.durationMins ?: 0
                            captainApproachDistKm = r?.distanceKm ?: 0.0
                        } else {
                            captainApproachPoints = emptyList()
                            captainApproachEtaMins = 0
                            captainApproachDistKm = 0.0
                        }
                    }
                    // Trim already-driven polyline segments behind assigned captain during in_progress
                    val trimmedRoutePoints = remember(routePoints, activeRideForMap?.status, assignedCapForMap?.lat, assignedCapForMap?.lng) {
                        if (activeRideForMap?.status == "in_progress" && assignedCapForMap != null && routePoints.size >= 3) {
                            val cPt = HingoliGeoPoint(assignedCapForMap.lat, assignedCapForMap.lng, "")
                            val nearestIdx = routePoints.indices.minByOrNull { i -> calculateDistanceKm(cPt, routePoints[i]) } ?: 0
                            if (nearestIdx in 1 until routePoints.lastIndex) routePoints.subList(nearestIdx, routePoints.size) else routePoints
                        } else {
                            routePoints
                        }
                    }
                    // Zero-driver demand logging (once per pickup + vehicle check)
                    val matchingOnlineCount = remember(uiState.onlineCaptains, selectedVehicleKey) {
                        uiState.onlineCaptains.count { c ->
                            when (selectedVehicleKey) {
                                "Bike" -> c.role.contains("bike")
                                "Cab" -> c.role.contains("cab")
                                else -> c.role.contains("auto")
                            }
                        }
                    }
                    LaunchedEffect(showRates, selectedVehicleKey, pickupPoint.lat, pickupPoint.lng, matchingOnlineCount) {
                        if (showRates && matchingOnlineCount == 0 && activeRideForMap == null) {
                            viewModel.logZeroDriverDemand(
                                vehicleType = selectedVehicleKey,
                                pickupLat = pickupPoint.lat,
                                pickupLng = pickupPoint.lng,
                                pickupLabel = pickupPoint.label,
                                onlineCount = 0
                            )
                        }
                    }
                    // Closest online rider within server max_rider_zoom_radius_km (prefers selected vehicle type)
                    val maxZoomRiderKm = rideSettingsRemote.maxRiderZoomRadiusKm.coerceIn(0.5, 25.0)
                    val closestRiderBoundsPoint = remember(uiState.onlineCaptains, selectedVehicleKey, pickupPoint.lat, pickupPoint.lng, dropPoint?.lat, maxZoomRiderKm) {
                        if (dropPoint == null || uiState.onlineCaptains.isEmpty()) null
                        else {
                            val matching = uiState.onlineCaptains.filter { c ->
                                when (selectedVehicleKey) {
                                    "Bike" -> c.role.contains("bike")
                                    "Cab" -> c.role.contains("cab")
                                    else -> c.role.contains("auto")
                                }
                            }
                            val pool = matching.ifEmpty { uiState.onlineCaptains }
                            pool.map { c -> HingoliGeoPoint(c.lat, c.lng, c.name) to calculateDistanceKm(pickupPoint, HingoliGeoPoint(c.lat, c.lng, "")) }
                                .filter { (_, d) -> d <= maxZoomRiderKm }
                                .minByOrNull { (_, d) -> d }
                                ?.first
                        }
                    }
                    // Focus map cleanly on Captain -> Pickup when ride is accepted!
                    val focusPickupForApproach = (activeRideForMap?.status == "accepted" && assignedCapForMap != null)
                    HingoliMapView(
                        modifier = Modifier.fillMaxSize(),
                        centerPoint = if (focusPickupForApproach && assignedCapForMap != null) {
                            HingoliGeoPoint(
                                (assignedCapForMap.lat + pickupPoint.lat) / 2.0,
                                (assignedCapForMap.lng + pickupPoint.lng) / 2.0,
                                pickupPoint.label
                            )
                        } else if (temporaryFocusPickup) pickupPoint else if (activeField == "drop") (dropPoint ?: pickupPoint) else pickupPoint,
                        pickupPoint = pickupPoint,
                        dropPoint = dropPoint,
                        routePoints = trimmedRoutePoints,
                        captainApproachPoints = captainApproachPoints,
                        extraBoundsPoint = closestRiderBoundsPoint,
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
                        onRequestGpsClick = null,
                        onMapTouchStateChanged = { touching -> isUserInteractingWithMap = touching }
                    )

                    // FLOATING TOP HEADER + TIMELINE PICKUP/DROP CARD + BACK BUTTON ONLY
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        pickupDropTimelineCard()

                        Spacer(modifier = Modifier.height(8.dp))

                        if (onBackClick != null) {
                            Surface(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable { onBackClick() },
                                shape = CircleShape,
                                color = Color.White,
                                shadowElevation = 6.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = DarkSlate,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (focusPickupForApproach && captainApproachEtaMins > 0) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp),
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF15803D),
                            shadowElevation = 6.dp
                        ) {
                            Text(
                                text = if (isMarathi) {
                                    "कॅप्टन $captainApproachEtaMins मि. (${String.format(java.util.Locale.US, "%.1f", captainApproachDistKm)} किमी) मध्ये येत आहे"
                                } else {
                                    "Arriving in $captainApproachEtaMins min • ${String.format(java.util.Locale.US, "%.1f", captainApproachDistKm)} km"
                                },
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Server-driven Free Wait Timer countdown when captain marks arrived
                    if (activeRideForMap?.status == "accepted" && !activeRideForMap.arrivedAt.isNullOrBlank()) {
                        val freeWaitSecs = com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState().value.rapidoSettings.freeWaitSeconds.coerceAtLeast(30)
                        var secsLeft by remember(activeRideForMap.arrivedAt, freeWaitSecs) { mutableIntStateOf(freeWaitSecs) }
                        LaunchedEffect(activeRideForMap.arrivedAt, freeWaitSecs) {
                            val parsedMs = runCatching {
                                java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
                                    .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                                    .parse(activeRideForMap.arrivedAt)?.time
                            }.getOrNull()
                            while (true) {
                                val elapsed = if (parsedMs != null) ((System.currentTimeMillis() - parsedMs) / 1000L).toInt().coerceAtLeast(0) else 0
                                secsLeft = (freeWaitSecs - elapsed).coerceAtLeast(0)
                                kotlinx.coroutines.delay(1000L)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp),
                            shape = RoundedCornerShape(999.dp),
                            color = if (secsLeft > 0) Color(0xFF0EA5E9) else Color(0xFFDC2626),
                            shadowElevation = 6.dp
                        ) {
                            val mm = secsLeft / 60
                            val ss = secsLeft % 60
                            Text(
                                text = if (secsLeft > 0) {
                                    if (isMarathi) "कॅप्टन पोहोचला! मोफत प्रतीक्षा: $mm:${String.format(java.util.Locale.US, "%02d", ss)}"
                                    else "Captain Arrived! Free wait: $mm:${String.format(java.util.Locale.US, "%02d", ss)}"
                                } else {
                                    if (isMarathi) "मोफत प्रतीक्षा वेळ संपली" else "Free wait time ended"
                                },
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // SINGLE BLUE-DOT RELOCATE BUTTON AT BOTTOM-RIGHT OF MAP JUST ABOVE CARDS
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 38.dp)
                            .size(42.dp)
                            .clickable { triggerPickupGpsDetect() },
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 6.dp,
                        border = BorderStroke(0.6.dp, BorderLight)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "Recenter to my location",
                                tint = Color(0xFF1A73E8),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                // OVERLAPPING ROUNDED RIDE SHEET (Seamless #F8FAFC canvas without bottom shadow break)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 370.dp),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = CanvasLight,
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        var isVehiclesCollapsed by remember { mutableStateOf(false) }
                        var dragAccum by remember { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable(enabled = activeRide == null) {
                                    isVehiclesCollapsed = !isVehiclesCollapsed
                                }
                                .pointerInput(activeRide == null) {
                                    if (activeRide != null) return@pointerInput
                                    detectVerticalDragGestures(
                                        onDragStart = { dragAccum = 0f },
                                        onDragEnd = {
                                            if (dragAccum > 24f) isVehiclesCollapsed = true
                                            else if (dragAccum < -24f) isVehiclesCollapsed = false
                                            dragAccum = 0f
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            dragAccum += dragAmount
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(4.5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (isVehiclesCollapsed) PravasThemeColor else Color(0xFFCBD5E1))
                            )
                        }

                        if (activeRide == null) {
                            val cleanStatus = uiState.statusMessage?.takeUnless {
                                it.contains("Searching for", ignoreCase = true) || it.contains("drivers alerted", ignoreCase = true)
                            }
                            (cleanStatus ?: validationTip)?.let { msg ->
                                Surface(shape = RoundedCornerShape(10.dp), color = StatusSuccessBg, modifier = Modifier.fillMaxWidth()) {
                                    Text(msg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), color = Color(0xFF065F46), fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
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
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    vehicles.forEach { (headerTuple, meta) ->
                                        val (key, title, imgRes) = headerTuple
                                        val (fareAmt, etaDropText) = meta
                                        val active = selectedVehicleKey == key
                                        val fixedPersons = when (key) {
                                            "Bike" -> bikeFixedPax
                                            "Cab" -> cabFixedPax
                                            else -> autoFixedPax
                                        }
                                        val rideTagline = when (key) {
                                            "Bike" -> if (isMarathi) "जलद बाईक राईड" else "Quick Bike rides"
                                            "Cab" -> if (isMarathi) "आरामदायी एसी कॅब" else "Comfortable AC Cab"
                                            else -> if (isMarathi) "विश्वासार्ह ऑटो राईड" else "Hassle-free Auto rides"
                                        }
                                        AnimatedVisibility(visible = !isVehiclesCollapsed || active) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedVehicleKey = key
                                                    if (isVehiclesCollapsed) isVehiclesCollapsed = false
                                                },
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color.White,
                                            border = BorderStroke(
                                                width = if (active) 1.6.dp else 1.dp,
                                                color = if (active) Color(0xFF1E293B) else BorderLight
                                            ),
                                            shadowElevation = if (active) 2.dp else 0.dp
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val remoteIconUrl = when (key) {
                                                    "Bike" -> remoteCfgForTempo.assets.bikeIconUrl
                                                    "Cab" -> remoteCfgForTempo.assets.cabIconUrl
                                                    else -> remoteCfgForTempo.assets.autoIconUrl
                                                }
                                                val fallbackPainter = painterResource(id = imgRes)
                                                coil.compose.AsyncImage(
                                                    model = remoteIconUrl,
                                                    placeholder = fallbackPainter,
                                                    error = fallbackPainter,
                                                    fallback = fallbackPainter,
                                                    contentDescription = title,
                                                    modifier = Modifier.size(width = if (active) 56.dp else 50.dp, height = if (active) 42.dp else 38.dp),
                                                    contentScale = ContentScale.Fit
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = title,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = if (active) 15.5.sp else 14.5.sp,
                                                            color = DarkSlate,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Person,
                                                                contentDescription = "Persons",
                                                                tint = DarkSlate.copy(alpha = 0.72f),
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Text(
                                                                text = "$fixedPersons",
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = DarkSlate.copy(alpha = 0.78f)
                                                            )
                                                        }
                                                    }
                                                    if (active) {
                                                        Text(
                                                            text = rideTagline,
                                                            fontSize = 12.sp,
                                                            color = TextSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        text = if (showRates) etaDropText else (if (isMarathi) "जवळ उपलब्ध" else "Available nearby"),
                                                        fontSize = 11.5.sp,
                                                        color = TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                if (showRates) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = "₹${fareAmt.toInt()}",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 17.sp,
                                                        color = DarkSlate
                                                    )
                                                }
                                            }
                                        }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    val isBikeSelected = selectedVehicleKey == "Bike"
                                    val bikeBg = runCatching { Color(android.graphics.Color.parseColor(rideSettingsRemote.bikeCtaBgHex)) }.getOrDefault(Color(0xFFFACC15))
                                    val bikeFg = runCatching { Color(android.graphics.Color.parseColor(rideSettingsRemote.bikeCtaTextHex)) }.getOrDefault(Color(0xFF0F172A))
                                    val defaultBg = runCatching { Color(android.graphics.Color.parseColor(rideSettingsRemote.defaultCtaBgHex)) }.getOrDefault(PravasThemeColor)
                                    val ctaBgColor = if (isBikeSelected) bikeBg else defaultBg
                                    val ctaTextColor = if (isBikeSelected) bikeFg else Color.White

                                    Button(
                                        onClick = {
                                            val dpPt = dropPoint
                                            if (pickupText.isBlank()) {
                                                activeField = "pickup"
                                                isEditingSearch = true
                                                validationTip = if (isMarathi) "कृपया पिकअप ठिकाण निवडा" else "Enter pickup location"
                                            } else if (dpPt == null) {
                                                activeField = "drop"
                                                isEditingSearch = true
                                                validationTip = if (isMarathi) "कृपया ड्रॉप ठिकाण निवडा" else "Select drop location"
                                            } else {
                                                validationTip = null
                                                // Save recent drop for 1-tap re-booking (max 5)
                                                runCatching {
                                                    val prefs = context.getSharedPreferences("hc_recent_drops", android.content.Context.MODE_PRIVATE)
                                                    val entry = "${dpPt.label}|${dpPt.labelMr}|${dpPt.lat}|${dpPt.lng}"
                                                    val prev = prefs.getString("items", "").orEmpty().split("\n").filter { it.isNotBlank() && it != entry }
                                                    prefs.edit().putString("items", (listOf(entry) + prev).take(5).joinToString("\n")).apply()
                                                }
                                                val passengerCount = when (selectedVehicleKey) {
                                                    "Bike" -> bikeFixedPax
                                                    "Cab" -> cabFixedPax
                                                    else -> autoFixedPax
                                                }
                                                viewModel.createBooking(
                                                    listingTitle = selectedVehicleLabel,
                                                    bookingType = "transport",
                                                    selectedItems = "$selectedVehicleLabel • $passengerCount ${if (isMarathi) "व्यक्ती" else "Persons"} (${pickupPoint.label} -> ${dpPt.label}, ${String.format(java.util.Locale.US, "%.1f", distanceKm)} km)",
                                                    scheduledDate = "Now",
                                                    timeSlot = "~$etaMins mins",
                                                    pickupLocation = pickupPoint.label,
                                                    dropLocation = dpPt.label,
                                                    vehicleType = selectedVehicleKey,
                                                    passengerCount = passengerCount,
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
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ctaBgColor,
                                            contentColor = ctaTextColor
                                        )
                                    ) {
                                        Text(
                                            text = when {
                                                showRates && isMarathi -> "$selectedVehicleLabel बुक करा • ₹${selectedFare.toInt()}"
                                                showRates -> "Book $selectedVehicleKey • ₹${selectedFare.toInt()}"
                                                isMarathi -> "$selectedVehicleLabel बुक करा"
                                                else -> "Book $selectedVehicleKey"
                                            },
                                            fontWeight = FontWeight.Bold,
                                            color = ctaTextColor,
                                            fontSize = 14.sp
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
                                    onShareLiveRide = {
                                        viewModel.shareActiveRideBooking(currentRide.bookingId) { shareUrl ->
                                            val msg = if (isMarathi) {
                                                "हिंगोली कनेक्ट — माझी लाईव्ह राईड ट्रॅक करा:\n$shareUrl"
                                            } else {
                                                "Track my live Hingoli Connect ride:\n$shareUrl"
                                            }
                                            runCatching {
                                                val send = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, msg)
                                                }
                                                context.startActivity(Intent.createChooser(send, "Share Ride"))
                                            }
                                        }
                                    },
                                    onBoostTip = { addTip ->
                                        viewModel.boostActiveRideTip(currentRide.bookingId, addTip)
                                    },
                                    onRateRide = { stars, tags, tip, done ->
                                        viewModel.rateActiveRideBooking(currentRide.bookingId, stars, tags, tip, done)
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

    // EXCLUSIVE FULL-SCREEN LOCATION SEARCH EXPERIENCE (Zoom-in transition + generous auto-suggestions)
    androidx.compose.animation.AnimatedVisibility(
        visible = isEditingSearch,
        enter = fadeIn(tween(180)) + androidx.compose.animation.slideInVertically(
            animationSpec = tween(220),
            initialOffsetY = { it / 14 }
        ),
        exit = fadeOut(tween(150)) + androidx.compose.animation.slideOutVertically(
            animationSpec = tween(180),
            targetOffsetY = { it / 14 }
        )
    ) {
        androidx.activity.compose.BackHandler(enabled = isEditingSearch) {
            isEditingSearch = false
            focusManager.clearFocus()
        }

        LaunchedEffect(isEditingSearch, activeField) {
            if (isEditingSearch) {
                delay(120)
                runCatching {
                    if (activeField == "pickup") pickupFocusRequester.requestFocus()
                    else dropFocusRequester.requestFocus()
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clickable {
                                isEditingSearch = false
                                focusManager.clearFocus()
                            },
                        shape = CircleShape,
                        color = SurfaceMuted
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Close search",
                                tint = DarkSlate,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = if (activeField == "pickup") {
                            if (isMarathi) "पिकअप ठिकाण निवडा" else "Select Pickup Location"
                        } else {
                            if (isMarathi) "कोठे जायचे आहे?" else "Where are you going?"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DarkSlate
                    )
                }

                // Connected Pickup + Drop Editable Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Pickup input
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (activeField == "pickup") Color(0xFFF0FDF4) else Color.White)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(SuccessGreen.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(SuccessGreen)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            BasicTextField(
                                value = pickupText,
                                onValueChange = {
                                    hasAutoSnappedGps = true
                                    isPickupClearedByUser = it.isEmpty()
                                    activeField = "pickup"
                                    pickupText = it
                                },
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    color = DarkSlate,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(SuccessGreen),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(pickupFocusRequester)
                                    .onFocusChanged { if (it.isFocused) activeField = "pickup" },
                                decorationBox = { inner ->
                                    if (pickupText.isEmpty()) {
                                        Text(
                                            text = if (isMarathi) "पिकअप ठिकाण टाइप करा..." else "Type pickup location...",
                                            color = TextSecondary,
                                            fontSize = 14.5.sp
                                        )
                                    }
                                    inner()
                                }
                            )
                            if (pickupText.isNotEmpty() && activeField == "pickup") {
                                IconButton(
                                    onClick = {
                                        hasAutoSnappedGps = true
                                        isPickupClearedByUser = true
                                        pickupText = ""
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        HorizontalDivider(color = BorderLight, thickness = 0.8.dp)

                        // Drop input
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (activeField == "drop") Color(0xFFFEF2F2) else Color.White)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            BasicTextField(
                                value = dropText,
                                onValueChange = {
                                    activeField = "drop"
                                    temporaryFocusPickup = false
                                    dropText = it
                                },
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    color = DarkSlate,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(ErrorRed),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(dropFocusRequester)
                                    .onFocusChanged {
                                        if (it.isFocused) {
                                            activeField = "drop"
                                            temporaryFocusPickup = false
                                        }
                                    },
                                decorationBox = { inner ->
                                    if (dropText.isEmpty()) {
                                        Text(
                                            text = if (isMarathi) "ड्रॉप ठिकाण टाइप करा..." else "Type drop location...",
                                            color = TextSecondary,
                                            fontSize = 14.5.sp
                                        )
                                    }
                                    inner()
                                }
                            )
                            if (dropText.isNotEmpty() && activeField == "drop") {
                                IconButton(
                                    onClick = {
                                        dropText = ""
                                        dropPoint = null
                                        routePoints = emptyList()
                                        routeDistanceKm = null
                                        routeDurationMins = null
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Action Pills: Use Current GPS + Pick on Map
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                triggerPickupGpsDetect()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(0.8.dp, Color(0xFFBFDBFE))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, tint = Color(0xFF1A73E8), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMarathi) "सध्याचे लोकेशन" else "Current GPS",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E3A8A),
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                isEditingSearch = false
                                focusManager.clearFocus()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceMuted,
                        border = BorderStroke(0.8.dp, BorderLight)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null, tint = DarkSlate, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMarathi) "नकाशावर निवडा" else "Pick on Map",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkSlate,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 1-Tap Recent Drops (max 5) when search query is blank
                val recentDrops = remember(activeSearchQuery) {
                    if (activeSearchQuery.isNotBlank()) emptyList()
                    else runCatching {
                        context.getSharedPreferences("hc_recent_drops", android.content.Context.MODE_PRIVATE)
                            .getString("items", "").orEmpty()
                            .split("\n")
                            .filter { it.isNotBlank() }
                            .mapNotNull { line ->
                                val parts = line.split("|")
                                if (parts.size >= 4) {
                                    val lt = parts[2].toDoubleOrNull()
                                    val lg = parts[3].toDoubleOrNull()
                                    if (lt != null && lg != null) HingoliGeoPoint(lt, lg, parts[0], parts[1]) else null
                                } else null
                            }
                    }.getOrDefault(emptyList())
                }
                if (recentDrops.isNotEmpty() && activeSearchQuery.isBlank()) {
                    Text(
                        text = if (isMarathi) "मागील ठिकाणे (Recent)" else "Recent Drops",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentDrops.forEach { spot ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFFF1F5F9),
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.clickable {
                                    if (activeField == "pickup") {
                                        hasAutoSnappedGps = true
                                        isPickupClearedByUser = false
                                        pickupPoint = spot
                                        pickupText = if (isMarathi) spot.labelMr else spot.label
                                        activeField = "drop"
                                        activeSearchQuery = ""
                                    } else {
                                        dropPoint = spot
                                        dropText = if (isMarathi) spot.labelMr else spot.label
                                        activeSearchQuery = ""
                                        isEditingSearch = false
                                        focusManager.clearFocus()
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = Color(0xFF475569), modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = (if (isMarathi) spot.labelMr else spot.label).substringBefore(","),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Text(
                    text = if (activeSearchQuery.isBlank()) {
                        if (isMarathi) "हिंगोलीतील लोकप्रिय ठिकाणे" else "Popular places in Hingoli"
                    } else {
                        if (isMarathi) "शोध परिणाम (${searchSuggestions.size})" else "Suggestions (${searchSuggestions.size})"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )

                // Dedicated Full-Height Suggestions List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    if (searchSuggestions.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp, horizontal = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isMarathi) "कोणतेही ठिकाण आढळले नाही — दुसरे नाव टाइप करा किंवा नकाशावर निवडा." else "No places found — try another name or pick on the map.",
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        items(searchSuggestions, key = { "${it.label}_${it.lat}_${it.lng}" }) { spot ->
                            val primaryTitle = if (isMarathi) spot.labelMr else spot.label
                            val secondarySub = if (isMarathi) spot.label else "Hingoli, Maharashtra"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (activeField == "pickup") {
                                            hasAutoSnappedGps = true
                                            isPickupClearedByUser = false
                                            pickupPoint = spot
                                            pickupText = primaryTitle
                                            validationTip = null
                                            if (dropPoint == null) {
                                                // Smoothly advance right to Drop entry without closing overlay!
                                                activeField = "drop"
                                                temporaryFocusPickup = false
                                            } else {
                                                isEditingSearch = false
                                                searchSuggestions = emptyList()
                                                focusManager.clearFocus()
                                            }
                                        } else {
                                            dropPoint = spot
                                            dropText = primaryTitle
                                            temporaryFocusPickup = false
                                            validationTip = null
                                            isEditingSearch = false
                                            searchSuggestions = emptyList()
                                            focusManager.clearFocus()
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (activeField == "pickup") Color(0xFFECFDF5) else Color(0xFFFEF2F2)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = if (activeField == "pickup") SuccessGreen else ErrorRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = primaryTitle,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DarkSlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (secondarySub.isNotBlank() && !secondarySub.equals(primaryTitle, ignoreCase = true)) {
                                        Text(
                                            text = secondarySub,
                                            fontSize = 12.sp,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.NorthWest,
                                    contentDescription = null,
                                    tint = DisabledButton,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            HorizontalDivider(
                                color = BorderLight.copy(alpha = 0.7f),
                                thickness = 0.7.dp,
                                modifier = Modifier.padding(start = 64.dp, end = 16.dp)
                            )
                        }
                    }
                }
            }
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
    onShareLiveRide: () -> Unit = {},
    onBoostTip: (Double) -> Unit = {},
    onRateRide: (Int, List<String>, Double, () -> Unit) -> Unit = { _, _, _, d -> d() },
    onDismissOrBookAgain: () -> Unit
) {
    val context = LocalContext.current
    val remoteCfg = com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState().value
    val rapidoCfg = remoteCfg.rapidoSettings
    var showCancelDialog by remember(ride.bookingId) { mutableStateOf(false) }

    if (showCancelDialog) {
        val iconPool = listOf(Icons.Default.Schedule, Icons.Default.EventBusy, Icons.Default.WrongLocation, Icons.Default.Replay)
        val reasons = if (rapidoCfg.customerCancelReasons.isNotEmpty()) {
            rapidoCfg.customerCancelReasons.mapIndexed { idx, r ->
                Triple(r.en, r.mr.ifBlank { r.en }, iconPool[idx % iconPool.size])
            }
        } else {
            listOf(Triple("Changed my plan", "माझा प्लॅन बदलला", Icons.Default.EventBusy))
        }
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
                                    tint = StatusError,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMarathi) "राईड रद्द करायची का?" else "Cancel this trip?",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = TextHeading
                            )
                            Text(
                                text = if (isMarathi) "तुमचे कारण निवडून रद्द करा" else "Pick a quick reason below",
                                fontSize = 12.sp,
                                color = SlateGray
                            )
                        }
                        IconButton(
                            onClick = { showCancelDialog = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = SlateGray,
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
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isMarathi) {
                                        "ही राईड सुरू आहे — रद्द केल्यास ड्रायव्हरला लगेच सूचना जाईल."
                                    } else {
                                        "Trip is in progress — driver will be notified instantly."
                                    },
                                    fontSize = 11.sp,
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
                                color = if (active) Color(0xFFFEF2F2) else CanvasLight,
                                border = BorderStroke(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) StatusError else InputBorder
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
                                        color = if (active) Color(0xFFFEE2E2) else InputBorder.copy(alpha = 0.65f),
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (active) StatusError else Color(0xFF475569),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isMarathi) mr else en,
                                        fontSize = 13.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) Color(0xFF991B1B) else DarkSlate,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(if (active) StatusError else Color.Transparent)
                                            .border(
                                                width = if (active) 0.dp else 1.5.dp,
                                                color = if (active) Color.Transparent else DisabledButton,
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
                                    fontSize = 12.sp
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
                            border = BorderStroke(1.2.dp, DisabledButton),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text(
                                text = if (isMarathi) "सुरू ठेवा" else "Keep Trip",
                                color = TextHeading,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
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
                            colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                            shape = RoundedCornerShape(12.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text(
                                text = if (isMarathi) "रद्द करा" else "Cancel Ride",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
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
                shape = RoundedCornerShape(16.dp),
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
                                    imageVector = when {
                                        ride.vehicleType.equals("Bike", ignoreCase = true) -> Icons.Default.TwoWheeler
                                        ride.vehicleType.equals("Cab", ignoreCase = true) -> Icons.Default.DirectionsCar
                                        else -> Icons.Default.LocalTaxi
                                    },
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
                        fontSize = 15.sp,
                        color = DarkSlate,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isMarathi) "ड्रायव्हर स्वीकारताच नाव, गाडी नंबर व PIN येथे दिसेल" else "Driver name, vehicle number & PIN will appear right here",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    LinearProgressIndicator(
                        color = PravasThemeColor,
                        trackColor = StatusIndigoBg,
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50))
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CanvasLight,
                        border = BorderStroke(1.dp, InputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${ride.pickupLocation ?: "Pickup"} → ${ride.dropLocation ?: "Drop"}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DarkSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "₹${ride.estimatedAmount.toInt()}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PravasThemeColor
                            )
                        }
                    }

                    TextButton(onClick = { showCancelDialog = true }) {
                        Text(
                            text = if (isMarathi) "राईड रद्द करा" else "Cancel Trip",
                            color = StatusError,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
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
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, InputBorder),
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
                            color = StatusSuccessSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = StatusSuccess,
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
                            color = TextHeading
                        )
                    }

                    HorizontalDivider(thickness = 0.8.dp, color = SurfaceMuted)

                    // Driver Info + Indian Number Plate Badge + Call Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = StatusInfoBg,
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
                                color = TextHeading,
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
                                    fontSize = 11.sp,
                                    color = DarkSlate,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        ride.driverPhone?.takeIf { it.isNotBlank() }?.let { phone ->
                            Surface(
                                shape = CircleShape,
                                color = StatusSuccess,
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
                            color = CanvasLight,
                            border = BorderStroke(1.dp, InputBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = if (isMarathi) "तुमचा कायमस्वरूपी राईड PIN" else "Your Fixed Ride PIN",
                                        color = TextHeading,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = if (isMarathi) "सर्व राईडसाठी हाच PIN ड्रायव्हरला सांगा" else "Same PIN for every ride • share with driver",
                                        color = SlateGray,
                                        fontSize = 10.sp
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ride.ridePin.toCharArray().forEach { digit ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.2.dp, StatusSuccess),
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

                    // Server-driven Safety Bar (SOS + Share Live Ride) + Quick-Reply SMS chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    val sosPh = remoteCfg.helplinePhone(rapidoCfg.sosPhoneKey).ifBlank { remoteCfg.helplinePhone("police") }
                                    if (sosPh.isNotBlank()) {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sosPh"))) }
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = "SOS", tint = Color(0xFFDC2626), modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("SOS", color = Color(0xFFDC2626), fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(1.dp, Color(0xFF93C5FD)),
                            modifier = Modifier
                                .weight(1.4f)
                                .clickable { onShareLiveRide() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share Ride", tint = Color(0xFF1D4ED8), modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isMarathi) "लाईव्ह ट्रॅक शेअर" else "Share Live Ride",
                                    color = Color(0xFF1D4ED8),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (rapidoCfg.quickReplyChips.isNotEmpty() && !ride.driverPhone.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rapidoCfg.quickReplyChips.forEach { chip ->
                                val txt = if (isMarathi) chip.mr.ifBlank { chip.en } else chip.en
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFFF1F5F9),
                                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                    modifier = Modifier.clickable {
                                        val digits = ride.driverPhone.filter { it.isDigit() }.takeLast(10)
                                        val url = "https://wa.me/91$digits?text=${Uri.encode(txt)}"
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                    }
                                ) {
                                    Text(
                                        text = txt,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF334155),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        maxLines = 1
                                    )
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
                            fontSize = 11.sp,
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
                                color = StatusError,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        "completed" -> {
            val scalePop = remember(ride.bookingId) { Animatable(0.4f) }
            var selectedStars by remember(ride.bookingId) { mutableIntStateOf(5) }
            var selectedTags by remember(ride.bookingId) { mutableStateOf(setOf<String>()) }
            var selectedTip by remember(ride.bookingId) { mutableDoubleStateOf(ride.tipAmount) }
            var rated by remember(ride.bookingId) { mutableStateOf(false) }
            LaunchedEffect(ride.bookingId) {
                scalePop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StatusSuccessBg,
                border = BorderStroke(1.5.dp, StatusSuccess),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = StatusSuccess,
                        modifier = Modifier.size(48.dp).scale(scalePop.value)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                    }
                    Text(
                        text = if (isMarathi) "राईड पूर्ण झाली!" else "Ride Completed!",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = Color(0xFF14532D)
                    )
                    val baseTotal = ride.estimatedAmount
                    val discAmt = ride.discountAmount
                    val netTotal = (baseTotal - discAmt + selectedTip).coerceAtLeast(0.0)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (isMarathi) "मूळ भाडे" else "Trip Fare", fontSize = 11.5.sp, color = Color(0xFF475569))
                                Text("₹${baseTotal.toInt()}", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                            }
                            if (discAmt > 0.0) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (isMarathi) "कूपन सूट (${ride.couponCode ?: ""})" else "Coupon (${ride.couponCode ?: ""})", fontSize = 11.5.sp, color = Color(0xFF15803D))
                                    Text("-₹${discAmt.toInt()}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15803D))
                                }
                            }
                            if (selectedTip > 0.0) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (isMarathi) "कॅप्टन टिप" else "Captain Tip", fontSize = 11.5.sp, color = Color(0xFF475569))
                                    Text("+₹${selectedTip.toInt()}", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                                }
                            }
                            HorizontalDivider(color = Color(0xFFE2E8F0))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (isMarathi) "एकूण देय" else "Total Paid", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF14532D))
                                Text("₹${netTotal.toInt()}", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF14532D))
                            }
                        }
                    }
                    if (!rated && ride.assignedPartnerId != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..5).forEach { star ->
                                Icon(
                                    imageVector = if (star <= selectedStars) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "$star stars",
                                    tint = if (star <= selectedStars) Color(0xFFF59E0B) else Color(0xFF94A3B8),
                                    modifier = Modifier.size(30.dp).clickable { selectedStars = star }
                                )
                            }
                        }
                        if (rapidoCfg.ratingTags.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rapidoCfg.ratingTags.forEach { tag ->
                                    val active = tag.key in selectedTags
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (active) Color(0xFF166534) else Color.White,
                                        border = BorderStroke(1.dp, if (active) Color(0xFF166534) else Color(0xFF86EFAC)),
                                        modifier = Modifier.clickable {
                                            selectedTags = if (active) selectedTags - tag.key else selectedTags + tag.key
                                        }
                                    ) {
                                        Text(
                                            text = if (isMarathi) tag.mr.ifBlank { tag.en } else tag.en,
                                            color = if (active) Color.White else Color(0xFF166534),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (rapidoCfg.retryTipOptionsInr.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rapidoCfg.retryTipOptionsInr.forEach { amt ->
                                    val act = selectedTip.toInt() == amt
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (act) Color(0xFFFACC15) else Color.White,
                                        border = BorderStroke(1.dp, Color(0xFFEAB308)),
                                        modifier = Modifier.clickable { selectedTip = if (act) 0.0 else amt.toDouble() }
                                    ) {
                                        Text(
                                            text = "+₹$amt ${if (isMarathi) "टिप" else "Tip"}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF0F172A),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = {
                                onRateRide(selectedStars, selectedTags.toList(), selectedTip) {
                                    rated = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text(
                                text = if (isMarathi) "रेटिंग सबमिट करा" else "Submit Rating",
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    } else {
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
        }

        else -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFFEF2F2),
                border = BorderStroke(1.5.dp, StatusError),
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
                        fontSize = 14.sp,
                        color = Color(0xFF991B1B)
                    )
                    Text(
                        text = if (isMarathi) "जलद राईडसाठी खालीलपैकी अतिरिक्त टिप जोडा किंवा पुन्हा प्रयत्न करा." else "Add an optional tip boost to attract nearby captains faster:",
                        fontSize = 12.sp,
                        color = Color(0xFF7F1D1D),
                        textAlign = TextAlign.Center
                    )
                    if (rapidoCfg.retryTipOptionsInr.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rapidoCfg.retryTipOptionsInr.forEach { amt ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFFFACC15),
                                    border = BorderStroke(1.dp, Color(0xFFCA8A04)),
                                    modifier = Modifier.clickable { onBoostTip(amt.toDouble()) }
                                ) {
                                    Text(
                                        text = "+₹$amt",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF0F172A),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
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
                    border = BorderStroke(1.dp, BorderLight),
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
                            fontSize = 10.sp,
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
                HorizontalDivider(color = BorderLight, thickness = 0.7.dp)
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
                            fontSize = 12.sp,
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
fun MyBookingsScreen(
    onBackClick: () -> Unit,
    viewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI
    LaunchedEffect(Unit) { viewModel.loadBookings() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isMarathi) "माझे बुकिंग व कोट्स" else "My Bookings & Quotes",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                },
                navigationIcon = { IconButton(onClick = onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryDark)
            )
        },
        containerColor = CanvasLight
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
                        Text(
                            "${b.scheduledDate ?: if (isMarathi) "आज" else "Today"} • ${b.timeSlot ?: ""} • ${if (isMarathi) "सेवेनंतर पैसे द्या" else "Pay After Service"}",
                            fontSize = 11.sp,
                            color = PrimaryDark
                        )
                        if (!b.ridePin.isNullOrBlank() && b.status in listOf("pending", "confirmed", "accepted")) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusInfoBg,
                                border = BorderStroke(1.dp, Primary.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = if (isMarathi) "राइड स्टार्ट PIN: ${b.ridePin} (ड्रायव्हरला सांगा)" else "Ride Start PIN: ${b.ridePin} (Share with driver)",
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

