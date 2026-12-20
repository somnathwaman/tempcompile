package com.hingoli.hub.ui.sellold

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
import com.hingoli.hub.data.model.SellOldItem
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.call.WebRtcOutgoingCallDialog
import com.hingoli.hub.ui.components.SmoothThumbImage
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import com.hingoli.hub.ui.theme.*
import java.util.Locale

private val OldAmberDark = Color(0xFF92400E)
private val OldAmber = Color(0xFFD97706)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OldProductsMiniAppScreen(
    onBackClick: () -> Unit,
    settingsManager: SettingsManager? = null,
    viewModel: SellOldViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val lang by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMr = lang == AppLanguage.MARATHI

    var selectedItem by remember { mutableStateOf<SellOldItem?>(null) }
    var activeCall by remember { mutableStateOf<SellOldItem?>(null) }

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

    val triggerCall: (SellOldItem) -> Unit = { item ->
        if (item.callMode == "inapp" && (item.partnerId ?: 0L) > 0L) {
            activeCall = item
        } else if (!item.ownerPhone.isNullOrBlank()) {
            val d = item.ownerPhone.filter { it.isDigit() || it == '+' }
            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$d"))) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(CanvasLight)) {
        Surface(
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(OldAmberDark, OldAmber)))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMr) "जुन्या वस्तू खरेदी करा" else "Buy Used Items",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = if (isMr) "थेट मालकाशी बोला — फोटो व खरी स्थिती पहा" else "Direct from local Hingoli owners",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val badge = if (state.filteredTotal > 0) state.filteredTotal else state.totalAll
                    if (badge > 0) {
                        Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = 0.2f)) {
                            Text("$badge", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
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
                            Icon(Icons.Default.Search, contentDescription = null, tint = OldAmber, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (state.searchQuery.isEmpty()) {
                                    Text(if (isMr) "मोबाईल, बाईक, फर्निचर किंवा मालक शोधा..." else "Search phone, bike, furniture...", color = SlateGray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                BasicTextField(
                                    value = state.searchQuery,
                                    onValueChange = viewModel::onSearchQueryChanged,
                                    singleLine = true,
                                    textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                                    cursorBrush = SolidColor(OldAmber),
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

        // Clean transparent category strip (no heavy tinted box)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "old_all") {
                val sel = state.selectedCategoryId == null
                FilterChip(
                    selected = sel,
                    onClick = { viewModel.selectCategory(null) },
                    label = {
                        val cnt = if (state.totalAll > 0) " (${state.totalAll})" else ""
                        Text((if (isMr) "सर्व" else "All") + cnt, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = OldAmber,
                        selectedLabelColor = Color.White,
                        containerColor = Color.Transparent,
                        labelColor = DarkSlate
                    ),
                    border = BorderStroke(1.dp, if (sel) OldAmber else BorderLight)
                )
            }
            items(state.categories, key = { "oc_${it.categoryId}" }) { c ->
                val sel = state.selectedCategoryId == c.categoryId
                FilterChip(
                    selected = sel,
                    onClick = { viewModel.selectCategory(c.categoryId) },
                    label = { Text("${c.displayName(isMr)} (${c.count})", fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = OldAmber,
                        selectedLabelColor = Color.White,
                        containerColor = Color.Transparent,
                        labelColor = DarkSlate
                    ),
                    border = BorderStroke(1.dp, if (sel) OldAmber else BorderLight)
                )
            }
        }

        when {
            state.isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = OldAmber)
            }
            state.error != null && state.items.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(state.error ?: "Error", color = TextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = viewModel::retry, colors = ButtonDefaults.buttonColors(containerColor = OldAmber)) {
                    Text(if (isMr) "पुन्हा प्रयत्न करा" else "Retry", color = Color.White)
                }
            }
            state.items.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Sell, contentDescription = null, tint = SlateGray, modifier = Modifier.size(54.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text(if (isMr) "सध्या कोणतीही जुनी वस्तू नाही" else "No items found", fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            else -> LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(state.items, key = { "old_${it.productId}" }) { item ->
                    PhotoFirstOldProductCard(
                        item = item,
                        isMr = isMr,
                        onClick = { selectedItem = item },
                        onCallClick = { triggerCall(item) }
                    )
                }
                if (state.isLoadingMore) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = OldAmber, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        ModalBottomSheet(onDismissRequest = { selectedItem = null }, containerColor = Color.White) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFFBEB))) {
                    SmoothThumbImage(url = item.imageUrl, contentDescription = item.productName, modifier = Modifier.fillMaxSize(), targetWidthPx = 720, targetHeightPx = 480)
                    Surface(color = Color(0xCC0F172A), shape = RoundedCornerShape(8.dp), modifier = Modifier.align(Alignment.TopStart).padding(10.dp)) {
                        Text(item.conditionLabel(isMr), color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                    }
                }
                Text(item.productName, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("₹${String.format(Locale.US, "%,.0f", item.price)}", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = OldAmberDark)
                    if (item.ageMonths != null && item.ageMonths > 0) {
                        Surface(color = Color(0xFFFFFBEB), shape = RoundedCornerShape(8.dp)) {
                            Text("${item.ageMonths} महिने जुनी", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = OldAmberDark, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    if (item.hasBill) {
                        Surface(color = Color(0xFFECFDF5), shape = RoundedCornerShape(8.dp)) {
                            Text("बिलासह", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF047857), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                }
                if (item.description.isNotBlank()) {
                    Text(item.description, fontSize = 13.5.sp, color = DarkSlate)
                }
                // Highlighted Owner Card
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFF8FAFC), border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFFEF3C7)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = OldAmberDark, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(item.ownerName, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = TextPrimary)
                                if (item.isVerified) Icon(Icons.Default.Verified, contentDescription = null, tint = Primary, modifier = Modifier.size(15.dp))
                            }
                            Text("📍 ${item.city}", fontSize = 12.sp, color = SlateGray)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Button(
                        onClick = { triggerCall(item) },
                        colors = ButtonDefaults.buttonColors(containerColor = OldAmberDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isMr) "मालकाला कॉल करा" else "Call Owner", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    if (!item.ownerPhone.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                val clean = item.ownerPhone.filter { it.isDigit() }.takeLast(10)
                                val msg = Uri.encode("नमस्कार! Hingoli Connect वर तुमची जुनी वस्तू पाहिली: ${item.productName} (₹${item.price.toInt()})")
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
            listingId = target.productId,
            listingTitle = target.productName,
            partnerId = target.partnerId ?: 0L,
            superAppViewModel = superAppViewModel,
            onDismiss = { activeCall = null }
        )
    }
}

@Composable
private fun PhotoFirstOldProductCard(
    item: SellOldItem,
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
            // Big dominant product photo!
            Box(modifier = Modifier.fillMaxWidth().height(210.dp).background(Color(0xFFFFFBEB))) {
                SmoothThumbImage(
                    url = item.imageUrl,
                    contentDescription = item.productName,
                    modifier = Modifier.fillMaxSize(),
                    targetWidthPx = 720,
                    targetHeightPx = 460
                )
                Surface(color = Color(0xCC0F172A), shape = RoundedCornerShape(8.dp), modifier = Modifier.align(Alignment.TopStart).padding(10.dp)) {
                    Text(item.conditionLabel(isMr), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Surface(color = OldAmberDark.copy(alpha = 0.92f), shape = RoundedCornerShape(10.dp), modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                    Text("₹${String.format(Locale.US, "%,.0f", item.price)}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp))
                }
            }
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.productName, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // Owner strip right below the photo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(0xFFFEF3C7)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = OldAmberDark, modifier = Modifier.size(19.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.ownerName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (item.isVerified) Icon(Icons.Default.Verified, contentDescription = null, tint = Primary, modifier = Modifier.size(14.dp))
                        }
                        Text("${item.displayCategory(isMr)} • 📍 ${item.city}", fontSize = 11.sp, color = SlateGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!item.ownerPhone.isNullOrBlank() || (item.callMode == "inapp" && (item.partnerId ?: 0L) > 0L)) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFEF3C7),
                            modifier = Modifier.size(38.dp).clickable(onClick = onCallClick)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Call, contentDescription = "Call Owner", tint = OldAmberDark, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
