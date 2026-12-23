package com.hingoli.hub.ui.superapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.R
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.api.TokenManager
import com.hingoli.hub.data.model.*
import com.hingoli.hub.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
    val favoriteListings: List<Listing> = emptyList(),
    val favoritesCount: Int = 0,
    val travelAgencies: List<TravelAgencyCatalog> = HINGOLI_TRAVEL_AGENCIES,
    val tempoAgencies: List<TravelAgencyCatalog> = HINGOLI_TEMPO_AGENCIES,
    val onlineCaptains: List<LiveCaptainDto> = emptyList(),
    val activeRideBooking: ServiceBooking? = null,
    val rideFareConfig: RideFareConfigDto? = null,
    val customerChatThreads: List<CustomerRtcThreadDto> = emptyList(),
    val activeCustomerThread: CustomerRtcThreadDto? = null,
    val activeCustomerMessages: List<CustomerRtcMessageDto> = emptyList(),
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

    fun startAgencyOwnerChat(
        ownerUserId: Long,
        listingId: Long,
        agencyName: String,
        initialMessage: String? = null,
        onReady: (conversationId: String, title: String) -> Unit
    ) {
        startProviderChat(
            ownerUserId = ownerUserId,
            listingId = listingId,
            providerTitle = agencyName,
            listingImage = null,
            initialMessage = initialMessage,
            onReady = onReady
        )
    }

    fun startProviderChat(
        ownerUserId: Long,
        listingId: Long,
        providerTitle: String,
        listingImage: String? = null,
        initialMessage: String? = null,
        partnerId: Long = 0L,
        onReady: (conversationId: String, title: String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true)
            try {
                val myId = tokenManager.getOrCreateEffectiveUserId()
                val myName = tokenManager.getEffectiveUserName()
                val resolvedOwnerId = if (ownerUserId > 0L) ownerUserId else (90000L + listingId)
                // Prefer the live MySQL 2-way Partner Chat thread so BOTH enquiry & ALL follow-up replies stay synced!
                val rtcThreadId = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val payload = mutableMapOf<String, Any?>(
                            "sender_type" to "customer",
                            "user_id" to myId,
                            "owner_user_id" to ownerUserId,
                            "listing_id" to listingId,
                            "listing_title" to providerTitle,
                            "customer_name" to myName,
                            "message_text" to (initialMessage ?: "Book Now: Interested in $providerTitle")
                        )
                        if (partnerId > 0L) payload["partner_id"] = partnerId
                        val res = apiService.sendPartnerChatMessage(payload)
                        if (res.isSuccessful && res.body()?.success == true) {
                            (res.body()?.data?.get("thread_id") as? Number)?.toLong()
                        } else {
                            null
                        }
                    }.getOrNull()
                }
                if (rtcThreadId != null && rtcThreadId > 0L) {
                    _uiState.value = _uiState.value.copy(isSubmitting = false)
                    onReady("rtc_$rtcThreadId", providerTitle)
                    return@launch
                }
                // Fallback to legacy Firebase chat only when listing owner isn't on Partner app yet
                val convId = chatRepository.getOrCreateConversation(
                    currentUserId = myId,
                    otherUserId = resolvedOwnerId,
                    listingId = listingId,
                    listingTitle = providerTitle,
                    listingImage = listingImage,
                    otherUserName = providerTitle
                )
                _uiState.value = _uiState.value.copy(isSubmitting = false)
                onReady(convId, providerTitle)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    statusMessage = e.message ?: "चॅट सुरू होऊ शकली नाही"
                )
            }
        }
    }

    suspend fun resolveCallMode(listingId: Long, ownerUserId: Long, partnerId: Long? = null): CallModeResponse {
        return try {
            val res = apiService.getCallMode(
                listingId = listingId.takeIf { it > 0L },
                ownerUserId = ownerUserId.takeIf { it > 0L },
                partnerId = partnerId?.takeIf { it > 0L }
            )
            val callMode = res.body()?.data
            if (res.isSuccessful && res.body()?.success == true && callMode != null) {
                callMode
            } else CallModeResponse(callMode = "direct")
        } catch (_: Exception) {
            CallModeResponse(callMode = "direct")
        }
    }

    suspend fun initiateWebRtcCall(
        partnerId: Long,
        listingId: Long,
        listingTitle: String,
        sdpOffer: String
    ): com.hingoli.hub.data.model.WebRtcCallInitResponse? {
        return try {
            val myId = tokenManager.getOrCreateEffectiveUserId()
            val myName = tokenManager.getEffectiveUserName()
            val res = apiService.initiateWebRtcCall(
                mapOf(
                    "caller_type" to "customer",
                    "caller_id" to myId,
                    "caller_name" to myName,
                    "callee_id" to partnerId,
                    "listing_id" to listingId,
                    "listing_title" to listingTitle,
                    "sdp_offer" to sdpOffer
                )
            )
            if (res.isSuccessful && res.body()?.success == true) res.body()?.data else null
        } catch (_: Exception) { null }
    }

    suspend fun ensureRtdbSignedIn(): Boolean =
        com.hingoli.hub.ui.call.ConsumerRtdbLive.ensureSignedIn(apiService)

    suspend fun sendWebRtcIce(callId: Long, sdpMid: String?, mLineIndex: Int, candSdp: String) {
        if (!com.hingoli.hub.ui.call.ConsumerRtdbLive.isSignedIn()) {
            com.hingoli.hub.ui.call.ConsumerRtdbLive.ensureSignedIn(apiService)
        }
        com.hingoli.hub.ui.call.ConsumerRtdbLive.pushIce(callId, "caller", sdpMid, mLineIndex, candSdp)
    }

    suspend fun pollWebRtcCallState(callId: Long, afterIceId: Long): WebRtcCallStateResponse? {
        return try {
            val res = apiService.getWebRtcCallState(callId, "caller", afterIceId)
            if (res.isSuccessful && res.body()?.success == true) res.body()?.data else null
        } catch (_: Exception) { null }
    }

    fun endWebRtcCall(callId: Long) {
        com.hingoli.hub.ui.call.ConsumerRtdbLive.writeCallStatus(callId, "ended")
        viewModelScope.launch {
            try { apiService.endWebRtcCall(callId, mapOf("status" to "ended")) } catch (_: Exception) {}
        }
    }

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

    fun setOnlineCaptainsFromRtdb(items: List<LiveCaptainDto>) {
        _uiState.value = _uiState.value.copy(onlineCaptains = items)
    }

    fun loadOnlineCaptains() {
        viewModelScope.launch {
            try {
                val res = apiService.getOnlineCaptains()
                if (res.isSuccessful && res.body()?.success == true) {
                    _uiState.value = _uiState.value.copy(onlineCaptains = res.body()?.data ?: emptyList())
                }
            } catch (_: Exception) {
                // Silent fallback to road-snapped markers when offline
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
        passengerCount: Int? = null,
        estimatedAmount: Double = 0.0,
        notes: String = "",
        pickupLat: Double? = null,
        pickupLng: Double? = null,
        dropLat: Double? = null,
        dropLng: Double? = null,
        distanceKm: Double? = null,
        sendChatEnquiry: Boolean = true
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
                        passengerCount = passengerCount,
                        pickupLat = pickupLat,
                        pickupLng = pickupLng,
                        dropLat = dropLat,
                        dropLng = dropLng,
                        distanceKm = distanceKm,
                        estimatedAmount = estimatedAmount,
                        notes = notes
                    )
                )
                if (res.isSuccessful && res.body()?.success == true) {
                    val created = res.body()?.data
                    // Notify Partner App live chat inbox with customer's real name (skip when caller opens chat immediately)
                    if (sendChatEnquiry) {
                        runCatching {
                            val myId = tokenManager.getOrCreateEffectiveUserId()
                            val myName = tokenManager.getEffectiveUserName()
                            val summary = if (bookingType == "transport") {
                                "Ride Booked: $listingTitle • ₹${estimatedAmount.toInt()} ($pickupLocation → $dropLocation)"
                            } else {
                                "Book Now: $listingTitle • $selectedItems"
                            }
                            apiService.sendPartnerChatMessage(
                                mapOf(
                                    "sender_type" to "customer",
                                    "user_id" to myId,
                                    "listing_id" to listingId,
                                    "listing_title" to listingTitle,
                                    "customer_name" to myName,
                                    "message_text" to summary
                                )
                            )
                        }
                    }
                    val updated = if (created != null) listOf(created) + _uiState.value.bookings else _uiState.value.bookings
                    val msg = if (bookingType == "transport") {
                        res.body()?.message ?: "Searching for nearby driver..."
                    } else {
                        res.body()?.message ?: "Booking confirmed (Pay After Service)"
                    }
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        bookings = updated,
                        activeRideBooking = if (bookingType == "transport") created else _uiState.value.activeRideBooking,
                        statusMessage = if (bookingType == "transport") null else msg
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isSubmitting = false, statusMessage = "Failed to confirm booking")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isSubmitting = false, statusMessage = e.message)
            }
        }
    }

    fun pollActiveRideBooking(bookingId: Long) {
        viewModelScope.launch {
            runCatching {
                val res = apiService.getBookingDetail(bookingId)
                val fresh = res.body()?.data
                if (res.isSuccessful && res.body()?.success == true && fresh != null) {
                    _uiState.value = _uiState.value.copy(
                        activeRideBooking = fresh,
                        bookings = _uiState.value.bookings.map { if (it.bookingId == bookingId) fresh else it },
                        statusMessage = if (fresh.status in listOf("accepted", "in_progress", "completed", "cancelled", "rejected")) null else _uiState.value.statusMessage
                    )
                }
            }
        }
    }

    fun clearActiveRideBooking() {
        _uiState.value = _uiState.value.copy(activeRideBooking = null, statusMessage = null)
    }

    fun loadRideFareConfig() {
        viewModelScope.launch {
            runCatching {
                val res = apiService.getRideFareConfig()
                val cfg = res.body()?.data
                if (res.isSuccessful && res.body()?.success == true && cfg != null) {
                    _uiState.value = _uiState.value.copy(rideFareConfig = cfg)
                }
            }
        }
    }

    fun calculateDynamicFare(
        vehicleType: String,
        distanceKm: Double,
        pickupLat: Double?,
        pickupLng: Double?,
        dropLat: Double?,
        dropLng: Double?,
        fallback: Double,
        passengerCount: Int? = null
    ): Double {
        val cfg = _uiState.value.rideFareConfig ?: return fallback
        val vt = vehicleType.lowercase()
        val rule = cfg.rules.firstOrNull { it.vehicleType.lowercase() == vt }
        val defaultPax = rule?.defaultPassengers?.coerceAtLeast(1) ?: when (vt) { "bike" -> 1; "cab" -> 4; "tempo" -> 2; else -> 3 }
        val maxPax = rule?.maxPassengers?.coerceAtLeast(1) ?: when (vt) { "bike" -> 1; "cab" -> 4; "tempo" -> 2; else -> 3 }
        val ruleBasePax = rule?.basePassengers?.coerceAtLeast(1) ?: defaultPax
        val rulePaxDelta = rule?.perPassengerDelta ?: 0.0
        val effPax = (passengerCount ?: defaultPax).coerceIn(1, maxPax)
        // 1. Check stop-to-stop fixed fare override first (bidirectional!)
        if (pickupLat != null && pickupLng != null && dropLat != null && dropLng != null) {
            for (ov in cfg.stopFares) {
                if (ov.vehicleType.lowercase() != vt) continue
                val rad = ov.radiusKm.coerceAtLeast(0.2)
                val out1 = FloatArray(1)
                val out2 = FloatArray(1)
                android.location.Location.distanceBetween(pickupLat, pickupLng, ov.fromLat, ov.fromLng, out1)
                android.location.Location.distanceBetween(dropLat, dropLng, ov.toLat, ov.toLng, out2)
                val fwd = (out1[0] / 1000.0) <= rad && (out2[0] / 1000.0) <= rad
                android.location.Location.distanceBetween(pickupLat, pickupLng, ov.toLat, ov.toLng, out1)
                android.location.Location.distanceBetween(dropLat, dropLng, ov.fromLat, ov.fromLng, out2)
                val rev = (out1[0] / 1000.0) <= rad && (out2[0] / 1000.0) <= rad
                if (fwd || rev) {
                    val delta = if (ov.perPassengerDelta != 0.0) ov.perPassengerDelta else rulePaxDelta
                    val adj = ov.fixedFare + ((effPax - ov.basePassengers.coerceAtLeast(1)) * delta)
                    return kotlin.math.round(adj.coerceAtLeast(1.0))
                }
            }
        }
        // 2. Fallback to dynamic DB distance rule (base + per-km + per-passenger adjustment)
        if (rule == null) return fallback
        val extraKm = (distanceKm - rule.baseDistanceKm).coerceAtLeast(0.0)
        var fare = rule.baseFare + (extraKm * rule.perKmRate) + ((effPax - ruleBasePax) * rulePaxDelta)
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        if (rule.nightMultiplier > 1.0 && (hour >= 23 || hour < 5)) {
            fare *= rule.nightMultiplier
        }
        val floor = if (rulePaxDelta < 0.0 && effPax < ruleBasePax) 10.0 else rule.minFare
        return kotlin.math.round(fare.coerceAtLeast(floor))
    }

    fun cancelActiveRideBooking(bookingId: Long, reason: String = "Cancelled by customer") {
        viewModelScope.launch {
            runCatching { apiService.cancelBooking(bookingId, mapOf("reason" to reason)) }
            _uiState.value = _uiState.value.copy(
                activeRideBooking = null,
                statusMessage = "Trip cancelled"
            )
        }
    }

    fun rateActiveRideBooking(
        bookingId: Long,
        rating: Int,
        tags: List<String>,
        tipAmount: Double,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                apiService.rateRideBooking(
                    bookingId,
                    mapOf("rating" to rating, "tags" to tags, "tip_amount" to tipAmount)
                )
            }
            _uiState.value = _uiState.value.copy(statusMessage = "Thanks for rating!")
            onDone()
        }
    }

    fun shareActiveRideBooking(bookingId: Long, onShareUrl: (String) -> Unit) {
        viewModelScope.launch {
            val url = runCatching {
                apiService.shareRideBooking(bookingId).body()?.data?.get("share_url").orEmpty()
            }.getOrDefault("")
            if (url.isNotBlank()) onShareUrl(url)
        }
    }

    fun boostActiveRideTip(bookingId: Long, addTip: Double) {
        viewModelScope.launch {
            val res = runCatching {
                apiService.boostRideTip(bookingId, mapOf("tip_amount" to addTip))
            }.getOrNull()
            if (res?.isSuccessful == true) {
                val cur = _uiState.value.activeRideBooking
                if (cur != null && cur.bookingId == bookingId) {
                    _uiState.value = _uiState.value.copy(
                        activeRideBooking = cur.copy(
                            status = "pending",
                            tipAmount = cur.tipAmount + addTip
                        ),
                        statusMessage = "Tip added — re-notifying nearby captains!"
                    )
                }
            }
        }
    }

    fun validateRideCoupon(
        code: String,
        fare: Double,
        onResult: (ok: Boolean, discount: Double, message: String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                val res = apiService.validateRideCoupon(mapOf("code" to code.trim().uppercase(), "fare" to fare))
                val body = res.body()
                if (res.isSuccessful && body?.success == true && body.data != null) {
                    val disc = (body.data["discount_inr"] as? Number)?.toDouble() ?: 0.0
                    onResult(true, disc, body.message ?: "Coupon applied!")
                } else {
                    onResult(false, 0.0, body?.message ?: "Invalid coupon")
                }
            }.onFailure {
                onResult(false, 0.0, "Could not validate coupon")
            }
        }
    }

    fun logZeroDriverDemand(
        vehicleType: String,
        pickupLat: Double,
        pickupLng: Double,
        pickupLabel: String,
        onlineCount: Int
    ) {
        viewModelScope.launch {
            runCatching {
                apiService.logRideDemand(
                    mapOf(
                        "vehicle_type" to vehicleType.lowercase(),
                        "pickup_lat" to pickupLat,
                        "pickup_lng" to pickupLng,
                        "pickup_label" to pickupLabel,
                        "online_captains_count" to onlineCount
                    )
                )
            }
        }
    }

    fun loadCustomerChatThreads() {
        viewModelScope.launch {
            runCatching {
                val uid = tokenManager.getOrCreateEffectiveUserId()
                val res = apiService.getCustomerChatThreads(role = "customer", userId = uid)
                if (res.isSuccessful && res.body()?.success == true) {
                    _uiState.value = _uiState.value.copy(customerChatThreads = res.body()?.data ?: emptyList())
                }
            }
        }
    }

    fun openCustomerChatThread(thread: CustomerRtcThreadDto) {
        com.hingoli.hub.service.ConsumerChatBus.activeThreadId = thread.threadId
        com.hingoli.hub.service.ChatMessagingService.setActiveConversation("rtc_${thread.threadId}")
        _uiState.value = _uiState.value.copy(
            activeCustomerThread = thread,
            activeCustomerMessages = emptyList(),
            customerChatThreads = _uiState.value.customerChatThreads.map {
                if (it.threadId == thread.threadId) it.copy(unreadUser = 0) else it
            }
        )
        refreshCustomerChatMessages()
    }

    fun closeCustomerChatThread() {
        val prevId = _uiState.value.activeCustomerThread?.threadId ?: 0L
        if (prevId > 0L && com.hingoli.hub.service.ConsumerChatBus.activeThreadId == prevId) {
            com.hingoli.hub.service.ConsumerChatBus.activeThreadId = 0L
        }
        if (prevId > 0L && com.hingoli.hub.service.ChatMessagingService.activeConversationId == "rtc_$prevId") {
            com.hingoli.hub.service.ChatMessagingService.setActiveConversation(null)
        }
        _uiState.value = _uiState.value.copy(activeCustomerThread = null, activeCustomerMessages = emptyList())
        loadCustomerChatThreads()
    }

    override fun onCleared() {
        super.onCleared()
        val prevId = _uiState.value.activeCustomerThread?.threadId ?: 0L
        if (prevId > 0L && com.hingoli.hub.service.ConsumerChatBus.activeThreadId == prevId) {
            com.hingoli.hub.service.ConsumerChatBus.activeThreadId = 0L
        }
    }

    fun appendCustomerChatMessageFromRtdb(msg: CustomerRtcMessageDto) {
        val active = _uiState.value.activeCustomerThread ?: return
        if (msg.threadId != active.threadId) return
        val cur = _uiState.value.activeCustomerMessages
        if (cur.none { it.messageId == msg.messageId }) {
            _uiState.value = _uiState.value.copy(activeCustomerMessages = cur + msg)
        }
    }

    fun refreshCustomerChatMessages() {
        val t = _uiState.value.activeCustomerThread ?: return
        viewModelScope.launch {
            runCatching {
                val res = apiService.getCustomerChatMessages(threadId = t.threadId, role = "customer", afterId = 0)
                if (res.isSuccessful && res.body()?.success == true) {
                    _uiState.value = _uiState.value.copy(activeCustomerMessages = res.body()?.data ?: emptyList())
                }
            }
        }
    }

    fun sendCustomerChatReply(text: String) {
        val t = _uiState.value.activeCustomerThread ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                val uid = tokenManager.getOrCreateEffectiveUserId()
                val name = tokenManager.getEffectiveUserName()
                apiService.sendPartnerChatMessage(
                    mapOf(
                        "sender_type" to "customer",
                        "thread_id" to t.threadId,
                        "user_id" to uid,
                        "customer_name" to name,
                        "message_text" to clean
                    )
                )
                refreshCustomerChatMessages()
                loadCustomerChatThreads()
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

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    fun loadServiceExperts() {
        if (_uiState.value.featuredServiceExperts.isNotEmpty()) return
        viewModelScope.launch {
            try {
                val res = apiService.getListings(listingType = "services", perPage = 100)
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
                // Load only first 25 products initially for instant load & low-internet friendliness
                val p1 = apiService.getShopProducts(search = search, page = 1, perPage = 25)
                val body1 = p1.body()?.data
                val combined = (body1?.products ?: emptyList()).toMutableList()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    marketNewProducts = combined.distinctBy { it.productId }
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun loadTravelCatalog() {
        viewModelScope.launch {
            try {
                val carsRes = apiService.getListings(
                    listingType = "business",
                    categoryId = 150093,
                    subcategoryId = 150149,
                    city = "Hingoli",
                    perPage = 20
                )
                val temposRes = apiService.getListings(
                    listingType = "services",
                    categoryId = 120007,
                    subcategoryId = 120062,
                    city = "Hingoli",
                    perPage = 20
                )
                val carListings = (carsRes.body()?.data ?: emptyList())
                    .filter {
                        it.subcategoryId == 150149 ||
                            it.listingId in 2150721L..2150723L ||
                            it.listingId in 2150727L..2150730L
                    }
                val tempoListings = (temposRes.body()?.data ?: emptyList())
                    .filter { it.subcategoryId == 120062 || it.listingId in 2150724L..2150726L }

                val liveCars = hydrateTravelAgencies(carListings, isTempo = false)
                val liveTempos = hydrateTravelAgencies(tempoListings, isTempo = true)

                _uiState.value = _uiState.value.copy(
                    travelAgencies = if (liveCars.isNotEmpty()) liveCars else _uiState.value.travelAgencies,
                    tempoAgencies = if (liveTempos.isNotEmpty()) liveTempos else _uiState.value.tempoAgencies
                )
            } catch (_: Exception) {
            }
        }
    }

    private suspend fun hydrateTravelAgencies(
        listings: List<Listing>,
        isTempo: Boolean
    ): List<TravelAgencyCatalog> = coroutineScope {
        val baseList = if (isTempo) HINGOLI_TEMPO_AGENCIES else HINGOLI_TRAVEL_AGENCIES
        listings.map { listing ->
            async {
                val fallback = baseList.firstOrNull {
                    it.listingId == listing.listingId || it.nameEn.equals(listing.title, ignoreCase = true)
                }
                val plItems = runCatching {
                    apiService.getListingPriceList(listing.listingId).body()?.data ?: emptyList()
                }.getOrDefault(emptyList())
                val apiReviews = runCatching {
                    apiService.getListingReviews(listing.listingId).body()?.data ?: emptyList()
                }.getOrDefault(emptyList())

                val vehicles = if (plItems.isNotEmpty()) {
                    plItems.mapIndexed { idx, item ->
                        val desc = item.itemDescription.orEmpty()
                        val parts = desc.split("•").map { it.trim() }.filter { it.isNotBlank() }
                        val seatsLabel = parts.firstOrNull() ?: if (isTempo) "Tempo" else "Seater"
                        val flatMatch = Regex("₹\\d+\\+?").find(desc)?.value
                        val nonAcMatch = Regex("Non-AC\\s*₹(\\d+)/km").find(desc)?.groupValues?.getOrNull(1)?.toIntOrNull()
                        val acRate = item.price.toInt().coerceAtLeast(1)
                        val fallbackVeh = fallback?.vehicles?.firstOrNull {
                            it.name.equals(item.itemName, ignoreCase = true)
                        }
                        TravelVehicleRate(
                            number = idx + 1,
                            name = item.itemName,
                            seatsLabel = seatsLabel,
                            nonAcRatePerKm = nonAcMatch ?: item.discountedPrice?.toInt() ?: fallbackVeh?.nonAcRatePerKm,
                            acRatePerKm = acRate,
                            minKmPerDay = if (isTempo) 100 else 300,
                            isPremiumChoice = item.isPopular,
                            imageRes = 0,
                            flatPriceLabel = if (isTempo) (flatMatch ?: fallbackVeh?.flatPriceLabel ?: "₹${acRate * 15}+") else null,
                            imageUrl = item.imageUrl ?: fallbackVeh?.imageUrl ?: inferVehicleImageUrl(item.itemName, isTempo)
                        )
                    }
                } else {
                    fallback?.vehicles ?: emptyList()
                }

                val reviews = if (apiReviews.isNotEmpty()) {
                    apiReviews.map { r ->
                        TravelAgencyReview(
                            id = r.reviewId.toString(),
                            author = r.reviewer?.username ?: "Hingoli Customer",
                            rating = r.rating,
                            comment = r.content.orEmpty(),
                            dateLabel = r.createdAt?.take(10) ?: ""
                        )
                    }
                } else {
                    fallback?.initialReviews ?: emptyList()
                }

                TravelAgencyCatalog(
                    id = fallback?.id ?: "ag_${listing.listingId}",
                    ownerUserId = listing.user?.userId ?: fallback?.ownerUserId ?: 1L,
                    listingId = listing.listingId,
                    nameEn = listing.title,
                    nameMr = fallback?.nameMr ?: listing.title,
                    sinceLabel = fallback?.sinceLabel ?: "Verified Partner • Hingoli",
                    addressMr = fallback?.addressMr ?: (listing.location ?: "हिंगोली"),
                    addressEn = listing.location ?: fallback?.addressEn ?: "Hingoli",
                    rating = if (listing.avgRating > 0.0) listing.avgRating else (fallback?.rating ?: 4.8),
                    reviewCount = if (listing.reviewCount > 0) listing.reviewCount else (fallback?.reviewCount ?: 20),
                    isTempoAgency = isTempo,
                    bannerRes = fallback?.bannerRes ?: 0,
                    popularRoutesMr = fallback?.popularRoutesMr ?: listOf(listing.description ?: "हिंगोली शहर व बाहेरगाव"),
                    popularRoutesEn = fallback?.popularRoutesEn ?: listOf(listing.description ?: "Hingoli Local & Outstation"),
                    vehicles = vehicles,
                    initialReviews = reviews,
                    bannerUrl = listing.mainImageUrl ?: fallback?.bannerUrl,
                    galleryUrls = fallback?.galleryUrls ?: emptyList()
                )
            }
        }.awaitAll()
            .filter { it.vehicles.isNotEmpty() }
            .sortedBy { ag -> baseList.indexOfFirst { it.listingId == ag.listingId }.let { if (it >= 0) it else 999 } }
    }

    private fun inferVehicleImageUrl(name: String, isTempo: Boolean): String {
        val base = "https://hingoliconnect.in/uploads/r2_webp/assets/travel/"
        val n = name.lowercase()
        return when {
            isTempo && (n.contains("ace") || n.contains("हत्ती")) -> "${base}tempo_ace.webp"
            isTempo && n.contains("bolero") || n.contains("pik") -> "${base}tempo_pickup.webp"
            isTempo && n.contains("eicher") || n.contains("आयशर") -> "${base}tempo_eicher.webp"
            isTempo -> "${base}tempo_cargo_auto.webp"
            n.contains("ertiga") -> "${base}car_ertiga.webp"
            n.contains("carens") -> "${base}car_carens.webp"
            n.contains("scorpio") -> "${base}car_scorpio.webp"
            n.contains("cruiser") -> "${base}car_cruiser.webp"
            n.contains("traveller") -> "${base}car_traveller.webp"
            n.contains("urbania") -> "${base}car_urbania.webp"
            n.contains("creta") -> "${base}car_creta.webp"
            else -> "${base}car_dzire.webp"
        }
    }
}
