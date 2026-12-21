package com.hingoli.hub.ui.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.api.TokenManager
import com.hingoli.hub.data.model.ChatMessage
import com.hingoli.hub.data.model.CustomerRtcMessageDto
import com.hingoli.hub.data.repository.ChatRepository
import com.hingoli.hub.service.ChatMessagingService
import com.hingoli.hub.service.ConsumerChatBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

data class ConversationUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val currentUserId: Long = 0,
    val currentUserName: String = "",
    val otherUserId: Long = 0,
    val conversationId: String = "",
    val messageText: String = "",
    val isSending: Boolean = false
)

@HiltViewModel
class ConversationViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    private val conversationId: String = savedStateHandle["conversationId"] ?: ""
    val rtcThreadId: Long? = conversationId
        .takeIf { it.startsWith("rtc_") }
        ?.removePrefix("rtc_")
        ?.toLongOrNull()
        ?.takeIf { it > 0L }

    private val initialPrefill: String = savedStateHandle.get<String>("prefill")
        ?.let { raw -> runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw) }
        .orEmpty()

    private val _uiState = MutableStateFlow(ConversationUiState(messageText = initialPrefill))
    val uiState: StateFlow<ConversationUiState> = _uiState.asStateFlow()
    
    init {
        // Set active conversation / thread to suppress notifications while in this chat
        ChatMessagingService.setActiveConversation(conversationId)
        rtcThreadId?.let { ConsumerChatBus.activeThreadId = it }
        loadMessages()
        if (rtcThreadId != null) {
            listenForRtcPushAndFallback(rtcThreadId)
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        rtdbDetach?.invoke()
        rtdbDetach = null
        // Clear active conversation / thread when leaving chat
        if (ChatMessagingService.activeConversationId == conversationId) {
            ChatMessagingService.setActiveConversation(null)
        }
        if (rtcThreadId != null && ConsumerChatBus.activeThreadId == rtcThreadId) {
            ConsumerChatBus.activeThreadId = 0L
        }
        // Clear pending messages for this conversation
        ChatMessagingService.clearPendingMessages(conversationId)
    }

    private fun parseUtcTimestamp(createdAt: String?): Long {
        if (createdAt.isNullOrBlank()) return System.currentTimeMillis()
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fmt.parse(createdAt.trim())?.time ?: System.currentTimeMillis()
        }.getOrDefault(System.currentTimeMillis())
    }

    private fun CustomerRtcMessageDto.toChatMessage(currentUserId: Long): ChatMessage {
        val isMine = senderType.equals("customer", ignoreCase = true)
        return ChatMessage(
            messageId = "rtc_${messageId}",
            senderId = if (isMine) currentUserId else -1L,
            text = messageText,
            type = if (messageText.startsWith("Book Now:") || messageText.startsWith("Ride Booked:")) "listing_card" else "text",
            timestamp = parseUtcTimestamp(createdAt),
            isRead = isRead == 1
        )
    }

    private var rtdbDetach: (() -> Unit)? = null

    private fun listenForRtcPushAndFallback(threadId: Long) {
        // Real-time Firebase RTDB listener (/hc_live/chats/{threadId}/messages) — zero polling!
        viewModelScope.launch {
            if (com.hingoli.hub.ui.call.ConsumerRtdbLive.ensureSignedIn(apiService)) {
                val userId = _uiState.value.currentUserId.takeIf { it > 0L } ?: tokenManager.getOrCreateEffectiveUserId()
                rtdbDetach?.invoke()
                rtdbDetach = com.hingoli.hub.ui.call.ConsumerRtdbLive.observeChatMessages(threadId) { dto ->
                    val mapped = dto.toChatMessage(userId)
                    val cur = _uiState.value.messages
                    if (cur.none { it.messageId == mapped.messageId }) {
                        _uiState.value = _uiState.value.copy(
                            messages = cur + mapped,
                            isLoading = false,
                            error = null
                        )
                    }
                }
            }
        }
        // Instant FCM push trigger keeps messages synced even if app woke from background
        viewModelScope.launch {
            ConsumerChatBus.events.collect { data ->
                val type = data["type"]
                val pushedThread = data["thread_id"]?.toLongOrNull() ?: 0L
                if (type == "new_chat" && (pushedThread == 0L || pushedThread == threadId)) {
                    refreshRtcMessages(threadId, silent = true)
                }
            }
        }
    }

    private suspend fun refreshRtcMessages(threadId: Long, silent: Boolean) {
        val userId = _uiState.value.currentUserId.takeIf { it > 0L } ?: tokenManager.getOrCreateEffectiveUserId()
        runCatching {
            val res = apiService.getCustomerChatMessages(threadId = threadId, role = "customer", afterId = 0)
            if (res.isSuccessful && res.body()?.success == true) {
                val mapped = (res.body()?.data ?: emptyList()).map { it.toChatMessage(userId) }
                _uiState.value = _uiState.value.copy(
                    messages = mapped,
                    otherUserId = -1L,
                    isLoading = false,
                    error = null
                )
            } else if (!silent) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = res.body()?.message ?: "Failed to load messages"
                )
            }
        }.onFailure { e ->
            if (!silent) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load messages"
                )
            }
        }
    }
    
    private fun loadMessages() {
        viewModelScope.launch {
            val userId = tokenManager.getOrCreateEffectiveUserId()
            val userName = tokenManager.getEffectiveUserName()
            _uiState.value = _uiState.value.copy(
                currentUserId = userId,
                currentUserName = userName,
                conversationId = conversationId,
                isLoading = true
            )

            if (rtcThreadId != null) {
                refreshRtcMessages(rtcThreadId, silent = false)
                return@launch
            }
            
            try {
                // Mark messages as read when entering conversation
                chatRepository.markMessagesAsRead(conversationId, userId)
                
                chatRepository.getMessages(conversationId).collect { messages ->
                    // Find other user ID from messages
                    val otherUserId = messages.firstOrNull { it.senderId != userId }?.senderId ?: 0
                    
                    _uiState.value = _uiState.value.copy(
                        messages = messages,
                        otherUserId = otherUserId,
                        isLoading = false,
                        error = null
                    )
                    
                    // Mark as read whenever we receive new messages
                    chatRepository.markMessagesAsRead(conversationId, userId)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load messages"
                )
            }
        }
    }
    
    fun updateMessageText(text: String) {
        _uiState.value = _uiState.value.copy(messageText = text)
    }
    
    fun sendMessage() {
        val text = _uiState.value.messageText.trim()
        if (text.isEmpty()) return
        
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSending = true, error = null)
            
            try {
                if (rtcThreadId != null) {
                    val userId = _uiState.value.currentUserId.takeIf { it > 0L } ?: tokenManager.getOrCreateEffectiveUserId()
                    val userName = _uiState.value.currentUserName.ifBlank { tokenManager.getEffectiveUserName() }
                    val res = apiService.sendPartnerChatMessage(
                        mapOf(
                            "sender_type" to "customer",
                            "thread_id" to rtcThreadId,
                            "user_id" to userId,
                            "customer_name" to userName,
                            "message_text" to text
                        )
                    )
                    if (res.isSuccessful && res.body()?.success == true) {
                        _uiState.value = _uiState.value.copy(messageText = "", isSending = false)
                        refreshRtcMessages(rtcThreadId, silent = true)
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isSending = false,
                            error = res.body()?.message ?: "संदेश पाठवता आला नाही"
                        )
                    }
                    return@launch
                }

                chatRepository.sendMessage(
                    conversationId = conversationId,
                    senderId = _uiState.value.currentUserId,
                    text = text
                )
                _uiState.value = _uiState.value.copy(
                    messageText = "",
                    isSending = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSending = false,
                    error = e.message
                )
            }
        }
    }
}
