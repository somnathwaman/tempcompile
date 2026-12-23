package com.hingoli.hub.ui.pulse

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.R
import com.hingoli.hub.data.model.CityLiveRateItem
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.theme.*

private val PulseBrandTop = Color(0xFF0B63B8)
private val PulseBrandMid = Color(0xFF0284C7)
private val PulseBrandEnd = Color(0xFF0D9488)

@Composable
fun CityPulseScreen(
    onBackClick: () -> Unit,
    onJobClick: (Long) -> Unit = {},
    settingsManager: SettingsManager? = null,
    viewModel: CityPulseViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val lang by (settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) })
    val isMr = lang == AppLanguage.MARATHI

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasLight)
            .navigationBarsPadding()
    ) {
        // Clean compact Hingoli Connect Brand Header ("हिंगोली लाईव्ह")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(Brush.horizontalGradient(listOf(PulseBrandTop, PulseBrandMid, PulseBrandEnd)))
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMr) "हिंगोली लाईव्ह" else "Hingoli Live",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isMr) "बाजार भाव, सोने-चांदी व हवामान" else "Mandi Rates, Gold/Silver & Weather",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 11.5.sp
                    )
                }
                IconButton(onClick = { viewModel.refresh() }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                }
            }
        }

        if (state.isRefreshing) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = PulseBrandMid,
                trackColor = Color.Transparent
            )
        }

        val data = state.data
        when {
            state.isLoading && data == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PulseBrandTop)
                }
            }
            data == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            state.error ?: if (isMr) "माहिती उपलब्ध नाही" else "Data unavailable",
                            color = TextSecondary
                        )
                        Button(
                            onClick = { viewModel.refresh() },
                            colors = ButtonDefaults.buttonColors(containerColor = PulseBrandTop)
                        ) {
                            Text(if (isMr) "पुन्हा प्रयत्न करा" else "Retry")
                        }
                    }
                }
            }
            else -> {
                val mandiRows = remember(data.mandi) { data.mandi.chunked(3) }
                val metalRows = remember(data.metals) { data.metals.chunked(3) }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Weather highlight card
                    data.weather?.let { w ->
                        item(key = "weather_card") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.horizontalGradient(listOf(Color(0xFF0B63B8), Color(0xFF0D9488))))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = if (isMr) "हिंगोली थेट हवामान" else "Hingoli Live Weather",
                                            color = Color.White.copy(alpha = 0.9f),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = w.extraNote ?: w.changeText.orEmpty(),
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!w.updatedAt.isNullOrBlank()) {
                                            Text(
                                                text = (if (isMr) "अपडेट: " else "Updated: ") + w.updatedAt.take(16),
                                                color = Color.White.copy(alpha = 0.72f),
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.WbSunny,
                                            contentDescription = null,
                                            tint = Color(0xFFFDE047),
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Text(
                                            text = w.priceText,
                                            color = Color.White,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Mandi Rates 3-column small image cards
                    if (data.mandi.isNotEmpty()) {
                        item(key = "mandi_hdr") {
                            PulseSectionHeading(
                                dotColor = Color(0xFF16A34A),
                                title = if (isMr) "कृषी बाजार भाव" else "Mandi Rates"
                            )
                        }
                        items(mandiRows.size, key = { "mandi_row_$it" }) { rowIdx ->
                            PulseRateCardRow(
                                rowItems = mandiRows[rowIdx],
                                isMr = isMr,
                                priceColor = Color(0xFF15803D)
                            )
                        }
                    }

                    // Gold & Silver 3-column small image cards
                    if (data.metals.isNotEmpty()) {
                        item(key = "metals_hdr") {
                            PulseSectionHeading(
                                dotColor = Color(0xFFD97706),
                                title = if (isMr) "सोने व चांदी दर" else "Gold & Silver Rates"
                            )
                        }
                        items(metalRows.size, key = { "metal_row_$it" }) { rowIdx ->
                            PulseRateCardRow(
                                rowItems = metalRows[rowIdx],
                                isMr = isMr,
                                priceColor = Color(0xFFB45309)
                            )
                        }
                    }

                    item(key = "disclaimer") {
                        Text(
                            text = if (isMr) {
                                "टीप: बाजार व सराफा भाव अंदाजित/संदर्भासाठी आहेत. खरेदी-विक्रीपूर्वी स्थानिक बाजार समिती किंवा दुकानात खात्री करा."
                            } else {
                                "Note: Mandi and bullion rates are indicative reference prices."
                            },
                            fontSize = 10.5.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PulseSectionHeading(dotColor: Color, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier.padding(start = 2.dp, top = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextPrimary
        )
    }
}

@Composable
private fun PulseRateCardRow(
    rowItems: List<CityLiveRateItem>,
    isMr: Boolean,
    priceColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        rowItems.forEach { item ->
            PulseRateImageCard(
                item = item,
                isMr = isMr,
                priceColor = priceColor,
                modifier = Modifier.weight(1f)
            )
        }
        repeat((3 - rowItems.size).coerceAtLeast(0)) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PulseRateImageCard(
    item: CityLiveRateItem,
    isMr: Boolean,
    priceColor: Color,
    modifier: Modifier = Modifier
) {
    val imageRes = rateDrawableFor(item.code)
    val label = if (isMr) item.labelMr else item.labelEn
    val unit = (if (isMr) item.unitMr else item.unitEn).orEmpty()
    val chg = item.changeText?.takeIf { it.isNotBlank() && it != "स्थिर" }
    val chgColor = when (item.changeDir) {
        "up" -> Color(0xFF15803D)
        "down" -> Color(0xFFB91C1C)
        else -> TextSecondary
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Pure clean square commodity photo (backend image_url wins; bundled WebP fallback)
            val remoteRateUrl = item.imageUrl?.takeIf { it.isNotBlank() }
                ?: com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState().value.assets.liveRateIcons[item.code.lowercase()]
            if (!remoteRateUrl.isNullOrBlank()) {
                AsyncImage(
                    model = remoteRateUrl,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.08f)
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                )
            } else if (imageRes != null) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.08f)
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.08f)
                        .background(Color(0xFFF1F5F9)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Grain,
                        contentDescription = label,
                        tint = priceColor,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // Compact name + price at bottom
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.priceText,
                    fontSize = 13.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = priceColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = compactUnitLabel(unit, isMr),
                        fontSize = 9.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (chg != null) {
                        Text(
                            text = chg,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = chgColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun rateDrawableFor(code: String): Int? = when (code.lowercase()) {
    "halad", "turmeric" -> R.drawable.rate_halad
    "soyabean", "soybean" -> R.drawable.rate_soyabean
    "kapus", "cotton" -> R.drawable.rate_kapus
    "chana", "gram", "harbhara" -> R.drawable.rate_chana
    "toor", "tur", "arhar" -> R.drawable.rate_toor
    "gold_24k" -> R.drawable.rate_gold_24k
    "gold_22k" -> R.drawable.rate_gold_22k
    "silver_1kg", "silver" -> R.drawable.rate_silver_1kg
    else -> null
}

private fun compactUnitLabel(unit: String, isMr: Boolean): String {
    if (unit.isBlank()) return ""
    return when {
        unit.contains("क्विंटल") -> "प्रति क्विं."
        unit.contains("quintal", ignoreCase = true) -> "/qtl"
        unit.contains("10 ग्रॅम") -> "/10g"
        unit.contains("10g", ignoreCase = true) -> "/10g"
        unit.contains("1 किलो") || unit.contains("1kg", ignoreCase = true) -> if (isMr) "/किलो" else "/kg"
        else -> unit
    }
}
