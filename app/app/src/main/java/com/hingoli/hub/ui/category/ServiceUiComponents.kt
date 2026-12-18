package com.hingoli.hub.ui.category

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.hingoli.hub.R
import com.hingoli.hub.data.model.Category
import com.hingoli.hub.data.model.Listing
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.*
import com.hingoli.hub.ui.theme.*
import java.util.Locale

val SevaEmerald = Color(0xFF0D9488)
val SevaEmeraldDark = Color(0xFF0F766E)
val SevaEmeraldSoft = Color(0xFFF0FDFA)
val SevaRatingGreen = Color(0xFF059669)
val SevaTopBidGold = Color(0xFFEAB308)
val SevaCanvas = Color(0xFFF8FAFC)

private val HINGOLI_FALLBACK_POINT = HingoliGeoPoint(19.7174, 77.1494, "Hingoli", "हिंगोली")

data class ServiceDivisionDef(
    val routeId: Int,
    val titleMr: String,
    val titleEn: String,
    val subtitleMr: String,
    val subtitleEn: String,
    val gradStart: Color,
    val gradEnd: Color,
    val pocketColor: Color,
    @DrawableRes val iconRes: Int,
    val keywords: List<String>
)

data class PopularServiceTileDef(
    val routeId: Int,
    val filterKey: String,
    val titleMr: String,
    val titleEn: String,
    val borderColor: Color,
    val iconTintBg: Color,
    @DrawableRes val iconRes: Int,
    @DrawableRes val photoRes: Int? = null,
    val imageUrl: String? = null,
    val keywords: List<String>
)

data class ServiceCategoryGroupDef(
    val key: String,
    val titleMr: String,
    val titleEn: String,
    val cards: List<PopularServiceTileDef>
)

val SERVICE_DIVISIONS = listOf(
    ServiceDivisionDef(
        routeId = -101,
        titleMr = "घरगुती सेवा",
        titleEn = "Home Services",
        subtitleMr = "इलेक्ट्रिशियन, प्लंबर, AC",
        subtitleEn = "Electrician, Plumber, AC",
        gradStart = Color(0xFF0369A1),
        gradEnd = Color(0xFF0EA5E9),
        pocketColor = Color(0xFFE0F2FE),
        iconRes = R.drawable.ic_div_home_service,
        keywords = listOf("electr", "plumb", "carpenter", "ac ", "wiring", "pipe", "fan", "paint", "mason")
    ),
    ServiceDivisionDef(
        routeId = -102,
        titleMr = "डॉक्टर व लॅब",
        titleEn = "Doctors & Labs",
        subtitleMr = "तपासणी व रक्त चाचणी",
        subtitleEn = "Clinics & Pathology Labs",
        gradStart = Color(0xFF047857),
        gradEnd = Color(0xFF10B981),
        pocketColor = Color(0xFFDCFCE7),
        iconRes = R.drawable.ic_div_doctor_lab,
        keywords = listOf("doctor", "clinic", "hospital", "lab", "diagnostic", "health", "medical", "dental", "blood")
    ),
    ServiceDivisionDef(
        routeId = -103,
        titleMr = "रिपेअर व मेकॅनिक",
        titleEn = "Repair & Mechanic",
        subtitleMr = "फ्रिज, टीव्ही, बाइक, कार",
        subtitleEn = "Appliances, Bike & Car",
        gradStart = Color(0xFFD97706),
        gradEnd = Color(0xFFF59E0B),
        pocketColor = Color(0xFFFEF3C7),
        iconRes = R.drawable.ic_div_repair_tools,
        keywords = listOf("mechan", "garage", "bike", "car", "fridge", "wash", "tv", "appli", "laptop", "mobile", "cctv")
    ),
    ServiceDivisionDef(
        routeId = -104,
        titleMr = "सफाई व सलून",
        titleEn = "Cleaning & Salon",
        subtitleMr = "सफाई, पेस्ट, सलून, ट्यूशन",
        subtitleEn = "Cleaning, Salon & Tutors",
        gradStart = Color(0xFF4338CA),
        gradEnd = Color(0xFF6366F1),
        pocketColor = Color(0xFFE0E7FF),
        iconRes = R.drawable.ic_div_clean_salon,
        keywords = listOf("clean", "safai", "pest", "salon", "beauty", "parl", "bridal", "tutor", "photo", "event")
    )
)

private const val R2_CAT_BASE = "https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/category_images/"

