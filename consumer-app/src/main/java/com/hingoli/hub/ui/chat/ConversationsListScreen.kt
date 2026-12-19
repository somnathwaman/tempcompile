package com.hingoli.hub.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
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
    LaunchedEffect(Unit) {
        viewModel.refresh()
        superAppViewModel.loadCustomerChatThreads()
    }
    LaunchedEffect(superState.activeCustomerThread?.threadId) {
        if (superState.activeCustomerThread == null) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(10_000L)
            superAppViewModel.refreshCustomerChatMessages()
        }
    }
    
    var selectedFilter by remember { mutableStateOf("All") }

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
                                text = "OLX Offers • B2B Quotes • Service Booking Updates",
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
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Buying", "Selling", "Services").forEach { tab ->
                        FilterChip(
                            selected = selectedFilter == tab,
                            onClick = { selectedFilter = tab },
                            label = { Text(tab, style = MaterialTheme.typography.labelSmall) },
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
                uiState.conversations.isEmpty() && superState.customerChatThreads.isEmpty() -> EmptyView(
                    message = "No conversations yet.\nStart chatting from a listing!"
                )
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (superState.customerChatThreads.isNotEmpty()) {
                            item(key = "partner_threads_hdr") {
                                Text(
                                    text = "Direct Business Chats (${superState.customerChatThreads.size})",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = Primary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                            items(
                                items = superState.customerChatThreads,
                                key = { "rtc_${it.threadId}" }
                            ) { thread ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (thread.unreadUser > 0) Color(0xFFEFF6FF) else Color.White)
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
                                                fontSize = 14.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (thread.unreadUser > 0) {
                                                Surface(shape = CircleShape, color = Color(0xFFEA580C)) {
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
                                            Text(it, fontSize = 11.5.sp, color = Primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text(
                                            text = thread.lastMessage ?: "Tap to open chat",
                                            fontSize = 12.5.sp,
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
                            items = uiState.conversations,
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
        var draft by remember(thread.threadId) { mutableStateOf("") }
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF1F5F9)) {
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
                                        color = if (isMe) Color.White else Color(0xFF0F172A),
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
