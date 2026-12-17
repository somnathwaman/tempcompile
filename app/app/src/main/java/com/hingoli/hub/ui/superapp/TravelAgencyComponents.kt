package com.hingoli.hub.ui.superapp

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hingoli.hub.R
import com.hingoli.hub.ui.theme.*
import java.util.Locale

private val TravelNavy = Color(0xFF0F294D)
private val TravelNavyDark = Color(0xFF091B34)
private val TravelGold = Color(0xFFD97706)
private val TravelGoldBright = Color(0xFFF59E0B)
private val TravelGoldSoft = Color(0xFFFEF3C7)
private val TravelCanvas = Color(0xFFF8FAFC)

data class TravelVehicleRate(
    val number: Int,
    val name: String,
    val seatsLabel: String,
    val nonAcRatePerKm: Int?,
    val acRatePerKm: Int,
    val minKmPerDay: Int = 300,
    val isPremiumChoice: Boolean = false,
    @DrawableRes val imageRes: Int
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
    val nameEn: String,
    val nameMr: String,
    val sinceLabel: String,
    val addressMr: String,
    val addressEn: String,
    val primaryPhone: String,
    val secondaryPhone: String?,
    val rating: Double,
    val reviewCount: Int,
    val isFeaturedTop: Boolean,
    val popularRoutesMr: List<String>,
    val popularRoutesEn: List<String>,
    val vehicles: List<TravelVehicleRate>,
    val initialReviews: List<TravelAgencyReview>
)