val SERVICE_CATEGORY_GROUPS: List<ServiceCategoryGroupDef> = listOf(
    ServiceCategoryGroupDef(
        key = "gharguti",
        titleMr = "घरगुती सेवा",
        titleEn = "Home Services",
        cards = listOf(
            PopularServiceTileDef(-201, "electrician", "इलेक्ट्रिशियन", "Electrician", Color(0xFFFDE68A), Color(0xFFFEF9C3), R.drawable.ic_svc_electrician, R.drawable.img_svc_photo_electrician, null, listOf("electr", "wiring", "inverter", "switch")),
            PopularServiceTileDef(-202, "plumber", "प्लंबर्स", "Plumbers", Color(0xFFBAE6FD), Color(0xFFE0F2FE), R.drawable.ic_svc_plumber, R.drawable.img_home_svc_plumber, null, listOf("plumb", "pipe", "water", "tank", "ro", "purifier")),
            PopularServiceTileDef(-203, "ac", "AC व फ्रिज", "AC & Fridge", Color(0xFF99F6E4), Color(0xFFCCFBF1), R.drawable.ic_svc_appliances, R.drawable.img_home_svc_ac, null, listOf("ac ", "ac&", "cool", "fridge", "wash", "appli", "tv")),
            PopularServiceTileDef(-208, "carpenter", "सुतार सेवा", "Carpenter", Color(0xFFBBF7D0), Color(0xFFDCFCE7), R.drawable.ic_svc_carpenter, R.drawable.img_svc_photo_carpenter, null, listOf("carpenter", "wood", "furniture", "plywood")),
            PopularServiceTileDef(-209, "painter", "पेंटर्स", "Painters", Color(0xFFFECDD3), Color(0xFFFFE4E6), R.drawable.ic_svc_painter, R.drawable.img_home_svc_painter, null, listOf("paint", "whitewash", "colour", "color")),
            PopularServiceTileDef(-207, "cleaning", "पेस्ट व सफाई", "Pest & Clean", Color(0xFFFDE68A), Color(0xFFFEF3C7), R.drawable.ic_svc_cleaning, R.drawable.img_home_svc_pest, null, listOf("clean", "safai", "swachh", "pest", "tank")),
            PopularServiceTileDef(-214, "construction", "बांधकाम", "Construction", Color(0xFFFED7AA), Color(0xFFFFF7ED), R.drawable.ic_svc_mason, R.drawable.img_svc_photo_construction, null, listOf("mason", "construct", "weld", "fabricat", "tile", "marble", "renovat", "contractor")),
            PopularServiceTileDef(-215, "daily", "टिफिन व घरकाम", "Tiffin & Care", Color(0xFFD9F99D), Color(0xFFF7FEE7), R.drawable.ic_svc_chef, R.drawable.img_svc_photo_tiffin, null, listOf("tiffin", "cook", "chef", "milk", "driver", "security", "maid", "daily", "packers", "tempo"))
        )
    ),
    ServiceCategoryGroupDef(
        key = "stay",
        titleMr = "रूम व हॉटेल बुकिंग",
        titleEn = "Room & Hotel Booking",
        cards = listOf(
            PopularServiceTileDef(-216, "room", "रूम बुकिंग", "Room Book", Color(0xFFBAE6FD), Color(0xFFE0F2FE), R.drawable.ic_home_quick_room, R.drawable.img_svc_photo_room, null, listOf("room booking", "room/pg", "pg ", " pg", "hostel", "rent room", "single room", "1rk", "1bhk", "रूम")),
            PopularServiceTileDef(-217, "hotel", "हॉटेल बुकिंग", "Hotel Book", Color(0xFFFDE68A), Color(0xFFFEF3C7), R.drawable.ic_home_quick_hotel_stay, R.drawable.img_svc_photo_hotel, null, listOf("hotel booking", "lodge", "lodging", "resort", "yatri", "guest house", "palace", "residency", "लॉज"))
        )
    ),
    ServiceCategoryGroupDef(
        key = "personal",
        titleMr = "पर्सनल सेवा",
        titleEn = "Personal Care",
        cards = listOf(
            PopularServiceTileDef(-210, "salon", "सलून व ब्युटी", "Salon", Color(0xFFFBCFE8), Color(0xFFFDF2F8), R.drawable.ic_svc_salon, R.drawable.img_svc_photo_salon, null, listOf("salon", "hair", "parl", "beauty")),
            PopularServiceTileDef(-218, "bridal", "ब्रायडल मेकअप", "Bridal Makeup", Color(0xFFFBCFE8), Color(0xFFFDF2F8), R.drawable.ic_svc_salon, null, "${R2_CAT_BASE}bridal-makeup.jpg", listOf("bridal", "makeup", "dulhan")),
            PopularServiceTileDef(-219, "mehendi", "मेहंदी आर्टिस्ट", "Mehendi", Color(0xFFFED7AA), Color(0xFFFFF7ED), R.drawable.ic_svc_salon, null, "${R2_CAT_BASE}mehendi-artist.jpg", listOf("mehendi", "mehndi", "henna")),
            PopularServiceTileDef(-220, "spa", "स्पा व मसाज", "Spa & Massage", Color(0xFFBBF7D0), Color(0xFFDCFCE7), R.drawable.ic_svc_salon, null, "${R2_CAT_BASE}spa-massage.jpg", listOf("spa", "massage", "wellness", "therapy"))
        )
    ),
    ServiceCategoryGroupDef(
        key = "digital",
        titleMr = "डिजिटल सेवा",
        titleEn = "Digital Services",
        cards = listOf(
            PopularServiceTileDef(-213, "computer", "कॉम्प्युटर रिपेअर", "Computer", Color(0xFFBFDBFE), Color(0xFFEFF6FF), R.drawable.ic_svc_computer, R.drawable.img_svc_photo_tech, null, listOf("computer repair", "laptop", "pc ", "printer", "ssd", "windows")),
            PopularServiceTileDef(-221, "mobile", "मोबाईल रिपेअर", "Mobile Repair", Color(0xFFC7D2FE), Color(0xFFEEF2FF), R.drawable.ic_svc_computer, null, "${R2_CAT_BASE}mobile-repair.jpg", listOf("mobile", "phone repair", "screen", "smartphone")),
            PopularServiceTileDef(-222, "cctv", "CCTV बसवणे", "CCTV Setup", Color(0xFFA5F3FC), Color(0xFFECFEFF), R.drawable.ic_svc_camera, null, "${R2_CAT_BASE}cctv-installation.jpg", listOf("cctv", "camera", "security cam", "dvr")),
            PopularServiceTileDef(-223, "wifi", "वायफाय व वेब", "WiFi & Web", Color(0xFFDDD6FE), Color(0xFFF5F3FF), R.drawable.ic_svc_computer, null, "${R2_CAT_BASE}wifi-internet-setup.jpg", listOf("wifi", "internet", "broadband", "website", "digital", "form"))
        )
    ),
    ServiceCategoryGroupDef(
        key = "professional",
        titleMr = "प्रोफेशनल सेवा",
        titleEn = "Professional",
        cards = listOf(
            PopularServiceTileDef(-224, "lawyer", "वकील व कायदे", "Advocate", Color(0xFFCBD5E1), Color(0xFFF8FAFC), R.drawable.ic_svc_pro, null, "${R2_CAT_BASE}advocate-lawyer.jpg", listOf("advocate", "lawyer", "legal", "court", "notary", "वकील")),
            PopularServiceTileDef(-225, "ca", "CA व टॅक्स", "CA & Tax", Color(0xFFBFDBFE), Color(0xFFEFF6FF), R.drawable.ic_svc_accountant, null, "${R2_CAT_BASE}ca-tax-consultant.jpg", listOf("ca ", "tax", "gst", "audit", "account", "itr")),
            PopularServiceTileDef(-226, "realestate", "रिअल इस्टेट", "Real Estate", Color(0xFFBBF7D0), Color(0xFFF0FDF4), R.drawable.ic_svc_pro, null, "${R2_CAT_BASE}real-estate-agent.jpg", listOf("real estate", "property", "broker", "plot", "flat")),
            PopularServiceTileDef(-227, "finance", "विमा व कर्ज", "Insurance/Loan", Color(0xFFFDE68A), Color(0xFFFEFCE8), R.drawable.ic_svc_accountant, null, "${R2_CAT_BASE}insurance-agent.jpg", listOf("insurance", "lic", "loan", "finance", "passport"))
        )
    ),
    ServiceCategoryGroupDef(
        key = "tutoring",
        titleMr = "ट्यूटरिंग व शिक्षण",
        titleEn = "Tutoring",
        cards = listOf(
            PopularServiceTileDef(-212, "tutor", "होम ट्यूटर", "Home Tutor", Color(0xFFDDD6FE), Color(0xFFF5F3FF), R.drawable.ic_svc_tutor, R.drawable.img_svc_photo_tutor, null, listOf("home tutor", "tuition", "tutor", "teacher")),
            PopularServiceTileDef(-228, "coaching", "कोचिंग क्लासेस", "Coaching", Color(0xFFBAE6FD), Color(0xFFE0F2FE), R.drawable.ic_svc_tutor, null, "https://images.unsplash.com/photo-1524178232363-1fb2b075b655?w=800&q=80", listOf("coaching", "academy", "classes", "mpsc", "neet", "jee")),
            PopularServiceTileDef(-229, "comp_edu", "कॉम्प्युटर क्लास", "Computer Edu", Color(0xFFC7D2FE), Color(0xFFEEF2FF), R.drawable.ic_svc_computer, null, "${R2_CAT_BASE}computer-training.jpg", listOf("computer training", "ms-cit", "mscit", "tally", "coding")),
            PopularServiceTileDef(-230, "english", "इंग्रजी व कला", "English & Arts", Color(0xFFFECDD3), Color(0xFFFFF1F2), R.drawable.ic_svc_tutor, null, "${R2_CAT_BASE}english-speaking.jpg", listOf("english", "spoken", "music", "dance", "yoga"))
        )
    ),
    ServiceCategoryGroupDef(
        key = "events",
        titleMr = "इव्हेंट्स व कार्यक्रम",
        titleEn = "Events",
        cards = listOf(
            PopularServiceTileDef(-211, "photo", "फोटोग्राफी", "Photography", Color(0xFFFED7AA), Color(0xFFFFEDD5), R.drawable.ic_svc_camera, R.drawable.img_svc_photo_events, null, listOf("photo", "video", "wedding", "prewedding")),
            PopularServiceTileDef(-231, "catering", "केटरिंग सेवा", "Catering", Color(0xFFFDE68A), Color(0xFFFEF3C7), R.drawable.ic_svc_chef, null, "${R2_CAT_BASE}catering-service.jpg", listOf("catering", "cater", "achari", "bhojan", "thali")),
            PopularServiceTileDef(-232, "tent", "मंडप व सजावट", "Tent & Decor", Color(0xFFFBCFE8), Color(0xFFFDF2F8), R.drawable.ic_svc_pro, null, "${R2_CAT_BASE}tent-decoration.jpg", listOf("tent", "mandap", "decor", "flower", "event planner")),
            PopularServiceTileDef(-233, "dj", "डीजे व साऊंड", "DJ & Sound", Color(0xFFDDD6FE), Color(0xFFF5F3FF), R.drawable.ic_svc_camera, null, "${R2_CAT_BASE}dj-sound-system.jpg", listOf("dj", "sound", "music", "band", "pandit"))
        )
    ),
    ServiceCategoryGroupDef(
        key = "automotive",
        titleMr = "ऑटोमोटिव्ह सेवा",
        titleEn = "Automotive",
        cards = listOf(
            PopularServiceTileDef(-204, "bike", "बाईक गॅरेज", "Bike Garage", Color(0xFFCBD5E1), Color(0xFFF1F5F9), R.drawable.ic_svc_bike_repair, null, "${R2_CAT_BASE}bike-repair.jpg", listOf("bike", "scooter", "two wheeler", "garage")),
            PopularServiceTileDef(-234, "car_mech", "कार मेकॅनिक", "Car Mechanic", Color(0xFFBFDBFE), Color(0xFFEFF6FF), R.drawable.ic_svc_bike_repair, R.drawable.img_svc_photo_mechanic, null, listOf("car mechanic", "car ", "mechan", "dent", "auto electr")),
            PopularServiceTileDef(-235, "car_wash", "कार वॉश व पंक्चर", "Wash & Puncture", Color(0xFFA5F3FC), Color(0xFFECFEFF), R.drawable.ic_svc_cleaning, null, "${R2_CAT_BASE}car-wash.jpg", listOf("car wash", "wash", "puncture", "tyre", "towing")),
            PopularServiceTileDef(-236, "tractor", "ट्रॅक्टर दुरुस्ती", "Tractor Repair", Color(0xFFBBF7D0), Color(0xFFDCFCE7), R.drawable.ic_svc_tractor, null, "https://images.unsplash.com/photo-1530267981375-f0de937f5f13?w=800&q=80", listOf("tractor", "agri", "harvester", "farm"))
        )
    )
)

