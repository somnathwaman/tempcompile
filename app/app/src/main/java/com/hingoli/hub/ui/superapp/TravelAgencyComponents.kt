package com.hingoli.hub.ui.superapp

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.hingoli.hub.R
import com.hingoli.hub.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Locale

private val TravelNavy = Color(0xFF0F294D)
private val TravelNavyDark = Color(0xFF091B34)
private val TravelGold = Color(0xFFD97706)
private val TravelGoldBright = Color(0xFFF59E0B)
private val TravelGoldSoft = Color(0xFFFEF3C7)
private val TravelCanvas = Color(0xFFF8FAFC)
private const val R2_TRAVEL_BASE = "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/"
private const val R2_TRAVEL_BANNER = "${R2_TRAVEL_BASE}travel_agency_banner.png"

data class TravelVehicleRate(
    val number: Int,
    val name: String,
    val seatsLabel: String,
    val nonAcRatePerKm: Int?,
    val acRatePerKm: Int,
    val minKmPerDay: Int = 300,
    val isPremiumChoice: Boolean = false,
    @DrawableRes val imageRes: Int,
    val flatPriceLabel: String? = null,
    val imageUrl: String? = null
)

data class TravelAgencyReview(
    val id: String,
    val author: String,
    val rating: Int,
    val comment: String,
    val dateLabel: String
)

data class TravelAgencyCatalog(
    val id: String,
    val ownerUserId: Long,
    val listingId: Long,
    val nameEn: String,
    val nameMr: String,
    val sinceLabel: String,
    val addressMr: String,
    val addressEn: String,
    val rating: Double,
    val reviewCount: Int,
    val isTempoAgency: Boolean = false,
    @DrawableRes val bannerRes: Int = R.drawable.img_travel_agency_banner,
    val popularRoutesMr: List<String>,
    val popularRoutesEn: List<String>,
    val vehicles: List<TravelVehicleRate>,
    val initialReviews: List<TravelAgencyReview>,
    val bannerUrl: String? = R2_TRAVEL_BANNER
)

val HINGOLI_TRAVEL_AGENCIES: List<TravelAgencyCatalog> = listOf(
    TravelAgencyCatalog(
        id = "tuljai",
        ownerUserId = 1L,
        listingId = 2150721L,
        nameEn = "TULJAI TOURS & TRAVELS",
        nameMr = "तुळजाई टूर्स अँड ट्रॅव्हल्स",
        sinceLabel = "Since 2014 • Hingoli, Maharashtra",
        addressMr = "श्री नगर, अकोला रोड, हिंगोली, महाराष्ट्र",
        addressEn = "Shree Nagar, Akola Road, Hingoli, Maharashtra",
        rating = 4.9,
        reviewCount = 186,
        popularRoutesMr = listOf("हिंगोली ↔ पुणे", "हिंगोली ↔ मुंबई", "हिंगोली ↔ छत्रपती संभाजीनगर", "शिर्डी / तुळजापूर यात्रा", "नांदेड विमानतळ ड्रॉप"),
        popularRoutesEn = listOf("Hingoli ↔ Pune", "Hingoli ↔ Mumbai", "Hingoli ↔ Chh. Sambhajinagar", "Shirdi / Tuljapur Yatra", "Nanded Airport Drop"),
        vehicles = listOf(
            TravelVehicleRate(1, "SWIFT DZIRE", "5 Seater", 11, 12, 300, false, R.drawable.img_car_dzire, imageUrl = "${R2_TRAVEL_BASE}car_dzire.png"),
            TravelVehicleRate(2, "ERTIGA", "7 Seater", 13, 14, 300, false, R.drawable.img_car_ertiga, imageUrl = "${R2_TRAVEL_BASE}car_ertiga.png"),
            TravelVehicleRate(3, "KIA CARENS", "7 Seater", 15, 16, 300, true, R.drawable.img_car_carens, imageUrl = "${R2_TRAVEL_BASE}car_carens.png"),
            TravelVehicleRate(4, "SCORPIO", "7 Seater", 15, 16, 300, false, R.drawable.img_car_scorpio, imageUrl = "${R2_TRAVEL_BASE}car_scorpio.png"),
            TravelVehicleRate(5, "FORCE CRUISER", "12 Seater", 17, 18, 300, false, R.drawable.img_car_cruiser, imageUrl = "${R2_TRAVEL_BASE}car_cruiser.png"),
            TravelVehicleRate(6, "TEMPO TRAVELLER", "20 Seater", 25, 27, 300, false, R.drawable.img_car_traveller, imageUrl = "${R2_TRAVEL_BASE}car_traveller.png"),
            TravelVehicleRate(7, "FORCE URBANIA", "17 Seater", null, 37, 300, false, R.drawable.img_car_urbania, imageUrl = "${R2_TRAVEL_BASE}car_urbania.png")
        ),
        initialReviews = listOf(
            TravelAgencyReview("t1", "राजेश देशमुख", 5, "पुणे फॅमिली ट्रिपसाठी Kia Carens बुक केली होती. स्वच्छ गाडी आणि वेळेवर सेवा!", "2 दिवसांपूर्वी"),
            TravelAgencyReview("t2", "अमोल पाटील", 5, "लग्न कार्यासाठी Force Cruiser व Tempo Traveller घेतला. उत्तम ड्रायव्हर आणि योग्य दर.", "1 आठवड्यापूर्वी"),
            TravelAgencyReview("t3", "संदीप कुलकर्णी", 5, "नांदेड ते हिंगोली आणि शिर्डी ट्रिप अतिशय आरामदायी झाली.", "2 आठवड्यांपूर्वी")
        )
    ),
    TravelAgencyCatalog(
        id = "mauli",
        ownerUserId = 2L,
        listingId = 2150722L,
        nameEn = "MAULI TOURS & CABS",
        nameMr = "माऊली टूर्स अँड कॅब्स",
        sinceLabel = "Since 2018 • Hingoli, Maharashtra",
        addressMr = "गांधी चौक, स्टेशन रोड, हिंगोली",
        addressEn = "Gandhi Chowk, Station Road, Hingoli",
        rating = 4.7,
        reviewCount = 92,
        popularRoutesMr = listOf("हिंगोली ↔ पुणे", "हिंगोली ↔ नागपूर", "नांदेड रेल्वे / एअरपोर्ट"),
        popularRoutesEn = listOf("Hingoli ↔ Pune", "Hingoli ↔ Nagpur", "Nanded Station / Airport"),
        vehicles = listOf(
            TravelVehicleRate(1, "SWIFT DZIRE", "5 Seater", 11, 12, 300, false, R.drawable.img_car_dzire, imageUrl = "${R2_TRAVEL_BASE}car_dzire.png"),
            TravelVehicleRate(2, "ERTIGA", "7 Seater", 13, 14, 300, false, R.drawable.img_car_ertiga, imageUrl = "${R2_TRAVEL_BASE}car_ertiga.png"),
            TravelVehicleRate(3, "SCORPIO", "7 Seater", 15, 16, 300, false, R.drawable.img_car_scorpio, imageUrl = "${R2_TRAVEL_BASE}car_scorpio.png"),
            TravelVehicleRate(4, "CRETA", "5 Seater", 14, 15, 300, false, R.drawable.img_car_creta, imageUrl = "${R2_TRAVEL_BASE}car_creta.png")
        ),
        initialReviews = listOf(
            TravelAgencyReview("m1", "प्रशांत जाधव", 5, "अतिशय वेळेवर सेवा आणि स्वच्छ एर्टिगा गाडी मिळाली.", "4 दिवसांपूर्वी")
        )
    ),
    TravelAgencyCatalog(
        id = "siddheshwar",
        ownerUserId = 3L,
        listingId = 2150723L,
        nameEn = "SIDDHESHWAR TRAVELS",
        nameMr = "सिद्धेश्वर ट्रॅव्हल्स हिंगोली",
        sinceLabel = "Since 2016 • Hingoli, Maharashtra",
        addressMr = "बस स्टँड रोड, हिंगोली",
        addressEn = "Bus Stand Road, Hingoli",
        rating = 4.8,
        reviewCount = 118,
        popularRoutesMr = listOf("हिंगोली ↔ मुंबई", "हिंगोली ↔ हैदराबाद", "ज्योतिर्लिंग दर्शन पॅकेज"),
        popularRoutesEn = listOf("Hingoli ↔ Mumbai", "Hingoli ↔ Hyderabad", "Jyotirlinga Tour Package"),
        vehicles = listOf(
            TravelVehicleRate(1, "ERTIGA", "7 Seater", 13, 14, 300, false, R.drawable.img_car_ertiga, imageUrl = "${R2_TRAVEL_BASE}car_ertiga.png"),
            TravelVehicleRate(2, "FORCE CRUISER", "12 Seater", 17, 18, 300, false, R.drawable.img_car_cruiser, imageUrl = "${R2_TRAVEL_BASE}car_cruiser.png"),
            TravelVehicleRate(3, "TEMPO TRAVELLER", "20 Seater", 25, 27, 300, false, R.drawable.img_car_traveller, imageUrl = "${R2_TRAVEL_BASE}car_traveller.png"),
            TravelVehicleRate(4, "FORCE URBANIA", "17 Seater", null, 37, 300, false, R.drawable.img_car_urbania, imageUrl = "${R2_TRAVEL_BASE}car_urbania.png")
        ),
        initialReviews = listOf(
            TravelAgencyReview("s1", "निलेश चव्हाण", 5, "औंढा नागनाथ व परळी यात्रेसाठी 12 सीटर क्रुझर बुक केली, उत्कृष्ट अनुभव.", "5 दिवसांपूर्वी")
        )
    )
)

