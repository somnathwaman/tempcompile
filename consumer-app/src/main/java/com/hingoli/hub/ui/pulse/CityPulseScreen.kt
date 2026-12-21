package com.hingoli.hub.ui.pulse

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.model.CityBhartiAlertItem
import com.hingoli.hub.data.model.CityLiveRateItem
import com.hingoli.hub.data.model.CityPulseJobItem
import com.hingoli.hub.data.model.CityTimetableItem
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.theme.*

private val PulseNavy = Color(0xFF0F172A)
private val PulseNavyLight = Color(0xFF1E293B)
private val PulseGreen = Color(0xFF22C55E)
private val PulseAmber = Color(0xFFF59E0B)

@Composable
fun CityPulseScreen(
    onBackClick: () -> Unit,
    onJobClick: (Long) -> Unit,
    settingsManager: SettingsManager? = null,
    viewModel: CityPulseViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lang by (settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) })
    val isMr = lang == AppLanguage.MARATHI

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Rates & Weather, 1=Bus & Train, 2=Bharti & Jobs
    var timetableFilter by remember { mutableStateOf("all") } // all | bus | train

    val tabs = remember(isMr) {
        if (isMr) listOf("भाव व हवामान", "बस व ट्रेन", "भरती व नोकऱ्या")
        else listOf("Rates & Weather", "Bus & Train", "Bharti & Jobs")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasLight)
            .navigationBarsPadding()
    ) {
        // Deep Navy Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(Brush.verticalGradient(listOf(PulseNavy, PulseNavyLight)))
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PulseGreen))
                            Text(
                                text = if (isMr) "हिंगोली आजचे भाव" else "Hingoli Live Pulse",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = if (isMr) "बाजार भाव, सोने-चांदी, हवामान, बस/ट्रेन व भरती" else "Mandi, Gold/Silver, Weather, Bus/Train & Jobs",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.5.sp
                        )
                    }
                    IconButton(onClick = { viewModel.refresh() }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                }

                // Segmented tab row inside dark header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) PulseAmber else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clickable { selectedTab = idx }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (active) PulseNavy else Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        val data = state.data
        when {
            state.isLoading && data == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PulseNavy)
                }
            }
            data == null -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(state.error ?: if (isMr) "माहिती उपलब्ध नाही" else "Data unavailable", color = TextSecondary)
                        Button(onClick = { viewModel.refresh() }, colors = ButtonDefaults.buttonColors(containerColor = PulseNavy)) {
                            Text(if (isMr) "पुन्हा प्रयत्न करा" else "Retry")
                        }
                    }
                }
            }
            selectedTab == 0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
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
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = if (isMr) "हिंगोली थेट हवामान" else "Hingoli Live Weather",
                                            color = Color.White.copy(alpha = 0.9f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = w.extraNote ?: w.changeText.orEmpty(),
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (!w.updatedAt.isNullOrBlank()) {
                                            Text(
                                                text = (if (isMr) "अपडेट: " else "Updated: ") + w.updatedAt.take(16),
                                                color = Color.White.copy(alpha = 0.72f),
                                                fontSize = 10.5.sp
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.WbSunny, contentDescription = null, tint = Color(0xFFFDE047), modifier = Modifier.size(30.dp))
                                        Text(
                                            text = w.priceText,
                                            color = Color.White,
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Mandi Rates Section
                    if (data.mandi.isNotEmpty()) {
                        item(key = "mandi_hdr") {
                            Text(
                                text = if (isMr) "कृषी उत्पन्न बाजार समिती भाव (हिंगोली)" else "Hingoli APMC Mandi Rates",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                        }
                        items(data.mandi, key = { "m_${it.id}" }) { r ->
                            PulseRateRowCard(item = r, isMr = isMr, accentColor = Color(0xFF15803D))
                        }
                    }

                    // Gold & Silver Section
                    if (data.metals.isNotEmpty()) {
                        item(key = "metals_hdr") {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isMr) "सोने व चांदी दर (हिंगोली सराफा)" else "Gold & Silver Rates (Hingoli)",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                        }
                        items(data.metals, key = { "g_${it.id}" }) { r ->
                            PulseRateRowCard(item = r, isMr = isMr, accentColor = Color(0xFFB45309))
                        }
                    }

                    item(key = "disclaimer") {
                        Text(
                            text = if (isMr) "टीप: बाजार व सराफा भाव अंदाजित/संदर्भासाठी आहेत. खरेदी-विक्रीपूर्वी स्थानिक बाजार समिती किंवा दुकानात खात्री करा." else "Note: Mandi and bullion rates are indicative reference prices.",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                        )
                    }
                }
            }
            selectedTab == 1 -> {
                val filtered = data.timetables.filter { timetableFilter == "all" || it.mode == timetableFilter }
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "tt_filter") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "all" to (if (isMr) "सर्व" else "All"),
                                "bus" to (if (isMr) "🚌 MSRTC बस" else "🚌 MSRTC Bus"),
                                "train" to (if (isMr) "🚆 ट्रेन (HNL)" else "🚆 Train (HNL)")
                            ).forEach { (code, label) ->
                                val active = timetableFilter == code
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) PulseNavy else Color.White,
                                    border = BorderStroke(1.dp, if (active) PulseNavy else BorderLight),
                                    modifier = Modifier.height(32.dp).clickable { timetableFilter = code }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) Color.White else TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    items(filtered, key = { "tt_${it.id}" }) { row ->
                        PulseTimetableCard(row = row, isMr = isMr)
                    }
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (data.bhartiAlerts.isNotEmpty()) {
                        item(key = "bharti_hdr") {
                            Text(
                                text = if (isMr) "सरकारी भरती व सूचना" else "Govt Bharti & Recruitment Alerts",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                        }
                        items(data.bhartiAlerts, key = { "b_${it.id}" }) { alert ->
                            PulseBhartiCard(alert = alert, isMr = isMr) {
                                val u = alert.applyUrl
                                if (!u.isNullOrBlank() && u.startsWith("http")) {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) }
                                }
                            }
                        }
                    }
                    if (data.jobs.isNotEmpty()) {
                        item(key = "jobs_hdr") {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isMr) "हिंगोलीतील ताज्या नोकऱ्या (${data.jobs.size})" else "Latest Local Jobs (${data.jobs.size})",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                        }
                        items(data.jobs, key = { "j_${it.listingId}" }) { job ->
                            PulseJobCard(job = job, onClick = { onJobClick(job.listingId) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PulseRateRowCard(item: CityLiveRateItem, isMr: Boolean, accentColor: Color) {
    val badgeBg = when (item.changeDir) {
        "up" -> Color(0xFFDCFCE7)
        "down" -> Color(0xFFFEE2E2)
        else -> Color(0xFFF1F5F9)
    }
    val badgeColor = when (item.changeDir) {
        "up" -> Color(0xFF15803D)
        "down" -> Color(0xFFB91C1C)
        else -> Color(0xFF475569)
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isMr) item.labelMr else item.labelEn,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
                val sub = listOfNotNull(
                    if (isMr) item.unitMr else item.unitEn,
                    item.extraNote?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (sub.isNotBlank()) {
                    Text(sub, fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.priceText,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
                if (!item.changeText.isNullOrBlank()) {
                    Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                        Text(
                            text = item.changeText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PulseTimetableCard(row: CityTimetableItem, isMr: Boolean) {
    val isBus = row.mode == "bus"
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isBus) Color(0xFFFEF3C7) else Color(0xFFDBEAFE)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isBus) Icons.Default.DirectionsBus else Icons.Default.Train,
                    contentDescription = null,
                    tint = if (isBus) Color(0xFFB45309) else Color(0xFF1D4ED8),
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isMr) row.routeTitleMr else row.routeTitleEn,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
                Text(
                    text = listOfNotNull(row.departTime, row.frequencyText?.takeIf { it.isNotBlank() }).joinToString(" • "),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isBus) Color(0xFFB45309) else Color(0xFF1D4ED8)
                )
                val meta = listOfNotNull(row.serviceName, row.platformOrBay, row.noteMr).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(meta, fontSize = 11.sp, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun PulseBhartiCard(alert: CityBhartiAlertItem, isMr: Boolean, onOpen: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFEFF6FF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = Color(0xFF0B63B8), modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isMr) alert.titleMr else alert.titleEn,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
                val meta = listOfNotNull(alert.department, alert.vacanciesText, alert.lastDate).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(meta, fontSize = 11.sp, color = TextSecondary)
                }
            }
            Icon(Icons.Default.OpenInNew, contentDescription = "Open", tint = Color(0xFF0B63B8), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun PulseJobCard(job: CityPulseJobItem, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFEDE9FE)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.WorkOutline, contentDescription = null, tint = Color(0xFF6D28D9), modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(job.title, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!job.location.isNullOrBlank()) {
                    Text(job.location, fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        }
    }
}
