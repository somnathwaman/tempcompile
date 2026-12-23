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

enum class PartnerAuthMode {
    JOIN_AS,
    REGISTER,
    LOGIN,
    KYC_PENDING
}

data class PartnerUiState(
    val isCheckingAuth: Boolean = true,
    val isLoggedIn: Boolean = false,
    val isMarathi: Boolean = true,
    val isLoading: Boolean = false,
    val authMode: PartnerAuthMode = PartnerAuthMode.JOIN_AS,
    val joinRole: PartnerRole = PartnerRole.AUTO_RIDER,
    val regSubmittedInfo: PartnerRegisterResponse? = null,
    val phone: String = "",
    val password: String = "",
    val otp: String = "",
    val regName: String = "",
    val regBusinessName: String = "",
    val selectedRole: PartnerRole = PartnerRole.SERVICE_PROVIDER,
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
    val wallet: PartnerWalletData? = null,
    val inbox: PartnerInboxData? = null,
    val listings: List<PartnerListingItem> = emptyList(),
    val jobs: List<PartnerJobItem> = emptyList(),
    val reviews: List<PartnerReviewItem> = emptyList(),
    val realEstateListings: List<PartnerRealEstateItem> = emptyList(),
    val oldProducts: List<PartnerSellOldItem> = emptyList(),
    val oldCategories: List<PartnerOldCategoryDto> = emptyList(),
    val config: PartnerConfigData = PartnerConfigData(),
    val activeRides: List<PartnerRequestItem> = emptyList(),
    val nearbyRides: List<PartnerRequestItem> = emptyList(),
    val pendingRideOffer: PartnerRequestItem? = null,
    val completedRideBanner: PartnerRequestItem? = null,
    val customerCancelledAlert: String? = null,
    val todayRides: PartnerTodayRidesData = PartnerTodayRidesData(),
    val rideHistory: PartnerTodayRidesData = PartnerTodayRidesData(),
    val activeDeliveries: List<PartnerDeliveryOrder> = emptyList(),
    val nearbyDeliveries: List<PartnerDeliveryOrder> = emptyList(),
    val pendingDeliveryOffer: PartnerDeliveryOrder? = null,
    val deliveryHistory: List<PartnerDeliveryOrder> = emptyList(),
    val availablePrintOrders: List<PartnerPrintOrder> = emptyList(),
    val myPrintOrders: List<PartnerPrintOrder> = emptyList(),
    val pendingEdits: List<PartnerPendingEditItem> = emptyList(),
    val chatThreads: List<RtcChatThread> = emptyList(),
    val activeChatThread: RtcChatThread? = null,
    val activeChatMessages: List<RtcChatMessage> = emptyList(),
    val incomingCall: WebRtcCallInfo? = null,
    val activeCall: WebRtcCallInfo? = null,
    val callStatusText: String = "",
    val isCallMuted: Boolean = false,
    val isCallSpeaker: Boolean = false,
    val lastLat: Double? = null,
    val lastLng: Double? = null,
    val lastBearing: Float? = null,
    val lastSpeedMps: Float? = null,
    val isGpsSharing: Boolean = false,
    val pinError: String? = null,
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
            val authDraft = if (!loggedIn) repo.loadAuthDraftNav() else null
            val restoredMode = when (authDraft?.first) {
                "REGISTER" -> PartnerAuthMode.REGISTER
                "LOGIN" -> PartnerAuthMode.LOGIN
                else -> PartnerAuthMode.JOIN_AS
            }
            val restoredJoinRole = authDraft?.second?.let { PartnerRole.fromCode(it) } ?: PartnerRole.AUTO_RIDER
            _uiState.update {
                it.copy(
                    isCheckingAuth = false,
                    isLoggedIn = loggedIn,
                    isMarathi = true,
                    selectedRole = savedRole,
                    authMode = restoredMode,
                    joinRole = restoredJoinRole
                )
            }
            if (loggedIn) {
                // Instant stale-while-revalidate: hydrate cached Partner snapshot immediately!
                runCatching {
                    repo.loadCachedSnapshot()?.let { snap ->
                        _uiState.update { s ->
                            s.copy(
                                dashboard = snap.dashboard ?: s.dashboard,
                                profile = snap.dashboard?.profile ?: s.profile,
                                selectedRole = snap.dashboard?.profile?.roleEnum ?: s.selectedRole,
                                earnings = snap.earnings ?: s.earnings,
                                listings = snap.listings.orEmpty().ifEmpty { s.listings },
                                products = snap.products.orEmpty().ifEmpty { s.products },
                                fleet = snap.fleet.orEmpty().ifEmpty { s.fleet },
                                rateCard = snap.rateCard.orEmpty().ifEmpty { s.rateCard },
                                realEstateListings = snap.realEstateListings.orEmpty().ifEmpty { s.realEstateListings },
                                oldProducts = snap.oldProducts.orEmpty().ifEmpty { s.oldProducts },
                                oldCategories = snap.oldCategories.orEmpty().ifEmpty { s.oldCategories }
                            )
                        }
                    }
                }
                refreshAll()
            }
        }
    }

    fun toggleLanguage() {
        // Locked to Marathi across whole Partner app (natural English terms like Ride/UPI/KYC preserved).
        _uiState.update { it.copy(isMarathi = true) }
    }

    fun loadWallet() {
        viewModelScope.launch {
            when (val r = repo.getWallet()) {
                is Result.Success -> _uiState.update {
                    it.copy(wallet = r.data, profile = it.profile?.copy(walletBalance = r.data.balance, upiId = r.data.upiId.ifBlank { it.profile.upiId }))
                }
                is Result.Error -> Unit
            }
        }
    }

    fun requestWithdrawal(amount: Double, upiId: String, bankDetails: String) {
        viewModelScope.launch {
            when (val r = repo.requestWithdrawal(amount, upiId.trim(), bankDetails.trim())) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    loadWallet()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun saveUpiOnly(upiId: String) {
        val clean = upiId.trim()
        if (!Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z]{2,32}$").matches(clean)) {
            _uiState.update { it.copy(error = "कृपया वैध UPI ID टाका (उदा. mobile@ybl).") }
            return
        }
        viewModelScope.launch {
            when (val r = repo.updateUpiOnly(clean)) {
                is Result.Success -> {
                    _uiState.update { it.copy(profile = r.data, message = "UPI ID यशस्वीरित्या सेव्ह केला!") }
                    loadWallet()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun updatePhone(v: String) {
        if (v.length <= 10 && v.all { it.isDigit() }) _uiState.update { it.copy(phone = v, error = null, showUnregisteredWarning = false) }
    }

    fun updatePassword(v: String) {
        _uiState.update { it.copy(password = v, error = null, showUnregisteredWarning = false) }
    }

    fun setAuthMode(mode: PartnerAuthMode) {
        if (mode == PartnerAuthMode.REGISTER || mode == PartnerAuthMode.LOGIN) {
            repo.saveAuthDraftNav(mode.name, _uiState.value.joinRole.code)
        } else {
            repo.clearAuthDraftNav()
        }
        _uiState.update { it.copy(authMode = mode, error = null, showUnregisteredWarning = false) }
    }

    fun selectJoinRole(role: PartnerRole) {
        if (_uiState.value.authMode == PartnerAuthMode.REGISTER) {
            repo.saveAuthDraftNav(PartnerAuthMode.REGISTER.name, role.code)
        }
        _uiState.update { it.copy(joinRole = role, selectedRole = role, error = null) }
    }

    fun loginAsReviewer(roleCode: String? = null) {
        if (_uiState.value.isLoading || _uiState.value.isLoggedIn) return
        val targetRole = roleCode ?: _uiState.value.joinRole.code
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, showUnregisteredWarning = false) }
            when (val r = repo.loginAsReviewer(targetRole)) {
                is Result.Success -> {
                    repo.clearAuthDraftNav()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoggedIn = true,
                            profile = r.data.partner,
                            selectedRole = r.data.partner.roleEnum,
                            message = if (it.isMarathi) "डेमो रिव्ह्यूअर लॉगिन यशस्वी!" else "Reviewer demo login successful!"
                        )
                    }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(isLoading = false, error = r.message) }
            }
        }
    }

    fun registerPartner(request: PartnerRegisterRequest) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, showUnregisteredWarning = false) }
            when (val r = repo.registerPartner(request)) {
                is Result.Success -> {
                    repo.clearKycDraft(request.role)
                    repo.clearAuthDraftNav()
                    val data = r.data
                    if (data.autoLogin && data.partner != null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isLoggedIn = true,
                                profile = data.partner,
                                selectedRole = data.partner.roleEnum,
                                phone = request.phone,
                                message = "खाते तयार झाले! तुम्ही आता लगेच सुरू करू शकता."
                            )
                        }
                        refreshAll()
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                regSubmittedInfo = data,
                                authMode = PartnerAuthMode.KYC_PENDING,
                                phone = request.phone,
                                message = if (it.isMarathi) {
                                    "आम्ही तुमच्या माहितीची पडताळणी करत आहोत. लवकरच कॉल येईल!"
                                } else {
                                    "We are verifying your details. You will get a call shortly!"
                                }
                            )
                        }
                    }
                }
                is Result.Error -> _uiState.update { it.copy(isLoading = false, error = r.message) }
            }
        }
    }

    fun changePin(currentPin: String, newPin: String, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            when (val r = repo.changePin(currentPin, newPin)) {
                is Result.Success -> onDone(true, if (_uiState.value.isMarathi) "लॉगिन PIN यशस्वीरित्या बदलला!" else r.data)
                is Result.Error -> onDone(false, r.message)
            }
        }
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
                    error = if (it.isMarathi) "कृपया 4 अंकी PIN टाका" else "Please enter your 4-digit PIN"
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, showUnregisteredWarning = false) }
            when (val r = repo.loginWithPassword(phone, password)) {
                is Result.Success -> {
                    repo.clearAuthDraftNav()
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
                    repo.clearAuthDraftNav()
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
            var currentRole = _uiState.value.profile?.roleEnum ?: _uiState.value.selectedRole
            when (val d = repo.getDashboard()) {
                is Result.Success -> {
                    currentRole = d.data.profile.roleEnum
                    _uiState.update {
                        it.copy(
                            dashboard = d.data,
                            profile = d.data.profile,
                            selectedRole = currentRole
                        )
                    }
                    persistSnapshot()
                }
                is Result.Error -> _uiState.update { it.copy(error = d.message) }
            }
            // Shared across all roles (wallet/earnings only for transport roles; pending edits only for listing roles)
            if (currentRole.isRider || currentRole.isDeliveryBoy) {
                loadWallet()
                launch {
                    when (val e = repo.getEarnings()) {
                        is Result.Success -> _uiState.update { it.copy(earnings = e.data) }
                        is Result.Error -> Unit
                    }
                }
            } else {
                launch {
                    when (val pe = repo.getPendingEdits()) {
                        is Result.Success -> _uiState.update { it.copy(pendingEdits = pe.data) }
                        is Result.Error -> Unit
                    }
                }
            }
            launch {
                when (val ct = repo.getChatThreads()) {
                    is Result.Success -> _uiState.update { it.copy(chatThreads = ct.data) }
                    is Result.Error -> Unit
                }
            }

            // Strictly role-scoped fetches (zero wasted 403 calls!)
            when (currentRole) {
                PartnerRole.BIKE_RIDER, PartnerRole.AUTO_RIDER, PartnerRole.CAB_RIDER, PartnerRole.TEMPO_DRIVER -> {
                    launch {
                        when (val cfg = repo.getConfig()) {
                            is Result.Success -> _uiState.update { it.copy(config = cfg.data) }
                            is Result.Error -> Unit
                        }
                    }
                    launch {
                        when (val tr = repo.getTodayRides()) {
                            is Result.Success -> _uiState.update { it.copy(todayRides = tr.data) }
                            is Result.Error -> Unit
                        }
                    }
                    launch {
                        when (val rh = repo.getRideHistory()) {
                            is Result.Success -> _uiState.update { it.copy(rideHistory = rh.data) }
                            is Result.Error -> Unit
                        }
                    }
                    launch {
                        val s = _uiState.value
                        when (val nr = repo.getNearbyRides(s.lastLat, s.lastLng)) {
                            is Result.Success -> _uiState.update {
                                it.copy(activeRides = nr.data.activeRides, nearbyRides = nr.data.nearbyRides)
                            }
                            is Result.Error -> Unit
                        }
                    }
                }
                PartnerRole.DELIVERY_BOY -> {
                    launch {
                        when (val nd = repo.getNearbyDeliveries()) {
                            is Result.Success -> _uiState.update {
                                it.copy(activeDeliveries = nd.data.activeDeliveries, nearbyDeliveries = nd.data.nearbyDeliveries)
                            }
                            is Result.Error -> Unit
                        }
                    }
                    launch {
                        when (val dh = repo.getDeliveryHistory()) {
                            is Result.Success -> _uiState.update { it.copy(deliveryHistory = dh.data) }
                            is Result.Error -> Unit
                        }
                    }
                    launch {
                        when (val po = repo.getPrintOrders()) {
                            is Result.Success -> _uiState.update {
                                it.copy(
                                    availablePrintOrders = po.data.availableOrders,
                                    myPrintOrders = po.data.myOrders
                                )
                            }
                            is Result.Error -> Unit
                        }
                    }
                }
                PartnerRole.TRAVEL_AGENCY -> {
                    launch { when (val r = repo.getRequests()) { is Result.Success -> _uiState.update { it.copy(requests = r.data) }; is Result.Error -> Unit } }
                    launch { when (val f = repo.getFleet()) { is Result.Success -> _uiState.update { it.copy(fleet = f.data) }; is Result.Error -> Unit } }
                    launch { when (val ls = repo.getListings()) { is Result.Success -> _uiState.update { it.copy(listings = ls.data) }; is Result.Error -> Unit } }
                    launch { when (val ib = repo.getInbox()) { is Result.Success -> _uiState.update { it.copy(inbox = ib.data) }; is Result.Error -> Unit } }
                    launch { when (val rv = repo.getReviews()) { is Result.Success -> _uiState.update { it.copy(reviews = rv.data) }; is Result.Error -> Unit } }
                }
                PartnerRole.SERVICE_PROVIDER -> {
                    launch { when (val r = repo.getRequests()) { is Result.Success -> _uiState.update { it.copy(requests = r.data) }; is Result.Error -> Unit } }
                    launch { when (val rc = repo.getRateCard()) { is Result.Success -> _uiState.update { it.copy(rateCard = rc.data) }; is Result.Error -> Unit } }
                    launch { when (val ls = repo.getListings()) { is Result.Success -> _uiState.update { it.copy(listings = ls.data) }; is Result.Error -> Unit } }
                    launch { when (val ib = repo.getInbox()) { is Result.Success -> _uiState.update { it.copy(inbox = ib.data) }; is Result.Error -> Unit } }
                    launch { when (val rv = repo.getReviews()) { is Result.Success -> _uiState.update { it.copy(reviews = rv.data) }; is Result.Error -> Unit } }
                }
                PartnerRole.SHOP_SELLER -> {
                    launch { when (val o = repo.getOrders()) { is Result.Success -> _uiState.update { it.copy(orders = o.data) }; is Result.Error -> Unit } }
                    launch { when (val p = repo.getProducts()) { is Result.Success -> _uiState.update { it.copy(products = p.data) }; is Result.Error -> Unit } }
                    launch { when (val ls = repo.getListings()) { is Result.Success -> _uiState.update { it.copy(listings = ls.data) }; is Result.Error -> Unit } }
                    launch { when (val ib = repo.getInbox()) { is Result.Success -> _uiState.update { it.copy(inbox = ib.data) }; is Result.Error -> Unit } }
                    launch { when (val rv = repo.getReviews()) { is Result.Success -> _uiState.update { it.copy(reviews = rv.data) }; is Result.Error -> Unit } }
                }
                PartnerRole.BUSINESS_DIRECTORY -> {
                    launch { when (val r = repo.getRequests()) { is Result.Success -> _uiState.update { it.copy(requests = r.data) }; is Result.Error -> Unit } }
                    launch { when (val rc = repo.getRateCard()) { is Result.Success -> _uiState.update { it.copy(rateCard = rc.data) }; is Result.Error -> Unit } }
                    launch { when (val ls = repo.getListings()) { is Result.Success -> _uiState.update { it.copy(listings = ls.data) }; is Result.Error -> Unit } }
                    launch { when (val jb = repo.getJobs()) { is Result.Success -> _uiState.update { it.copy(jobs = jb.data) }; is Result.Error -> Unit } }
                    launch { when (val ib = repo.getInbox()) { is Result.Success -> _uiState.update { it.copy(inbox = ib.data) }; is Result.Error -> Unit } }
                    launch { when (val rv = repo.getReviews()) { is Result.Success -> _uiState.update { it.copy(reviews = rv.data) }; is Result.Error -> Unit } }
                }
                PartnerRole.REAL_ESTATE -> {
                    launch {
                        when (val re = repo.getRealEstateListings()) {
                            is Result.Success -> _uiState.update { it.copy(realEstateListings = re.data) }
                            is Result.Error -> Unit
                        }
                    }
                }
                PartnerRole.SELL_OLD -> {
                    launch {
                        when (val op = repo.getOldProducts()) {
                            is Result.Success -> _uiState.update { it.copy(oldProducts = op.data) }
                            is Result.Error -> Unit
                        }
                    }
                    launch {
                        when (val oc = repo.getOldCategories()) {
                            is Result.Success -> _uiState.update { it.copy(oldCategories = oc.data) }
                            is Result.Error -> Unit
                        }
                    }
                }
            }
            _uiState.update { it.copy(isLoading = false) }
            persistSnapshot()
        }
    }

    private fun persistSnapshot() {
        val s = _uiState.value
        if (!s.isLoggedIn || s.dashboard == null) return
        repo.saveCachedSnapshot(
            PartnerRepository.PartnerCachedSnapshot(
                dashboard = s.dashboard,
                earnings = s.earnings,
                listings = s.listings,
                products = s.products,
                fleet = s.fleet,
                rateCard = s.rateCard,
                realEstateListings = s.realEstateListings,
                oldProducts = s.oldProducts,
                oldCategories = s.oldCategories
            )
        )
    }

    fun toggleDuty(online: Boolean) {
        viewModelScope.launch {
            val curLat = _uiState.value.lastLat ?: com.hingoli.core.config.HingoliConfig.HINGOLI_LAT
            val curLng = _uiState.value.lastLng ?: com.hingoli.core.config.HingoliConfig.HINGOLI_LNG
            when (val r = repo.updateDuty(online, curLat, curLng)) {
                is Result.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            profile = s.profile?.copy(isOnline = r.data),
                            message = if (r.data) "Duty ONLINE — visible to Hingoli customers" else "Duty OFFLINE"
                        )
                    }
                    val p = _uiState.value.profile
                    if (p != null) {
                        val dLat = _uiState.value.lastLat
                        val dLng = _uiState.value.lastLng
                        if (!r.data) {
                            PartnerRtdbLive.removeCaptain(p.partnerId)
                        } else if (p.roleEnum.isRider && dLat != null && dLng != null && dLat != 0.0) {
                            ensureRtdbSignedIn()
                            PartnerRtdbLive.pushCaptainLocation(
                                p.partnerId, p.role, p.vehicleType, p.rating,
                                dLat, dLng
                            )
                        }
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
                    when (val reqs = repo.getRequests()) {
                        is Result.Success -> _uiState.update { it.copy(requests = reqs.data) }
                        is Result.Error -> Unit
                    }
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
                    when (val os = repo.getOrders()) {
                        is Result.Success -> _uiState.update { it.copy(orders = os.data) }
                        is Result.Error -> Unit
                    }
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

    fun addProduct(
        name: String,
        price: Double,
        discounted: Double?,
        stockQty: Int,
        description: String = "",
        imageBase64: String = "",
        shopCategoryId: Int = 1,
        sellOnline: Boolean = false
    ) {
        viewModelScope.launch {
            when (val r = repo.addProduct(name, price, discounted, stockQty, description, imageBase64, shopCategoryId, sellOnline)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    when (val ps = repo.getProducts()) {
                        is Result.Success -> _uiState.update { it.copy(products = ps.data) }
                        is Result.Error -> Unit
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun toggleFleetAvailability(vehicleId: Long, available: Boolean) {
        viewModelScope.launch {
            when (val r = repo.setFleetAvailability(vehicleId, available)) {
                is Result.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            fleet = s.fleet.map { if (it.vehicleId == vehicleId) it.copy(isAvailable = r.data) else it },
                            message = if (r.data) "Vehicle marked Available" else "Vehicle marked Busy"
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
                    _uiState.update { s ->
                        s.copy(
                            fleet = s.fleet.map {
                                if (it.vehicleId == vehicleId) it.copy(acRatePerKm = acRate, nonAcRatePerKm = nonAcRate) else it
                            },
                            message = "Rate updated"
                        )
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun addFleetVehicle(
        name: String,
        seats: String,
        isTempo: Boolean,
        acRate: Int,
        nonAcRate: Int? = null,
        minKmPerDay: Int = 300,
        flatPriceLabel: String? = null,
        imageBase64: String = ""
    ) {
        viewModelScope.launch {
            when (val r = repo.addFleetVehicle(name, seats, isTempo, acRate, nonAcRate, minKmPerDay, flatPriceLabel, imageBase64)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    when (val f = repo.getFleet()) {
                        is Result.Success -> _uiState.update { it.copy(fleet = f.data) }
                        is Result.Error -> Unit
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun addRateItem(
        name: String,
        price: Double,
        priceUnit: String = "per_service",
        discountedPrice: Double? = null,
        description: String = "",
        itemCategory: String = "",
        durationMinutes: Int? = null
    ) {
        viewModelScope.launch {
            when (val r = repo.addRateItem(name, price, priceUnit, discountedPrice, description, itemCategory, durationMinutes)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    when (val rc = repo.getRateCard()) {
                        is Result.Success -> _uiState.update { it.copy(rateCard = rc.data) }
                        is Result.Error -> Unit
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun updateRateItem(
        id: Long,
        name: String,
        price: Double,
        priceUnit: String,
        discountedPrice: Double?,
        description: String
    ) {
        viewModelScope.launch {
            when (val r = repo.updateRateItem(id, name, price, priceUnit, discountedPrice, description)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    when (val rc = repo.getRateCard()) {
                        is Result.Success -> _uiState.update { it.copy(rateCard = rc.data) }
                        is Result.Error -> Unit
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun toggleRateItemActive(id: Long, active: Boolean) {
        viewModelScope.launch {
            when (val r = repo.toggleRateItemActive(id, active)) {
                is Result.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            rateCard = s.rateCard.map { if (it.id == id) it.copy(isActive = r.data) else it },
                            message = if (r.data) "Service item resumed" else "Service item paused"
                        )
                    }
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

    fun activateDailyPass() {
        viewModelScope.launch {
            val ref = "PASS-${System.currentTimeMillis()}"
            when (val r = repo.activatePass(ref)) {
                is Result.Success -> _uiState.update {
                    it.copy(
                        config = r.data,
                        message = if (it.isMarathi) "आजचा ₹${r.data.dailyPassAmountInr.toInt()} पास सक्रिय झाला!"
                        else "Today's ₹${r.data.dailyPassAmountInr.toInt()} Captain Pass activated!"
                    )
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    private var lastUploadedLat: Double? = null
    private var lastUploadedLng: Double? = null
    private var lastUploadAtMs: Long = 0L
    private var lastRtdbLat: Double? = null
    private var lastRtdbLng: Double? = null
    private var lastRtdbPushAtMs: Long = 0L

    fun registerFcmToken(token: String) {
        if (!_uiState.value.isLoggedIn || token.isBlank()) return
        viewModelScope.launch { repo.registerFcmToken(token) }
    }

    fun pushLiveLocation(
        lat: Double,
        lng: Double,
        forceIntervalMs: Long = 30_000L,
        bearing: Float? = null,
        speedMps: Float? = null
    ) {
        _uiState.update {
            it.copy(
                lastLat = lat,
                lastLng = lng,
                lastBearing = bearing ?: it.lastBearing,
                lastSpeedMps = speedMps ?: it.lastSpeedMps,
                isGpsSharing = true
            )
        }
        val now = System.currentTimeMillis()
        val prevLat = lastUploadedLat
        val prevLng = lastUploadedLng
        val movedMeters = if (prevLat != null && prevLng != null) {
            val results = FloatArray(1)
            android.location.Location.distanceBetween(prevLat, prevLng, lat, lng, results)
            results[0]
        } else 999f
        val prevRtdbLat = lastRtdbLat
        val prevRtdbLng = lastRtdbLng
        val rtdbMovedMeters = if (prevRtdbLat != null && prevRtdbLng != null) {
            val res = FloatArray(1)
            android.location.Location.distanceBetween(prevRtdbLat, prevRtdbLng, lat, lng, res)
            res[0]
        } else 999f
        val rtdbThresholdMeters = if (forceIntervalMs <= 10_000L) 15f else 40f
        val prof = _uiState.value.profile
        // Pure Firebase RTDB live GPS (zero MySQL GPS writes or REST polling!)
        if (prof != null && prof.isOnline && prof.roleEnum.isRider &&
            (rtdbMovedMeters >= rtdbThresholdMeters || now - lastRtdbPushAtMs >= forceIntervalMs)
        ) {
            lastRtdbLat = lat
            lastRtdbLng = lng
            lastRtdbPushAtMs = now
            if (PartnerRtdbLive.isSignedIn()) {
                PartnerRtdbLive.pushCaptainLocation(
                    partnerId = prof.partnerId,
                    role = prof.role,
                    vehicleType = prof.vehicleType,
                    rating = prof.rating,
                    lat = lat,
                    lng = lng
                )
            } else {
                viewModelScope.launch {
                    if (PartnerRtdbLive.ensureSignedIn(repo)) {
                        PartnerRtdbLive.pushCaptainLocation(
                            partnerId = prof.partnerId,
                            role = prof.role,
                            vehicleType = prof.vehicleType,
                            rating = prof.rating,
                            lat = lat,
                            lng = lng
                        )
                    }
                }
            }
        }
    }

    private val notifiedRideIds = mutableSetOf<Long>()
    private val notifiedChatSnapshots = mutableMapOf<Long, String>()
    private val notifiedCallIds = mutableSetOf<Long>()

    fun pollChatThreads(onNewMessage: (RtcChatThread) -> Unit) {
        if (!_uiState.value.isLoggedIn) return
        viewModelScope.launch {
            when (val r = repo.getChatThreads()) {
                is Result.Success -> {
                    r.data.forEach { t ->
                        val snap = "${t.lastSender}:${t.lastMessage}:${t.unreadPartner}"
                        val prev = notifiedChatSnapshots[t.threadId]
                        val isOpenNow = t.threadId == _uiState.value.activeChatThread?.threadId
                        if (!isOpenNow && prev != null && prev != snap && t.lastSender == "customer" && t.unreadPartner > 0) {
                            onNewMessage(t)
                        } else if (!isOpenNow && prev == null && t.lastSender == "customer" && t.unreadPartner > 0) {
                            onNewMessage(t)
                        }
                        notifiedChatSnapshots[t.threadId] = snap
                    }
                    _uiState.update { it.copy(chatThreads = r.data) }
                }
                is Result.Error -> Unit
            }
        }
    }

    fun openChatThread(thread: RtcChatThread) {
        PartnerPushBus.activeChatThreadId = thread.threadId
        _uiState.update { s ->
            s.copy(
                activeChatThread = thread,
                activeChatMessages = emptyList(),
                chatThreads = s.chatThreads.map {
                    if (it.threadId == thread.threadId) it.copy(unreadPartner = 0) else it
                }
            )
        }
        refreshActiveChatMessages()
    }

    fun closeChatThread() {
        val prevId = _uiState.value.activeChatThread?.threadId ?: 0L
        if (prevId > 0L && PartnerPushBus.activeChatThreadId == prevId) {
            PartnerPushBus.activeChatThreadId = 0L
        }
        _uiState.update { it.copy(activeChatThread = null, activeChatMessages = emptyList()) }
        pollChatThreads {}
    }

    override fun onCleared() {
        super.onCleared()
        val prevId = _uiState.value.activeChatThread?.threadId ?: 0L
        if (prevId > 0L && PartnerPushBus.activeChatThreadId == prevId) {
            PartnerPushBus.activeChatThreadId = 0L
        }
    }

    fun appendPartnerChatMessageFromRtdb(msg: RtcChatMessage) {
        val active = _uiState.value.activeChatThread ?: return
        if (msg.threadId != active.threadId) return
        val cur = _uiState.value.activeChatMessages
        if (cur.none { it.messageId == msg.messageId }) {
            _uiState.update { it.copy(activeChatMessages = cur + msg) }
        }
    }

    fun refreshActiveChatMessages() {
        val thread = _uiState.value.activeChatThread ?: return
        viewModelScope.launch {
            when (val r = repo.getChatMessages(thread.threadId, 0)) {
                is Result.Success -> _uiState.update { it.copy(activeChatMessages = r.data) }
                is Result.Error -> Unit
            }
        }
    }

    fun sendPartnerChatReply(text: String) {
        val thread = _uiState.value.activeChatThread ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            when (val r = repo.sendPartnerReply(thread.threadId, clean)) {
                is Result.Success -> {
                    refreshActiveChatMessages()
                    pollChatThreads {}
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun openSupportChat() {
        val sup = com.hingoli.core.config.HingoliRemoteConfigStore.current.support
        if (sup.chatPartnerId <= 0L) return
        val existing = _uiState.value.chatThreads.firstOrNull { it.partnerId == sup.chatPartnerId }
        if (existing != null) {
            openChatThread(existing)
            return
        }
        viewModelScope.launch {
            val greet = if (_uiState.value.isMarathi) {
                "नमस्कार! मला हिंगोली कनेक्ट पार्टनर सपोर्टची मदत हवी आहे."
            } else {
                "Hello! I need help from Hingoli Connect Partner Support."
            }
            when (val r = repo.startPartnerSupportChat(sup.chatPartnerId, greet)) {
                is Result.Success -> {
                    val tid = r.data
                    pollChatThreads {}
                    if (tid > 0L) {
                        val newThread = RtcChatThread(
                            threadId = tid,
                            partnerId = sup.chatPartnerId,
                            customerName = sup.chatName.ifBlank { "Hingoli Connect Support" },
                            listingTitle = sup.chatName.ifBlank { "Hingoli Connect Support" },
                            lastMessage = greet
                        )
                        openChatThread(newThread)
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun pollIncomingCalls(onIncoming: (WebRtcCallInfo) -> Unit) {
        val s = _uiState.value
        if (!s.isLoggedIn || s.activeCall != null) return
        viewModelScope.launch {
            when (val r = repo.getIncomingCalls()) {
                is Result.Success -> {
                    val call = r.data.firstOrNull()
                    if (call != null) {
                        if (notifiedCallIds.add(call.callId)) {
                            onIncoming(call)
                        }
                        _uiState.update { it.copy(incomingCall = call) }
                    } else {
                        _uiState.update { it.copy(incomingCall = null) }
                    }
                }
                is Result.Error -> Unit
            }
        }
    }

    fun onRtdbIncomingCall(call: WebRtcCallInfo) {
        val s = _uiState.value
        if (!s.isLoggedIn || s.activeCall != null) return
        notifiedCallIds.add(call.callId)
        _uiState.update { cur ->
            if (cur.activeCall != null) cur else cur.copy(incomingCall = call)
        }
    }

    fun onRtdbIncomingCallRemoved(callId: Long) {
        _uiState.update { cur ->
            if (cur.incomingCall?.callId == callId) cur.copy(incomingCall = null) else cur
        }
    }

    fun setActiveCall(call: WebRtcCallInfo?, statusText: String = "") {
        _uiState.update { it.copy(activeCall = call, incomingCall = null, callStatusText = statusText, isCallMuted = false, isCallSpeaker = false) }
    }

    fun updateCallStatus(statusText: String) {
        _uiState.update { it.copy(callStatusText = statusText) }
    }

    fun setCallMuted(muted: Boolean) = _uiState.update { it.copy(isCallMuted = muted) }
    fun setCallSpeaker(speaker: Boolean) = _uiState.update { it.copy(isCallSpeaker = speaker) }

    suspend fun initiateCustomerCall(
        calleePhone: String,
        calleeName: String,
        contextLabel: String,
        sdpOffer: String
    ): Result<Long> {
        val profile = _uiState.value.profile
        return repo.initiateCall(
            callerId = profile?.partnerId ?: 0L,
            callerName = profile?.businessName?.ifBlank { profile.name } ?: "Hingoli Partner",
            calleePhone = calleePhone,
            calleeName = calleeName,
            listingTitle = contextLabel,
            sdpOffer = sdpOffer
        )
    }

    suspend fun ensureRtdbSignedIn(): Boolean = PartnerRtdbLive.ensureSignedIn(repo)
    suspend fun answerCallSdp(callId: Long, sdpAnswer: String): Result<Boolean> {
        com.hingoli.core.telemetry.HingoliTelemetry.logEvent(
            com.hingoli.core.telemetry.HingoliTelemetry.Events.CALL_ANSWERED,
            mapOf("call_id" to callId)
        )
        if (!PartnerRtdbLive.isSignedIn()) PartnerRtdbLive.ensureSignedIn(repo)
        PartnerRtdbLive.writeAnswer(callId, sdpAnswer)
        return repo.answerCall(callId, sdpAnswer)
    }
    suspend fun sendIce(callId: Long, side: String, sdpMid: String?, mLine: Int, cand: String) {
        if (!PartnerRtdbLive.isSignedIn()) PartnerRtdbLive.ensureSignedIn(repo)
        PartnerRtdbLive.pushIce(callId, side, sdpMid, mLine, cand)
    }
    suspend fun fetchCallState(callId: Long, afterIceId: Long, forSide: String = "callee") = repo.getCallState(callId, forSide, afterIceId)
    fun endCallRemote(callId: Long, status: String = "ended") {
        PartnerRtdbLive.writeCallStatus(callId, status)
        viewModelScope.launch { repo.endCall(callId, status) }
        _uiState.update { it.copy(incomingCall = null, activeCall = null, callStatusText = "") }
    }

    private val notifiedDeliveryIds = mutableSetOf<Long>()
    private val dismissedRideIds = mutableSetOf<Long>()
    private val dismissedDeliveryIds = mutableSetOf<Long>()

    fun pollNearbyRides(onNewRideAlert: (PartnerRequestItem) -> Unit) {
        val s = _uiState.value
        if (!s.isLoggedIn || s.profile?.roleEnum?.isRider != true) return
        viewModelScope.launch {
            when (val r = repo.getNearbyRides(s.lastLat, s.lastLng)) {
                is Result.Success -> {
                    val fresh = r.data.nearbyRides.filterNot {
                        it.bookingId in dismissedRideIds || PartnerPushBus.isRideDismissed(it.bookingId)
                    }
                    val offer = if (r.data.activeRides.isEmpty()) fresh.firstOrNull() else null
                    if (offer != null && notifiedRideIds.add(offer.bookingId)) {
                        onNewRideAlert(offer)
                    }
                    _uiState.update {
                        it.copy(
                            activeRides = r.data.activeRides,
                            nearbyRides = fresh,
                            pendingRideOffer = offer
                        )
                    }
                }
                is Result.Error -> Unit
            }
        }
    }

    fun declineRide(bookingId: Long, reason: String = "declined") {
        dismissedRideIds.add(bookingId)
        PartnerPushBus.markRideDismissed(bookingId)
        _uiState.update {
            it.copy(
                pendingRideOffer = if (it.pendingRideOffer?.bookingId == bookingId) null else it.pendingRideOffer,
                nearbyRides = it.nearbyRides.filterNot { r -> r.bookingId == bookingId },
                message = if (reason == "timeout") {
                    if (it.isMarathi) "राईडची वेळ संपली" else "Ride offer expired"
                } else {
                    if (it.isMarathi) "राईड नाकारली" else "Ride declined"
                }
            )
        }
        viewModelScope.launch { repo.declineRide(bookingId, reason) }
    }

    fun pollNearbyDeliveries(onNewDeliveryAlert: (PartnerDeliveryOrder) -> Unit) {
        val s = _uiState.value
        if (!s.isLoggedIn || s.profile?.roleEnum?.isDeliveryBoy != true) return
        viewModelScope.launch {
            when (val r = repo.getNearbyDeliveries()) {
                is Result.Success -> {
                    val fresh = r.data.nearbyDeliveries.filterNot { it.orderId in dismissedDeliveryIds }
                    val offer = if (r.data.activeDeliveries.isEmpty()) fresh.firstOrNull() else null
                    if (offer != null && notifiedDeliveryIds.add(offer.orderId)) {
                        onNewDeliveryAlert(offer)
                    }
                    _uiState.update {
                        it.copy(
                            activeDeliveries = r.data.activeDeliveries,
                            nearbyDeliveries = fresh,
                            pendingDeliveryOffer = offer
                        )
                    }
                }
                is Result.Error -> Unit
            }
        }
    }

    fun loadPrintOrders() {
        val s = _uiState.value
        if (!s.isLoggedIn || s.profile?.roleEnum?.isDeliveryBoy != true) return
        viewModelScope.launch {
            when (val r = repo.getPrintOrders()) {
                is Result.Success -> _uiState.update {
                    it.copy(
                        availablePrintOrders = r.data.availableOrders,
                        myPrintOrders = r.data.myOrders
                    )
                }
                is Result.Error -> Unit
            }
        }
    }

    fun acceptPrintOrder(orderId: Long) {
        viewModelScope.launch {
            when (val r = repo.acceptPrintOrder(orderId)) {
                is Result.Success -> {
                    _uiState.update { st ->
                        st.copy(
                            availablePrintOrders = st.availablePrintOrders.filterNot { it.orderId == orderId },
                            myPrintOrders = listOf(r.data) + st.myPrintOrders.filterNot { it.orderId == orderId },
                            message = if (st.isMarathi) "प्रिंट ऑर्डर #$orderId स्वीकारली!" else "Print order #$orderId accepted!"
                        )
                    }
                }
                is Result.Error -> {
                    _uiState.update { it.copy(error = r.message) }
                    loadPrintOrders()
                }
            }
        }
    }

    fun declinePrintOrder(orderId: Long) {
        _uiState.update { st ->
            st.copy(availablePrintOrders = st.availablePrintOrders.filterNot { it.orderId == orderId })
        }
        viewModelScope.launch {
            repo.declinePrintOrder(orderId, "declined")
        }
    }

    fun handlePrintOrderTaken(orderId: Long) {
        if (orderId <= 0L) return
        _uiState.update { st ->
            st.copy(availablePrintOrders = st.availablePrintOrders.filterNot { it.orderId == orderId })
        }
    }

    fun updatePrintOrderStatus(orderId: Long, nextStatus: String) {
        viewModelScope.launch {
            when (val r = repo.updatePrintOrderStatus(orderId, nextStatus)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    loadPrintOrders()
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun acceptDelivery(orderId: Long) {
        viewModelScope.launch {
            when (val r = repo.acceptDelivery(orderId)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(
                            pendingDeliveryOffer = null,
                            message = if (it.isMarathi) "ऑर्डर स्वीकारली! दुकानातून पिकअप करा." else "Order accepted! Head to shop for pickup."
                        )
                    }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(pendingDeliveryOffer = null, error = r.message) }
            }
        }
    }

    fun declineDelivery(orderId: Long, reason: String = "declined") {
        dismissedDeliveryIds.add(orderId)
        _uiState.update {
            it.copy(
                pendingDeliveryOffer = if (it.pendingDeliveryOffer?.orderId == orderId) null else it.pendingDeliveryOffer,
                nearbyDeliveries = it.nearbyDeliveries.filterNot { d -> d.orderId == orderId }
            )
        }
        viewModelScope.launch { repo.declineDelivery(orderId, reason) }
    }

    fun pickupDelivery(orderId: Long) {
        viewModelScope.launch {
            when (val r = repo.pickupDelivery(orderId)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(message = if (it.isMarathi) "पिकअप झाले! ग्राहकाकडे जा." else "Picked up! Navigate to customer.")
                    }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun completeDelivery(orderId: Long) {
        viewModelScope.launch {
            when (val r = repo.completeDelivery(orderId)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun acceptRide(bookingId: Long) {
        viewModelScope.launch {
            when (val r = repo.acceptRide(bookingId)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(
                            pendingRideOffer = null,
                            nearbyRides = it.nearbyRides.filterNot { ride -> ride.bookingId == bookingId },
                            message = if (it.isMarathi) "राईड स्वीकारली! सुरू करण्यासाठी ग्राहकाचा 4-अंकी PIN टाका."
                            else "Ride accepted! Enter customer's 4-digit PIN to start."
                        )
                    }
                    refreshAll()
                }
                is Result.Error -> {
                    dismissedRideIds.add(bookingId)
                    PartnerPushBus.markRideDismissed(bookingId)
                    _uiState.update {
                        it.copy(
                            pendingRideOffer = if (it.pendingRideOffer?.bookingId == bookingId) null else it.pendingRideOffer,
                            nearbyRides = it.nearbyRides.filterNot { ride -> ride.bookingId == bookingId },
                            error = r.message
                        )
                    }
                    pollNearbyRides {}
                }
            }
        }
    }

    fun handleRideTaken(bookingId: Long, reason: String = "accepted_by_other") {
        if (bookingId > 0L) {
            dismissedRideIds.add(bookingId)
            PartnerPushBus.markRideDismissed(bookingId)
        }
        val wasOwnedByMe = bookingId > 0L && _uiState.value.activeRides.any { it.bookingId == bookingId }
        if (wasOwnedByMe) return
        _uiState.update { s ->
            val hadOfferOpen = bookingId > 0L && s.pendingRideOffer?.bookingId == bookingId
            val notice = when {
                !hadOfferOpen -> s.message
                reason == "cancelled_by_customer" -> "ग्राहकाने ही राईड रद्द केली आहे."
                else -> "ही राईड दुसऱ्या ड्रायव्हरने स्वीकारली आहे."
            }
            s.copy(
                pendingRideOffer = if (hadOfferOpen) null else s.pendingRideOffer,
                nearbyRides = if (bookingId > 0L) s.nearbyRides.filterNot { it.bookingId == bookingId } else s.nearbyRides,
                message = notice
            )
        }
        pollNearbyRides {}
    }

    fun clearPinError() {
        _uiState.update { it.copy(pinError = null) }
    }

    fun markRideArrived(bookingId: Long, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            when (val r = repo.markRideArrived(bookingId)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = if (it.isMarathi) "ग्राहकाला तुम्ही पोहोचल्याची सूचना गेली!" else "Customer notified that you arrived!") }
                    onDone(r.data)
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun startRideWithPin(bookingId: Long, pin: String) {
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            val msg = if (_uiState.value.isMarathi) "वैध 4-अंकी PIN टाका" else "Enter a valid 4-digit Ride PIN"
            _uiState.update { it.copy(pinError = msg) }
            return
        }
        _uiState.update { it.copy(pinError = null) }
        viewModelScope.launch {
            when (val r = repo.startRideWithPin(bookingId, pin)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(
                            pinError = null,
                            message = if (it.isMarathi) "राईड सुरक्षितपणे सुरू झाली!" else "Ride started safely!"
                        )
                    }
                    refreshAll()
                }
                is Result.Error -> _uiState.update {
                    it.copy(
                        pinError = if (it.isMarathi) "चुकीचा PIN! कृपया ग्राहकाचा अचूक 4-अंकी PIN तपासा." else "Wrong PIN! Please check customer's 4-digit PIN."
                    )
                }
            }
        }
    }

    fun completeRide(bookingId: Long, fareAmount: Double) {
        val finishedRide = _uiState.value.activeRides.firstOrNull { it.bookingId == bookingId }
            ?: PartnerRequestItem(bookingId = bookingId, estimatedAmount = fareAmount, status = "completed")
        viewModelScope.launch {
            when (val r = repo.completeRide(bookingId, fareAmount)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(
                            completedRideBanner = finishedRide.copy(estimatedAmount = fareAmount, status = "completed"),
                            message = if (it.isMarathi) "राईड पूर्ण झाली! ₹${fareAmount.toInt()} नोंद झाली."
                            else "Ride completed! ₹${fareAmount.toInt()} recorded."
                        )
                    }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun dismissCompletedRideBanner() {
        _uiState.update { it.copy(completedRideBanner = null) }
    }

    fun handleCustomerCancelled(bookingId: Long, reason: String) {
        if (bookingId > 0L) {
            dismissedRideIds.add(bookingId)
            PartnerPushBus.markRideDismissed(bookingId)
        }
        val cleanReason = reason.ifBlank { "Cancelled by customer" }
        _uiState.update { s ->
            val wasActive = bookingId <= 0L ||
                s.activeRides.any { it.bookingId == bookingId } ||
                s.pendingRideOffer?.bookingId == bookingId
            s.copy(
                activeRides = if (bookingId > 0L) s.activeRides.filterNot { it.bookingId == bookingId } else emptyList(),
                nearbyRides = if (bookingId > 0L) s.nearbyRides.filterNot { it.bookingId == bookingId } else s.nearbyRides,
                pendingRideOffer = if (s.pendingRideOffer?.bookingId == bookingId) null else s.pendingRideOffer,
                customerCancelledAlert = if (wasActive) cleanReason else s.customerCancelledAlert
            )
        }
        refreshAll()
    }

    fun dismissCustomerCancelledAlert() {
        _uiState.update { it.copy(customerCancelledAlert = null) }
    }

    fun cancelRide(bookingId: Long, reason: String) {
        viewModelScope.launch {
            when (val r = repo.cancelRide(bookingId, reason)) {
                is Result.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            activeRides = s.activeRides.filterNot { it.bookingId == bookingId },
                            message = if (s.isMarathi) "राईड रद्द केली." else "Ride cancelled."
                        )
                    }
                    refreshAll()
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    suspend fun fetchCategories(type: String, parentId: Int? = null): List<PartnerCategoryDto> =
        when (val r = repo.getCategories(type, parentId)) {
            is Result.Success -> r.data
            is Result.Error -> emptyList()
        }

    fun createListing(
        title: String,
        type: String,
        description: String,
        location: String,
        phone: String,
        categoryId: Int? = null,
        parentCategoryId: Int? = null
    ) {
        viewModelScope.launch {
            when (val r = repo.createListing(title, type, description, location, phone, categoryId, parentCategoryId)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    when (val ls = repo.getListings()) {
                        is Result.Success -> _uiState.update { it.copy(listings = ls.data) }
                        is Result.Error -> Unit
                    }
                }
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

    fun postJob(
        title: String,
        location: String,
        salMin: Double,
        salMax: Double,
        vacancies: Int,
        description: String = "",
        employmentType: String = "full_time",
        salaryPeriod: String = "monthly",
        remoteOption: String = "on_site",
        experienceRequired: Int = 0,
        educationRequired: String = ""
    ) {
        viewModelScope.launch {
            when (val r = repo.postJob(title, location, salMin, salMax, vacancies, description, employmentType, salaryPeriod, remoteOption, experienceRequired, educationRequired)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    when (val jb = repo.getJobs()) {
                        is Result.Success -> _uiState.update { it.copy(jobs = jb.data) }
                        is Result.Error -> Unit
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun closeJob(listingId: Long) {
        viewModelScope.launch {
            when (val r = repo.closeJob(listingId)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    when (val jb = repo.getJobs()) {
                        is Result.Success -> _uiState.update { it.copy(jobs = jb.data) }
                        is Result.Error -> Unit
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun replyReview(reviewId: Long, reply: String) {
        viewModelScope.launch {
            when (val r = repo.replyReview(reviewId, reply)) {
                is Result.Success -> {
                    _uiState.update { it.copy(message = r.data) }
                    when (val rv = repo.getReviews()) {
                        is Result.Success -> _uiState.update { it.copy(reviews = rv.data) }
                        is Result.Error -> Unit
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun createRealEstateListing(payload: Map<String, Any?>, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val r = repo.createRealEstateListing(payload)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            realEstateListings = listOf(r.data) + it.realEstateListings,
                            message = "प्रॉपर्टी पडताळणीसाठी पाठवली आहे! अ‍ॅडमिन मंजुरीनंतर लगेच दिसेल."
                        )
                    }
                    onSuccess()
                }
                is Result.Error -> _uiState.update { it.copy(isLoading = false, error = r.message) }
            }
        }
    }

    fun updateRealEstateStatus(propertyId: Long, status: String) {
        viewModelScope.launch {
            when (val r = repo.updateRealEstateStatus(propertyId, status)) {
                is Result.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            realEstateListings = s.realEstateListings.map {
                                if (it.propertyId == propertyId) it.copy(status = status) else it
                            },
                            message = when (status) {
                                "sold" -> "प्रॉपर्टी 'विकली' म्हणून नोंद केली."
                                "paused" -> "प्रॉपर्टी तात्पुरती थांबवली."
                                else -> "प्रॉपर्टी पुन्हा पडताळणीसाठी पाठवली."
                            }
                        )
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun createOldProduct(payload: Map<String, Any?>, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val r = repo.createOldProduct(payload)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            oldProducts = listOf(r.data) + it.oldProducts,
                            message = "जुनी वस्तू पडताळणीसाठी पाठवली आहे! अ‍ॅडमिन मंजुरीनंतर लगेच दिसेल."
                        )
                    }
                    onSuccess()
                }
                is Result.Error -> _uiState.update { it.copy(isLoading = false, error = r.message) }
            }
        }
    }

    fun updateOldProductStatus(productId: Long, status: String) {
        viewModelScope.launch {
            when (val r = repo.updateOldProductStatus(productId, status)) {
                is Result.Success -> {
                    _uiState.update { s ->
                        val updatedList = if (status == "deleted") {
                            s.oldProducts.filterNot { it.productId == productId }
                        } else {
                            s.oldProducts.map { if (it.productId == productId) it.copy(status = status) else it }
                        }
                        s.copy(
                            oldProducts = updatedList,
                            message = when (status) {
                                "sold" -> "वस्तू 'विकली' म्हणून नोंद केली."
                                "deleted" -> "वस्तू काढून टाकली."
                                else -> "स्थिती अपडेट झाली."
                            }
                        )
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
            }
        }
    }

    fun applyDutyFromNotification(partnerId: Long, isOnline: Boolean) {
        val prof = _uiState.value.profile ?: return
        if (prof.partnerId == partnerId && prof.isOnline != isOnline) {
            _uiState.update { s ->
                s.copy(
                    profile = s.profile?.copy(isOnline = isOnline),
                    message = if (isOnline) "Duty ONLINE — visible to Hingoli customers" else "Duty OFFLINE"
                )
            }
        }
    }

    fun syncLocationFromService(lat: Double, lng: Double) {
        _uiState.update { s -> s.copy(lastLat = lat, lastLng = lng) }
    }

    fun logout() {
        PartnerPushBus.activeChatThreadId = 0L
        _uiState.value.profile?.partnerId?.let { PartnerRtdbLive.removeCaptain(it) }
        PartnerRtdbLive.signOut()
        viewModelScope.launch {
            repo.logout()
            _uiState.update { PartnerUiState(isCheckingAuth = false, isMarathi = it.isMarathi) }
        }
    }
}
