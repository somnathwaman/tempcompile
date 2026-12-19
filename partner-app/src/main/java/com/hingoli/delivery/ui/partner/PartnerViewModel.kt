package com.hingoli.delivery.ui.partner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.delivery.data.model.*
import com.hingoli.delivery.data.repository.PartnerRepository
import com.hingoli.delivery.data.repository.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PartnerUiState(
    val isCheckingAuth: Boolean = true,
    val isLoggedIn: Boolean = false,
    val isMarathi: Boolean = true,
    val isLoading: Boolean = false,
    val phone: String = "",
    val password: String = "",
    val otp: String = "",
    val regName: String = "",
    val regBusinessName: String = "",
    val selectedRole: PartnerRole = PartnerRole.SERVICE,
    val isOtpSent: Boolean = false,
    val isNewPartner: Boolean = false,
    val showUnregisteredWarning: Boolean = false,
    val profile: PartnerProfile? = null,
    val dashboard: PartnerDashboardData? = null,
    val requests: List<PartnerRequestItem> = emptyList(),
    val orders: List<PartnerOrderItem> = emptyList(),
    val products: List<PartnerProductItem> = emptyList(),
    val fleet: List<PartnerFleetVehicle> = emptyList(),
    val rateCard: List<PartnerRateItem> = emptyList(),
    val earnings: PartnerEarningsData? = null,
    val inbox: PartnerInboxData? = null,
    val listings: List<PartnerListingItem> = emptyList(),
    val jobs: List<PartnerJobItem> = emptyList(),
    val reviews: List<PartnerReviewItem> = emptyList(),
    val error: String? = null,
    val message: String? = null
)

