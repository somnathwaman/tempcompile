package com.hingoli.hub.ui.superapp

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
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
    @DrawableRes val imageRes: Int,
    val flatPriceLabel: String? = null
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
    val initialReviews: List<TravelAgencyReview>
)

val HINGOLI_TRAVEL_AGENCIES: List<TravelAgencyCatalog> = listOf(
    TravelAgencyCatalog(
        id = "tuljai",
        ownerUserId = 1001L,
        listingId = 5001L,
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
            TravelAgencyReview("t3", "संदीप कुलकर्णी", 5, "नांदेड ते हिंगोली आणि शिर्डी ट्रिप अतिशय आरामदायी झाली.", "2 आठवड्यांपूर्वी")
        )
    ),
    TravelAgencyCatalog(
        id = "mauli",
        ownerUserId = 1002L,
        listingId = 5002L,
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
            TravelVehicleRate(1, "SWIFT DZIRE", "5 Seater", 11, 12, 300, false, R.drawable.img_car_dzire),
            TravelVehicleRate(2, "ERTIGA", "7 Seater", 13, 14, 300, true, R.drawable.img_car_ertiga),
            TravelVehicleRate(3, "SCORPIO", "7 Seater", 15, 16, 300, false, R.drawable.img_car_scorpio),
            TravelVehicleRate(4, "CRETA", "5 Seater", 14, 15, 300, false, R.drawable.img_car_creta)
        ),
        initialReviews = listOf(
            TravelAgencyReview("m1", "प्रशांत जाधव", 5, "अतिशय वेळेवर सेवा आणि स्वच्छ एर्टिगा गाडी मिळाली.", "4 दिवसांपूर्वी")
        )
    ),
    TravelAgencyCatalog(
        id = "siddheshwar",
        ownerUserId = 1003L,
        listingId = 5003L,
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
            TravelVehicleRate(1, "ERTIGA", "7 Seater", 13, 14, 300, false, R.drawable.img_car_ertiga),
            TravelVehicleRate(2, "FORCE CRUISER", "12 Seater", 17, 18, 300, true, R.drawable.img_car_cruiser),
            TravelVehicleRate(3, "TEMPO TRAVELLER", "20 Seater", 25, 27, 300, false, R.drawable.img_car_traveller),
            TravelVehicleRate(4, "FORCE URBANIA", "17 Seater", null, 37, 300, false, R.drawable.img_car_urbania)
        ),
        initialReviews = listOf(
            TravelAgencyReview("s1", "निलेश चव्हाण", 5, "औंढा नागनाथ व परळी यात्रेसाठी 12 सीटर क्रुझर बुक केली, उत्कृष्ट अनुभव.", "5 दिवसांपूर्वी")
        )
    )
)

val HINGOLI_TEMPO_AGENCY = TravelAgencyCatalog(
    id = "balaji_tempo",
    ownerUserId = 1004L,
    listingId = 5004L,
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
        TravelVehicleRate(1, "छोटा हत्ती (Tata Ace)", "750 kg • Mini Truck", null, 18, 100, false, R.drawable.img_tempo_ace, flatPriceLabel = "₹250+"),
        TravelVehicleRate(2, "बोलेरो पिकअप (Pik-Up)", "1,500 kg • Heavy", null, 22, 100, true, R.drawable.img_tempo_pickup, flatPriceLabel = "₹450+"),
        TravelVehicleRate(3, "आयशर टेम्पो (Eicher)", "3,000 kg • Container", null, 32, 100, false, R.drawable.img_tempo_eicher, flatPriceLabel = "₹900+"),
        TravelVehicleRate(4, "लोडिंग ऑटो (Cargo)", "500 kg • City Cargo", null, 14, 100, false, R.drawable.img_tempo_cargo_auto, flatPriceLabel = "₹180+")
    ),
    initialReviews = listOf(
        TravelAgencyReview("b1", "गणेश शिंदे", 5, "घर शिफ्टिंगसाठी बोलेरो पिकअप वेळेवर मिळाला आणि सुरक्षित पोहोचवले.", "3 दिवसांपूर्वी"),
        TravelAgencyReview("b2", "महेश राठोड", 5, "दुकान माल वाहतुकीसाठी छोटा हत्ती नेहमी वापरतो. उत्तम दर!", "1 आठवड्यापूर्वी")
    )
)