val HINGOLI_TRAVEL_AGENCIES: List<TravelAgencyCatalog> = listOf(
    TravelAgencyCatalog(
        id = "tuljai",
        nameEn = "TULJAI TOURS & TRAVELS",
        nameMr = "तुळजाई टूर्स अँड ट्रॅव्हल्स",
        sinceLabel = "Since 2014 • Hingoli, Maharashtra",
        addressMr = "श्री नगर, अकोला रोड, हिंगोली, महाराष्ट्र",
        addressEn = "Shree Nagar, Akola Road, Hingoli, Maharashtra",
        primaryPhone = "8830075563",
        secondaryPhone = "9657859519",
        rating = 4.9,
        reviewCount = 186,
        isFeaturedTop = true,
        popularRoutesMr = listOf("हिंगोली ↔ पुणे", "हिंगोली ↔ मुंबई", "हिंगोली ↔ संभाजीनगर", "शिर्डी / तुळजापूर यात्रा", "नांदेड विमानतळ ड्रॉप"),
        popularRoutesEn = listOf("Hingoli ↔ Pune", "Hingoli ↔ Mumbai", "Hingoli ↔ Chh. Sambhajinagar", "Shirdi / Tuljapur Yatra", "Nanded Airport Drop"),
        vehicles = listOf(
            TravelVehicleRate(1, "SWIFT DZIRE", "5 Seater", 11, 12, 300, false, R.drawable.img_car_dzire),
            TravelVehicleRate(2, "ERTIGA", "7 Seater", 13, 14, 300, false, R.drawable.img_car_ertiga),
            TravelVehicleRate(3, "KIA CARENS", "7 Seater", 15, 16, 300, true, R.drawable.img_car_carens),
            TravelVehicleRate(4, "SCORPIO", "7 Seater", 15, 16, 300, false, R.drawable.img_car_scorpio),
            TravelVehicleRate(5, "FORCE CRUISER", "12 Seater", 17, 18, 300, false, R.drawable.img_car_cruiser),
            TravelVehicleRate(6, "TEMPO TRAVELLER", "20 Seater", 25, 27, 300, false, R.drawable.img_car_traveller),
            TravelVehicleRate(7, "FORCE URBANIA", "17 Seater", null, 37, 300, false, R.drawable.img_car_urbania)
        ),
        initialReviews = listOf(
            TravelAgencyReview("t1", "राजेश देशमुख", 5, "पुणे फॅमिली ट्रिपसाठी Kia Carens बुक केली होती. स्वच्छ गाडी आणि वेळेवर सेवा!", "2 दिवसांपूर्वी"),
            TravelAgencyReview("t2", "अमोल पाटील", 5, "लग्न कार्यासाठी Force Cruiser व Tempo Traveller घेतला. उत्तम ड्रायव्हर आणि योग्य दर.", "1 आठवड्यापूर्वी"),
            TravelAgencyReview("t3", "संदीप कुलकर्णी", 5, "नांदेड ते हिंगोली आणि शिर्डी ट्रिप अतिशय आरामदायी झाली. नक्की कॉल करा.", "2 आठवड्यांपूर्वी")
        )
    ),
    TravelAgencyCatalog(
        id = "mauli",
        nameEn = "MAULI TOURS & CABS",
        nameMr = "माऊली टूर्स अँड कॅब्स",
        sinceLabel = "Since 2018 • Hingoli, Maharashtra",
        addressMr = "गांधी चौक, स्टेशन रोड, हिंगोली",
        addressEn = "Gandhi Chowk, Station Road, Hingoli",
        primaryPhone = "9422178090",
        secondaryPhone = null,
        rating = 4.7,
        reviewCount = 92,
        isFeaturedTop = false,
        popularRoutesMr = listOf("हिंगोली ↔ पुणे", "हिंगोली ↔ नागपूर", "नांदेड रेल्वे / एअरपोर्ट"),
        popularRoutesEn = listOf("Hingoli ↔ Pune", "Hingoli ↔ Nagpur", "Nanded Station / Airport"),
        vehicles = listOf(
            TravelVehicleRate(1, "SWIFT DZIRE", "5 Seater", 11, 12, 300, false, R.drawable.img_car_dzire),
            TravelVehicleRate(2, "ERTIGA", "7 Seater", 13, 14, 300, true, R.drawable.img_car_ertiga),
            TravelVehicleRate(3, "SCORPIO", "7 Seater", 15, 16, 300, false, R.drawable.img_car_scorpio)
        ),
        initialReviews = listOf(
            TravelAgencyReview("m1", "प्रशांत जाधव", 5, "अतिशय वेळेवर सेवा आणि स्वच्छ एर्टिगा गाडी मिळाली.", "4 दिवसांपूर्वी")
        )
    ),
    TravelAgencyCatalog(
        id = "siddheshwar",
        nameEn = "SIDDHESHWAR TRAVELS",
        nameMr = "सिद्धेश्वर ट्रॅव्हल्स हिंगोली",
        sinceLabel = "Since 2016 • Hingoli, Maharashtra",
        addressMr = "बस स्टँड रोड, हिंगोली",
        addressEn = "Bus Stand Road, Hingoli",
        primaryPhone = "9823456120",
        secondaryPhone = null,
        rating = 4.8,
        reviewCount = 118,
        isFeaturedTop = false,
        popularRoutesMr = listOf("हिंगोली ↔ मुंबई", "हिंगोली ↔ हैदराबाद", "ज्योतिर्लिंग दर्शन पॅकेज"),
        popularRoutesEn = listOf("Hingoli ↔ Mumbai", "Hingoli ↔ Hyderabad", "Jyotirlinga Tour Package"),
        vehicles = listOf(
            TravelVehicleRate(1, "ERTIGA", "7 Seater", 13, 14, 300, false, R.drawable.img_car_ertiga),
            TravelVehicleRate(2, "FORCE CRUISER", "12 Seater", 17, 18, 300, true, R.drawable.img_car_cruiser),
            TravelVehicleRate(3, "TEMPO TRAVELLER", "20 Seater", 25, 27, 300, false, R.drawable.img_car_traveller)
        ),
        initialReviews = listOf(
            TravelAgencyReview("s1", "निलेश चव्हाण", 5, "औंढा नागनाथ व परळी यात्रेसाठी 12 सीटर क्रुझर बुक केली, उत्कृष्ट अनुभव.", "5 दिवसांपूर्वी")
        )
    )
)

