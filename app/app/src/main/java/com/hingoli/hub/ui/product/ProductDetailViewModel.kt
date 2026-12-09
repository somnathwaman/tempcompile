package com.hingoli.hub.ui.product

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.model.AddReviewRequest
import com.hingoli.hub.data.model.AddToCartRequest
import com.hingoli.hub.data.model.Review
import com.hingoli.hub.data.model.ShopProduct
import com.hingoli.hub.data.repository.ChatRepository
import com.hingoli.hub.data.api.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import javax.inject.Inject

data class ProductDetailUiState(
    val product: ShopProduct? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val quantity: Int = 1,
    val minQty: Int = 1,
    val isAddingToCart: Boolean = false,
    val addToCartSuccess: Boolean = false,
    val cartMessage: String? = null,
    val cartItemCount: Int = 0,
    val buyNowReady: Boolean = false,
    val isCreatingChat: Boolean = false,
    val currentUserId: Long = 0L,
    val currentUserName: String = "User",
    // Reviews
    val reviews: List<Review> = emptyList(),
    val isLoadingReviews: Boolean = false,
    val reviewCount: Int = 0,
    val avgRating: Double = 0.0,
    val canWriteReview: Boolean = false,
    val isSubmittingReview: Boolean = false,
    val reviewSubmitMessage: String? = null
)

