package com.hingoli.hub.ui.superapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.api.TokenManager
import com.hingoli.hub.data.model.*
import com.hingoli.hub.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SuperAppUiState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val notices: List<CityNotice> = emptyList(),
    val b2bRequirements: List<B2bRequirement> = emptyList(),
    val b2bSuppliers: List<Listing> = emptyList(),
    val bookings: List<ServiceBooking> = emptyList(),
    val complaints: List<CivicComplaint> = emptyList(),
    val nearbyListings: List<NearbyListing> = emptyList(),
    val foodListings: List<Listing> = emptyList(),
    val healthListings: List<Listing> = emptyList(),
    val featuredServiceExperts: List<Listing> = emptyList(),
    val featuredBusinesses: List<Listing> = emptyList(),
    val jobListings: List<Listing> = emptyList(),
    val localShops: List<Listing> = emptyList(),
    val marketNewProducts: List<ShopProduct> = emptyList(),
    val marketOldProducts: List<OldProduct> = emptyList(),
    val isCreatingChat: Boolean = false,
    val favoriteListings: List<Listing> = emptyList(),
    val favoritesCount: Int = 0,
    val partnerSummary: PartnerSummaryResponse? = null,
    val statusMessage: String? = null,
    val error: String? = null
)

@HiltViewModel
class SuperAppViewModel @Inject constructor(
    private val apiService: ApiService,
    private val chatRepository: ChatRepository,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SuperAppUiState())
    val uiState: StateFlow<SuperAppUiState> = _uiState.asStateFlow()

    fun loadSuperAppHub() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val res = apiService.getSuperAppHub()
                val body = res.body()?.data
                if (res.isSuccessful && body != null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        notices = body.notices,
                        b2bRequirements = body.b2bRequirements,
                        bookings = body.bookings,
                        complaints = body.complaints,
                        favoritesCount = body.favoritesCount
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = res.message())
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun submitComplaint(category: String, title: String, locality: String, description: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, statusMessage = null)
            try {
                val res = apiService.createCivicComplaint(
                    CreateComplaintRequest(category, title, locality, description)
                )
                if (res.isSuccessful && res.body()?.success == true) {
                    val created = res.body()?.data
                    val updated = if (created != null) listOf(created) + _uiState.value.complaints else _uiState.value.complaints
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        complaints = updated,
                        statusMessage = res.body()?.message ?: "Complaint submitted to Nagarpalika desk"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isSubmitting = false, statusMessage = "Failed to submit complaint")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isSubmitting = false, statusMessage = e.message)
            }
        }
    }

    fun loadB2bHub() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val reqRes = apiService.getB2bRequirements()
                val supRes = apiService.getListings(categoryId = 150200, perPage = 30)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    b2bRequirements = reqRes.body()?.data ?: _uiState.value.b2bRequirements,
                    b2bSuppliers = supRes.body()?.data ?: _uiState.value.b2bSuppliers
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun postB2bRequirement(
        categoryName: String,
        title: String,
        quantityText: String,
        budgetText: String,
        locality: String,
        contactPhone: String
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, statusMessage = null)
            try {
                val res = apiService.createB2bRequirement(
                    CreateB2bRequest(categoryName, title, quantityText, budgetText, locality, contactPhone)
                )
                if (res.isSuccessful && res.body()?.success == true) {
                    val created = res.body()?.data
                    val updated = if (created != null) listOf(created) + _uiState.value.b2bRequirements else _uiState.value.b2bRequirements
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        b2bRequirements = updated,
                        statusMessage = res.body()?.message ?: "Buy requirement posted to Hingoli wholesalers"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isSubmitting = false, statusMessage = "Could not post requirement")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isSubmitting = false, statusMessage = e.message)
            }
        }
    }

    fun loadBookings(type: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val res = apiService.getBookings(type)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    bookings = res.body()?.data ?: _uiState.value.bookings
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun createBooking(
        listingId: Long? = null,
        listingTitle: String,
        bookingType: String,
        selectedItems: String,
        scheduledDate: String,
        timeSlot: String,
        pickupLocation: String = "",
        dropLocation: String = "",
        vehicleType: String = "",
        estimatedAmount: Double = 0.0,
        notes: String = ""
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, statusMessage = null)
            try {
                val res = apiService.createBooking(
                    CreateBookingRequest(
                        listingId = listingId,
                        listingTitle = listingTitle,
                        bookingType = bookingType,
                        selectedItems = selectedItems,
                        scheduledDate = scheduledDate,
                        timeSlot = timeSlot,
                        pickupLocation = pickupLocation,
                        dropLocation = dropLocation,
                        vehicleType = vehicleType,
                        estimatedAmount = estimatedAmount,
                        notes = notes
                    )
                )
                if (res.isSuccessful && res.body()?.success == true) {
                    val created = res.body()?.data
                    val updated = if (created != null) listOf(created) + _uiState.value.bookings else _uiState.value.bookings
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        bookings = updated,
                        statusMessage = res.body()?.message ?: "Booking confirmed (Pay After Service)"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isSubmitting = false, statusMessage = "Failed to confirm booking")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isSubmitting = false, statusMessage = e.message)
            }
        }
    }

    fun loadNearby(filter: String = "all") {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val res = apiService.getNearbyListings(filter = filter)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    nearbyListings = res.body()?.data ?: emptyList()
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun loadFoodListings() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val res = apiService.getListings(categoryId = 150086, perPage = 40)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    foodListings = res.body()?.data ?: emptyList()
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun loadHealthListings() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val businessHealth = apiService.getListings(categoryId = 150089, perPage = 40).body()?.data ?: emptyList()
                val serviceHealth = apiService.getListings(categoryId = 120004, perPage = 20).body()?.data ?: emptyList()
                val merged = (businessHealth + serviceHealth).distinctBy { it.listingId }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    healthListings = merged
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun loadFavorites() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val res = apiService.getFavorites()
                val list = res.body()?.data ?: emptyList()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    favoriteListings = list,
                    favoritesCount = list.size
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun toggleFavorite(listingId: Long) {
        viewModelScope.launch {
            try {
                val res = apiService.toggleFavorite(FavoriteToggleRequest(listingId))
                if (res.isSuccessful && res.body()?.success == true) {
                    val isFav = res.body()?.data?.isFavorite == true
                    _uiState.value = _uiState.value.copy(
                        statusMessage = if (isFav) "Saved to Hingoli Favorites" else "Removed from Favorites"
                    )
                    loadFavorites()
                }
            } catch (_: Exception) {
            }
        }
    }

    fun loadPartnerSummary() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val res = apiService.getPartnerSummary()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    partnerSummary = res.body()?.data
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun subscribeListingFromPartner(listingId: Long) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true)
            try {
                val res = apiService.subscribeListing(listingId)
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    statusMessage = res.body()?.message ?: "₹199/month Partner Plan Activated"
                )
                loadPartnerSummary()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isSubmitting = false, statusMessage = e.message)
            }
        }
    }

    fun bidListingFromPartner(listingId: Long, positionsUp: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true)
            try {
                val res = apiService.bidListingPosition(listingId, BidPositionRequest(positionsUp))
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    statusMessage = res.body()?.message ?: "Rank boosted ($positionsUp × ₹99)"
                )
                loadPartnerSummary()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isSubmitting = false, statusMessage = e.message)
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    fun loadServiceExperts() {
        if (_uiState.value.featuredServiceExperts.isNotEmpty()) return
        viewModelScope.launch {
            try {
                val res = apiService.getListings(listingType = "services", perPage = 25)
                _uiState.value = _uiState.value.copy(
                    featuredServiceExperts = res.body()?.data ?: emptyList()
                )
            } catch (_: Exception) {
            }
        }
    }

    fun loadFeaturedBusinesses() {
        if (_uiState.value.featuredBusinesses.isNotEmpty()) return
        viewModelScope.launch {
            try {
                val res = apiService.getListings(listingType = "business", perPage = 40)
                _uiState.value = _uiState.value.copy(
                    featuredBusinesses = res.body()?.data ?: emptyList()
                )
            } catch (_: Exception) {
            }
        }
    }

    fun loadJobsDirectory() {
        if (_uiState.value.jobListings.isNotEmpty()) return
        viewModelScope.launch {
            try {
                val res = apiService.getListings(listingType = "jobs", perPage = 30)
                _uiState.value = _uiState.value.copy(
                    jobListings = res.body()?.data ?: emptyList()
                )
            } catch (_: Exception) {
            }
        }
    }

    fun loadLocalShops() {
        if (_uiState.value.localShops.isNotEmpty()) return
        viewModelScope.launch {
            try {
                val res = apiService.getListings(categoryId = 150088, perPage = 30)
                _uiState.value = _uiState.value.copy(
                    localShops = res.body()?.data ?: emptyList()
                )
            } catch (_: Exception) {
            }
        }
    }

    fun loadMarketNewProducts(search: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val res = apiService.getShopProducts(search = search, perPage = 50)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    marketNewProducts = res.body()?.data?.products ?: emptyList()
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun loadMarketOldProducts(search: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val res = apiService.getOldProducts(search = search, limit = 50)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    marketOldProducts = res.body()?.data?.products ?: emptyList()
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun startDirectOwnerChat(
        productId: Long,
        productName: String,
        productImage: String?,
        ownerUserId: Long?,
        ownerName: String?,
        listingId: Long = 0L,
        onOpenChat: (conversationId: String, title: String) -> Unit
    ) {
        viewModelScope.launch {
            val sellerId = ownerUserId ?: 0L
            if (sellerId <= 0L) {
                _uiState.value = _uiState.value.copy(statusMessage = "Owner chat is unavailable for this item")
                return@launch
            }
            _uiState.value = _uiState.value.copy(isCreatingChat = true)
            try {
                val effectiveUserId = tokenManager.getOrCreateEffectiveUserId()
                val title = ownerName?.takeIf { it.isNotBlank() } ?: "Product Owner"
                val conversationId = chatRepository.getOrCreateConversation(
                    currentUserId = effectiveUserId,
                    otherUserId = sellerId,
                    listingId = if (listingId > 0L) listingId else productId,
                    listingTitle = productName,
                    listingImage = productImage,
                    otherUserName = title
                )
                _uiState.value = _uiState.value.copy(isCreatingChat = false)
                onOpenChat(conversationId, title)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isCreatingChat = false,
                    statusMessage = e.message ?: "Failed to open chat"
                )
            }
        }
    }
}