@Composable
fun CarBookingCatalogSection(
    isMarathi: Boolean,
    onOpenAgency: (TravelAgencyCatalog, TravelVehicleRate?) -> Unit
) {
    val context = LocalContext.current
    val featuredAgency = HINGOLI_TRAVEL_AGENCIES.first()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (isMarathi) "कार बुक करा • टूर्स अँड ट्रॅव्हल्स" else "Book a Car • Tours & Travels",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = DarkSlate
                )
                Text(
                    text = if (isMarathi) "मालकाला थेट कॉल करा किंवा कॅटलॉग मधून गाडी बुक करा" else "Call agency owner directly or pick from vehicle rate card",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Featured Tuljai Tours & Travels Royal Catalog Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clickable { onOpenAgency(featuredAgency, featuredAgency.vehicles.firstOrNull()) },
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.5.dp, TravelGold.copy(alpha = 0.65f)),
            shadowElevation = 3.dp
        ) {
            Column {
                // Navy + Gold Banner Header matching Tuljai Catalog
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(TravelNavyDark, TravelNavy)))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TravelGold.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = TravelGoldBright,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isMarathi) featuredAgency.nameMr else featuredAgency.nameEn,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(15.dp))
                            }
                            Text(
                                text = "${featuredAgency.sinceLabel} • ${featuredAgency.rating} ★ (${featuredAgency.reviewCount})",
                                color = TravelGoldSoft,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isMarathi) featuredAgency.addressMr else featuredAgency.addressEn,
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Direct Owner Call + Minimum 300 KM Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TravelGoldSoft.copy(alpha = 0.45f))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isMarathi) "किमान ३०० किमी / दिवस" else "Minimum 300 KM Per Day",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TravelNavy
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            modifier = Modifier.clickable {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${featuredAgency.primaryPhone}")))
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = TravelNavy
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(featuredAgency.primaryPhone, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            modifier = Modifier.clickable { onOpenAgency(featuredAgency, featuredAgency.vehicles.firstOrNull()) },
                            shape = RoundedCornerShape(8.dp),
                            color = TravelGold
                        ) {
                            Text(
                                text = if (isMarathi) "सर्व गाड्या पहा →" else "View Fleet →",
                                color = Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // 7-Vehicle Catalog Horizontal Strip matching uploaded poster
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(featuredAgency.vehicles, key = { it.number }) { vehicle ->
                        TravelVehicleCatalogCard(
                            vehicle = vehicle,
                            isMarathi = isMarathi,
                            onClick = { onOpenAgency(featuredAgency, vehicle) }
                        )
                    }
                }
            }
        }

        // Additional Tours & Travels Agencies in Hingoli
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (isMarathi) "हिंगोलीतील इतर ट्रॅव्हल एजन्सी" else "More Hingoli Travel Agencies",
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            color = DarkSlate,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(HINGOLI_TRAVEL_AGENCIES, key = { it.id }) { agency ->
                Surface(
                    modifier = Modifier
                        .width(236.dp)
                        .clickable { onOpenAgency(agency, agency.vehicles.firstOrNull()) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = TravelNavy.copy(alpha = 0.08f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = TravelNavy, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMarathi) agency.nameMr else agency.nameEn,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TravelNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${agency.rating} ★ (${agency.reviewCount}) • ${agency.vehicles.size} ${if (isMarathi) "गाड्या" else "Cars"}",
                                    fontSize = 10.5.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isMarathi) agency.addressMr else agency.addressEn,
                            fontSize = 10.5.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${agency.primaryPhone}")))
                                },
                                modifier = Modifier.weight(1f).height(34.dp),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, TravelNavy),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = TravelNavy, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isMarathi) "कॉल" else "Call", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TravelNavy)
                            }
                            Button(
                                onClick = { onOpenAgency(agency, agency.vehicles.firstOrNull()) },
                                modifier = Modifier.weight(1f).height(34.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TravelGold),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Text(if (isMarathi) "माहिती / बुक" else "Book", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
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
            width = if (isSelected) 2.dp else if (vehicle.isPremiumChoice) 1.5.dp else 1.dp,
            color = if (isSelected || vehicle.isPremiumChoice) TravelGold else Color(0xFFCBD5E1)
        ),
        shadowElevation = if (vehicle.isPremiumChoice) 3.dp else 1.dp
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .background(Color(0xFFF8FAFC))
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = vehicle.imageRes),
                    contentDescription = vehicle.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
                if (vehicle.isPremiumChoice) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd),
                        shape = RoundedCornerShape(6.dp),
                        color = TravelNavy
                    ) {
                        Text(
                            text = "PREMIUM",
                            color = TravelGoldBright,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Navy title strip matching catalog
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TravelNavy)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${vehicle.number}. ${vehicle.name}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = vehicle.seatsLabel,
                        color = TravelGoldSoft,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Non-AC & AC Rates row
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

            // Gold pill "Minimum 300 KM Per Day"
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
    onBookConfirm: (title: String, selectedItems: String, pickup: String, drop: String, estimatedAmount: Double) -> Unit
) {
    val context = LocalContext.current
    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0=माहिती व दर, 1=फोटो, 2=रिव्ह्यूज
    var selectedVehicle by remember { mutableStateOf(initialVehicle ?: agency.vehicles.first()) }
    var useAc by remember { mutableStateOf(true) }
    var showBookSheet by remember { mutableStateOf(false) }
    var showPhonePicker by remember { mutableStateOf(false) }
    var previewPhotoVehicle by remember { mutableStateOf<TravelVehicleRate?>(null) }

    val reviews = remember(agency.id) { mutableStateListOf(*agency.initialReviews.toTypedArray()) }
    var newReviewRating by remember { mutableIntStateOf(5) }
    var newReviewText by remember { mutableStateOf("") }
    var newReviewerName by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(TravelNavyDark, TravelNavy)))
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isMarathi) agency.nameMr else agency.nameEn,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = agency.sinceLabel,
                                color = TravelGoldSoft,
                                fontSize = 11.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SuccessGreen
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(String.format(Locale.US, "%.1f", agency.rating), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                            }
                        }
                    }

                    // Address + Clickable Phone Numbers Strip
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = TravelGoldBright, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isMarathi) agency.addressMr else agency.addressEn,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 11.5.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOfNotNull(agency.primaryPhone, agency.secondaryPhone).forEach { phone ->
                                Surface(
                                    modifier = Modifier.clickable {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, TravelGoldBright.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, tint = TravelGoldBright, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(phone, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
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
                            if (isMarathi) "माहिती व दर" else "Info & Rates",
                            if (isMarathi) "फोटो (${agency.vehicles.size})" else "Photos (${agency.vehicles.size})",
                            if (isMarathi) "रिव्ह्यूज (${reviews.size})" else "Reviews (${reviews.size})"
                        ).forEachIndexed { idx, label ->
                            Tab(
                                selected = selectedTabIndex == idx,
                                onClick = { selectedTabIndex = idx },
                                text = {
                                    Text(
                                        text = label,
                                        fontWeight = if (selectedTabIndex == idx) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = if (selectedTabIndex == idx) TravelNavy else TextSecondary
                                    )
                                }
                            )
                        }
                    }
                }
            },
            bottomBar = {
                val activeRate = if (useAc || selectedVehicle.nonAcRatePerKm == null) {
                    selectedVehicle.acRatePerKm
                } else {
                    selectedVehicle.nonAcRatePerKm!!
                }
                val estimatedDayCost = activeRate * selectedVehicle.minKmPerDay.toDouble()
                Surface(shadowElevation = 10.dp, color = Color.White) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (!agency.secondaryPhone.isNullOrBlank()) {
                                    showPhonePicker = true
                                } else {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${agency.primaryPhone}")))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, TravelNavy)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, tint = TravelNavy, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMarathi) "मालकाला कॉल" else "Call Owner",
                                fontWeight = FontWeight.ExtraBold,
                                color = TravelNavy,
                                fontSize = 13.sp
                            )
                        }

                        Button(
                            onClick = { showBookSheet = true },
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TravelGold)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isMarathi) "डायरेक्ट बुक करा" else "Book Directly",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    fontSize = 13.5.sp
                                )
                                Text(
                                    text = "${selectedVehicle.name} • ₹$activeRate/km (Est ₹${String.format("%,.0f", estimatedDayCost)})",
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 9.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            },
            containerColor = TravelCanvas
        ) { paddingValues ->
            when (selectedTabIndex) {
                0 -> {
                    // Tab 1: Information + Full Vehicle Catalog Rate Card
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
                                            "गाडी निवडण्यासाठी खालील कार्डवर क्लिक करा • किमान ३०० किमी/दिवस नियम लागू (टोल व पार्किंग वेगळे)"
                                        } else {
                                            "Tap any car below to select for booking • Minimum 300 KM Per Day applies (Toll & Parking extra)"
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
                                    text = if (isMarathi) "उपलब्ध गाड्या व दर (₹/किमी)" else "Fleet Catalog & Per-KM Rates",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = TravelNavy
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (selectedVehicle.nonAcRatePerKm != null) {
                                        FilterChip(
                                            selected = !useAc,
                                            onClick = { useAc = false },
                                            label = { Text("Non-AC", fontSize = 11.sp) }
                                        )
                                    }
                                    FilterChip(
                                        selected = useAc || selectedVehicle.nonAcRatePerKm == null,
                                        onClick = { useAc = true },
                                        label = { Text("AC", fontSize = 11.sp) }
                                    )
                                }
                            }
                        }

                        items(agency.vehicles.chunked(2), key = { row -> row.joinToString { "${it.number}" } }) { pair ->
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
                                        text = if (isMarathi) "प्रसिद्ध मार्ग व शहर सेवा" else "Popular Routes & Services",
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

                                    HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(vertical = 4.dp))

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val msg = Uri.encode("नमस्कार ${agency.nameEn}, मला ${selectedVehicle.name} (${if (useAc) "AC" else "Non-AC"}) बुकिंगबद्दल माहिती हवी आहे.")
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/91${agency.primaryPhone}?text=$msg")))
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, Color(0xFF16A34A))
                                        ) {
                                            Text("WhatsApp", color = Color(0xFF15803D), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val q = Uri.encode("${agency.nameEn}, ${agency.addressEn}")
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$q")))
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, TravelNavy)
                                        ) {
                                            Text(if (isMarathi) "नकाशा (Map)" else "Directions", color = TravelNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Tab 2: Fleet Photos Gallery
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(agency.vehicles.chunked(2), key = { r -> "photo_${r.first().number}" }) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { v ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { previewPhotoVehicle = v },
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                        shadowElevation = 1.dp
                                    ) {
                                        Column {
                                            Image(
                                                painter = painterResource(id = v.imageRes),
                                                contentDescription = v.name,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(110.dp)
                                                    .background(Color(0xFFF8FAFC))
                                                    .padding(8.dp),
                                                contentScale = ContentScale.Fit
                                            )
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text("${v.number}. ${v.name}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = TravelNavy)
                                                Text("${v.seatsLabel} • AC ₹${v.acRatePerKm}/km", fontSize = 10.5.sp, color = TextSecondary)
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                else -> {
                    // Tab 3: Customer Reviews + Add Review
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

    if (showPhonePicker) {
        AlertDialog(
            onDismissRequest = { showPhonePicker = false },
            title = { Text(if (isMarathi) "मालकाला कॉल करा" else "Call Business Owner", fontWeight = FontWeight.Bold, color = TravelNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOfNotNull(agency.primaryPhone, agency.secondaryPhone).forEach { num ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showPhonePicker = false
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")))
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = TravelGoldSoft,
                            border = BorderStroke(1.dp, TravelGold)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = TravelNavy)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("+91 $num", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = TravelNavy)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPhonePicker = false }) { Text(if (isMarathi) "बंद करा" else "Close") }
            }
        )
    }

    previewPhotoVehicle?.let { pv ->
        AlertDialog(
            onDismissRequest = { previewPhotoVehicle = null },
            title = { Text("${pv.number}. ${pv.name}", fontWeight = FontWeight.Bold, color = TravelNavy) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = pv.imageRes),
                        contentDescription = pv.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${pv.seatsLabel} • Non-AC ${pv.nonAcRatePerKm?.let { "₹$it/km" } ?: "N/A"} • AC ₹${pv.acRatePerKm}/km", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedVehicle = pv
                        previewPhotoVehicle = null
                        showBookSheet = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TravelGold)
                ) { Text(if (isMarathi) "ही गाडी बुक करा" else "Book This Car") }
            },
            dismissButton = {
                TextButton(onClick = { previewPhotoVehicle = null }) { Text(if (isMarathi) "बंद करा" else "Close") }
            }
        )
    }

    if (showBookSheet) {
        var pickupAddr by remember { mutableStateOf(pickupHint.ifBlank { "Hingoli" }) }
        var dropDest by remember { mutableStateOf(dropHint) }
        var travelDate by remember { mutableStateOf(if (isMarathi) "आजच" else "Today") }
        var customerNotes by remember { mutableStateOf("") }
        val chosenRate = if (useAc || selectedVehicle.nonAcRatePerKm == null) {
            selectedVehicle.acRatePerKm
        } else {
            selectedVehicle.nonAcRatePerKm!!
        }
        val minAmount = chosenRate * selectedVehicle.minKmPerDay.toDouble()

        ModalBottomSheet(onDismissRequest = { showBookSheet = false }, containerColor = Color.White) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${if (isMarathi) agency.nameMr else agency.nameEn} • ${selectedVehicle.name}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp,
                    color = TravelNavy
                )
                Text(
                    text = "${if (useAc || selectedVehicle.nonAcRatePerKm == null) "AC" else "Non-AC"} • ₹$chosenRate/km • ${if (isMarathi) "किमान ३०० किमी/दिवस (अंदाजे ₹${String.format("%,.0f", minAmount)})" else "Min 300 KM/Day (Est ₹${String.format("%,.0f", minAmount)})"}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TravelGold
                )

                OutlinedTextField(
                    value = pickupAddr,
                    onValueChange = { pickupAddr = it },
                    label = { Text(if (isMarathi) "पिकअप ठिकाण (हिंगोली)" else "Pickup Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dropDest,
                    onValueChange = { dropDest = it },
                    label = { Text(if (isMarathi) "कोठे जायचे आहे? (उदा. पुणे / शिर्डी)" else "Destination (e.g. Pune / Shirdi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(if (isMarathi) "आजच" else "Today", if (isMarathi) "उद्या" else "Tomorrow", "Custom").forEach { d ->
                        FilterChip(selected = travelDate == d, onClick = { travelDate = d }, label = { Text(d, fontSize = 11.5.sp) })
                    }
                }
                OutlinedTextField(
                    value = customerNotes,
                    onValueChange = { customerNotes = it },
                    label = { Text(if (isMarathi) "संपर्क नंबर / विशेष सूचना" else "Your Phone / Trip Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val msg = Uri.encode("नमस्कार ${agency.nameEn}, मला $travelDate साठी ${selectedVehicle.name} (${if (useAc) "AC" else "Non-AC"}) पिकअप: $pickupAddr ते $dropDest साठी बुक करायची आहे. $customerNotes")
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/91${agency.primaryPhone}?text=$msg")))
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, Color(0xFF16A34A))
                    ) {
                        Text("WhatsApp", fontWeight = FontWeight.Bold, color = Color(0xFF15803D))
                    }
                    Button(
                        onClick = {
                            val summary = "${agency.nameEn} - ${selectedVehicle.name} (${if (useAc || selectedVehicle.nonAcRatePerKm == null) "AC" else "Non-AC"} ₹$chosenRate/km) | $pickupAddr -> ${dropDest.ifBlank { "Outstation" }}"
                            onBookConfirm(
                                "${agency.nameEn} • ${selectedVehicle.name}",
                                summary,
                                pickupAddr.ifBlank { "Hingoli" },
                                dropDest.ifBlank { "Outstation" },
                                minAmount
                            )
                            showBookSheet = false
                        },
                        modifier = Modifier.weight(1.3f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TravelNavy)
                    ) {
                        Text(if (isMarathi) "बुकिंग कन्फर्म करा" else "Confirm Booking", fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}