val HINGOLI_TEMPO_AGENCIES: List<TravelAgencyCatalog> = listOf(
    TravelAgencyCatalog(
        id = "balaji_tempo",
        ownerUserId = 1L,
        listingId = 2150724L,
        nameEn = "BALAJI GOODS & TEMPO TRANSPORT",
        nameMr = "बालाजी ट्रान्सपोर्ट व टेम्पो सर्व्हिस",
        sinceLabel = "Since 2015 • Hingoli Market Yard",
        addressMr = "मार्केट यार्ड रोड, हिंगोली, महाराष्ट्र",
        addressEn = "Market Yard Road, Hingoli, Maharashtra",
        rating = 4.8,
        reviewCount = 142,
        isTempoAgency = true,
        popularRoutesMr = listOf("शहर घर शिफ्टिंग व सामान वाहतूक", "हिंगोली ↔ नांदेड / परभणी / अकोला मालवाहतूक", "शेतमाल व होलसेल लोडिंग"),
        popularRoutesEn = listOf("City House Shifting & Goods Transport", "Hingoli ↔ Nanded / Parbhani / Akola Cargo", "Farm & Wholesale Loading"),
        vehicles = listOf(
            TravelVehicleRate(1, "छोटा हत्ती (Tata Ace)", "750 kg • Mini Truck", null, 18, 100, false, R.drawable.img_tempo_ace, flatPriceLabel = "₹250+", imageUrl = "${R2_TRAVEL_BASE}tempo_ace.png"),
            TravelVehicleRate(2, "बोलेरो पिकअप (Pik-Up)", "1,500 kg • Heavy", null, 22, 100, false, R.drawable.img_tempo_pickup, flatPriceLabel = "₹450+", imageUrl = "${R2_TRAVEL_BASE}tempo_pickup.png"),
            TravelVehicleRate(3, "आयशर टेम्पो (Eicher)", "3,000 kg • Container", null, 32, 100, false, R.drawable.img_tempo_eicher, flatPriceLabel = "₹900+", imageUrl = "${R2_TRAVEL_BASE}tempo_eicher.png"),
            TravelVehicleRate(4, "लोडिंग ऑटो (Cargo)", "500 kg • City Cargo", null, 14, 100, false, R.drawable.img_tempo_cargo_auto, flatPriceLabel = "₹180+", imageUrl = "${R2_TRAVEL_BASE}tempo_cargo_auto.png")
        ),
        initialReviews = listOf(
            TravelAgencyReview("b1", "गणेश शिंदे", 5, "घर शिफ्टिंगसाठी बोलेरो पिकअप वेळेवर मिळाला आणि सुरक्षित पोहोचवले.", "3 दिवसांपूर्वी"),
            TravelAgencyReview("b2", "महेश राठोड", 5, "दुकान माल वाहतुकीसाठी छोटा हत्ती नेहमी वापरतो. उत्तम दर!", "1 आठवड्यापूर्वी")
        )
    ),
    TravelAgencyCatalog(
        id = "mahalaxmi_tempo",
        ownerUserId = 2L,
        listingId = 2150725L,
        nameEn = "MAHALAXMI GOODS CARRIER",
        nameMr = "महालक्ष्मी गुड्स कॅरिअर हिंगोली",
        sinceLabel = "Since 2017 • Hingoli Station Road",
        addressMr = "स्टेशन रोड, हिंगोली, महाराष्ट्र",
        addressEn = "Station Road, Hingoli, Maharashtra",
        rating = 4.7,
        reviewCount = 89,
        isTempoAgency = true,
        popularRoutesMr = listOf("दुकान डिलिव्हरी व पॅकिंग", "हिंगोली ↔ वसमत / कळमनुरी मालवाहतूक"),
        popularRoutesEn = listOf("Shop Delivery & Packing", "Hingoli ↔ Vasmat / Kalamnuri Cargo"),
        vehicles = listOf(
            TravelVehicleRate(1, "छोटा हत्ती (Tata Ace)", "750 kg • Mini Truck", null, 17, 100, false, R.drawable.img_tempo_ace, flatPriceLabel = "₹240+", imageUrl = "${R2_TRAVEL_BASE}tempo_ace.png"),
            TravelVehicleRate(2, "बोलेरो पिकअप (Pik-Up)", "1,500 kg • Heavy", null, 21, 100, false, R.drawable.img_tempo_pickup, flatPriceLabel = "₹420+", imageUrl = "${R2_TRAVEL_BASE}tempo_pickup.png"),
            TravelVehicleRate(3, "लोडिंग ऑटो (Cargo)", "500 kg • City Cargo", null, 13, 100, false, R.drawable.img_tempo_cargo_auto, flatPriceLabel = "₹170+", imageUrl = "${R2_TRAVEL_BASE}tempo_cargo_auto.png")
        ),
        initialReviews = listOf(
            TravelAgencyReview("mt1", "विशाल मोरे", 5, "किराणा माल वाहतुकीसाठी अतिशय स्वस्त आणि जलद सेवा.", "6 दिवसांपूर्वी")
        )
    ),
    TravelAgencyCatalog(
        id = "shivshakti_tempo",
        ownerUserId = 3L,
        listingId = 2150726L,
        nameEn = "SHIVSHAKTI LOADING SERVICES",
        nameMr = "शिवशक्ती लोडिंग व टेम्पो सर्व्हिस",
        sinceLabel = "Since 2019 • Nanded Road, Hingoli",
        addressMr = "नांदेड रोड, पलटण, हिंगोली",
        addressEn = "Nanded Road, Paltan, Hingoli",
        rating = 4.8,
        reviewCount = 67,
        isTempoAgency = true,
        popularRoutesMr = listOf("बांधकाम साहित्य व सिमेंट लोडिंग", "हिंगोली ↔ नांदेड / परभणी कंटेनर"),
        popularRoutesEn = listOf("Hardware & Cement Shifting", "Hingoli ↔ Nanded / Parbhani Cargo"),
        vehicles = listOf(
            TravelVehicleRate(1, "छोटा हत्ती (Tata Ace)", "750 kg • Mini Truck", null, 19, 100, false, R.drawable.img_tempo_ace, flatPriceLabel = "₹260+", imageUrl = "${R2_TRAVEL_BASE}tempo_ace.png"),
            TravelVehicleRate(2, "बोलेरो पिकअप (Pik-Up)", "1,500 kg • Heavy", null, 23, 100, false, R.drawable.img_tempo_pickup, flatPriceLabel = "₹460+", imageUrl = "${R2_TRAVEL_BASE}tempo_pickup.png"),
            TravelVehicleRate(3, "आयशर टेम्पो (Eicher)", "3,000 kg • Container", null, 30, 100, false, R.drawable.img_tempo_eicher, flatPriceLabel = "₹850+", imageUrl = "${R2_TRAVEL_BASE}tempo_eicher.png")
        ),
        initialReviews = listOf(
            TravelAgencyReview("st1", "सुनील जाधव", 5, "आयशर टेम्पो परभणी ट्रिपसाठी उत्कृष्ट रेट आणि सुरक्षित सर्व्हिस.", "5 दिवसांपूर्वी")
        )
    )
)

