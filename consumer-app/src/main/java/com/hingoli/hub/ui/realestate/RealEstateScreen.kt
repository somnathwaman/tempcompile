package com.hingoli.hub.ui.realestate

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.model.RealEstateListingItem
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.call.WebRtcOutgoingCallDialog
import com.hingoli.hub.ui.components.SmoothThumbImage
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import com.hingoli.hub.ui.theme.*

private val RealtyForest = Color(0xFF065F46)
private val RealtyEmerald = Color(0xFF047857)
private val SaleTagBg = Color(0xFFEA580C)
private val RentTagBg = Color(0xFF1D4ED8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RealEstateScreen(
    onBackClick: () -> Unit,
    settingsManager: SettingsManager? = null,
    viewModel: RealEstateViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val lang by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMr = lang == AppLanguage.MARATHI

    var selectedDetail by remember { mutableStateOf<RealEstateListingItem?>(null) }
    var activeCall by remember { mutableStateOf<RealEstateListingItem?>(null) }

    val showSearch by remember {
        derivedStateOf {
            state.searchQuery.isNotEmpty() ||
                (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 80)
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore, state.hasMore, state.isLoadingMore, state.isLoading) {
        if (shouldLoadMore && state.hasMore && !state.isLoadingMore && !state.isLoading) {
            viewModel.loadNextPage()
        }
    }

    val typeFilters = remember(isMr) {
        listOf(
            "" to (if (isMr) "सर्व" else "All"),
            "plot" to (if (isMr) "प्लॉट" else "Plot"),
            "house" to (if (isMr) "घर" else "House"),
            "farm" to (if (isMr) "शेत" else "Farm"),
            "shop" to (if (isMr) "दुकान" else "Shop")
        )
    }
    val dealFilters = remember(isMr) {
        listOf(
            "" to (if (isMr) "सर्व प्रकार" else "All"),
            "sale" to (if (isMr) "विक्रीसाठी" else "For Sale"),
            "rent" to (if (isMr) "किरायाने देणे आहे" else "For Rent")
        )
    }

    val triggerCall: (RealEstateListingItem) -> Unit = { item ->
        if (item.callMode == "inapp" && (item.partnerId ?: 0L) > 0L) {
            activeCall = item
        } else if (!item.phone.isNullOrBlank()) {
            val d = item.phone.filter { it.isDigit() || it == '+' }
            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$d"))) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(CanvasLight)) {
        // Real Estate Forest-Emerald Brand Header
        Surface(
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(RealtyForest, RealtyEmerald)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMr) "हिंगोली रिअल इस्टेट" else "Hingoli Real Estate",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = if (isMr) "प्लॉट, घर, शेत जमीन व दुकाने — विक्री व भाड्याने" else "Plots, houses, farms & shops for sale or rent",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (state.total > 0) {
                        Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = 0.2f)) {
                            Text(
                                text = "${state.total}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showSearch,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(shape = RoundedCornerShape(14.dp), color = Color.White, modifier = Modifier.fillMaxWidth().height(44.dp)) {
                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = RealtyEmerald, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (state.searchQuery.isEmpty()) {
                                    Text(
                                        text = if (isMr) "प्लॉट, परिसर (उदा. नांदेड नाका) किंवा घर शोधा..." else "Search area, plot, house or farm...",
                                        color = SlateGray,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = state.searchQuery,
                                    onValueChange = viewModel::onSearchQueryChanged,
                                    singleLine = true,
                                    textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                                    cursorBrush = SolidColor(RealtyEmerald),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = viewModel::clearSearch, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = SlateGray, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean border-only filter strips (zero heavy background box)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(typeFilters, key = { "pt_${it.first}" }) { (code, label) ->
                val sel = state.propertyType == code
                FilterChip(
                    selected = sel,
                    onClick = { viewModel.selectPropertyType(code) },
                    label = { Text(label, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RealtyEmerald,
                        selectedLabelColor = Color.White,
                        containerColor = Color.Transparent,
                        labelColor = DarkSlate
                    ),
                    border = BorderStroke(1.dp, if (sel) RealtyEmerald else BorderLight)
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(dealFilters, key = { "dl_${it.first}" }) { (code, label) ->
                val sel = state.dealType == code
                val chipColor = if (code == "rent") RentTagBg else SaleTagBg
                FilterChip(
                    selected = sel,
                    onClick = { viewModel.selectDealType(code) },
                    label = { Text(label, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = chipColor,
                        selectedLabelColor = Color.White,
                        containerColor = Color.Transparent,
                        labelColor = if (code == "rent") RentTagBg else SaleTagBg
                    ),
                    border = BorderStroke(1.dp, if (sel) chipColor else chipColor.copy(alpha = 0.45f))
                )
            }
        }

        when {
            state.isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RealtyEmerald)
            }
            state.error != null && state.items.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(state.error ?: "Error", color = TextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = viewModel::retry, colors = ButtonDefaults.buttonColors(containerColor = RealtyEmerald)) {
                    Text(if (isMr) "पुन्हा प्रयत्न करा" else "Retry", color = Color.White)
                }
            }
            state.items.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.HomeWork, contentDescription = null, tint = SlateGray, modifier = Modifier.size(54.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text(if (isMr) "कोणतीही प्रॉपर्टी सापडली नाही" else "No properties found", fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(if (isMr) "वेगळा प्रकार किंवा विक्री/भाडे फिल्टर निवडा." else "Try another filter.", color = SlateGray, fontSize = 12.5.sp)
            }
            else -> LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(state.items, key = { "re_${it.propertyId}" }) { item ->
                    RealEstatePropertyCard(
                        item = item,
                        isMr = isMr,
                        onClick = { selectedDetail = item },
                        onCallClick = { triggerCall(item) }
                    )
                }
                if (state.isLoadingMore) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = RealtyEmerald, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }
    }

    selectedDetail?.let { prop ->
        ModalBottomSheet(onDismissRequest = { selectedDetail = null }, containerColor = Color.White) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp))) {
                    SmoothThumbImage(url = prop.mainImageUrl, contentDescription = prop.title, modifier = Modifier.fillMaxSize(), targetWidthPx = 720, targetHeightPx = 420)
                    Surface(
                        color = if (prop.dealType == "rent") RentTagBg else SaleTagBg,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                    ) {
                        Text(prop.dealTypeLabel(isMr), color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
                Text(prop.title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(prop.priceLabel, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = RealtyEmerald)
                    if (prop.areaText.isNotBlank()) {
                        Surface(color = Color(0xFFECFDF5), shape = RoundedCornerShape(8.dp)) {
                            Text("📐 ${prop.areaText}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RealtyForest, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    Surface(color = Color(0xFFF1F5F9), shape = RoundedCornerShape(8.dp)) {
                        Text(prop.propertyTypeLabel(isMr), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = DarkSlate, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                if (prop.location.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = RealtyEmerald, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(prop.location, fontSize = 13.sp, color = SlateGray)
                    }
                }
                if (prop.description.isNotBlank()) {
                    Text(prop.description, fontSize = 13.5.sp, color = DarkSlate)
                }
                HorizontalDivider(color = BorderLight)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(if (isMr) "मालक / एजंट" else "Owner / Agent", fontSize = 11.sp, color = SlateGray)
                        Text(prop.ownerName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Button(
                        onClick = { triggerCall(prop) },
                        colors = ButtonDefaults.buttonColors(containerColor = RealtyEmerald),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isMr) "कॉल करा" else "Call Now", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    if (!prop.phone.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                val clean = prop.phone.filter { it.isDigit() }.takeLast(10)
                                val msg = Uri.encode("नमस्कार! Hingoli Connect वर तुमची प्रॉपर्टी पाहिली: ${prop.title} (${prop.priceLabel})")
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/91$clean?text=$msg"))) }
                            },
                            border = BorderStroke(1.3.dp, SuccessGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("WhatsApp", color = SuccessGreen, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }

    activeCall?.let { target ->
        WebRtcOutgoingCallDialog(
            calleeName = target.ownerName,
            listingId = target.propertyId,
            listingTitle = target.title,
            partnerId = target.partnerId ?: 0L,
            superAppViewModel = superAppViewModel,
            onDismiss = { activeCall = null }
        )
    }
}

@Composable
private fun RealEstatePropertyCard(
    item: RealEstateListingItem,
    isMr: Boolean,
    onClick: () -> Unit,
    onCallClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(172.dp).background(Color(0xFFECFDF5))) {
                SmoothThumbImage(
                    url = item.mainImageUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    targetWidthPx = 680,
                    targetHeightPx = 380
                )
                // Bold Sale / Rent ribbon tag
                Surface(
                    color = if (item.dealType == "rent") RentTagBg else SaleTagBg,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    Text(
                        text = item.dealTypeLabel(isMr),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                // Property type pill
                Surface(
                    color = Color(0xCC0F172A),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                ) {
                    Text(
                        text = item.propertyTypeLabel(isMr),
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                // Price pill pinned over bottom-left
                Surface(
                    color = RealtyForest.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                ) {
                    Text(
                        text = item.priceLabel,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(item.title, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (item.areaText.isNotBlank()) {
                            Text("📐 ${item.areaText}", fontSize = 11.5.sp, color = RealtyEmerald, fontWeight = FontWeight.Bold)
                        }
                        if (item.location.isNotBlank()) {
                            Text("📍 ${item.location}", fontSize = 11.5.sp, color = SlateGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Text(item.ownerName, fontSize = 11.sp, color = SlateGray, maxLines = 1)
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFECFDF5),
                    modifier = Modifier.size(40.dp).clickable(onClick = onCallClick)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Call, contentDescription = "Call", tint = RealtyEmerald, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