@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    private val apiService: ApiService,
    private val chatRepository: ChatRepository,
    private val tokenManager: TokenManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    private val productId: Long = checkNotNull(savedStateHandle["productId"])
    private val productCondition: String = savedStateHandle["condition"] ?: "auto"
    
    private val _uiState = MutableStateFlow(ProductDetailUiState())
    val uiState: StateFlow<ProductDetailUiState> = _uiState.asStateFlow()
    
    init {
        loadProduct()
        loadCurrentUser()
        loadReviews()
    }
    
    private fun loadCurrentUser() {
        viewModelScope.launch {
            val userId = tokenManager.getOrCreateEffectiveUserId()
            val userName = tokenManager.getEffectiveUserName()
            _uiState.value = _uiState.value.copy(
                currentUserId = userId,
                currentUserName = userName
            )
        }
    }
    
    fun getCurrentUserName(): String {
        return _uiState.value.currentUserName
    }
    
    private fun loadProduct() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                suspend fun tryLoadOld(): ShopProduct? {
                    val oldRes = apiService.getOldProductById(productId)
                    val old = if (oldRes.isSuccessful) oldRes.body()?.data else null
                    return old?.let {
                        ShopProduct(
                            productId = it.productId,
                            listingId = 0L,
                            productName = it.productName,
                            description = it.description,
                            categoryId = 0,
                            categoryName = it.categoryName,
                            subcategoryId = null,
                            subcategoryName = null,
                            price = it.price,
                            discountedPrice = it.originalPrice,
                            imageUrl = it.imageUrl,
                            stockQty = 1,
                            sellOnline = false,
                            condition = "old",
                            isOldProduct = true,
                            businessName = it.sellerName ?: it.seller?.name,
                            businessPhone = it.seller?.phone,
                            city = it.city,
                            userId = it.userId,
                            createdAt = it.createdAt
                        )
                    }
                }

                suspend fun tryLoadShop(): ShopProduct? {
                    val response = apiService.getShopProduct(productId)
                    return if (response.isSuccessful) response.body()?.data else null
                }

                val resolved: ShopProduct? = when (productCondition.lowercase()) {
                    "new" -> tryLoadShop() ?: tryLoadOld()
                    "old" -> tryLoadOld() ?: tryLoadShop()
                    else -> tryLoadOld() ?: tryLoadShop()
                }

                if (resolved != null) {
                    val minQty = resolved.minQty.coerceAtLeast(1)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        product = resolved,
                        quantity = if (resolved.isOldProduct) 1 else minQty,
                        minQty = if (resolved.isOldProduct) 1 else minQty,
                        error = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Product not found"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }

    private fun loadReviews() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingReviews = true)
            try {
                val response = if (productCondition.equals("old", ignoreCase = true)) {
                    apiService.getOldProductReviews(productId)
                } else {
                    apiService.getProductReviews(productId)
                }
                if (response.isSuccessful && response.body()?.data != null) {
                    val reviews = response.body()!!.data!!
                    val avgRating = if (reviews.isNotEmpty()) {
                        reviews.map { it.rating }.average()
                    } else 0.0
                    
                    // Check if current user can write review (logged in, not owner, hasn't reviewed)
                    val currentUserId = _uiState.value.currentUserId
                    val productOwnerId = _uiState.value.product?.userId ?: 0
                    val hasAlreadyReviewed = reviews.any { it.reviewer?.userId?.toLong() == currentUserId }
                    val canWriteReview = currentUserId > 0 && currentUserId != productOwnerId.toLong() && !hasAlreadyReviewed
                    
                    _uiState.value = _uiState.value.copy(
                        isLoadingReviews = false,
                        reviews = reviews,
                        reviewCount = reviews.size,
                        avgRating = avgRating,
                        canWriteReview = canWriteReview
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoadingReviews = false)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoadingReviews = false)
            }
        }
    }
    
    fun submitReview(
        context: Context,
        rating: Int,
        title: String?,
        content: String?,
        imageUris: List<Uri>
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmittingReview = true, reviewSubmitMessage = null)
            try {
                // Build multipart request
                val fields = mutableMapOf<String, okhttp3.RequestBody>()
                fields["rating"] = rating.toString().toRequestBody("text/plain".toMediaType())
                title?.let { fields["title"] = it.toRequestBody("text/plain".toMediaType()) }
                content?.let { fields["content"] = it.toRequestBody("text/plain".toMediaType()) }
                
                // Handle images
                val imageParts = mutableListOf<MultipartBody.Part>()
                imageUris.forEach { uri ->
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        val tempFile = File.createTempFile("review_image", ".jpg", context.cacheDir)
                        tempFile.outputStream().use { output ->
                            inputStream.copyTo(output)
                        }
                        val requestBody = tempFile.asRequestBody("image/jpeg".toMediaType())
                        imageParts.add(MultipartBody.Part.createFormData("images[]", tempFile.name, requestBody))
                    }
                }
                
                val response = apiService.addProductReview(
                    productId = productId,
                    fields = fields,
                    images = if (imageParts.isEmpty()) null else imageParts
                )
                
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isSubmittingReview = false,
                        reviewSubmitMessage = "Review submitted successfully!",
                        canWriteReview = false
                    )
                    // Reload reviews to show the new one
                    loadReviews()
                } else {
                    val errorBody = response.errorBody()?.string()
                    _uiState.value = _uiState.value.copy(
                        isSubmittingReview = false,
                        reviewSubmitMessage = "Failed to submit review: ${errorBody ?: "Unknown error"}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSubmittingReview = false,
                    reviewSubmitMessage = "Error: ${e.message}"
                )
            }
        }
    }
    
    fun clearReviewSubmitMessage() {
        _uiState.value = _uiState.value.copy(reviewSubmitMessage = null)
    }
    
    fun incrementQuantity() {
        val current = _uiState.value.quantity
        if (current < 10) {
            _uiState.value = _uiState.value.copy(quantity = current + 1)
        }
    }
    
    fun decrementQuantity() {
        val current = _uiState.value.quantity
        val minQty = _uiState.value.minQty
        if (current > minQty) {
            _uiState.value = _uiState.value.copy(quantity = current - 1)
        }
    }
    
    fun clearCartMessage() {
        _uiState.value = _uiState.value.copy(cartMessage = null, addToCartSuccess = false)
    }
    
    /**
     * Start direct chat with the product's owning seller
     */
    fun startChat(onSuccess: (conversationId: String, sellerName: String) -> Unit) {
        val product = _uiState.value.product ?: return
        val sellerId = product.userId ?: 0L
        val sellerName = product.businessName ?: "Product Owner"

        viewModelScope.launch {
            val effectiveUserId = tokenManager.getOrCreateEffectiveUserId()
            if (sellerId <= 0L) {
                _uiState.value = _uiState.value.copy(error = "Owner chat is unavailable for this item")
                return@launch
            }
            val targetSellerId = sellerId

            _uiState.value = _uiState.value.copy(isCreatingChat = true)
            
            try {
                val conversationId = chatRepository.getOrCreateConversation(
                    currentUserId = effectiveUserId,
                    otherUserId = targetSellerId,
                    listingId = if (product.listingId > 0L) product.listingId else product.productId,
                    listingTitle = product.productName,
                    listingImage = product.imageUrl,
                    otherUserName = sellerName
                )
                
                _uiState.value = _uiState.value.copy(isCreatingChat = false)
                onSuccess(conversationId, sellerName)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isCreatingChat = false,
                    error = e.message
                )
            }
        }
    }
}
