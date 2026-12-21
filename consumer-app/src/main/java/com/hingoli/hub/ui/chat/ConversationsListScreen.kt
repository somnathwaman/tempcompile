package com.hingoli.hub.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.hingoli.hub.data.model.Conversation
import com.hingoli.hub.ui.components.EmptyView
import com.hingoli.hub.ui.components.ErrorView
import com.hingoli.hub.ui.components.LoadingView
import com.hingoli.hub.ui.components.ShimmerListScreen
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import com.hingoli.hub.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsListScreen(
    onBackClick: () -> Unit,
    onConversationClick: (conversationId: String, listingTitle: String) -> Unit,
    viewModel: ConversationsListViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val superState by superAppViewModel.uiState.collectAsState()
    
    // Refresh both legacy RTDB conversations & live MySQL Partner chat threads
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.refresh()
        superAppViewModel.loadCustomerChatThreads()
        // Instant FCM push listener so incoming replies refresh list & open overlay immediately
        com.hingoli.hub.service.ConsumerChatBus.events.collect { data ->
            if (data["type"] == "new_chat") {
                superAppViewModel.loadCustomerChatThreads()
                superAppViewModel.refreshCustomerChatMessages()
            }
        }
    }
    val rtdbScope = rememberCoroutineScope()
    DisposableEffect(uiState.currentUserId) {
        val uid = uiState.currentUserId
        if (uid <= 0L) return@DisposableEffect onDispose {}
        var detach: () -> Unit = {}
        val job = rtdbScope.launch {
            if (superAppViewModel.ensureRtdbSignedIn()) {
                detach = com.hingoli.hub.ui.call.ConsumerRtdbLive.observeUserThreads(uid) {
                    superAppViewModel.loadCustomerChatThreads()
                }
            }
        }
        onDispose {
            job.cancel()
            detach()
        }
    }
    DisposableEffect(superState.activeCustomerThread?.threadId) {
        val activeTid = superState.activeCustomerThread?.threadId ?: return@DisposableEffect onDispose {}
        com.hingoli.hub.service.ChatMessagingService.cancelChatNotification(context, activeTid)
        var detach: () -> Unit = {}
        val job = rtdbScope.launch {
            if (superAppViewModel.ensureRtdbSignedIn()) {
                detach = com.hingoli.hub.ui.call.ConsumerRtdbLive.observeChatMessages(activeTid) { dto ->
                    superAppViewModel.appendCustomerChatMessageFromRtdb(dto)
                }
            }
        }
        onDispose {
            job.cancel()
            detach()
        }
    }
    
    val remoteCfg by com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState()
    val supportCfg = remoteCfg.support
    val supportPartnerId = supportCfg.chatPartnerId
    val supportName = supportCfg.chatName.ifBlank { "Hingoli Connect Support" }
    var selectedFilter by remember { mutableStateOf("All") }
    val existingSupportThread = remember(superState.customerChatThreads, supportPartnerId) {
        if (supportPartnerId > 0L) superState.customerChatThreads.firstOrNull { it.partnerId == supportPartnerId } else null
    }
    val filteredRtcThreads = remember(superState.customerChatThreads, selectedFilter, supportPartnerId) {
        val base = if (supportPartnerId > 0L) {
            superState.customerChatThreads.filterNot { it.partnerId == supportPartnerId }
        } else {
            superState.customerChatThreads
        }
        if (selectedFilter == "All") base
        else base.filter { classifyRtcThread(it) == selectedFilter }
    }
    val showPinnedSupport = supportPartnerId > 0L && (selectedFilter == "All" || selectedFilter == "Support")
    val filteredLegacyConversations = remember(uiState.conversations, selectedFilter) {
        if (selectedFilter == "All") uiState.conversations
        else uiState.conversations.filter { classifyLegacyConversation(it) == selectedFilter }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PrimaryDark)
                    .statusBarsPadding()
            ) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = Strings.get("Messages & Offers", "संदेश आणि ऑफर्स", uiState.isMarathi),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Services • Shopping • Ride • Support",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = Color.White
                    )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Services", "Shopping", "Ride", "Support").forEach { tab ->
                        FilterChip(
                            selected = selectedFilter == tab,
                            onClick = { selectedFilter = tab },
                            label = {
                                Text(
                                    text = if (tab == "All" && uiState.isMarathi) "सर्व" else tab,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color.White,
                                selectedLabelColor = PrimaryDark,
                                containerColor = Color.White.copy(alpha = 0.16f),
                                labelColor = Color.White
                            ),
                            border = null
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when {
                uiState.isLoading && superState.customerChatThreads.isEmpty() -> ShimmerListScreen()
                uiState.error != null && superState.customerChatThreads.isEmpty() -> ErrorView(
                    message = uiState.error!!,
                    onRetry = {
                        viewModel.refresh()
                        superAppViewModel.loadCustomerChatThreads()
                    }
                )
                filteredRtcThreads.isEmpty() && filteredLegacyConversations.isEmpty() && !showPinnedSupport -> EmptyView(
                    message = if (selectedFilter == "All") {
                        "No conversations yet.\nStart chatting from a listing!"
                    } else {
                        "No $selectedFilter chats yet."
                    }
                )
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (showPinnedSupport) {
                            item(key = "pinned_hc_support") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF0FDF4))
                                        .clickable {
                                            if (existingSupportThread != null) {
                                                superAppViewModel.openCustomerChatThread(existingSupportThread)
                                            } else {
                                                superAppViewModel.startProviderChat(
                                                    ownerUserId = 0L,
                                                    listingId = 0L,
                                                    providerTitle = supportName,
                                                    initialMessage = if (uiState.isMarathi) "नमस्कार! मला हिंगोली कनेक्ट सपोर्टची मदत हवी आहे." else "Hello! I need help from Hingoli Connect Support.",
                                                    partnerId = supportPartnerId,
                                                    onReady = { convId, title -> onConversationClick(convId, title) }
                                                )
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF047857)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.HeadsetMic, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = supportName,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.5.sp,
                                                color = Color(0xFF065F46),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF047857)) {
                                                Text(
                                                    text = if (uiState.isMarathi) "मदत" else "OFFICIAL",
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = existingSupportThread?.lastMessage?.takeIf { it.isNotBlank() }
                                                ?: if (uiState.isMarathi) "कोणतीही मदत किंवा तक्रार असल्यास येथे मेसेज करा" else "Tap to chat with official support",
                                            fontSize = 12.sp,
                                            color = Color(0xFF065F46).copy(alpha = 0.8f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if ((existingSupportThread?.unreadUser ?: 0) > 0) {
                                        Surface(shape = CircleShape, color = Color(0xFF047857)) {
                                            Text(
                                                "${existingSupportThread?.unreadUser}",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = Color(0xFFBBF7D0))
                            }
                        }
                        if (filteredRtcThreads.isNotEmpty()) {
                            item(key = "partner_threads_hdr") {
                                Text(
                                    text = "Direct Business Chats (${filteredRtcThreads.size})",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = Primary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                            items(
                                items = filteredRtcThreads,
                                key = { "rtc_${it.threadId}" }
                            ) { thread ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (thread.unreadUser > 0) StatusInfoBg else Color.White)
                                        .clickable { superAppViewModel.openCustomerChatThread(thread) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Primary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Storefront, contentDescription = null, tint = Primary)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = thread.partnerBusinessName?.ifBlank { thread.partnerName ?: "Business" }
                                                    ?: thread.listingTitle ?: "Hingoli Business",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (thread.unreadUser > 0) {
                                                Surface(shape = CircleShape, color = BazaarThemeColor) {
                                                    Text(
                                                        "${thread.unreadUser}",
                                                        color = Color.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        thread.listingTitle?.takeIf { it.isNotBlank() }?.let {
                                            Text(it, fontSize = 11.sp, color = Primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text(
                                            text = thread.lastMessage ?: "Tap to open chat",
                                            fontSize = 12.sp,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                HorizontalDivider(color = BorderLight)
                            }
                        }
                        items(
                            items = filteredLegacyConversations,
                            key = { it.conversationId }
                        ) { conversation ->
                            ConversationItem(
                                conversation = conversation,
                                currentUserId = uiState.currentUserId,
                                onClick = {
                                    onConversationClick(
                                        conversation.conversationId,
                                        conversation.otherUserName.ifEmpty { "User" }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Live 2-Way MySQL Partner Chat Overlay
    superState.activeCustomerThread?.let { thread ->
        androidx.activity.compose.BackHandler { superAppViewModel.closeCustomerChatThread() }
        var draft by remember(thread.threadId) { mutableStateOf("") }
        val overlayListState = androidx.compose.foundation.lazy.rememberLazyListState()
        LaunchedEffect(superState.activeCustomerMessages.size) {
            if (superState.activeCustomerMessages.isNotEmpty()) {
                overlayListState.animateScrollToItem(superState.activeCustomerMessages.size - 1)
            }
        }
        Surface(modifier = Modifier.fillMaxSize(), color = SurfaceMuted) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
                Surface(color = PrimaryDark, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { superAppViewModel.closeCustomerChatThread() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                thread.partnerBusinessName?.ifBlank { thread.partnerName ?: "Business" }
                                    ?: thread.listingTitle ?: "Business Chat",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                            thread.listingTitle?.takeIf { it.isNotBlank() }?.let {
                                Text(it, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                            }
                        }
                    }
                }
                LazyColumn(
                    state = overlayListState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(superState.activeCustomerMessages, key = { it.messageId }) { msg ->
                        val isMe = msg.senderType == "customer"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isMe) Primary else Color.White,
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = msg.messageText,
                                        color = if (isMe) Color.White else TextHeading,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
                Surface(color = Color.White, shadowElevation = 4.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("Type message...") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (draft.isNotBlank()) {
                                    superAppViewModel.sendCustomerChatReply(draft)
                                    draft = ""
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationItem(
    conversation: Conversation,
    currentUserId: Long,
    onClick: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val dateFormatDay = remember { SimpleDateFormat("MMM dd", Locale.getDefault()) }
    
    val timeText = remember(conversation.lastMessageAt) {
        val now = System.currentTimeMillis()
        val diff = now - conversation.lastMessageAt
        val oneDay = 24 * 60 * 60 * 1000L
        
        if (diff < oneDay) {
            dateFormat.format(Date(conversation.lastMessageAt))
        } else {
            dateFormatDay.format(Date(conversation.lastMessageAt))
        }
    }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(PrimaryBlue.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            if (conversation.listingImage != null) {
                AsyncImage(
                    model = conversation.listingImage,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.width(12.dp))
        
        // Content
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = conversation.otherUserName.ifEmpty { "User" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (conversation.unreadCount > 0) FontWeight.Bold else FontWeight.Medium,
                    color = OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (conversation.unreadCount > 0) PrimaryBlue else OnSurfaceVariant
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = conversation.lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (conversation.unreadCount > 0) OnSurface else OnSurfaceVariant,
                    fontWeight = if (conversation.unreadCount > 0) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                
                if (conversation.unreadCount > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(AccentGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
    
    HorizontalDivider(
        modifier = Modifier.padding(start = 84.dp),
        color = CardBorder.copy(alpha = 0.5f)
    )
}

private fun classifyRtcThread(thread: com.hingoli.hub.data.model.CustomerRtcThreadDto): String {
    val hay = listOfNotNull(
        thread.listingTitle,
        thread.partnerBusinessName,
        thread.partnerName,
        thread.lastMessage
    ).joinToString(" ").lowercase()

    return when {
        hay.contains("support") || hay.contains("help") || hay.contains("सपोर्ट") || hay.contains("मदत") -> "Support"
        hay.contains("ride booked") || hay.contains("auto ride") || hay.contains("cab ride") ||
            hay.contains("रिक्षा") || hay.contains("ऑटो") -> "Ride"
        // Tours, travels, car/tempo rental & booking chats belong under Services
        hay.contains("tour") || hay.contains("travel") || hay.contains("ट्रॅव्हल्स") || hay.contains("टूर्स") ||
            hay.contains("tempo") || hay.contains("टेम्पो") || hay.contains("dzire") || hay.contains("ertiga") ||
            hay.contains("innova") || hay.contains("swift") || hay.contains("service") || hay.contains("सेवा") ||
            hay.contains("electrician") || hay.contains("plumber") || hay.contains("salon") ||
            hay.contains("clinic") || hay.contains("doctor") || hay.contains("ac ") -> "Services"
        hay.contains("shop") || hay.contains("bazaar") || hay.contains("store") || hay.contains("mart") ||
            hay.contains("order") || hay.contains("product") || hay.contains("किराणा") || hay.contains("दुकान") ||
            hay.contains("ऑर्डर") -> "Shopping"
        else -> "Services"
    }
}

private fun classifyLegacyConversation(conv: Conversation): String {
    val hay = listOf(conv.listingTitle, conv.otherUserName, conv.lastMessage)
        .joinToString(" ")
        .lowercase()
    val isAdminSupport = conv.participantIds.contains(450002L)
    return when {
        isAdminSupport || hay.contains("support") || hay.contains("help") || hay.contains("सपोर्ट") || hay.contains("मदत") -> "Support"
        hay.contains("ride booked") || hay.contains("auto ride") || hay.contains("cab ride") ||
            hay.contains("रिक्षा") || hay.contains("ऑटो") -> "Ride"
        hay.contains("tour") || hay.contains("travel") || hay.contains("ट्रॅव्हल्स") || hay.contains("टूर्स") ||
            hay.contains("tempo") || hay.contains("टेम्पो") || hay.contains("dzire") || hay.contains("ertiga") ||
            hay.contains("innova") || hay.contains("swift") || hay.contains("service") ||
            hay.contains("i want your service") || hay.contains("सेवा") ||
            hay.contains("doctor") || hay.contains("clinic") -> "Services"
        else -> "Shopping"
    }
}