@HiltViewModel
class PartnerViewModel @Inject constructor(
    private val repo: PartnerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PartnerUiState())
    val uiState: StateFlow<PartnerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loggedIn = repo.isLoggedIn()
            val lang = repo.getSavedLanguage()
            val savedRole = PartnerRole.fromCode(repo.getSavedRole())
            _uiState.update {
                it.copy(
                    isCheckingAuth = false,
                    isLoggedIn = loggedIn,
                    isMarathi = lang == "mr",
                    selectedRole = savedRole
                )
            }
            if (loggedIn) {
                refreshAll()
            }
        }
    }

    fun toggleLanguage() {
        val next = !_uiState.value.isMarathi
        _uiState.update { it.copy(isMarathi = next) }
        viewModelScope.launch { repo.saveLanguage(if (next) "mr" else "en") }
    }

    fun updatePhone(v: String) {
        if (v.length <= 10 && v.all { it.isDigit() }) _uiState.update { it.copy(phone = v, error = null, showUnregisteredWarning = false) }
    }

    fun updatePassword(v: String) {
        _uiState.update { it.copy(password = v, error = null, showUnregisteredWarning = false) }
    }

    fun loginWithPassword() {
        val s = _uiState.value
        val phone = s.phone.trim()
        val password = s.password
        if (phone.length != 10) {
            _uiState.update {
                it.copy(
                    error = if (it.isMarathi) "कृपया वैध 10 अंकी मोबाईल नंबर टाका" else "Enter a valid 10-digit mobile number"
                )
            }
            return
        }
        if (password.isBlank()) {
            _uiState.update {
                it.copy(
                    error = if (it.isMarathi) "कृपया पासवर्ड टाका" else "Please enter your password"
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, showUnregisteredWarning = false) }
            when (val r = repo.loginWithPassword(phone, password)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoggedIn = true,
                            password = "",
                            profile = r.data.partner,
                            selectedRole = r.data.partner.roleEnum,
                            showUnregisteredWarning = false,
                            message = if (it.isMarathi) "हिंगोली कनेक्ट पार्टनरमध्ये स्वागत आहे!" else "Welcome to Hingoli Connect Partner!"
                        )
                    }
                    refreshAll()
                }
                is Result.Error -> {
                    val notRegistered = r.message.contains("not registered", ignoreCase = true)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            showUnregisteredWarning = notRegistered,
                            error = if (notRegistered && it.isMarathi) {
                                "तुमची नोंदणी झालेली नाही. कृपया हिंगोली कनेक्ट टीमशी संपर्क साधा."
                            } else {
                                r.message
                            }
                        )
                    }
                }
            }
        }
    }

    fun updateOtp(v: String) {
        if (v.length <= 6 && v.all { it.isDigit() }) {
            _uiState.update { state ->
                val warn = state.isNewPartner && v.isNotEmpty()
                state.copy(
                    otp = v,
                    error = null,
                    showUnregisteredWarning = warn
                )
            }
        }
    }

    fun updateRegName(v: String) = _uiState.update { it.copy(regName = v) }
    fun updateRegBusinessName(v: String) = _uiState.update { it.copy(regBusinessName = v) }
    fun selectRole(role: PartnerRole) = _uiState.update { it.copy(selectedRole = role) }
    fun resetOtp() = _uiState.update { it.copy(isOtpSent = false, otp = "", isNewPartner = false, showUnregisteredWarning = false, error = null) }
    fun clearToast() = _uiState.update { it.copy(error = null, message = null) }

    fun sendOtp() {
        val phone = _uiState.value.phone
        if (phone.length != 10) {
            _uiState.update { it.copy(error = "Enter a valid 10-digit mobile number") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, showUnregisteredWarning = false) }
            when (val r = repo.sendOtp(phone)) {
                is Result.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isOtpSent = true,
                        isNewPartner = r.data.isNewPartner,
                        showUnregisteredWarning = false,
                        selectedRole = r.data.existingRole?.let { code -> PartnerRole.fromCode(code) } ?: it.selectedRole,
                        message = "OTP sent to +91 $phone"
                    )
                }
                is Result.Error -> _uiState.update { it.copy(isLoading = false, error = r.message) }
            }
        }
    }

    fun verifyOtp() {
        val s = _uiState.value
        if (s.otp.length != 6) {
            _uiState.update { it.copy(error = "Enter 6-digit OTP") }
            return
        }
        if (s.isNewPartner) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    showUnregisteredWarning = true,
                    error = if (it.isMarathi) {
                        "तुमची नोंदणी झालेली नाही. कृपया हिंगोली कनेक्ट टीमशी संपर्क साधा."
                    } else {
                        "You are not registered. Please contact Hingoli Connect team."
                    }
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, showUnregisteredWarning = false) }
            when (val r = repo.verifyOtp(s.phone, s.otp, s.regName, s.selectedRole, s.regBusinessName)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoggedIn = true,
                            profile = r.data.partner,
                            selectedRole = r.data.partner.roleEnum,
                            showUnregisteredWarning = false,
                            message = "Welcome to Hingoli Connect Partner!"
                        )
                    }
                    refreshAll()
                }
                is Result.Error -> {
                    val notRegistered = r.message.contains("not registered", ignoreCase = true)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            showUnregisteredWarning = notRegistered,
                            error = if (notRegistered && it.isMarathi) {
                                "तुमची नोंदणी झालेली नाही. कृपया हिंगोली कनेक्ट टीमशी संपर्क साधा."
                            } else {
                                r.message
                            }
                        )
                    }
                }
            }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val d = repo.getDashboard()) {
                is Result.Success -> _uiState.update {
                    it.copy(
                        dashboard = d.data,
                        profile = d.data.profile,
                        selectedRole = d.data.profile.roleEnum
                    )
                }
                is Result.Error -> _uiState.update { it.copy(error = d.message) }
            }
            launch {
                when (val r = repo.getRequests()) {
                    is Result.Success -> _uiState.update { it.copy(requests = r.data) }
                    is Result.Error -> Unit
                }
            }
            launch {
                when (val o = repo.getOrders()) {
                    is Result.Success -> _uiState.update { it.copy(orders = o.data) }
                    is Result.Error -> Unit
                }
            }
            launch {
                when (val p = repo.getProducts()) {
                    is Result.Success -> _uiState.update { it.copy(products = p.data) }
                    is Result.Error -> Unit
                }
            }
            launch {
                when (val f = repo.getFleet()) {
                    is Result.Success -> _uiState.update { it.copy(fleet = f.data) }
                    is Result.Error -> Unit
                }
            }
            launch {
                when (val rc = repo.getRateCard()) {
                    is Result.Success -> _uiState.update { it.copy(rateCard = rc.data) }
                    is Result.Error -> Unit
                }
            }
            launch {
                when (val e = repo.getEarnings()) {
                    is Result.Success -> _uiState.update { it.copy(earnings = e.data) }
                    is Result.Error -> Unit
                }
            }
            launch {
                when (val ib = repo.getInbox()) {
                    is Result.Success -> _uiState.update { it.copy(inbox = ib.data) }
                    is Result.Error -> Unit
                }
            }
            launch {
                when (val ls = repo.getListings()) {
                    is Result.Success -> _uiState.update { it.copy(listings = ls.data) }
                    is Result.Error -> Unit
                }
            }
            launch {
                when (val jb = repo.getJobs()) {
                    is Result.Success -> _uiState.update { it.copy(jobs = jb.data) }
                    is Result.Error -> Unit
                }
            }
            launch {
                when (val rv = repo.getReviews()) {
                    is Result.Success -> _uiState.update { it.copy(reviews = rv.data) }
                    is Result.Error -> Unit
                }
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun toggleDuty(online: Boolean) {
        viewModelScope.launch {
            when (val r = repo.updateDuty(online)) {
                is Result.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            profile = s.profile?.copy(isOnline = r.data),
                            message = if (r.data) "Duty ONLINE — visible to Hingoli customers" else "Duty OFFLINE"
                        )
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun updateRequestStatus(bookingId: Long, status: String) {
        viewModelScope.launch {
            when (val r = repo.updateRequestStatus(bookingId, status)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = "Updated to ${status.replace('_', ' ')}") }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun updateOrderStatus(orderId: Long, status: String) {
        viewModelScope.launch {
            when (val r = repo.updateOrderStatus(orderId, status)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun toggleProductStock(productId: Long, inStock: Boolean) {
        viewModelScope.launch {
            when (val r = repo.toggleProductStock(productId, inStock)) {
                is Result.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            products = s.products.map { if (it.productId == productId) it.copy(isActive = r.data) else it },
                            message = if (r.data) "Marked In Stock" else "Marked Out of Stock"
                        )
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun addProduct(name: String, price: Double, discounted: Double?, stockQty: Int) {
        viewModelScope.launch {
            when (val r = repo.addProduct(name, price, discounted, stockQty)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun toggleFleetAvailability(vehicleId: Long, available: Boolean) {
        viewModelScope.launch {
            when (val r = repo.updateFleetVehicle(vehicleId, isAvailable = available)) {
                is Result.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            fleet = s.fleet.map { if (it.vehicleId == vehicleId) it.copy(isAvailable = available) else it },
                            message = if (available) "Vehicle active" else "Vehicle paused"
                        )
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun updateFleetRate(vehicleId: Long, acRate: Int, nonAcRate: Int?) {
        viewModelScope.launch {
            when (val r = repo.updateFleetVehicle(vehicleId, acRate = acRate, nonAcRate = nonAcRate)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = "Rate updated") }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun addFleetVehicle(name: String, seats: String, isTempo: Boolean, acRate: Int) {
        viewModelScope.launch {
            when (val r = repo.addFleetVehicle(name, seats, isTempo, acRate)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun addRateItem(name: String, price: Double) {
        viewModelScope.launch {
            when (val r = repo.addRateItem(name, price)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun deleteRateItem(id: Long) {
        viewModelScope.launch {
            when (val r = repo.deleteRateItem(id)) {
                is Result.Success -> {
                    _uiState.update { s -> s.copy(rateCard = s.rateCard.filterNot { it.id == id }, message = r.data) }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun saveProfile(
        name: String,
        role: PartnerRole,
        businessName: String,
        address: String,
        vehicleType: String,
        vehicleNumber: String,
        upiId: String
    ) {
        viewModelScope.launch {
            when (val r = repo.updateProfile(name, role, businessName, address, vehicleType, vehicleNumber, upiId)) {
                is Result.Success -> {
                    _uiState.update { it.copy(profile = r.data, selectedRole = role, message = "Partner profile saved") }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun submitKyc(docRef: String) {
        viewModelScope.launch {
            when (val r = repo.submitKyc(docRef)) {
                is Result.Success -> {
                    _uiState.update { s -> s.copy(profile = s.profile?.copy(kycStatus = "pending", kycDocRef = docRef), message = r.data) }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun createListing(title: String, type: String, description: String, location: String, phone: String) {
        viewModelScope.launch {
            when (val r = repo.createListing(title, type, description, location, phone)) {
                is Result.Success -> { _uiState.update { it.copy(message = r.data) }; refreshAll() }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun toggleListingStatus(listingId: Long, active: Boolean) {
        viewModelScope.launch {
            when (val r = repo.toggleListingStatus(listingId, active)) {
                is Result.Success -> _uiState.update { s ->
                    s.copy(
                        listings = s.listings.map { if (it.listingId == listingId) it.copy(status = if (active) "active" else "paused") else it },
                        message = if (active) "Listing Live on Hingoli Connect" else "Listing Paused"
                    )
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun postJob(title: String, location: String, salMin: Double, salMax: Double, vacancies: Int) {
        viewModelScope.launch {
            when (val r = repo.postJob(title, location, salMin, salMax, vacancies)) {
                is Result.Success -> { _uiState.update { it.copy(message = r.data) }; refreshAll() }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun closeJob(listingId: Long) {
        viewModelScope.launch {
            when (val r = repo.closeJob(listingId)) {
                is Result.Success -> { _uiState.update { it.copy(message = r.data) }; refreshAll() }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun replyReview(reviewId: Long, reply: String) {
        viewModelScope.launch {
            when (val r = repo.replyReview(reviewId, reply)) {
                is Result.Success -> { _uiState.update { it.copy(message = r.data) }; refreshAll() }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            _uiState.update { PartnerUiState(isCheckingAuth = false, isMarathi = it.isMarathi) }
        }
    }
}
