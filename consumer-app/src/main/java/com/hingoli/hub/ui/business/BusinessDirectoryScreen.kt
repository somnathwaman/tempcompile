package com.hingoli.hub.ui.business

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
import com.hingoli.hub.data.model.BusinessDirectoryItem
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.call.WebRtcOutgoingCallDialog
import com.hingoli.hub.ui.components.SmoothThumbImage
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import com.hingoli.hub.ui.theme.*
import java.util.Locale

@Composable
fun BusinessDirectoryScreen(
    onBackClick: () -> Unit,
    onListingClick: (Long) -> Unit,
    onOpenChat: (conversationId: String, title: String) -> Unit = { _, _ -> },
    settingsManager: SettingsManager? = null,
    viewModel: BusinessDirectoryViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    var activeInAppCall by remember { mutableStateOf<BusinessDirectoryItem?>(null) }

    // Infinite scroll trigger when user nears the bottom of the list
    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 4
        }
    }
    LaunchedEffect(shouldLoadMore, state.hasMore, state.isLoadingMore, state.isLoadingInitial) {
        if (shouldLoadMore && state.hasMore && !state.isLoadingMore && !state.isLoadingInitial) {
            viewModel.loadNextPage()
        }
    }

    // Scroll back to top on category/search reset
    LaunchedEffect(state.selectedCategoryId, state.selectedSubcategoryId) {
        if (state.items.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    // Bazaar-style scroll collapse: hide title row & filter rows on scroll so ONLY compact search bar sticks at top
    val isScrolledDown by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 50
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasLight)
    ) {
        // Deep Indigo/Navy Brand Header — title collapses on scroll, white search bar stays pinned at top
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(DirectoryIndigoDark, DirectoryIndigo)
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                AnimatedVisibility(
                    visible = !isScrolledDown,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMarathi) "हिंगोलीतील व्यवसाय" else "Hingoli Businesses",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isMarathi) "हिंगोलीतील दुकाने, हॉस्पिटल्स, हॉटेल्स व संस्था" else "Shops, hospitals, hotels & local businesses",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val badgeCount = if (state.filteredTotal > 0) state.filteredTotal else state.totalAllBusinesses
                        if (badgeCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "$badgeCount",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Always-visible sticky white search bar (max view space when scrolled, Bazaar style)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = if (isScrolledDown) 4.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isScrolledDown) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = DirectoryIndigo,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = DirectoryIndigo,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            if (state.searchQuery.isEmpty()) {
                                Text(
                                    text = if (isMarathi) "दुकान, हॉटेल, हॉस्पिटल किंवा परिसर शोधा..." else "Search shop, hotel, hospital or area...",
                                    color = SlateGray,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = viewModel::onSearchQueryChanged,
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(DirectoryIndigo),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = viewModel::clearSearch,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear",
                                    tint = SlateGray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact border-only filter rows — tight 6dp gap & collapse cleanly on scroll (zero bloated 48dp spacing!)
        AnimatedVisibility(
            visible = !isScrolledDown,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "cat_all") {
                        val selected = state.selectedCategoryId == null
                        val countLabel = if (state.totalAllBusinesses > 0) " (${state.totalAllBusinesses})" else ""
                        Surface(
                            onClick = { viewModel.onCategorySelected(null) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) DirectoryIndigo else Color.Transparent,
                            border = BorderStroke(1.dp, if (selected) DirectoryIndigo else BorderLight),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = (if (isMarathi) "सर्व" else "All") + countLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else DirectoryIndigoDark,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    items(state.categories, key = { "cat_${it.categoryId}" }) { cat ->
                        val selected = state.selectedCategoryId == cat.categoryId
                        Surface(
                            onClick = { viewModel.onCategorySelected(cat.categoryId) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) DirectoryIndigo else Color.Transparent,
                            border = BorderStroke(1.dp, if (selected) DirectoryIndigo else BorderLight),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = "${cat.displayName(isMarathi)} (${cat.count})",
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else DarkSlate,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Secondary Sub-category Chip Row — shown ONLY when parent has > 1 active sub-categories
                val subList = state.selectedCategory?.subcategories.orEmpty()
                AnimatedVisibility(
                    visible = subList.size > 1,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item(key = "sub_all") {
                            val selected = state.selectedSubcategoryId == null
                            Surface(
                                onClick = { viewModel.onSubcategorySelected(null) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) DirectoryIndigoSoft else Color.Transparent,
                                border = BorderStroke(1.dp, if (selected) DirectoryIndigo else BorderLight),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp)) {
                                    Text(
                                        text = if (isMarathi) "सर्व उप-श्रेणी" else "All sub-categories",
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) DirectoryIndigo else SlateGray,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        items(subList, key = { "sub_${it.categoryId}" }) { sub ->
                            val selected = state.selectedSubcategoryId == sub.categoryId
                            Surface(
                                onClick = { viewModel.onSubcategorySelected(sub.categoryId) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) DirectoryIndigoSoft else Color.Transparent,
                                border = BorderStroke(1.dp, if (selected) DirectoryIndigo else BorderLight),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp)) {
                                    Text(
                                        text = "${sub.displayName(isMarathi)} (${sub.count})",
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) DirectoryIndigo else SlateGray,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Main Paginated List Body
        when {
            state.isLoadingInitial -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = DirectoryIndigo)
                }
            }
            state.error != null && state.items.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.WifiOff, contentDescription = null, tint = SlateGray, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(state.error ?: "Error loading businesses", color = TextPrimary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = viewModel::retry,
                        colors = ButtonDefaults.buttonColors(containerColor = DirectoryIndigo)
                    ) {
                        Text(if (isMarathi) "पुन्हा प्रयत्न करा" else "Retry", color = Color.White)
                    }
                }
            }
            state.items.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Storefront, contentDescription = null, tint = SlateGray, modifier = Modifier.size(54.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isMarathi) "कोणताही व्यवसाय सापडला नाही" else "No businesses found",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isMarathi) "वेगळा शब्द किंवा श्रेणी निवडून पहा." else "Try a different keyword or category.",
                        fontSize = 12.5.sp,
                        color = SlateGray
                    )
                }
            }
            else -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "results_header") {
                        val shown = state.filteredTotal
                        Text(
                            text = if (isMarathi) "$shown व्यवसाय आढळले" else "$shown businesses found",
                            color = SlateGray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                        )
                    }
                    items(state.items, key = { "biz_${it.listingId}" }) { biz ->
                        BusinessDirectoryCard(
                            item = biz,
                            isMarathi = isMarathi,
                            onCardClick = { onListingClick(biz.listingId) },
                            onChatClick = {
                                superAppViewModel.startProviderChat(
                                    ownerUserId = 0L,
                                    listingId = biz.listingId,
                                    providerTitle = biz.title,
                                    listingImage = biz.mainImageUrl,
                                    initialMessage = "नमस्कार! Hingoli Connect वर तुमचा व्यवसाय पाहिला: ${biz.title}",
                                    partnerId = biz.partnerId ?: 0L,
                                    onReady = { convId, title -> onOpenChat(convId, title) }
                                )
                            },
                            onCallClick = {
                                if (biz.callMode == "inapp" && (biz.partnerId ?: 0L) > 0L) {
                                    activeInAppCall = biz
                                } else if (!biz.phone.isNullOrBlank()) {
                                    val digits = biz.phone.filter { it.isDigit() || it == '+' }
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")))
                                    }
                                } else {
                                    onListingClick(biz.listingId)
                                }
                            }
                        )
                    }
                    if (state.isLoadingMore) {
                        item(key = "loading_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = DirectoryIndigo,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    activeInAppCall?.let { target ->
        WebRtcOutgoingCallDialog(
            calleeName = target.title,
            listingId = target.listingId,
            listingTitle = target.displayCategory(isMarathi),
            partnerId = target.partnerId ?: 0L,
            superAppViewModel = superAppViewModel,
            onDismiss = { activeInAppCall = null }
        )
    }
}