val HINGOLI_TEMPO_AGENCY = HINGOLI_TEMPO_AGENCIES.first()

@Composable
fun CarBookingCatalogSection(
    isMarathi: Boolean,
    agencies: List<TravelAgencyCatalog> = HINGOLI_TRAVEL_AGENCIES,
    onOpenAgency: (TravelAgencyCatalog, TravelVehicleRate?) -> Unit,
    onBookRedirectChat: (TravelAgencyCatalog, TravelVehicleRate, Boolean) -> Unit
) {
    VehicleFirstCatalogSection(
        sectionTitle = if (isMarathi) "टूर साठी कॅब बुक करा" else "Book a Cab for Tour",
        providersHeaderPrefix = if (isMarathi) "उपलब्ध ट्रॅव्हल एजन्सी" else "Available Travel Agencies",
        agencies = agencies.ifEmpty { HINGOLI_TRAVEL_AGENCIES },
        accentColor = PravasThemeColor,
        isMarathi = isMarathi,
        onOpenAgency = onOpenAgency,
        onBookRedirectChat = onBookRedirectChat
    )
}

@Composable
fun TempoBookingCatalogSection(
    isMarathi: Boolean,
    agencies: List<TravelAgencyCatalog> = HINGOLI_TEMPO_AGENCIES,
    onOpenAgency: (TravelAgencyCatalog, TravelVehicleRate?) -> Unit,
    onBookRedirectChat: (TravelAgencyCatalog, TravelVehicleRate, Boolean) -> Unit
) {
    VehicleFirstCatalogSection(
        sectionTitle = if (isMarathi) "शिफ्टिंग साठी टेम्पो बुक करा" else "Book a Tempo for Shifting",
        providersHeaderPrefix = if (isMarathi) "उपलब्ध टेम्पो सर्व्हिस" else "Available Tempo Services",
        agencies = agencies.ifEmpty { HINGOLI_TEMPO_AGENCIES },
        accentColor = SevaThemeColor,
        isMarathi = isMarathi,
        onOpenAgency = onOpenAgency,
        onBookRedirectChat = onBookRedirectChat
    )
}