@Composable
fun CarBookingCatalogSection(
    isMarathi: Boolean,
    onOpenAgency: (TravelAgencyCatalog, TravelVehicleRate?) -> Unit
) {
    val featuredAgency = HINGOLI_TRAVEL_AGENCIES.first()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
    ) {
        Text(
            text = if (isMarathi) "कार बुक करा" else "Book a Car",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.5.sp,
            color = DarkSlate,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Featured Tours & Travels Agency Banner Header (Image as background for top part with text overlay)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clickable { onOpenAgency(featuredAgency, featuredAgency.vehicles.firstOrNull()) },
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 2.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                Image(
                    painter = painterResource(id = featuredAgency.bannerRes),
                    contentDescription = featuredAgency.nameEn,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x77091B34), Color(0xD9091B34))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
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
                                text = if (isMarathi) featuredAgency.nameMr else featuredAgency.nameEn,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMarathi) "सर्व गाड्या पहा →" else "View All →",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TravelGoldBright
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${featuredAgency.rating} ★ (${featuredAgency.reviewCount}) • ${if (isMarathi) featuredAgency.addressMr else featuredAgency.addressEn}",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Featured Agency's 7 Vehicles Horizontal Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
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

        // Other Tours & Travels Agencies (Minimalist listing rows that open each agency's full sub-screen)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isMarathi) "इतर ट्रॅव्हल एजन्सी" else "More Travel Agencies",
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            color = DarkSlate,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(HINGOLI_TRAVEL_AGENCIES.drop(1), key = { it.id }) { agency ->
                Surface(
                    modifier = Modifier
                        .width(244.dp)
                        .clickable { onOpenAgency(agency, agency.vehicles.firstOrNull()) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 1.5.dp
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                        ) {
                            Image(
                                painter = painterResource(id = agency.bannerRes),
                                contentDescription = agency.nameEn,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color(0x66091B34), Color(0xD9091B34))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (isMarathi) agency.nameMr else agency.nameEn,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${agency.rating} ★ (${agency.reviewCount}) • ${agency.vehicles.size} ${if (isMarathi) "गाड्या" else "Cars"}",
                                    fontSize = 10.5.sp,
                                    color = TravelGoldSoft
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isMarathi) agency.addressMr else agency.addressEn,
                                fontSize = 10.5.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMarathi) "सर्व गाड्या →" else "View →",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PravasThemeColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TempoBookingCatalogSection(
    isMarathi: Boolean,
    onOpenAgency: (TravelAgencyCatalog, TravelVehicleRate?) -> Unit
) {
    val tempoAgency = HINGOLI_TEMPO_AGENCY

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
    ) {
        Text(
            text = if (isMarathi) "टेम्पो बुक करा" else "Book a Tempo",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.5.sp,
            color = DarkSlate,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )

        // Tempo Agency Top Banner Header (Image background at top with text overlaid)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clickable { onOpenAgency(tempoAgency, tempoAgency.vehicles.firstOrNull()) },
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 2.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
            ) {
                Image(
                    painter = painterResource(id = tempoAgency.bannerRes),
                    contentDescription = tempoAgency.nameEn,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x77091B34), Color(0xD9091B34))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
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
                                text = if (isMarathi) tempoAgency.nameMr else tempoAgency.nameEn,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMarathi) "सर्व टेम्पो पहा →" else "View All →",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TravelGoldBright
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${tempoAgency.rating} ★ (${tempoAgency.reviewCount}) • ${if (isMarathi) tempoAgency.addressMr else tempoAgency.addressEn}",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(tempoAgency.vehicles, key = { it.number }) { tempo ->
                Surface(
                    modifier = Modifier
                        .width(152.dp)
                        .clickable { onOpenAgency(tempoAgency, tempo) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 1.5.dp
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFF8FAFC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = tempo.imageRes),
                                contentDescription = tempo.name,
                                modifier = Modifier.fillMaxSize().padding(4.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = tempo.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = DarkSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tempo.seatsLabel,
                            fontSize = 10.5.sp,
                            color = TextSecondary,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SevaThemeColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "${tempo.flatPriceLabel ?: "₹${tempo.acRatePerKm}/km"} • ${if (isMarathi) "पहा / बुक" else "View"}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SevaThemeDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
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
                    .height(86.dp)
                    .background(Color(0xFFF8FAFC))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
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
                        modifier = Modifier.align(Alignment.TopEnd).padding(2.dp),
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
    var previewPhoto by remember { mutableStateOf<Pair<String, Int>?>(null) }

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
                    // Agency Banner Image + Minimal Overlay Header (NO phone numbers!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        Image(
                            painter = painterResource(id = agency.bannerRes),
                            contentDescription = agency.nameEn,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0x99091B34), Color(0x66091B34), Color(0xCC091B34))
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
                                                    previewPhoto = "${v.number}. ${v.name} — $caption" to v.imageRes
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                            shadowElevation = 1.dp
                                        ) {
                                            Column {
                                                Image(
                                                    painter = painterResource(id = v.imageRes),
                                                    contentDescription = "${v.name} $caption",
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(102.dp)
                                                        .background(Color(0xFFF8FAFC))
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
        AlertDialog(
            onDismissRequest = { showWebRtcCallInfo = false },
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
                    onClick = {
                        showWebRtcCallInfo = false
                        onBookRedirectChat(agency, selectedVehicle, useAc || selectedVehicle.nonAcRatePerKm == null)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TravelGold)
                ) { Text(if (isMarathi) "थेट चॅट / बुक करा" else "Chat & Book Now", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showWebRtcCallInfo = false }) { Text(if (isMarathi) "ठीक आहे" else "OK") }
            }
        )
    }

    previewPhoto?.let { (caption, imgRes) ->
        AlertDialog(
            onDismissRequest = { previewPhoto = null },
            title = { Text(caption, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TravelNavy) },
            text = {
                Image(
                    painter = painterResource(id = imgRes),
                    contentDescription = caption,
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
