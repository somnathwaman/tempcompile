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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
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
    onOpenChat: (conversationId: String, title: String) -> Unit = { _, _ -> },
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
    val shareScope = rememberCoroutineScope()
    val shareOldItem: (SellOldItem) -> Unit = { item ->
        shareScope.launch {
            com.hingoli.core.share.BusinessShareCardHelper.shareBusinessCard(
                context = context,
                data = com.hingoli.core.share.BusinessShareData(
                    listingId = item.productId,
                    title = item.productName,
                    categoryName = "${item.displayCategory(isMr)} • ${item.conditionLabel(isMr)}",
                    location = item.city.ifBlank { "Hingoli" },
                    phone = item.ownerPhone,
                    imageUrl = item.imageUrl ?: item.additionalImages.firstOrNull(),
                    description = item.description,
                    highlights = listOfNotNull(
                        "₹${String.format(Locale.US, "%,.0f", item.price)}",
                        item.brand.takeIf { it.isNotBlank() },
                        item.conditionLabel(isMr)
                    ),
                    isMarathi = isMr,
                    customShareUrl = com.hingoli.core.deeplink.HingoliDeepLink.oldProductUrl(item.productId),
                    priceText = "₹${String.format(Locale.US, "%,.0f", item.price)}"
                )
            )
        }
    }

    // Bazaar-style scroll collapse: hide title row & category strip on scroll so ONLY compact search bar sticks at top
    val isScrolledDown by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 50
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

    val triggerChat: (SellOldItem) -> Unit = { item ->
        val supPid = com.hingoli.core.config.HingoliRemoteConfigStore.current.support.chatPartnerId
        val pid = (item.partnerId ?: 0L).takeIf { it > 0L } ?: supPid
        val ownerUid = (item.userId ?: 0L).takeIf { (item.partnerId ?: 0L) <= 0L && it > 0L } ?: 0L
        val msg = "नमस्कार! Hingoli Connect वर तुमची जुनी वस्तू पाहिली: ${item.productName} (₹${item.price.toInt()})"
        if (pid > 0L || ownerUid > 0L) {
            superAppViewModel.startProviderChat(
                ownerUserId = ownerUid,
                listingId = if ((item.partnerId ?: 0L) > 0L) item.productId else 0L,
                providerTitle = item.productName,
                listingImage = item.imageUrl,
                initialMessage = msg,
                partnerId = if ((item.partnerId ?: 0L) > 0L) item.partnerId!! else supPid,
                onReady = { convId, title -> onOpenChat(convId, title) }
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(CanvasLight)) {
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                .background(Brush.verticalGradient(listOf(OldAmberDark, OldAmber)))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                AnimatedVisibility(
                    visible = !isScrolledDown,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBackClick, modifier = Modifier.size(36.dp)) {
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
                }

                // Always-visible sticky white search bar (Bazaar style)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = if (isScrolledDown) 4.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isScrolledDown) {
                            IconButton(onClick = onBackClick, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = OldAmber, modifier = Modifier.size(20.dp))
                            }
                        } else {
                            Icon(Icons.Default.Search, contentDescription = null, tint = OldAmber, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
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

        // Compact border-only category strip — collapses cleanly on scroll
        AnimatedVisibility(
            visible = !isScrolledDown,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(key = "old_all") {
                    val sel = state.selectedCategoryId == null
                    val cnt = if (state.totalAll > 0) " (${state.totalAll})" else ""
                    Surface(
                        onClick = { viewModel.selectCategory(null) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) OldAmber else Color.Transparent,
                        border = BorderStroke(1.dp, if (sel) OldAmber else BorderLight),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text((if (isMr) "सर्व" else "All") + cnt, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) Color.White else DarkSlate, maxLines = 1)
                        }
                    }
                }
                items(state.categories, key = { "oc_${it.categoryId}" }) { c ->
                    val sel = state.selectedCategoryId == c.categoryId
                    Surface(
                        onClick = { viewModel.selectCategory(c.categoryId) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) OldAmber else Color.Transparent,
                        border = BorderStroke(1.dp, if (sel) OldAmber else BorderLight),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text("${c.displayName(isMr)} (${c.count})", fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) Color.White else DarkSlate, maxLines = 1)
                        }
                    }
                }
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
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(state.items.chunked(2), key = { row -> "old_row_${row.first().productId}" }) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            OldProductGridCard(
                                item = item,
                                isMr = isMr,
                                onClick = { selectedItem = item },
                                onShareClick = { shareOldItem(item) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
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
        OldProductFullDetailDialog(
            item = item,
            isMr = isMr,
            onDismiss = { selectedItem = null },
            onCallClick = { triggerCall(item) },
            onChatClick = {
                selectedItem = null
                triggerChat(item)
            },
            onShareClick = { shareOldItem(item) }
        )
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
private fun OldProductGridCard(
    item: SellOldItem,
    isMr: Boolean,
    onClick: () -> Unit,
    onShareClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val extraCount = item.additionalImages.count { it.isNotBlank() && it != item.imageUrl }
    val distLabel = item.formattedDistance(isMr)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .background(Color(0xFFFFFBEB))
            ) {
                SmoothThumbImage(
                    url = item.imageUrl,
                    contentDescription = item.productName,
                    modifier = Modifier.fillMaxSize(),
                    targetWidthPx = 420,
                    targetHeightPx = 320
                )
                Surface(
                    color = Color(0xCC0F172A),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                ) {
                    Text(
                        text = item.conditionLabel(isMr),
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1
                    )
                }
                if (extraCount > 0) {
                    Surface(
                        color = Color(0xCC0F172A),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                    ) {
                        Text(
                            text = "+$extraCount फोटो",
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "₹${String.format(Locale.US, "%,.0f", item.price)}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OldAmberDark,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share",
                        tint = SlateGray,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(onClick = onShareClick)
                    )
                }
                Text(
                    text = item.productName,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 2,
                    lineHeight = 15.5.sp,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = OldAmber,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = item.city.ifBlank { "Hingoli" },
                        fontSize = 10.5.sp,
                        color = SlateGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!distLabel.isNullOrBlank()) {
                        Text(
                            text = "• $distLabel",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = OldAmberDark,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OldProductFullDetailDialog(
    item: SellOldItem,
    isMr: Boolean,
    onDismiss: () -> Unit,
    onCallClick: () -> Unit,
    onChatClick: () -> Unit,
    onShareClick: () -> Unit = {}
) {
    val photos = remember(item.productId) { item.allPhotos() }
    val pagerState = rememberPagerState(pageCount = { maxOf(1, photos.size) })
    val scope = rememberCoroutineScope()
    val distLabel = item.formattedDistance(isMr)
    val hostCtx = androidx.compose.ui.platform.LocalContext.current
    val navDensity = androidx.compose.ui.platform.LocalDensity.current
    val composeNavBottom = WindowInsets.navigationBars
        .union(WindowInsets.tappableElement.only(WindowInsetsSides.Bottom))
        .asPaddingValues()
        .calculateBottomPadding()
    val activityNavBottom = remember(hostCtx) {
        val act = (hostCtx as? android.app.Activity) ?: (hostCtx as? android.content.ContextWrapper)?.baseContext as? android.app.Activity
        val px = act?.window?.decorView?.let { dv ->
            androidx.core.view.ViewCompat.getRootWindowInsets(dv)
                ?.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
                ?.bottom ?: 0
        } ?: 0
        with(navDensity) { px.toDp() }
    }
    val navBottomPadding = maxOf(composeNavBottom, activityNavBottom)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Column(modifier = Modifier.fillMaxSize().background(CanvasLight)) {
            // Sticky Header
            Surface(color = Color.White, shadowElevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.productName,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.displayCategory(isMr),
                                fontSize = 11.5.sp,
                                color = SlateGray,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = onShareClick) {
                            Icon(Icons.Default.Share, contentDescription = "Share", tint = OldAmberDark)
                        }
                    }
                    HorizontalDivider(color = BorderLight)
                }
            }

            // Scrollable Detail Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Swipeable Photo Gallery (Main + Extra Photos)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .background(Color(0xFFFFFBEB))
                ) {
                    if (photos.isNotEmpty()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            SmoothThumbImage(
                                url = photos[page],
                                contentDescription = "${item.productName} ${page + 1}",
                                modifier = Modifier.fillMaxSize(),
                                targetWidthPx = 960,
                                targetHeightPx = 680
                            )
                        }
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Inventory2, contentDescription = null, tint = OldAmber, modifier = Modifier.size(56.dp))
                        }
                    }
                    Surface(
                        color = Color(0xCC0F172A),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                    ) {
                        Text(
                            text = item.conditionLabel(isMr),
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    if (photos.size > 1) {
                        Surface(
                            color = Color(0xCC0F172A),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${photos.size}",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Thumbnail strip if lister added extra photos
                if (photos.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(photos) { idx, url ->
                            val isSelected = pagerState.currentPage == idx
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) OldAmber else BorderLight),
                                modifier = Modifier
                                    .size(62.dp)
                                    .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                            ) {
                                SmoothThumbImage(url = url, contentDescription = null, modifier = Modifier.fillMaxSize(), targetWidthPx = 180, targetHeightPx = 180)
                            }
                        }
                    }
                }

                // Price + Location + Distance + Badges Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "₹${String.format(Locale.US, "%,.0f", item.price)}",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = OldAmberDark
                        )
                        Text(
                            text = item.productName,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = OldAmber, modifier = Modifier.size(16.dp))
                            Text(
                                text = item.city.ifBlank { "Hingoli" } + (if (!distLabel.isNullOrBlank()) " • $distLabel दूर" else ""),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DarkSlate
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (item.brand.isNotBlank()) {
                                Surface(color = Color(0xFFF1F5F9), shape = RoundedCornerShape(8.dp)) {
                                    Text(item.brand, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkSlate, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                            if (item.ageMonths != null && item.ageMonths > 0) {
                                Surface(color = Color(0xFFFFFBEB), shape = RoundedCornerShape(8.dp)) {
                                    Text("${item.ageMonths} महिने जुनी", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OldAmberDark, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                            if (item.hasBill) {
                                Surface(color = Color(0xFFECFDF5), shape = RoundedCornerShape(8.dp)) {
                                    Text("बिलासह ✓", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF047857), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }

                // Description Card
                if (item.description.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(if (isMr) "वस्तूची अधिक माहिती" else "Description", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                            Text(item.description, fontSize = 13.5.sp, color = DarkSlate, lineHeight = 20.sp)
                        }
                    }
                }

                // Verified Owner Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(CircleShape).background(Color(0xFFFEF3C7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = OldAmberDark, modifier = Modifier.size(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(item.ownerName, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = TextPrimary)
                                if (item.isVerified) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = Primary, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = if (item.isVerified) (if (isMr) "पडताळणी पूर्ण विक्रेता" else "Verified Seller") else (if (isMr) "हिंगोली विक्रेता" else "Local Hingoli Seller"),
                                fontSize = 11.5.sp,
                                color = SlateGray
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Sticky Bottom Call / Chat / WA Bar — guaranteed clearance above 3-button & gesture nav bars!
            Surface(color = Color.White, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = BorderLight)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = maxOf(12.dp, navBottomPadding + 10.dp))
                    ) {
                        Button(
                            onClick = onCallClick,
                            colors = ButtonDefaults.buttonColors(containerColor = OldAmberDark),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isMr) "कॉल" else "Call", color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                        Button(
                            onClick = onChatClick,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isMr) "चॅट" else "Chat", color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