@Composable
private fun VehicleFirstCatalogSection(
    sectionTitle: String,
    providersHeaderPrefix: String,
    agencies: List<TravelAgencyCatalog>,
    accentColor: Color,
    isMarathi: Boolean,
    onOpenAgency: (TravelAgencyCatalog, TravelVehicleRate?) -> Unit,
    onBookRedirectChat: (TravelAgencyCatalog, TravelVehicleRate, Boolean) -> Unit
) {
    val uniqueVehicles = remember(agencies) {
        agencies.flatMap { it.vehicles }.distinctBy { it.name }
    }
    val vehicleStats = remember(agencies) {
        uniqueVehicles.associate { veh ->
            val matching = agencies.mapNotNull { ag -> ag.vehicles.firstOrNull { it.name == veh.name } }
            val minRate = matching.minOfOrNull { it.acRatePerKm } ?: veh.acRatePerKm
            veh.name to (matching.size to minRate)
        }
    }

    var selectedVehicleName by remember(agencies) { mutableStateOf<String?>(null) }
    var showAllAgencies by remember(agencies) { mutableStateOf(false) }
    var callTargetPair by remember { mutableStateOf<Pair<TravelAgencyCatalog, TravelVehicleRate>?>(null) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val activeTabLayoutBounds by remember {
        derivedStateOf {
            val active = selectedVehicleName ?: return@derivedStateOf null
            val layoutInfo = listState.layoutInfo
            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == active }
                ?: return@derivedStateOf null
            val leftPx = (itemInfo.offset - layoutInfo.viewportStartOffset).toFloat()
            val widthPx = itemInfo.size.toFloat()
            leftPx to widthPx
        }
    }

    val isNeckSessionOpen = selectedVehicleName != null && activeTabLayoutBounds != null
    val animTabLeft = remember(agencies, isNeckSessionOpen) {
        Animatable(activeTabLayoutBounds?.first ?: 0f)
    }
    val animTabWidth = remember(agencies, isNeckSessionOpen) {
        Animatable(activeTabLayoutBounds?.second ?: 0f)
    }

    LaunchedEffect(isNeckSessionOpen, activeTabLayoutBounds, listState.isScrollInProgress) {
        if (!isNeckSessionOpen) return@LaunchedEffect
        val bounds = activeTabLayoutBounds ?: return@LaunchedEffect
        if (listState.isScrollInProgress) {
            animTabLeft.snapTo(bounds.first)
            animTabWidth.snapTo(bounds.second)
        } else {
            launch {
                animTabLeft.animateTo(
                    bounds.first,
                    spring(dampingRatio = 0.74f, stiffness = 360f)
                )
            }
            launch {
                animTabWidth.animateTo(
                    bounds.second,
                    spring(dampingRatio = 0.74f, stiffness = 360f)
                )
            }
        }
    }

    val isExpanded = selectedVehicleName != null || showAllAgencies

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
    ) {
        Text(
            text = sectionTitle,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.5.sp,
            color = DarkSlate,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Classic Edge-to-Edge Vehicle Tab Strip + Seamless White Liquid Drawer (matches Services style)
        Column(modifier = Modifier.fillMaxWidth()) {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(uniqueVehicles, key = { _, veh -> veh.name }) { index, vehicle ->
                    val isSelected = selectedVehicleName == vehicle.name
                    val (_, minAcRate) = vehicleStats[vehicle.name] ?: (1 to vehicle.acRatePerKm)

                    val slotHeight = if (isNeckSessionOpen) 132.dp else 124.dp
                    val cardHeight = if (isSelected) 132.dp else 124.dp
                    val imgScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.07f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f),
                        label = "tabImgScale"
                    )
                    val tabShape = if (isSelected) {
                        RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                    } else {
                        RoundedCornerShape(14.dp)
                    }
                    val tabStrokeColor = if (isSelected) accentColor.copy(alpha = 0.55f) else Color(0xFFE2E8F0)

                    Box(
                        modifier = Modifier
                            .width(126.dp)
                            .height(slotHeight),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(cardHeight)
                                .clip(tabShape)
                                .background(Color.White)
                                .drawBehind {
                                    val bw = size.width
                                    val bh = size.height
                                    val strokeW = (if (isSelected) 1.5.dp else 1.dp).toPx()
                                    val half = strokeW / 2f
                                    val r = 14.dp.toPx().coerceAtMost(minOf(bw, bh) / 2f)
                                    if (isSelected) {
                                        val uPath = Path().apply {
                                            moveTo(half, bh)
                                            lineTo(half, r)
                                            cubicTo(half, r * 0.45f, r * 0.45f, half, r, half)
                                            lineTo(bw - r, half)
                                            cubicTo(bw - r * 0.45f, half, bw - half, r * 0.45f, bw - half, r)
                                            lineTo(bw - half, bh)
                                        }
                                        drawPath(uPath, tabStrokeColor, style = Stroke(width = strokeW))
                                    } else {
                                        drawRoundRect(
                                            color = tabStrokeColor,
                                            topLeft = Offset(half, half),
                                            size = androidx.compose.ui.geometry.Size(
                                                (bw - strokeW).coerceAtLeast(0f),
                                                (bh - strokeW).coerceAtLeast(0f)
                                            ),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
                                            style = Stroke(width = strokeW)
                                        )
                                    }
                                }
                                .clickable {
                                    if (isSelected) {
                                        selectedVehicleName = null
                                        showAllAgencies = false
                                    } else {
                                        showAllAgencies = false
                                        selectedVehicleName = vehicle.name
                                        val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                                        val needsScroll = info == null ||
                                            info.offset < 12 ||
                                            (info.offset + info.size) > (listState.layoutInfo.viewportEndOffset - 16)
                                        if (needsScroll) {
                                            coroutineScope.launch {
                                                listState.animateScrollToItem(maxOf(0, index - 1))
                                            }
                                        }
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(60.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = vehicle.imageUrl ?: vehicle.imageRes,
                                        contentDescription = vehicle.name,
                                        placeholder = painterResource(id = vehicle.imageRes),
                                        error = painterResource(id = vehicle.imageRes),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp)
                                            .graphicsLayer(
                                                scaleX = imgScale,
                                                scaleY = imgScale
                                            ),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = vehicle.name,
                                    color = if (isSelected) accentColor else DarkSlate,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "₹$minAcRate/km • ${vehicle.seatsLabel}",
                                    color = if (isSelected) accentColor else TextSecondary,
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                if (isSelected) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Seamless White Liquid Concave Bridge + Expanded Listings Drawer directly on clean page canvas
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(160)),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(130))
            ) {
                val selectedVehObj = remember(uniqueVehicles, selectedVehicleName) {
                    uniqueVehicles.firstOrNull { it.name == selectedVehicleName }
                }

                val activeProvidersCount = remember(agencies, selectedVehicleName, showAllAgencies) {
                    if (selectedVehicleName == null) {
                        if (showAllAgencies) agencies.size else 0
                    } else {
                        agencies.count { ag -> ag.vehicles.any { it.name == selectedVehicleName } }
                    }
                }
                val liveTabBounds = activeTabLayoutBounds
                val hasActiveNeck = selectedVehicleName != null && liveTabBounds != null

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            val w = size.width
                            val h = size.height
                            if (w <= 80f || h <= 24f) return@drawBehind

                            val strokeW = 1.5.dp.toPx()
                            val half = strokeW / 2f
                            val sidePad = 16.dp.toPx()
                            val bottomInset = 4.dp.toPx().coerceAtMost(h / 4f)
                            val sL = sidePad + half
                            val sR = (w - sidePad - half).coerceAtLeast(sL + 60f)
                            val maxBridgeH = 8.dp.toPx().coerceAtMost((h - bottomInset) * 0.4f)
                            val shoulderY = if (hasActiveNeck) maxBridgeH else 4.dp.toPx()
                            val availV = ((h - bottomInset - shoulderY) / 2f).coerceAtLeast(0f)
                            val availH = ((sR - sL) / 4f).coerceAtLeast(0f)
                            val cR = 14.dp.toPx().coerceAtMost(minOf(availH, availV))
                            val bR = 16.dp.toPx().coerceAtMost(minOf(availH, availV))

                            val rawLeft = if (listState.isScrollInProgress && liveTabBounds != null) {
                                liveTabBounds.first
                            } else {
                                animTabLeft.value
                            }
                            val rawWidth = if (listState.isScrollInProgress && liveTabBounds != null) {
                                liveTabBounds.second
                            } else {
                                animTabWidth.value.takeIf { it > 1f } ?: (liveTabBounds?.second ?: 126.dp.toPx())
                            }
                            val maxTabL = (sR - 36f).coerceAtLeast(sL)
                            val tabL = (rawLeft + half).coerceIn(sL, maxTabL)
                            val minTabR = (tabL + 16f).coerceAtMost(sR)
                            val tabR = (rawLeft + rawWidth - half).coerceIn(minTabR, sR)
                            val flareL = 11.dp.toPx().coerceAtMost((tabL - sL).coerceAtLeast(0f))
                            val flareR = 11.dp.toPx().coerceAtMost((sR - tabR).coerceAtLeast(0f))

                            val path = Path().apply {
                                moveTo(sL + bR, h - bottomInset)
                                cubicTo(
                                    sL + bR * 0.45f, h - bottomInset,
                                    sL, h - bottomInset - bR * 0.45f,
                                    sL, h - bottomInset - bR
                                )
                                lineTo(sL, shoulderY + cR)

                                if (hasActiveNeck && (tabR - tabL) > 20f) {
                                    val shoulderLeftEnd = (tabL - flareL).coerceAtLeast(sL)
                                    if (shoulderLeftEnd > sL + cR + 2f) {
                                        cubicTo(
                                            sL, shoulderY + cR * 0.45f,
                                            sL + cR * 0.45f, shoulderY,
                                            sL + cR, shoulderY
                                        )
                                        lineTo(shoulderLeftEnd, shoulderY)
                                        cubicTo(
                                            shoulderLeftEnd + flareL * 0.55f, shoulderY,
                                            tabL, shoulderY * 0.55f,
                                            tabL, 0f
                                        )
                                    } else if (tabL - sL <= 2f) {
                                        lineTo(tabL, 0f)
                                    } else {
                                        cubicTo(sL, shoulderY * 0.45f, tabL, shoulderY * 0.35f, tabL, 0f)
                                    }

                                    lineTo(tabR, 0f)

                                    val shoulderRightStart = (tabR + flareR).coerceAtMost(sR)
                                    if (sR - shoulderRightStart > cR + 2f) {
                                        cubicTo(
                                            tabR, shoulderY * 0.55f,
                                            shoulderRightStart - flareR * 0.55f, shoulderY,
                                            shoulderRightStart, shoulderY
                                        )
                                        lineTo(sR - cR, shoulderY)
                                        cubicTo(
                                            sR - cR * 0.45f, shoulderY,
                                            sR, shoulderY + cR * 0.45f,
                                            sR, shoulderY + cR
                                        )
                                    } else if (sR - tabR <= 2f) {
                                        lineTo(sR, shoulderY + cR)
                                    } else {
                                        cubicTo(tabR, shoulderY * 0.35f, sR, shoulderY * 0.45f, sR, shoulderY + cR)
                                    }
                                } else {
                                    cubicTo(
                                        sL, shoulderY + cR * 0.45f,
                                        sL + cR * 0.45f, shoulderY,
                                        sL + cR, shoulderY
                                    )
                                    lineTo(sR - cR, shoulderY)
                                    cubicTo(
                                        sR - cR * 0.45f, shoulderY,
                                        sR, shoulderY + cR * 0.45f,
                                        sR, shoulderY + cR
                                    )
                                }

                                lineTo(sR, h - bottomInset - bR)
                                cubicTo(
                                    sR, h - bottomInset - bR * 0.45f,
                                    sR - bR * 0.45f, h - bottomInset,
                                    sR - bR, h - bottomInset
                                )
                                close()
                            }

                            drawPath(path = path, color = Color.White)
                            val outlinePath = Path().apply {
                                val hasNeck = hasActiveNeck && (tabR - tabL) > 20f
                                if (hasNeck) {
                                    moveTo(tabL, 0f)
                                    val shoulderLeftEnd = (tabL - flareL).coerceAtLeast(sL)
                                    if (shoulderLeftEnd > sL + cR + 2f) {
                                        cubicTo(
                                            tabL, shoulderY * 0.55f,
                                            shoulderLeftEnd + flareL * 0.55f, shoulderY,
                                            shoulderLeftEnd, shoulderY
                                        )
                                        lineTo(sL + cR, shoulderY)
                                        cubicTo(
                                            sL + cR * 0.45f, shoulderY,
                                            sL, shoulderY + cR * 0.45f,
                                            sL, shoulderY + cR
                                        )
                                    } else if (tabL - sL <= 2f) {
                                        lineTo(sL, shoulderY + cR)
                                    } else {
                                        cubicTo(tabL, shoulderY * 0.35f, sL, shoulderY * 0.45f, sL, shoulderY + cR)
                                    }
                                    lineTo(sL, h - bottomInset - bR)
                                    cubicTo(
                                        sL, h - bottomInset - bR * 0.45f,
                                        sL + bR * 0.45f, h - bottomInset,
                                        sL + bR, h - bottomInset
                                    )
                                    lineTo(sR - bR, h - bottomInset)
                                    cubicTo(
                                        sR - bR * 0.45f, h - bottomInset,
                                        sR, h - bottomInset - bR * 0.45f,
                                        sR, h - bottomInset - bR
                                    )
                                    lineTo(sR, shoulderY + cR)
                                    val shoulderRightStart = (tabR + flareR).coerceAtMost(sR)
                                    if (sR - shoulderRightStart > cR + 2f) {
                                        cubicTo(
                                            sR, shoulderY + cR * 0.45f,
                                            sR - cR * 0.45f, shoulderY,
                                            sR - cR, shoulderY
                                        )
                                        lineTo(shoulderRightStart, shoulderY)
                                        cubicTo(
                                            shoulderRightStart - flareR * 0.55f, shoulderY,
                                            tabR, shoulderY * 0.55f,
                                            tabR, 0f
                                        )
                                    } else if (sR - tabR <= 2f) {
                                        lineTo(tabR, 0f)
                                    } else {
                                        cubicTo(sR, shoulderY * 0.45f, tabR, shoulderY * 0.35f, tabR, 0f)
                                    }
                                } else {
                                    addPath(path)
                                }
                            }
                            drawPath(
                                path = outlinePath,
                                color = accentColor.copy(alpha = 0.55f),
                                style = Stroke(width = strokeW)
                            )
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 26.dp,
                                end = 26.dp,
                                top = if (hasActiveNeck) 14.dp else 12.dp,
                                bottom = 14.dp
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedVehObj != null) {
                                        "${selectedVehObj.name} (${selectedVehObj.seatsLabel})"
                                    } else {
                                        providersHeaderPrefix
                                    },
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = DarkSlate
                                )
                                Text(
                                    text = if (isMarathi) {
                                        "$activeProvidersCount उपलब्ध ट्रॅव्हल पार्टनर्स • सर्वोत्तम दर"
                                    } else {
                                        "$activeProvidersCount available partners • Best rates"
                                    },
                                    fontSize = 11.sp,
                                    color = accentColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clickable {
                                        selectedVehicleName = null
                                        showAllAgencies = false
                                    },
                                shape = CircleShape,
                                color = accentColor.copy(alpha = 0.10f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        AnimatedContent(
                            targetState = selectedVehicleName ?: "__ALL__",
                            transitionSpec = {
                                (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 16 }) togetherWith
                                    fadeOut(tween(140))
                            },
                            label = "liquidExpandedProviders"
                        ) { targetKey ->
                            val providersForKey = remember(agencies, targetKey) {
                                if (targetKey == "__ALL__") {
                                    agencies.map { agency ->
                                        agency to agency.vehicles.minByOrNull { it.acRatePerKm }
                                    }
                                } else {
                                    agencies.mapNotNull { agency ->
                                        val matched = agency.vehicles.firstOrNull { it.name == targetKey }
                                        if (matched != null) agency to matched else null
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                providersForKey.forEach { (agency, matchedVehicle) ->
                                    val targetVehicle = matchedVehicle ?: agency.vehicles.first()
                                    AgencyProviderOfferCard(
                                        agency = agency,
                                        vehicle = matchedVehicle,
                                        showSpecificVehicle = targetKey != "__ALL__",
                                        accentColor = accentColor,
                                        isMarathi = isMarathi,
                                        onClick = { onOpenAgency(agency, matchedVehicle) },
                                        onCallClick = { callTargetPair = agency to targetVehicle },
                                        onBookClick = { onBookRedirectChat(agency, targetVehicle, true) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        callTargetPair?.let { (targetAgency, targetVeh) ->
            WebRtcCallSoonDialog(
                isMarathi = isMarathi,
                onDismiss = { callTargetPair = null },
                onChatAndBook = {
                    callTargetPair = null
                    onBookRedirectChat(targetAgency, targetVeh, true)
                }
            )
        }
    }
}

@Composable
private fun AgencyProviderOfferCard(
    agency: TravelAgencyCatalog,
    vehicle: TravelVehicleRate?,
    showSpecificVehicle: Boolean,
    accentColor: Color,
    isMarathi: Boolean,
    onClick: () -> Unit,
    onCallClick: () -> Unit,
    onBookClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isMarathi) agency.nameMr else agency.nameEn,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = DarkSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(15.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(shape = RoundedCornerShape(6.dp), color = SuccessGreen) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(String.format(Locale.US, "%.1f", agency.rating), color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${if (isMarathi) agency.addressMr else agency.addressEn} • ${agency.reviewCount} ${if (isMarathi) "रिव्ह्यूज" else "reviews"} • ${agency.vehicles.size} ${if (agency.isTempoAgency) (if (isMarathi) "टेम्पो" else "Tempos") else (if (isMarathi) "गाड्या" else "Cars")}",
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (vehicle != null) {
                    val fareText = buildString {
                        if (showSpecificVehicle) {
                            append("${vehicle.name} (${vehicle.seatsLabel}): ")
                        } else {
                            append(if (isMarathi) "सुरुवात " else "From ")
                        }
                        if (vehicle.flatPriceLabel != null) {
                            append("${vehicle.flatPriceLabel} (₹${vehicle.acRatePerKm}/km)")
                        } else if (vehicle.nonAcRatePerKm != null) {
                            append("Non-AC ₹${vehicle.nonAcRatePerKm}/km • AC ₹${vehicle.acRatePerKm}/km")
                        } else {
                            append("AC ₹${vehicle.acRatePerKm}/km")
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fareText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TravelNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isMarathi) "किमान ${vehicle.minKmPerDay} KM/दिवस" else "Min ${vehicle.minKmPerDay} KM/Day",
                            fontSize = 10.sp,
                            color = TextSecondary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isMarathi) "तपशील पहा →" else "Details →",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCallClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, accentColor),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isMarathi) "कॉल करा" else "Call Now",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onBookClick,
                    modifier = Modifier
                        .weight(1.15f)
                        .height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isMarathi) "बुक करा" else "Book Now",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun TravelVehicleCatalogCard(
    vehicle: TravelVehicleRate,
    isMarathi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false
) {
    Surface(
        modifier = modifier
            .width(156.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) TravelNavy else Color(0xFFE2E8F0)
        ),
        shadowElevation = 1.dp
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .background(Color.White)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = vehicle.imageUrl ?: vehicle.imageRes,
                    contentDescription = vehicle.name,
                    placeholder = painterResource(id = vehicle.imageRes),
                    error = painterResource(id = vehicle.imageRes),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${vehicle.number}. ${vehicle.name}",
                    color = DarkSlate,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = vehicle.seatsLabel,
                    color = TextSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                if (vehicle.nonAcRatePerKm != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Non-AC", fontSize = 9.sp, color = TextSecondary)
                        Text("₹${vehicle.nonAcRatePerKm}/km", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = TravelNavy)
                    }
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color(0xFFE2E8F0)))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("AC", fontSize = 9.sp, color = TextSecondary)
                    Text("₹${vehicle.acRatePerKm}/km", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = TravelNavy)
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, bottom = 7.dp),
                shape = RoundedCornerShape(6.dp),
                color = TravelGoldSoft
            ) {
                Text(
                    text = if (isMarathi) "किमान ${vehicle.minKmPerDay} KM/दिवस" else "Min ${vehicle.minKmPerDay} KM/Day",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TravelNavyDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelAgencyDetailSubScreen(
    agency: TravelAgencyCatalog,
    initialVehicle: TravelVehicleRate?,
    isMarathi: Boolean,
    pickupHint: String,
    dropHint: String,
    onDismiss: () -> Unit,
    onBookRedirectChat: (agency: TravelAgencyCatalog, selectedVehicle: TravelVehicleRate, isAc: Boolean) -> Unit
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0=माहिती व दर, 1=फोटो, 2=रिव्ह्यूज
    var selectedVehicle by remember { mutableStateOf(initialVehicle ?: agency.vehicles.first()) }
    var useAc by remember { mutableStateOf(true) }
    var showWebRtcCallInfo by remember { mutableStateOf(false) }
    var previewPhoto by remember { mutableStateOf<Triple<String, String?, Int>?>(null) }

    val reviews = remember(agency.id) { mutableStateListOf(*agency.initialReviews.toTypedArray()) }
    var newReviewRating by remember { mutableIntStateOf(5) }
    var newReviewText by remember { mutableStateOf("") }
    var newReviewerName by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            topBar = {
                Column(modifier = Modifier.fillMaxWidth().background(Color.White)) {
                    // Full-bleed Agency Top Banner taking the ENTIRE top card space edge-to-edge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                    ) {
                        AsyncImage(
                            model = agency.bannerUrl ?: agency.bannerRes,
                            contentDescription = agency.nameEn,
                            placeholder = painterResource(id = agency.bannerRes),
                            error = painterResource(id = agency.bannerRes),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0x88091B34), Color(0x44091B34), Color(0xD9091B34))
                                    )
                                )
                        )

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .statusBarsPadding()
                                .padding(6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isMarathi) agency.nameMr else agency.nameEn,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(6.dp), color = SuccessGreen) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(String.format(Locale.US, "%.1f", agency.rating), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Icon(Icons.Default.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "• ${agency.reviewCount} ${if (isMarathi) "रिव्ह्यूज" else "reviews"} • ${agency.sinceLabel}",
                                    color = TravelGoldSoft,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = TravelGoldBright, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isMarathi) agency.addressMr else agency.addressEn,
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Horizontal 3-Tab Row: माहिती | फोटो | रिव्ह्यूज
                    TabRow(
                        selectedTabIndex = selectedTabIndex,
                        containerColor = Color.White,
                        contentColor = TravelNavy
                    ) {
                        listOf(
                            if (isMarathi) "माहिती" else "Info",
                            if (isMarathi) "फोटो" else "Photos",
                            if (isMarathi) "रिव्ह्यूज (${reviews.size})" else "Reviews (${reviews.size})"
                        ).forEachIndexed { idx, label ->
                            Tab(
                                selected = selectedTabIndex == idx,
                                onClick = { selectedTabIndex = idx },
                                text = {
                                    Text(
                                        text = label,
                                        fontWeight = if (selectedTabIndex == idx) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = if (selectedTabIndex == idx) TravelNavy else TextSecondary
                                    )
                                }
                            )
                        }
                    }
                }
            },
            bottomBar = {
                // Properly floated above system navigation bar without overlap
                Surface(
                    shadowElevation = 12.dp,
                    color = Color.White
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showWebRtcCallInfo = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, TravelNavy)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, tint = TravelNavy, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMarathi) "कॉल करा" else "Call",
                                fontWeight = FontWeight.ExtraBold,
                                color = TravelNavy,
                                fontSize = 14.sp
                            )
                        }

                        Button(
                            onClick = {
                                onBookRedirectChat(
                                    agency,
                                    selectedVehicle,
                                    useAc || selectedVehicle.nonAcRatePerKm == null
                                )
                            },
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TravelGold)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMarathi) "बुक करा" else "Book Now",
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                fontSize = 14.5.sp
                            )
                        }
                    }
                }
            },
            containerColor = TravelCanvas
        ) { paddingValues ->
            when (selectedTabIndex) {
                0 -> {
                    // Tab 0: माहिती (Info, Fleet Rates & Popular Routes — NO WhatsApp or Map buttons!)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TravelGoldSoft,
                                border = BorderStroke(1.dp, TravelGold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = TravelNavy, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isMarathi) {
                                            "गाडी निवडून 'बुक करा' वर क्लिक करा — थेट मालकासोबत इन-अ‍ॅप चॅटमध्ये बुकिंग पक्की होईल."
                                        } else {
                                            "Pick a vehicle and tap Book Now to chat directly with the agency owner inside the app."
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TravelNavyDark
                                    )
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isMarathi) "उपलब्ध गाड्या व दर" else "Available Vehicles & Rates",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = TravelNavy
                                )
                                if (!agency.isTempoAgency && selectedVehicle.nonAcRatePerKm != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(selected = !useAc, onClick = { useAc = false }, label = { Text("Non-AC", fontSize = 11.sp) })
                                        FilterChip(selected = useAc, onClick = { useAc = true }, label = { Text("AC", fontSize = 11.sp) })
                                    }
                                }
                            }
                        }

                        items(agency.vehicles.chunked(2), key = { row -> "info_${row.first().number}" }) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { v ->
                                    TravelVehicleCatalogCard(
                                        vehicle = v,
                                        isMarathi = isMarathi,
                                        isSelected = selectedVehicle.number == v.number,
                                        onClick = {
                                            selectedVehicle = v
                                            if (v.nonAcRatePerKm == null) useAc = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = if (isMarathi) "प्रसिद्ध मार्ग व माहिती" else "Popular Routes & Info",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = TravelNavy
                                    )
                                    val routes = if (isMarathi) agency.popularRoutesMr else agency.popularRoutesEn
                                    routes.forEach { route ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(route, fontSize = 12.5.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Tab 1: फोटो — Heading / number of each car + 3 horizontal photos of that car!
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(agency.vehicles, key = { "photos_${it.number}" }) { v ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "${v.number}. ${v.name} (${v.seatsLabel})",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    color = TravelNavy
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                val photoAngles = if (isMarathi) {
                                    listOf("फ्रंट व साइड लूक", "केबिन व सीटिंग", "प्रवास / बॅग स्पेस")
                                } else {
                                    listOf("Exterior View", "Interior Seating", "Luggage & Ride View")
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(photoAngles.indices.toList()) { photoIdx ->
                                        val caption = photoAngles[photoIdx]
                                        Surface(
                                            modifier = Modifier
                                                .width(156.dp)
                                                .clickable {
                                                    previewPhoto = Triple("${v.number}. ${v.name} — $caption", v.imageUrl, v.imageRes)
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                            shadowElevation = 1.dp
                                        ) {
                                            Column {
                                                AsyncImage(
                                                    model = v.imageUrl ?: v.imageRes,
                                                    contentDescription = "${v.name} $caption",
                                                    placeholder = painterResource(id = v.imageRes),
                                                    error = painterResource(id = v.imageRes),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(102.dp)
                                                        .background(Color.White)
                                                        .padding(10.dp),
                                                    contentScale = ContentScale.Fit
                                                )
                                                Text(
                                                    text = caption,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TextSecondary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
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
                else -> {
                    // Tab 2: रिव्ह्यूज (Customer Reviews + Write Review)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = if (isMarathi) "तुमचा अनुभव / रिव्ह्यू लिहा" else "Write a Customer Review",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = TravelNavy
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        (1..5).forEach { star ->
                                            IconButton(
                                                onClick = { newReviewRating = star },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (star <= newReviewRating) Icons.Default.Star else Icons.Default.StarBorder,
                                                    contentDescription = "Star $star",
                                                    tint = TravelGoldBright,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = newReviewerName,
                                        onValueChange = { newReviewerName = it },
                                        label = { Text(if (isMarathi) "तुमचे नाव" else "Your Name", fontSize = 12.sp) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = newReviewText,
                                        onValueChange = { newReviewText = it },
                                        label = { Text(if (isMarathi) "प्रवासाचा अनुभव लिहा" else "Share your ride experience", fontSize = 12.sp) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            if (newReviewText.isNotBlank()) {
                                                reviews.add(
                                                    0,
                                                    TravelAgencyReview(
                                                        id = "user_${System.currentTimeMillis()}",
                                                        author = newReviewerName.ifBlank { if (isMarathi) "हिंगोली प्रवासी" else "Hingoli Traveller" },
                                                        rating = newReviewRating,
                                                        comment = newReviewText.trim(),
                                                        dateLabel = if (isMarathi) "आत्ताच" else "Just now"
                                                    )
                                                )
                                                newReviewText = ""
                                                newReviewerName = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = TravelNavy),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (isMarathi) "रिव्ह्यू सबमिट करा" else "Submit Review", fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }

                        items(reviews, key = { it.id }) { rev ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(rev.author, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                        Text(rev.dateLabel, fontSize = 10.5.sp, color = TextSecondary)
                                    }
                                    Row {
                                        repeat(rev.rating) {
                                            Icon(Icons.Default.Star, contentDescription = null, tint = TravelGoldBright, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Text(rev.comment, fontSize = 12.sp, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWebRtcCallInfo) {
        WebRtcCallSoonDialog(
            isMarathi = isMarathi,
            onDismiss = { showWebRtcCallInfo = false },
            onChatAndBook = {
                showWebRtcCallInfo = false
                onBookRedirectChat(agency, selectedVehicle, useAc || selectedVehicle.nonAcRatePerKm == null)
            }
        )
    }

    previewPhoto?.let { (caption, imgUrl, imgRes) ->
        AlertDialog(
            onDismissRequest = { previewPhoto = null },
            title = { Text(caption, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TravelNavy) },
            text = {
                AsyncImage(
                    model = imgUrl ?: imgRes,
                    contentDescription = caption,
                    placeholder = painterResource(id = imgRes),
                    error = painterResource(id = imgRes),
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentScale = ContentScale.Fit
                )
            },
            confirmButton = {
                TextButton(onClick = { previewPhoto = null }) { Text(if (isMarathi) "बंद करा" else "Close") }
            }
        )
    }
}

@Composable
private fun WebRtcCallSoonDialog(
    isMarathi: Boolean,
    onDismiss: () -> Unit,
    onChatAndBook: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Call, contentDescription = null, tint = TravelNavy) },
        title = { Text(if (isMarathi) "इन-अ‍ॅप ऑडिओ कॉल (WebRTC)" else "In-App Voice Call (WebRTC)", fontWeight = FontWeight.Bold, color = TravelNavy) },
        text = {
            Text(
                text = if (isMarathi) {
                    "गोपनीयतेसाठी नंबर न दाखवता अ‍ॅपमधून थेट कॉल सुविधा (WebRTC) लवकरच येत आहे. तोपर्यंत तुम्ही 'बुक करा' वर क्लिक करून मालकासोबत थेट चॅट करू शकता!"
                } else {
                    "Private in-app WebRTC calling is coming soon! Tap 'Book Now' to message the owner directly via in-app chat."
                },
                fontSize = 13.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onChatAndBook,
                colors = ButtonDefaults.buttonColors(containerColor = TravelGold)
            ) { Text(if (isMarathi) "थेट चॅट / बुक करा" else "Chat & Book Now", color = Color.White, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isMarathi) "ठीक आहे" else "OK") }
        }
    )
}
