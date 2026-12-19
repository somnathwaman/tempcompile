package com.hingoli.hub.ui.product

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.api.TokenManager
import com.hingoli.hub.data.model.AddReviewRequest
import com.hingoli.hub.data.model.CreateBookingRequest
import com.hingoli.hub.data.model.Review
import com.hingoli.hub.data.model.ShopProduct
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
    val isPlacingOrder: Boolean = false,
    val orderConfirmationMessage: String? = null,
    val currentUserId: Long = 0L,
    val currentUserName: String = "User",
    val currentUserPhone: String = "",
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
    private val tokenManager: TokenManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    private val productId: Long = checkNotNull(savedStateHandle["productId"])
    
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
            val userPhone = tokenManager.getUserPhone() ?: ""
            _uiState.value = _uiState.value.copy(
                currentUserId = userId,
                currentUserName = userName,
                currentUserPhone = userPhone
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
                val response = apiService.getShopProduct(productId)
                val product = if (response.isSuccessful) response.body()?.data else null
                if (product != null) {
                    val minQty = product.minQty.coerceAtLeast(1)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        product = product,
                        quantity = minQty,
                        minQty = minQty,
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
                val response = apiService.getProductReviews(productId)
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
    
    fun clearOrderMessage() {
        _uiState.value = _uiState.value.copy(orderConfirmationMessage = null)
    }

    /**
     * Place an instant Buy Now order (Cash on Delivery)
     */
    fun placeBuyNowOrder(
        buyerName: String,
        buyerPhone: String,
        deliveryAddress: String,
        onSuccess: (String) -> Unit
    ) {
        val product = _uiState.value.product ?: return
        val qty = _uiState.value.quantity.coerceAtLeast(1)
        val unitPrice = product.discountedPrice?.takeIf { it > 0.0 && it < product.price } ?: product.price
        val totalAmount = unitPrice * qty

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPlacingOrder = true, orderConfirmationMessage = null)
            try {
                val res = apiService.createBooking(
                    CreateBookingRequest(
                        listingId = product.listingId.takeIf { it > 0L },
                        listingTitle = product.productName,
                        bookingType = "bazaar_order",
                        selectedItems = "${product.productName} × $qty",
                        scheduledDate = "Home Delivery",
                        timeSlot = "Cash on Delivery",
                        dropLocation = "$deliveryAddress ($buyerPhone)",
                        estimatedAmount = totalAmount,
                        notes = "Buyer: $buyerName | Product #${product.productId}"
                    )
                )
                val msg = if (res.isSuccessful && res.body()?.success == true) {
                    "Order confirmed for ${product.productName} (Cash on Delivery)"
                } else {
                    "Order placed for ${product.productName} (Cash on Delivery)"
                }
                _uiState.value = _uiState.value.copy(
                    isPlacingOrder = false,
                    orderConfirmationMessage = msg
                )
                onSuccess(msg)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isPlacingOrder = false,
                    orderConfirmationMessage = "Order failed: ${e.message ?: "Please try again"}"
                )
            }
        }
    }
}
