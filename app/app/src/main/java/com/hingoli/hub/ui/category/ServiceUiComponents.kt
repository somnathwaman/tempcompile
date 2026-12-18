package com.hingoli.hub.ui.category

import androidx.annotation.DrawableRes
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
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
    @DrawableRes val photoRes: Int,
    val keywords: List<String>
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

val SERVICE_POPULAR_TILES = listOf(
    PopularServiceTileDef(
        routeId = -201,
        filterKey = "electrician",
        titleMr = "इलेक्ट्रिशियन",
        titleEn = "Electrician",
        borderColor = Color(0xFFFDE68A),
        iconTintBg = Color(0xFFFEF9C3),
        iconRes = R.drawable.ic_svc_electrician,
        photoRes = R.drawable.img_svc_photo_electrician,
        keywords = listOf("electr", "wiring", "inverter", "switch")
    ),
    PopularServiceTileDef(
        routeId = -202,
        filterKey = "plumber",
        titleMr = "प्लंबर्स",
        titleEn = "Plumbers",
        borderColor = Color(0xFFBAE6FD),
        iconTintBg = Color(0xFFE0F2FE),
        iconRes = R.drawable.ic_svc_plumber,
        photoRes = R.drawable.img_home_svc_plumber,
        keywords = listOf("plumb", "pipe", "water", "tank", "ro", "purifier")
    ),
    PopularServiceTileDef(
        routeId = -203,
        filterKey = "ac",
        titleMr = "AC व फ्रिज",
        titleEn = "AC & Fridge",
        borderColor = Color(0xFF99F6E4),
        iconTintBg = Color(0xFFCCFBF1),
        iconRes = R.drawable.ic_svc_appliances,
        photoRes = R.drawable.img_home_svc_ac,
        keywords = listOf("ac ", "ac&", "cool", "fridge", "wash", "appli", "tv", "ro")
    ),
    PopularServiceTileDef(
        routeId = -204,
        filterKey = "mechanic",
        titleMr = "मेकॅनिक",
        titleEn = "Mechanic",
        borderColor = Color(0xFFCBD5E1),
        iconTintBg = Color(0xFFF1F5F9),
        iconRes = R.drawable.ic_svc_bike_repair,
        photoRes = R.drawable.img_svc_photo_mechanic,
        keywords = listOf("mechan", "garage", "bike", "car ", "scooter", "puncture", "tractor")
    ),
    PopularServiceTileDef(
        routeId = -216,
        filterKey = "room",
        titleMr = "रूम बुकिंग",
        titleEn = "Room Book",
        borderColor = Color(0xFFBAE6FD),
        iconTintBg = Color(0xFFE0F2FE),
        iconRes = R.drawable.ic_home_quick_room,
        photoRes = R.drawable.img_svc_photo_room,
        keywords = listOf("room booking", "room/pg", "pg ", " pg", "hostel", "rent room", "single room", "1rk", "1bhk", "रूम")
    ),
    PopularServiceTileDef(
        routeId = -217,
        filterKey = "hotel",
        titleMr = "हॉटेल बुकिंग",
        titleEn = "Hotel Book",
        borderColor = Color(0xFFFDE68A),
        iconTintBg = Color(0xFFFEF3C7),
        iconRes = R.drawable.ic_home_quick_hotel_stay,
        photoRes = R.drawable.img_svc_photo_hotel,
        keywords = listOf("hotel booking", "lodge", "lodging", "resort", "yatri", "guest house", "palace", "residency", "लॉज")
    ),
    PopularServiceTileDef(
        routeId = -209,
        filterKey = "painter",
        titleMr = "पेंटर्स",
        titleEn = "Painters",
        borderColor = Color(0xFFFECDD3),
        iconTintBg = Color(0xFFFFE4E6),
        iconRes = R.drawable.ic_svc_painter,
        photoRes = R.drawable.img_home_svc_painter,
        keywords = listOf("paint", "whitewash", "colour", "color")
    ),
    PopularServiceTileDef(
        routeId = -207,
        filterKey = "cleaning",
        titleMr = "पेस्ट व सफाई",
        titleEn = "Pest & Clean",
        borderColor = Color(0xFFFDE68A),
        iconTintBg = Color(0xFFFEF3C7),
        iconRes = R.drawable.ic_svc_cleaning,
        photoRes = R.drawable.img_home_svc_pest,
        keywords = listOf("clean", "safai", "swachh", "pest", "tank")
    ),
    PopularServiceTileDef(
        routeId = -208,
        filterKey = "carpenter",
        titleMr = "सुतार सेवा",
        titleEn = "Carpenter",
        borderColor = Color(0xFFBBF7D0),
        iconTintBg = Color(0xFFDCFCE7),
        iconRes = R.drawable.ic_svc_carpenter,
        photoRes = R.drawable.img_svc_photo_carpenter,
        keywords = listOf("carpenter", "wood", "furniture", "plywood")
    ),
    PopularServiceTileDef(
        routeId = -210,
        filterKey = "salon",
        titleMr = "सलून व ब्युटी",
        titleEn = "Salon",
        borderColor = Color(0xFFFBCFE8),
        iconTintBg = Color(0xFFFDF2F8),
        iconRes = R.drawable.ic_svc_salon,
        photoRes = R.drawable.img_svc_photo_salon,
        keywords = listOf("salon", "bridal", "beauty", "parl", "hair")
    ),
    PopularServiceTileDef(
        routeId = -211,
        filterKey = "photo",
        titleMr = "फोटोग्राफी",
        titleEn = "Events",
        borderColor = Color(0xFFFED7AA),
        iconTintBg = Color(0xFFFFEDD5),
        iconRes = R.drawable.ic_svc_camera,
        photoRes = R.drawable.img_svc_photo_events,
        keywords = listOf("photo", "wedding", "event", "video", "mandap", "cater")
    ),
    PopularServiceTileDef(
        routeId = -212,
        filterKey = "tutor",
        titleMr = "ट्यूशन",
        titleEn = "Tuition",
        borderColor = Color(0xFFDDD6FE),
        iconTintBg = Color(0xFFF5F3FF),
        iconRes = R.drawable.ic_svc_tutor,
        photoRes = R.drawable.img_svc_photo_tutor,
        keywords = listOf("tuition", "tutor", "teacher", "coaching", "class", "academy", "education")
    ),
    PopularServiceTileDef(
        routeId = -213,
        filterKey = "tech",
        titleMr = "मोबाईल व CCTV",
        titleEn = "Tech & CCTV",
        borderColor = Color(0xFFBFDBFE),
        iconTintBg = Color(0xFFEFF6FF),
        iconRes = R.drawable.ic_svc_computer,
        photoRes = R.drawable.img_svc_photo_tech,
        keywords = listOf("computer", "laptop", "mobile", "cctv", "wifi", "internet", "digital", "it ")
    ),
    PopularServiceTileDef(
        routeId = -214,
        filterKey = "construction",
        titleMr = "बांधकाम",
        titleEn = "Construction",
        borderColor = Color(0xFFFED7AA),
        iconTintBg = Color(0xFFFFF7ED),
        iconRes = R.drawable.ic_svc_mason,
        photoRes = R.drawable.img_svc_photo_construction,
        keywords = listOf("mason", "construct", "weld", "fabricat", "tile", "marble", "renovat", "contractor")
    ),
    PopularServiceTileDef(
        routeId = -215,
        filterKey = "daily",
        titleMr = "टिफिन व इतर",
        titleEn = "Daily Needs",
        borderColor = Color(0xFFD9F99D),
        iconTintBg = Color(0xFFF7FEE7),
        iconRes = R.drawable.ic_svc_chef,
        photoRes = R.drawable.img_svc_photo_tiffin,
        keywords = listOf("tiffin", "cook", "chef", "milk", "driver", "security", "maid", "daily", "packers", "tempo")
    )
)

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
    @DrawableRes photoRes: Int,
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
                ) {
                    Image(
                        painter = painterResource(id = photoRes),
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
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