val SERVICE_POPULAR_TILES: List<PopularServiceTileDef> = SERVICE_CATEGORY_GROUPS.flatMap { it.cards }

fun findServiceKeywordsForNegativeId(categoryId: Int): List<String>? {
    SERVICE_DIVISIONS.firstOrNull { it.routeId == categoryId }?.let { return it.keywords }
    SERVICE_POPULAR_TILES.firstOrNull { it.routeId == categoryId }?.let { return it.keywords }
    return null
}

fun Listing.matchesServiceKeywords(keywords: List<String>): Boolean {
    if (keywords.isEmpty()) return true
    val prof = inferServiceProfession(this)
    val hay = "$title ${categoryName.orEmpty()} ${subcategoryName.orEmpty()} $prof ${description.orEmpty()}".lowercase()
    return keywords.any { kw -> hay.contains(kw.lowercase()) }
}

@Composable
fun ServiceDivisionCard(
    division: ServiceDivisionDef,
    isMarathi: Boolean,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(66.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = if (isSelected) BorderStroke(2.dp, Color(0xFF0F172A)) else null,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(division.gradStart, division.gradEnd)))
        ) {
            // Right curved pastel pocket drawn cleanly with Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    color = division.pocketColor,
                    radius = h * 0.85f,
                    center = Offset(x = w * 0.88f, y = h * 0.50f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMarathi) division.titleMr else division.titleEn,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isMarathi) division.subtitleMr else division.subtitleEn,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 9.5.sp,
                        lineHeight = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Image(
                    painter = painterResource(id = division.iconRes),
                    contentDescription = if (isMarathi) division.titleMr else division.titleEn,
                    modifier = Modifier.size(34.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

@Composable
fun PopularServicePhotoCard(
    title: String,
    @DrawableRes photoRes: Int? = null,
    imageUrl: String? = null,
    @DrawableRes fallbackIconRes: Int? = null,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = if (isSelected) BorderStroke(2.dp, SevaEmerald) else BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = if (isSelected) 3.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFFF1F5F9))
                ) {
                    if (photoRes != null) {
                        Image(
                            painter = painterResource(id = photoRes),
                            contentDescription = title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (!imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (fallbackIconRes != null) {
                        Image(
                            painter = painterResource(id = fallbackIconRes),
                            contentDescription = title,
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(SevaEmerald),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = title,
                color = if (isSelected) SevaEmeraldDark else Color(0xFF0F172A),
                fontSize = 9.5.sp,
                lineHeight = 11.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun PopularServiceIconCard(
    tile: PopularServiceTileDef,
    isMarathi: Boolean,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = if (isMarathi) tile.titleMr else tile.titleEn
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            border = if (isSelected) BorderStroke(2.dp, SevaEmeraldDark) else null,
            shadowElevation = if (isSelected) 3.dp else 1.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                tile.iconTintBg,
                                tile.borderColor.copy(alpha = 0.78f)
                            )
                        )
                    )
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = tile.iconRes),
                    contentDescription = label,
                    modifier = Modifier.size(34.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) SevaEmeraldDark else TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ServiceLiquidCategorySection(
    group: ServiceCategoryGroupDef,
    selectedFilterKey: String?,
    allExperts: List<Listing>,
    selectedExpertFilter: String,
    userLocation: HingoliGeoPoint?,
    isMarathi: Boolean,
    onSelectFilterKey: (String?) -> Unit,
    onSelectExpertFilter: (String) -> Unit,
    onListingClick: (Long) -> Unit,
    onBookChatClick: (Listing) -> Unit
) {
    val context = LocalContext.current
    val groupTitle = if (isMarathi) group.titleMr else group.titleEn
    val cardRows = remember(group) { group.cards.chunked(4) }
    val activeCardInGroup = remember(selectedFilterKey, group) {
        group.cards.firstOrNull { it.filterKey == selectedFilterKey }
    }
    val trackBgColor = Color(0xFFE0F3EF)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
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
                    modifier = Modifier.clickable { onSelectFilterKey(null) },
                    shape = RoundedCornerShape(999.dp),
                    color = SevaEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SevaEmerald.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = if (isMarathi) "बंद करा ×" else "Close ×",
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
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(trackBgColor)
                .padding(top = 10.dp)
        ) {
            cardRows.forEachIndexed { rowIndex, rowTiles ->
                val activeColIndex = rowTiles.indexOfFirst { it.filterKey == selectedFilterKey }
                    .takeIf { it >= 0 }
                val hasActiveInRow = activeColIndex != null

                var hasColMeasurement by remember(group.key, rowIndex) { mutableStateOf(false) }
                val animColIndex = remember(group.key, rowIndex) { Animatable(0f) }

                LaunchedEffect(activeColIndex) {
                    if (activeColIndex == null) {
                        hasColMeasurement = false
                    } else if (!hasColMeasurement) {
                        hasColMeasurement = true
                        animColIndex.snapTo(activeColIndex.toFloat())
                    } else {
                        animColIndex.animateTo(
                            targetValue = activeColIndex.toFloat(),
                            animationSpec = spring(dampingRatio = 0.70f, stiffness = 340f)
                        )
                    }
                }

                val neckBlend by animateFloatAsState(
                    targetValue = if (hasActiveInRow) 1f else 0f,
                    animationSpec = tween(durationMillis = 180),
                    label = "svcNeckBlend_${group.key}_$rowIndex"
                )

                var showSortMenu by remember { mutableStateOf(false) }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            val label = if (isMarathi) tile.titleMr else tile.titleEn
                            val isSelected = selectedFilterKey == tile.filterKey
                            val cardHeight by animateDpAsState(
                                targetValue = if (isSelected) 110.dp else 100.dp,
                                animationSpec = tween(durationMillis = 180),
                                label = "svcCardH_${tile.filterKey}"
                            )
                            val imgScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.07f else 0.98f,
                                animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f),
                                label = "svcImgS_${tile.filterKey}"
                            )
                            val cardShape = if (isSelected) {
                                RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                            } else {
                                RoundedCornerShape(13.dp)
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(110.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(cardHeight.coerceAtLeast(94.dp))
                                        .clip(cardShape)
                                        .background(if (isSelected) Color.White else Color.White.copy(alpha = 0.94f))
                                        .clickable {
                                            onSelectFilterKey(if (isSelected) null else tile.filterKey)
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 5.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(if (isSelected) 28.dp else 0.dp)
                                                .height(3.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) SevaEmerald else Color.Transparent)
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(Color(0xFFF1F5F9))
                                            ) {
                                                if (tile.photoRes != null) {
                                                    Image(
                                                        painter = painterResource(id = tile.photoRes),
                                                        contentDescription = label,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .graphicsLayer(scaleX = imgScale, scaleY = imgScale),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                } else if (!tile.imageUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = tile.imageUrl,
                                                        contentDescription = label,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .graphicsLayer(scaleX = imgScale, scaleY = imgScale),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                } else {
                                                    Image(
                                                        painter = painterResource(id = tile.iconRes),
                                                        contentDescription = label,
                                                        modifier = Modifier.fillMaxSize().padding(8.dp),
                                                        contentScale = ContentScale.Fit
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = label,
                                            color = if (isSelected) SevaEmeraldDark else Color(0xFF0F172A),
                                            fontSize = 9.5.sp,
                                            lineHeight = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                    }
                                }
                            }
                        }
                        repeat(4 - rowTiles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    // Liquid Groovy Concave Bridge + Expanded White Listings Panel straight below this row
                    AnimatedVisibility(
                        visible = hasActiveInRow,
                        enter = expandVertically(
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                        ) + fadeIn(tween(200)),
                        exit = shrinkVertically(
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
                        ) + fadeOut(tween(150))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    val w = size.width
                                    val h = size.height
                                    if (w <= 60f || h <= 28f) return@drawBehind

                                    val inset = 4.dp.toPx().coerceAtMost(h / 4f)
                                    val sL = inset
                                    val sR = (w - inset).coerceAtLeast(sL + 60f)
                                    val maxBridgeH = 14.dp.toPx().coerceAtMost((h - inset * 2f) * 0.45f)
                                    val bridgeH = maxBridgeH * neckBlend
                                    val shoulderY = (if (neckBlend > 0.05f) bridgeH else 4.dp.toPx()).coerceAtMost(h - inset * 2f)
                                    val availV = ((h - inset - shoulderY) / 2f).coerceAtLeast(0f)
                                    val availH = ((sR - sL) / 4f).coerceAtLeast(0f)
                                    val cR = 16.dp.toPx().coerceAtMost(minOf(availH, availV))
                                    val bR = 18.dp.toPx().coerceAtMost(minOf(availH, availV))

                                    val padPx = 12.dp.toPx()
                                    val gapPx = 8.dp.toPx()
                                    val cardW = ((w - padPx * 2f - gapPx * 3f) / 4f).coerceAtLeast(24f)
                                    val rawTabL = padPx + animColIndex.value * (cardW + gapPx)
                                    val maxTabL = (sR - 24f).coerceAtLeast(sL)
                                    val tabL = rawTabL.coerceIn(sL, maxTabL)
                                    val minTabR = (tabL + 16f).coerceAtMost(sR)
                                    val tabR = (rawTabL + cardW).coerceIn(minTabR, sR)
                                    val flareL = (16.dp.toPx() * neckBlend).coerceAtMost((tabL - sL).coerceAtLeast(0f))
                                    val flareR = (16.dp.toPx() * neckBlend).coerceAtMost((sR - tabR).coerceAtLeast(0f))

                                    val fillPath = Path().apply {
                                        moveTo(sL + bR, h - inset)
                                        cubicTo(
                                            sL + bR * 0.45f, h - inset,
                                            sL, h - inset - bR * 0.45f,
                                            sL, h - inset - bR
                                        )
                                        lineTo(sL, shoulderY + cR)

                                        if (neckBlend > 0.05f && (tabR - tabL) > 16f) {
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

                                        lineTo(sR, h - inset - bR)
                                        cubicTo(
                                            sR, h - inset - bR * 0.45f,
                                            sR - bR * 0.45f, h - inset,
                                            sR - bR, h - inset
                                        )
                                        close()
                                    }

                                    drawPath(path = fillPath, color = Color.White)

                                    val outlinePath = Path().apply {
                                        if (neckBlend > 0.05f && (tabR - tabL) > 16f) {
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
                                            } else {
                                                cubicTo(tabL, shoulderY * 0.35f, sL, shoulderY * 0.45f, sL, shoulderY + cR)
                                            }
                                            lineTo(sL, h - inset - bR)
                                            cubicTo(
                                                sL, h - inset - bR * 0.45f,
                                                sL + bR * 0.45f, h - inset,
                                                sL + bR, h - inset
                                            )
                                            lineTo(sR - bR, h - inset)
                                            cubicTo(
                                                sR - bR * 0.45f, h - inset,
                                                sR, h - inset - bR * 0.45f,
                                                sR, h - inset - bR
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
                                            } else {
                                                cubicTo(sR, shoulderY * 0.45f, tabR, shoulderY * 0.35f, tabR, 0f)
                                            }
                                        } else {
                                            addPath(fillPath)
                                        }
                                    }

                                    drawPath(
                                        path = outlinePath,
                                        color = SevaEmerald.copy(alpha = 0.20f),
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }
                        ) {
                            AnimatedContent(
                                targetState = activeCardInGroup?.filterKey ?: "__NONE__",
                                transitionSpec = {
                                    (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 16 }) togetherWith
                                        fadeOut(tween(140))
                                },
                                label = "svcLiquidContent_${group.key}_$rowIndex"
                            ) { targetKey ->
                                val tileDef = remember(group, targetKey) {
                                    group.cards.firstOrNull { it.filterKey == targetKey }
                                }
                                val matchedExperts = remember(allExperts, tileDef, selectedExpertFilter, userLocation) {
                                    val kws = tileDef?.keywords.orEmpty()
                                    if (tileDef == null || kws.isEmpty()) {
                                        emptyList()
                                    } else {
                                        val origin = userLocation ?: HINGOLI_FALLBACK_POINT
                                        val filtered = allExperts.filter { item ->
                                            val matchesCat = item.matchesServiceKeywords(kws)
                                            val matchesSortFilter = when (selectedExpertFilter) {
                                                "Verified" -> item.isVerified
                                                "Top Rated" -> item.avgRating >= 4.0
                                                else -> true
                                            }
                                            matchesCat && matchesSortFilter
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
                                }

                                val cardLabel = tileDef?.let { if (isMarathi) it.titleMr else it.titleEn }.orEmpty()

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = 14.dp,
                                            end = 14.dp,
                                            top = if (neckBlend > 0.05f) 20.dp else 12.dp,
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
                                                text = if (isMarathi) "$cardLabel • उपलब्ध सेवा" else "$cardLabel • Available Pros",
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = SevaEmeraldDark
                                            )
                                            Text(
                                                text = if (isMarathi) "${matchedExperts.size} सेवा पुरवठादार" else "${matchedExperts.size} providers",
                                                fontSize = 11.sp,
                                                color = TextSecondary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box {
                                                Surface(
                                                    modifier = Modifier.clickable { showSortMenu = true },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = SevaEmeraldSoft,
                                                    border = BorderStroke(1.dp, SevaEmerald.copy(alpha = 0.25f))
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
                                                            color = SevaEmeraldDark
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.ArrowDropDown,
                                                            contentDescription = "Sort",
                                                            tint = SevaEmeraldDark,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                                DropdownMenu(
                                                    expanded = showSortMenu,
                                                    onDismissRequest = { showSortMenu = false },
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
                                                                onSelectExpertFilter(key)
                                                                showSortMenu = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clickable { onSelectFilterKey(null) },
                                                shape = CircleShape,
                                                color = SevaEmerald.copy(alpha = 0.10f)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = null,
                                                        tint = SevaEmeraldDark,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (matchedExperts.isEmpty()) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFFF8FAFC),
                                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                                        ) {
                                            Text(
                                                text = if (isMarathi) "या श्रेणीत सध्या कोणतेही लिस्टिंग उपलब्ध नाही. लवकरच जोडले जातील." else "No active listings in this category yet.",
                                                fontSize = 12.sp,
                                                color = TextSecondary,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    } else {
                                        matchedExperts.forEachIndexed { idx, listing ->
                                            val dialPhone = listing.user?.phone?.filter { it.isDigit() }?.takeLast(10)
                                            ServiceTopBidCard(
                                                listing = listing,
                                                rankIndex = idx + 1,
                                                isMarathi = isMarathi,
                                                userLocation = userLocation,
                                                onCardClick = { onListingClick(listing.listingId) },
                                                onCallClick = {
                                                    if (!dialPhone.isNullOrBlank()) {
                                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialPhone")))
                                                    } else {
                                                        onListingClick(listing.listingId)
                                                    }
                                                },
                                                onBookClick = { onBookChatClick(listing) }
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
    }
}

@Composable
fun ServiceTopBidCard(
    listing: Listing,
    rankIndex: Int,
    isMarathi: Boolean,
    userLocation: HingoliGeoPoint? = null,
    onCardClick: () -> Unit,
    onCallClick: () -> Unit,
    onBookClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveRank = listing.rankPosition ?: rankIndex
    val profession = remember(listing.listingId) { inferServiceProfession(listing) }

    val origin = userLocation ?: HINGOLI_FALLBACK_POINT
    val targetPt = remember(listing.listingId) {
        if (listing.latitude != null && listing.longitude != null && listing.latitude != 0.0) {
            HingoliGeoPoint(listing.latitude, listing.longitude, listing.location ?: "Hingoli")
        } else {
            inferListingGeoPoint(listing.title, listing.location)
        }
    }
    val distanceKm = remember(origin, targetPt) {
        calculateDistanceKm(origin, targetPt).coerceIn(0.4, 18.0)
    }
    val distanceLabel = String.format(Locale.US, "%.1f %s", distanceKm, if (isMarathi) "किमी" else "km")

    val ratingValue = if (listing.avgRating > 0) listing.avgRating else 4.7
    val reviewCountValue = if (listing.reviewCount > 0) listing.reviewCount else 24
    val priceText = listing.price?.takeIf { it > 0.0 }?.let {
        if (isMarathi) "₹${String.format("%,.0f", it)} पासून" else "From ₹${String.format("%,.0f", it)}"
    } ?: if (isMarathi) "भेट देऊन दर" else "Inspection Visit"

    val localityText = listing.location?.takeIf { it.isNotBlank() } ?: (listing.city ?: "Gandhi Chowk")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 1.5.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 92.dp, height = 94.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF1F5F9))
                ) {
                    SmoothThumbImage(
                        url = listing.mainImageUrl,
                        contentDescription = listing.title,
                        modifier = Modifier.fillMaxSize(),
                        targetWidthPx = 280,
                        targetHeightPx = 280
                    )

                    if (listing.isFeatured || effectiveRank == 1) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(5.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFEAB308)
                        ) {
                            Text(
                                text = "FEATURED",
                                color = Color(0xFF422006),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = listing.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (listing.isVerified) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Verified",
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SevaRatingGreen
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1f", ratingValue),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }

                        Text(
                            text = "• $reviewCountValue ${if (isMarathi) "रेटिंग्ज" else "ratings"}",
                            fontSize = 11.5.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = "$localityText • $distanceLabel • $priceText",
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SevaEmeraldSoft
                    ) {
                        Text(
                            text = profession,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SevaEmeraldDark,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                color = Color(0xFFF1F5F9),
                modifier = Modifier.padding(vertical = 10.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCallClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SevaEmerald),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isMarathi) "कॉल करा" else "Call Now",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onBookClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, SevaEmerald),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = SevaEmeraldDark
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(
                        text = if (isMarathi) "बुक करा" else "Book Slot",
                        color = SevaEmeraldDark,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllServicesCatalogScreen(
    onBackClick: () -> Unit,
    onSelectCategory: (categoryId: Int, categoryName: String) -> Unit,
    viewModel: CategoryViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    LaunchedEffect(Unit) {
        if (uiState.categorySections.isEmpty()) {
            viewModel.loadCategories("services")
        }
    }

    Scaffold(
        topBar = {
            Surface(color = Color.White, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMarathi) "सर्व सेवा विभाग" else "All Service Categories",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isMarathi) "आपली आवश्यक सेवा निवडा" else "Choose any category to view verified pros",
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        },
        containerColor = SevaCanvas
    ) { paddingValues ->
        if (uiState.isLoading && uiState.categorySections.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = SevaEmerald)
            }
        } else {
            AllServicesCatalogList(
                sections = uiState.categorySections,
                isMarathi = isMarathi,
                onSelectPopularTile = { tile ->
                    onSelectCategory(tile.routeId, if (isMarathi) tile.titleMr else tile.titleEn)
                },
                onSelectDbCategory = { cat ->
                    onSelectCategory(cat.categoryId, cat.getLocalizedName(isMarathi))
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 14.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllServicesCatalogSheet(
    sections: List<CategorySection>,
    isMarathi: Boolean,
    onDismiss: () -> Unit,
    onSelectPopularTile: (PopularServiceTileDef) -> Unit,
    onSelectDbCategory: (Category) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isMarathi) "हिंगोली सर्व १८+ सेवा" else "All 18+ Hingoli Services",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (isMarathi) "आपली आवश्यक सेवा निवडा" else "Pick any category to view verified pros",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AllServicesCatalogList(
                sections = sections,
                isMarathi = isMarathi,
                onSelectPopularTile = onSelectPopularTile,
                onSelectDbCategory = onSelectDbCategory,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
            )
        }
    }
}

@Composable
private fun AllServicesCatalogList(
    sections: List<CategorySection>,
    isMarathi: Boolean,
    onSelectPopularTile: (PopularServiceTileDef) -> Unit,
    onSelectDbCategory: (Category) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
    ) {
                // Quick Popular Service Tiles (4-column grid)
                item {
                    SERVICE_POPULAR_TILES.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { tile ->
                                PopularServiceIconCard(
                                    tile = tile,
                                    isMarathi = isMarathi,
                                    onClick = { onSelectPopularTile(tile) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(4 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }

                items(sections, key = { it.category.categoryId }) { section ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectDbCategory(section.category) }
                            ) {
                                val (mainSvg, mainBg) = serviceCategorySvgRes(
                                    section.category.name,
                                    section.category.categoryId
                                )
                                ColorfulSvgBadge(
                                    iconRes = mainSvg,
                                    contentDescription = section.category.name,
                                    bgColor = mainBg,
                                    containerSize = 30.dp,
                                    iconSize = 18.dp,
                                    cornerRadius = 8.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = section.category.getLocalizedName(isMarathi),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = SevaEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            if (section.subcategories.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                section.subcategories.chunked(3).forEach { row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        row.forEach { sub ->
                                            val (subSvg, subBg) = serviceCategorySvgRes(
                                                sub.name,
                                                sub.categoryId,
                                                section.category.name
                                            )
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { onSelectDbCategory(sub) },
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFFF8FAFC),
                                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(7.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    ColorfulSvgBadge(
                                                        iconRes = subSvg,
                                                        contentDescription = sub.getLocalizedName(isMarathi),
                                                        bgColor = subBg,
                                                        containerSize = 28.dp,
                                                        iconSize = 18.dp,
                                                        cornerRadius = 8.dp
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = sub.getLocalizedName(isMarathi),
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
                                        repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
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
fun QuickServiceBookingSheet(
    listing: Listing?,
    isMarathi: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (selectedItems: String, dateStr: String, slotStr: String, total: Double, notes: String) -> Unit
) {
    val profession = remember(listing) { listing?.let { inferServiceProfession(it) } ?: "Home Service" }
    val basePrice = listing?.price?.takeIf { it > 0.0 } ?: 199.0

    val options = remember(listing, profession, isMarathi) {
        listOf(
            Triple(
                if (isMarathi) "$profession तपासणी व व्हिजिट" else "$profession Inspection & Visit",
                if (isMarathi) "प्राथमिक तपासणी" else "1 Visit",
                basePrice
            ),
            Triple(
                if (isMarathi) "संपूर्ण दुरुस्ती / सर्व्हिसिंग" else "Full Repair / Service",
                if (isMarathi) "तज्ञ कारागीर" else "Expert Work",
                basePrice + 150.0
            ),
            Triple(
                if (isMarathi) "अतिरिक्त सुटे भाग फिटिंग" else "Part Replacement / Fitting",
                if (isMarathi) "अंदाजे दर" else "Standard Fit",
                149.0
            )
        )
    }

    var selectedIndex by remember { mutableStateOf(0) }
    var selectedDate by remember { mutableStateOf(if (isMarathi) "आजच" else "Today") }
    var selectedSlot by remember { mutableStateOf("11:00 AM - 01:00 PM") }
    var notes by remember { mutableStateOf("") }

    val selectedTotal = options[selectedIndex].third

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SevaEmeraldSoft,
                border = BorderStroke(1.dp, SevaEmerald.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = SevaEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = listing?.title ?: if (isMarathi) "हिंगोली तज्ञ सेवा बुकिंग" else "Hingoli Expert Service",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = SevaEmeraldDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isMarathi) "कामानंतर पैसे द्या (Pay After Service)" else "Verified Pro • Pay After Service",
                            fontSize = 11.sp,
                            color = SevaRatingGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isMarathi) "सेवेचा प्रकार निवडा" else "Choose Service Type",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))

            options.forEachIndexed { idx, (label, sub, price) ->
                val active = selectedIndex == idx
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clickable { selectedIndex = idx },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) SevaEmeraldSoft else Color.White,
                    border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) SevaEmerald else BorderLight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text(sub, fontSize = 10.5.sp, color = TextSecondary)
                        }
                        Text(
                            text = "₹${price.toInt()}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = SevaEmeraldDark
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isMarathi) "दिवस व वेळ निवडा" else "Select Date & Time Slot",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.5.sp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val dateChoices = if (isMarathi) listOf("आजच", "उद्या", "परवा") else listOf("Today", "Tomorrow", "Next Day")
                dateChoices.forEach { d ->
                    FilterChip(
                        selected = selectedDate == d,
                        onClick = { selectedDate = d },
                        label = { Text(d, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SevaEmeraldSoft,
                            selectedLabelColor = SevaEmeraldDark
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("09:00 AM - 11:00 AM", "11:00 AM - 01:00 PM", "03:00 PM - 06:00 PM").forEach { s ->
                    FilterChip(
                        selected = selectedSlot == s,
                        onClick = { selectedSlot = s },
                        label = { Text(s, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SevaEmeraldSoft,
                            selectedLabelColor = SevaEmeraldDark
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(if (isMarathi) "पत्ता किंवा समस्येची माहिती (ऐच्छिक)" else "Address or problem notes (optional)", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    onConfirm(options[selectedIndex].first, selectedDate, selectedSlot, selectedTotal, notes)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SevaEmerald)
            ) {
                Text(
                    text = if (isMarathi) "स्लॉट बुक करा • ₹${selectedTotal.toInt()}" else "Confirm Booking • ₹${selectedTotal.toInt()}",
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontSize = 15.sp
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
