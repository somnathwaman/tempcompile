package com.hingoli.hub.ui.superapp

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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

@Composable
private fun CarIconFallbackImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
    bgColor: Color = Color(0xFFF8FAFC),
    iconTint: Color = Color(0xFF94A3B8)
) {
    var loaded by remember(model) { mutableStateOf(false) }
    Box(
        modifier = modifier.background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        if (!loaded) {
            Icon(
                imageVector = Icons.Default.DirectionsCar,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
        if (model != null && (model !is String || model.isNotBlank())) {
            AsyncImage(
                model = model,
                contentDescription = contentDescription,
                onSuccess = { loaded = true },
                onError = { loaded = false },
                modifier = imageModifier.fillMaxSize(),
                contentScale = contentScale
            )
        }
    }
}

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
    val bannerUrl: String? = R2_TRAVEL_BANNER,
    val galleryUrls: List<String> = emptyList()
)

val HINGOLI_TRAVEL_AGENCIES: List<TravelAgencyCatalog> = listOf(
    TravelAgencyCatalog(
        id = "tuljai",
        ownerUserId = 1L,
        listingId = 2150721L,
        nameEn = "Tuljai Tours & Travels",
        nameMr = "तुळजाई टूर्स अँड ट्रॅव्हल्स",
        sinceLabel = "Verified on Google • Hingoli",
        addressMr = "श्री नगर, हिंगोली, महाराष्ट्र 431513",
        addressEn = "Shree Nagar, Hingoli, Maharashtra 431513",
        rating = 5.0,
        reviewCount = 44,
        bannerUrl = "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_tuljai_0_e79b4ba7af.jpg",
        galleryUrls = listOf(
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_tuljai_0_e79b4ba7af.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_tuljai_1_cc5a1c0bc7.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_tuljai_2_3a1181d821.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_tuljai_3_e997935f5a.jpg"
        ),
        popularRoutesMr = listOf("हिंगोली ↔ पुणे / मुंबई", "औंढा नागनाथ व परळी वैजनाथ दर्शन", "नांदेड विमानतळ पिकअप व ड्रॉप"),
        popularRoutesEn = listOf("Hingoli ↔ Pune / Mumbai", "Aundha Nagnath & Parli Vaijnath Darshan", "Nanded Airport Pickup & Drop"),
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
            TravelAgencyReview("t1", "Sarang Sethiya", 5, "Tuljai travels is highly recommended cab service for tours within Maharashtra. Clean car, polite & punctual service for Aundha Nagnath and Parli Vaijnath darshan.", "2 months ago"),
            TravelAgencyReview("t2", "Pammu Kumar", 5, "Excellent service for our trip from Hingoli station to Parli Vaijnath via Aundha Nagnath. Pickup on time and polite driver.", "4 weeks ago"),
            TravelAgencyReview("t3", "Ayush prajapati", 5, "Excellent service and helpful team throughout the journey. Comfortable and hassle-free travel.", "3 months ago")
        )
    ),
    TravelAgencyCatalog(
        id = "akshad",
        ownerUserId = 2L,
        listingId = 2150722L,
        nameEn = "Akshad Tours and Travells",
        nameMr = "अक्षद टूर्स अँड ट्रॅव्हल्स",
        sinceLabel = "Verified on Google • Hingoli",
        addressMr = "तपडिया नगर, हिंगोली, महाराष्ट्र 431513",
        addressEn = "Tapdiya Nagar, Hingoli, Maharashtra 431513",
        rating = 5.0,
        reviewCount = 2,
        bannerUrl = "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_akshad_0_d888df5126.jpg",
        galleryUrls = listOf(
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_akshad_0_d888df5126.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_akshad_1_459dc9a425.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_akshad_2_c0906f6f66.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_akshad_3_b9eb76199d.jpg"
        ),
        popularRoutesMr = listOf("हिंगोली ↔ पुणे / छत्रपती संभाजीनगर", "फॅमिली व बिझनेस कॅब बुकिंग"),
        popularRoutesEn = listOf("Hingoli ↔ Pune / Chh. Sambhajinagar", "Family & Corporate Cab Rental"),
        vehicles = listOf(
            TravelVehicleRate(1, "SWIFT DZIRE", "5 Seater", 11, 12, 300, false, R.drawable.img_car_dzire, imageUrl = "${R2_TRAVEL_BASE}car_dzire.png"),
            TravelVehicleRate(2, "ERTIGA", "7 Seater", 13, 14, 300, false, R.drawable.img_car_ertiga, imageUrl = "${R2_TRAVEL_BASE}car_ertiga.png"),
            TravelVehicleRate(3, "SCORPIO", "7 Seater", 15, 16, 300, false, R.drawable.img_car_scorpio, imageUrl = "${R2_TRAVEL_BASE}car_scorpio.png"),
            TravelVehicleRate(4, "CRETA", "5 Seater", 14, 15, 300, false, R.drawable.img_car_creta, imageUrl = "${R2_TRAVEL_BASE}car_creta.png")
        ),
        initialReviews = listOf(
            TravelAgencyReview("ak1", "gajanan jadhav", 5, "New car, clean interior, good services and experienced driver.", "Google Review")
        )
    ),
    TravelAgencyCatalog(
        id = "amol",
        ownerUserId = 3L,
        listingId = 2150723L,
        nameEn = "Amol Tours And Travels",
        nameMr = "अमोल टूर्स अँड ट्रॅव्हल्स",
        sinceLabel = "Verified on Google • Hingoli",
        addressMr = "मस्तानशाह नगर, बांगर नगर बस स्टॉपजवळ, हिंगोली 431513",
        addressEn = "Near Bus Stop, Mastanshah Nagar, Bangar Nagar, Hingoli 431513",
        rating = 5.0,
        reviewCount = 103,
        bannerUrl = R2_TRAVEL_BANNER,
        galleryUrls = emptyList(),
        popularRoutesMr = listOf("हिंगोली ↔ पुणे / मुंबई / नागपूर", "ग्रुप ट्रिप व लग्न कार्य ट्रॅव्हलर"),
        popularRoutesEn = listOf("Hingoli ↔ Pune / Mumbai / Nagpur", "Group Tours & Wedding Traveller"),
        vehicles = listOf(
            TravelVehicleRate(1, "SWIFT DZIRE", "5 Seater", 11, 12, 300, false, R.drawable.img_car_dzire, imageUrl = "${R2_TRAVEL_BASE}car_dzire.png"),
            TravelVehicleRate(2, "ERTIGA", "7 Seater", 13, 14, 300, false, R.drawable.img_car_ertiga, imageUrl = "${R2_TRAVEL_BASE}car_ertiga.png"),
            TravelVehicleRate(3, "KIA CARENS", "7 Seater", 15, 16, 300, false, R.drawable.img_car_carens, imageUrl = "${R2_TRAVEL_BASE}car_carens.png"),
            TravelVehicleRate(4, "FORCE CRUISER", "12 Seater", 17, 18, 300, false, R.drawable.img_car_cruiser, imageUrl = "${R2_TRAVEL_BASE}car_cruiser.png"),
            TravelVehicleRate(5, "TEMPO TRAVELLER", "20 Seater", 25, 27, 300, false, R.drawable.img_car_traveller, imageUrl = "${R2_TRAVEL_BASE}car_traveller.png")
        ),
        initialReviews = listOf(
            TravelAgencyReview("am1", "Sagar Wankhede", 5, "Had a great pleasure traveling with Amol Tours and Travels, highly recommended!", "Google Review"),
            TravelAgencyReview("am2", "Rohidas Khandare", 5, "The traveller was comfortable and clean, and the driver is skillful and experienced.", "Google Review"),
            TravelAgencyReview("am3", "Ganesh Ghuge", 5, "Best service in Hingoli.", "Google Review")
        )
    ),
    TravelAgencyCatalog(
        id = "nikesh",
        ownerUserId = 1L,
        listingId = 2150727L,
        nameEn = "Nikesh tours and travels",
        nameMr = "निकेश टूर्स अँड ट्रॅव्हल्स",
        sinceLabel = "Verified on Google • Hingoli",
        addressMr = "आनंद नगर, वाशिम-अकोला रोड, हिंगोली 431513",
        addressEn = "Hingoli - Washim - Akola Rd, Anand Nagar, Hingoli 431513",
        rating = 5.0,
        reviewCount = 56,
        bannerUrl = "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_nikesh_0_cfe75c70b0.jpg",
        galleryUrls = listOf(
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_nikesh_0_cfe75c70b0.jpg"
        ),
        popularRoutesMr = listOf("हिंगोली ↔ अकोला / वाशिम / नागपूर", "सर्व प्रकारच्या गाड्या उपलब्ध"),
        popularRoutesEn = listOf("Hingoli ↔ Akola / Washim / Nagpur", "All Types of Rental Cars"),
        vehicles = listOf(
            TravelVehicleRate(1, "SWIFT DZIRE", "5 Seater", 11, 12, 300, false, R.drawable.img_car_dzire, imageUrl = "${R2_TRAVEL_BASE}car_dzire.png"),
            TravelVehicleRate(2, "ERTIGA", "7 Seater", 13, 14, 300, false, R.drawable.img_car_ertiga, imageUrl = "${R2_TRAVEL_BASE}car_ertiga.png"),
            TravelVehicleRate(3, "SCORPIO", "7 Seater", 15, 16, 300, false, R.drawable.img_car_scorpio, imageUrl = "${R2_TRAVEL_BASE}car_scorpio.png"),
            TravelVehicleRate(4, "FORCE CRUISER", "12 Seater", 17, 18, 300, false, R.drawable.img_car_cruiser, imageUrl = "${R2_TRAVEL_BASE}car_cruiser.png")
        ),
        initialReviews = listOf(
            TravelAgencyReview("nk1", "Nitin Pawar", 5, "Very reliable person for travel bookings in Hingoli.", "2 months ago"),
            TravelAgencyReview("nk2", "Pavan Gaikwad", 5, "All types of cars available for booking here.", "3 months ago")
        )
    ),
    TravelAgencyCatalog(
        id = "omsai",
        ownerUserId = 2L,
        listingId = 2150728L,
        nameEn = "Om Sai Tour & Travel Hingoli",
        nameMr = "ओम साई टूर अँड ट्रॅव्हल हिंगोली",
        sinceLabel = "24 Hours Service • Hingoli",
        addressMr = "खटकाळी बायपास, गणपती मंदिराजवळ, रघुनंदन कॉलनी, हिंगोली 431513",
        addressEn = "Khatkali Bypass, near Ganpati Temple, Raghunandan Colony, Hingoli 431513",
        rating = 4.9,
        reviewCount = 24,
        bannerUrl = "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_omsai_0_af9844271d.jpg",
        galleryUrls = listOf(
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_omsai_0_af9844271d.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_omsai_1_9dd25b99d2.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_omsai_2_10551780d4.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_omsai_3_01414e64ff.jpg"
        ),
        popularRoutesMr = listOf("२४ तास आउटस्टेशन कॅब सेवा", "ज्योतिर्लिंग दर्शन व एअरपोर्ट ड्रॉप"),
        popularRoutesEn = listOf("24 Hours Outstation Cab Service", "Jyotirlinga Tours & Airport Drop"),
        vehicles = listOf(
            TravelVehicleRate(1, "SWIFT DZIRE", "5 Seater", 11, 12, 300, false, R.drawable.img_car_dzire, imageUrl = "${R2_TRAVEL_BASE}car_dzire.png"),
            TravelVehicleRate(2, "ERTIGA", "7 Seater", 13, 14, 300, false, R.drawable.img_car_ertiga, imageUrl = "${R2_TRAVEL_BASE}car_ertiga.png"),
            TravelVehicleRate(3, "KIA CARENS", "7 Seater", 15, 16, 300, false, R.drawable.img_car_carens, imageUrl = "${R2_TRAVEL_BASE}car_carens.png"),
            TravelVehicleRate(4, "CRETA", "5 Seater", 14, 15, 300, false, R.drawable.img_car_creta, imageUrl = "${R2_TRAVEL_BASE}car_creta.png"),
            TravelVehicleRate(5, "TEMPO TRAVELLER", "20 Seater", 25, 27, 300, false, R.drawable.img_car_traveller, imageUrl = "${R2_TRAVEL_BASE}car_traveller.png")
        ),
        initialReviews = listOf(
            TravelAgencyReview("os1", "ankush jadhav", 5, "Scorpio condition is very good and comfortable, driver is very knowledgeable and experienced.", "Google Review"),
            TravelAgencyReview("os2", "Varsha Chakke", 5, "Very good car rental services for tours.", "Google Review")
        )
    ),
    TravelAgencyCatalog(
        id = "sstours",
        ownerUserId = 3L,
        listingId = 2150729L,
        nameEn = "SS Tour's Hingoli",
        nameMr = "एस.एस. टूर्स हिंगोली",
        sinceLabel = "Verified on Google • Hingoli",
        addressMr = "खटकाळी बायपास, नांदेड बायपास, एसआरपी कॅम्प, हिंगोली 431513",
        addressEn = "Khatkali Bypass, Nanded Bypass, SRP Camp, Hingoli 431513",
        rating = 4.8,
        reviewCount = 13,
        bannerUrl = "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_sstours_0_3ceec78b6f.jpg",
        galleryUrls = listOf(
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_sstours_0_3ceec78b6f.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_sstours_1_02b3b9c260.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_sstours_2_6ee0627ca3.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_sstours_3_e6ab9eeeae.jpg"
        ),
        popularRoutesMr = listOf("हिंगोली ↔ नांदेड / हैदराबाद / मुंबई", "वेळेवर पिकअप व आरामदायी प्रवास"),
        popularRoutesEn = listOf("Hingoli ↔ Nanded / Hyderabad / Mumbai", "Punctual Pickup & Safe Travel"),
        vehicles = listOf(
            TravelVehicleRate(1, "SWIFT DZIRE", "5 Seater", 11, 12, 300, false, R.drawable.img_car_dzire, imageUrl = "${R2_TRAVEL_BASE}car_dzire.png"),
            TravelVehicleRate(2, "ERTIGA", "7 Seater", 13, 14, 300, false, R.drawable.img_car_ertiga, imageUrl = "${R2_TRAVEL_BASE}car_ertiga.png"),
            TravelVehicleRate(3, "SCORPIO", "7 Seater", 15, 16, 300, false, R.drawable.img_car_scorpio, imageUrl = "${R2_TRAVEL_BASE}car_scorpio.png"),
            TravelVehicleRate(4, "FORCE URBANIA", "17 Seater", null, 37, 300, false, R.drawable.img_car_urbania, imageUrl = "${R2_TRAVEL_BASE}car_urbania.png")
        ),
        initialReviews = listOf(
            TravelAgencyReview("ss1", "Pitar Swami", 5, "Reliable travel agency in Hingoli city, qualified drivers and punctual schedule.", "Google Review"),
            TravelAgencyReview("ss2", "Rasul Sayyed", 5, "Vehicles were clean and comfortable. Perfect experience, highly recommend.", "Google Review")
        )
    ),
    TravelAgencyCatalog(
        id = "vinod",
        ownerUserId = 1L,
        listingId = 2150730L,
        nameEn = "Vinod tours and travels Hingoli",
        nameMr = "विनोद टूर्स अँड ट्रॅव्हल्स हिंगोली",
        sinceLabel = "Verified on Google • Hingoli",
        addressMr = "नाईक नगर, शिवराज नगर, तपडिया नगर, हिंगोली 431513",
        addressEn = "Naik Nagar, Shivraj Nagar, Tapdiya Nagar, Hingoli 431513",
        rating = 5.0,
        reviewCount = 11,
        bannerUrl = "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_vinod_0_f422e25c99.jpg",
        galleryUrls = listOf(
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_vinod_0_f422e25c99.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_vinod_1_3cc5238a34.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_vinod_2_00763262f1.jpg",
            "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/gb_vinod_3_643dd77a46.jpg"
        ),
        popularRoutesMr = listOf("हिंगोली शहर व महाराष्ट्रात सर्वत्र प्रवास", "स्वच्छ गाड्या व अनुभवी ड्रायव्हर"),
        popularRoutesEn = listOf("Hingoli City & All Maharashtra Tours", "Clean Vehicles & Experienced Drivers"),
        vehicles = listOf(
            TravelVehicleRate(1, "SWIFT DZIRE", "5 Seater", 11, 12, 300, false, R.drawable.img_car_dzire, imageUrl = "${R2_TRAVEL_BASE}car_dzire.png"),
            TravelVehicleRate(2, "ERTIGA", "7 Seater", 13, 14, 300, false, R.drawable.img_car_ertiga, imageUrl = "${R2_TRAVEL_BASE}car_ertiga.png"),
            TravelVehicleRate(3, "FORCE CRUISER", "12 Seater", 17, 18, 300, false, R.drawable.img_car_cruiser, imageUrl = "${R2_TRAVEL_BASE}car_cruiser.png"),
            TravelVehicleRate(4, "CRETA", "5 Seater", 14, 15, 300, false, R.drawable.img_car_creta, imageUrl = "${R2_TRAVEL_BASE}car_creta.png")
        ),
        initialReviews = listOf(
            TravelAgencyReview("vn1", "Vinod Bhagat", 5, "Nice ride and amazing journey!", "1 month ago"),
            TravelAgencyReview("vn2", "Nagesh Sudke", 5, "Good service and clean cab.", "2 months ago")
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
    var callTargetPair by remember { mutableStateOf<Pair<TravelAgencyCatalog, TravelVehicleRate>?>(null) }

    val cols = if (uniqueVehicles.size <= 3) 3 else 4
    val vehicleRows = remember(uniqueVehicles, cols) { uniqueVehicles.chunked(cols) }
    val baseCardH = 104.dp
    val selectedCardH = 114.dp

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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Row-aligned Vehicle Grid + Intact Liquid Concave Bridge Drawer (exact match to Services cards)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            vehicleRows.forEachIndexed { rowIndex, rowVehicles ->
                val activeColIndex = rowVehicles.indexOfFirst { it.name == selectedVehicleName }
                    .takeIf { it >= 0 }
                val hasActiveInRow = activeColIndex != null
                val activeVehicleInRow = activeColIndex?.let { rowVehicles.getOrNull(it) }

                val animCol = remember(agencies, rowIndex, hasActiveInRow) {
                    Animatable((activeColIndex ?: 0).toFloat())
                }

                LaunchedEffect(hasActiveInRow, activeColIndex) {
                    if (hasActiveInRow && activeColIndex != null) {
                        animCol.animateTo(
                            targetValue = activeColIndex.toFloat(),
                            animationSpec = spring(dampingRatio = 0.74f, stiffness = 360f)
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowVehicles.forEach { vehicle ->
                            val isSelected = selectedVehicleName == vehicle.name
                            val (_, minAcRate) = vehicleStats[vehicle.name] ?: (1 to vehicle.acRatePerKm)
                            val cardHeight = if (isSelected) selectedCardH else baseCardH
                            val imgScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.07f else 1.0f,
                                animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f),
                                label = "vehImgScale_${vehicle.name}"
                            )
                            val cardShape = if (isSelected) {
                                RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                            } else {
                                RoundedCornerShape(12.dp)
                            }
                            val tabStrokeColor = if (isSelected) accentColor.copy(alpha = 0.55f) else Color(0xFFE2E8F0)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (hasActiveInRow) selectedCardH else baseCardH),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(cardHeight)
                                        .clip(cardShape)
                                        .background(Color.White)
                                        .drawBehind {
                                            val bw = size.width
                                            val bh = size.height
                                            val strokeW = (if (isSelected) 1.5.dp else 1.dp).toPx()
                                            val half = strokeW / 2f
                                            val r = 12.dp.toPx().coerceAtMost(minOf(bw, bh) / 2f)
                                            if (isSelected) {
                                                // Continuous U-shaped outline (left -> rounded top -> right), open at bottom for liquid neck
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
                                            selectedVehicleName = if (isSelected) null else vehicle.name
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 4.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .padding(horizontal = 2.dp, vertical = 1.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CarIconFallbackImage(
                                                model = vehicle.imageUrl ?: vehicle.imageRes,
                                                contentDescription = vehicle.name,
                                                modifier = Modifier.fillMaxSize(),
                                                imageModifier = Modifier.graphicsLayer(
                                                    scaleX = imgScale,
                                                    scaleY = imgScale
                                                ),
                                                contentScale = ContentScale.Fit,
                                                iconSize = 20.dp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = vehicle.name,
                                            color = if (isSelected) accentColor else DarkSlate,
                                            fontSize = 9.8.sp,
                                            lineHeight = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = vehicle.flatPriceLabel ?: "₹$minAcRate/km",
                                            color = if (isSelected) accentColor else TextSecondary,
                                            fontSize = 9.2.sp,
                                            lineHeight = 11.sp,
                                            fontWeight = FontWeight.Bold,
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
                        repeat(cols - rowVehicles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    // Intact Liquid Concave Bridge + Expanded White Listings Panel directly below this row
                    AnimatedVisibility(
                        visible = hasActiveInRow,
                        enter = expandVertically(
                            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                        ),
                        exit = shrinkVertically(
                            animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing)
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    val w = size.width
                                    val h = size.height
                                    if (w <= 80f || h <= 24f) return@drawBehind

                                    val strokeW = 1.5.dp.toPx()
                                    val half = strokeW / 2f
                                    val sidePad = 14.dp.toPx()
                                    val bottomInset = 4.dp.toPx().coerceAtMost(h / 4f)
                                    val sL = sidePad + half
                                    val sR = (w - sidePad - half).coerceAtLeast(sL + 60f)
                                    val hasNeck = activeColIndex != null
                                    val maxBridgeH = 8.dp.toPx().coerceAtMost((h - bottomInset) * 0.4f)
                                    val shoulderY = if (hasNeck) maxBridgeH else 2.dp.toPx()
                                    val availV = ((h - bottomInset - shoulderY) / 2f).coerceAtLeast(0f)
                                    val availH = ((sR - sL) / 4f).coerceAtLeast(0f)
                                    val cR = 14.dp.toPx().coerceAtMost(minOf(availH, availV))
                                    val bR = 16.dp.toPx().coerceAtMost(minOf(availH, availV))

                                    val gapPx = 8.dp.toPx()
                                    val cardW = ((w - sidePad * 2f - gapPx * (cols - 1)) / cols.toFloat()).coerceAtLeast(24f)
                                    val colF = animCol.value
                                    val rawTabL = sidePad + colF * (cardW + gapPx) + half
                                    val maxTabL = (sR - 24f).coerceAtLeast(sL)
                                    val tabL = rawTabL.coerceIn(sL, maxTabL)
                                    val minTabR = (tabL + 16f).coerceAtMost(sR)
                                    val tabR = (sidePad + colF * (cardW + gapPx) + cardW - half).coerceIn(minTabR, sR)
                                    val flareL = 11.dp.toPx().coerceAtMost((tabL - sL).coerceAtLeast(0f))
                                    val flareR = 11.dp.toPx().coerceAtMost((sR - tabR).coerceAtLeast(0f))

                                    val fillPath = Path().apply {
                                        moveTo(sL + bR, h - bottomInset)
                                        cubicTo(
                                            sL + bR * 0.45f, h - bottomInset,
                                            sL, h - bottomInset - bR * 0.45f,
                                            sL, h - bottomInset - bR
                                        )
                                        lineTo(sL, shoulderY + cR)

                                        if (hasNeck && (tabR - tabL) > 16f) {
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

                                    drawPath(path = fillPath, color = Color.White)

                                    val outlinePath = Path().apply {
                                        if (hasNeck && (tabR - tabL) > 16f) {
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
                                            addPath(fillPath)
                                        }
                                    }

                                    drawPath(
                                        path = outlinePath,
                                        color = accentColor.copy(alpha = 0.55f),
                                        style = Stroke(width = strokeW)
                                    )
                                }
                        ) {
                            AnimatedContent(
                                targetState = activeVehicleInRow?.name ?: "__NONE__",
                                transitionSpec = {
                                    EnterTransition.None togetherWith ExitTransition.None
                                },
                                label = "vehLiquidContent_${rowIndex}"
                            ) { targetVehicleName ->
                                val targetVehObj = remember(uniqueVehicles, targetVehicleName) {
                                    uniqueVehicles.firstOrNull { it.name == targetVehicleName }
                                }
                                val providersForKey = remember(agencies, targetVehicleName) {
                                    if (targetVehicleName == "__NONE__") {
                                        emptyList()
                                    } else {
                                        agencies.mapNotNull { agency ->
                                            val matched = agency.vehicles.firstOrNull { it.name == targetVehicleName }
                                            if (matched != null) agency to matched else null
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = 26.dp,
                                            end = 26.dp,
                                            top = if (activeColIndex != null) 16.dp else 10.dp,
                                            bottom = 14.dp
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = targetVehObj?.let { "${it.name} (${it.seatsLabel})" } ?: providersHeaderPrefix,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                color = DarkSlate
                                            )
                                            Text(
                                                text = if (isMarathi) {
                                                    "${providersForKey.size} उपलब्ध ट्रॅव्हल पार्टनर्स • सर्वोत्तम दर"
                                                } else {
                                                    "${providersForKey.size} available partners • Best rates"
                                                },
                                                fontSize = 11.sp,
                                                color = accentColor,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clickable { selectedVehicleName = null },
                                            shape = CircleShape,
                                            color = accentColor.copy(alpha = 0.10f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Close",
                                                    tint = accentColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    providersForKey.forEach { (agency, matchedVehicle) ->
                                        AgencyProviderOfferCard(
                                            agency = agency,
                                            vehicle = matchedVehicle,
                                            showSpecificVehicle = true,
                                            accentColor = accentColor,
                                            isMarathi = isMarathi,
                                            onClick = { onOpenAgency(agency, matchedVehicle) },
                                            onCallClick = { callTargetPair = agency to matchedVehicle },
                                            onBookClick = { onBookRedirectChat(agency, matchedVehicle, true) }
                                        )
                                    }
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarIconFallbackImage(
                    model = agency.bannerUrl,
                    contentDescription = agency.nameEn,
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop,
                    iconSize = 22.dp,
                    bgColor = Color(0xFFF1F5F9),
                    iconTint = Color(0xFF64748B)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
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
                }
            }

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
                CarIconFallbackImage(
                    model = vehicle.imageUrl ?: vehicle.imageRes,
                    contentDescription = vehicle.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    iconSize = 28.dp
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
                        CarIconFallbackImage(
                            model = agency.bannerUrl,
                            contentDescription = agency.nameEn,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            iconSize = 44.dp,
                            bgColor = Color(0xFFE2E8F0),
                            iconTint = Color(0xFF64748B)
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
                        if (agency.galleryUrls.isNotEmpty()) {
                            item(key = "gb_gallery") {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = if (isMarathi) "गूगल बिझनेस फोटो" else "Google Business Photos",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp,
                                        color = TravelNavy
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        itemsIndexed(agency.galleryUrls) { idx, gUrl ->
                                            Surface(
                                                modifier = Modifier
                                                    .width(176.dp)
                                                    .height(124.dp)
                                                    .clickable {
                                                        previewPhoto = Triple(
                                                            "${if (isMarathi) agency.nameMr else agency.nameEn} #${idx + 1}",
                                                            gUrl,
                                                            agency.bannerRes
                                                        )
                                                    },
                                                shape = RoundedCornerShape(12.dp),
                                                color = Color.White,
                                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                                shadowElevation = 1.dp
                                            ) {
                                                CarIconFallbackImage(
                                                    model = gUrl,
                                                    contentDescription = "Google Business Photo ${idx + 1}",
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop,
                                                    iconSize = 24.dp,
                                                    bgColor = Color(0xFFF1F5F9),
                                                    iconTint = Color(0xFF64748B)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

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
                                                CarIconFallbackImage(
                                                    model = v.imageUrl ?: v.imageRes,
                                                    contentDescription = "${v.name} $caption",
                                                    modifier = Modifier.fillMaxWidth().height(102.dp),
                                                    imageModifier = Modifier.padding(10.dp),
                                                    contentScale = ContentScale.Fit,
                                                    iconSize = 28.dp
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
                CarIconFallbackImage(
                    model = imgUrl ?: imgRes,
                    contentDescription = caption,
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentScale = ContentScale.Fit,
                    iconSize = 36.dp,
                    iconTint = Color(0xFF64748B)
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