@Composable
private fun BusinessDirectoryCard(
    item: BusinessDirectoryItem,
    isMarathi: Boolean,
    onCardClick: () -> Unit,
    onChatClick: () -> Unit,
    onCallClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DirectoryIndigoSoft)
            ) {
                SmoothThumbImage(
                    url = item.mainImageUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    targetWidthPx = 220,
                    targetHeightPx = 220
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.isVerified) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "Verified",
                            tint = Primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = DirectoryIndigoSoft
                ) {
                    Text(
                        text = item.displayCategory(isMarathi),
                        color = DirectoryIndigo,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                val area = item.location.ifBlank { item.city }
                if (area.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = SlateGray,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = area,
                            color = SlateGray,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.avgRating > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFECFDF5)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f", item.avgRating),
                                    color = Color(0xFF065F46),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (item.viewCount > 0) {
                        Text(
                            text = if (isMarathi) "${item.viewCount} पाहिले" else "${item.viewCount} views",
                            color = SlateGray,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // Quick Chat + Call action icons (respects call_mode!)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFE0F2FE),
                    modifier = Modifier
                        .size(36.dp)
                        .clickable(onClick = onChatClick)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = "Chat",
                            tint = Color(0xFF0284C7),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                val canCall = (item.callMode == "inapp" && (item.partnerId ?: 0L) > 0L) || !item.phone.isNullOrBlank()
                Surface(
                    shape = CircleShape,
                    color = if (canCall) Color(0xFFECFDF5) else DirectoryIndigoSoft,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable(onClick = onCallClick)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (canCall) Icons.Default.Call else Icons.Default.ChevronRight,
                            contentDescription = if (canCall) "Call" else "Open",
                            tint = if (canCall) SuccessGreen else DirectoryIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
