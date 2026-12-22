package com.hingoli.hub.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.model.AppStats
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.data.model.BusinessDirectoryItem
import com.hingoli.hub.data.model.CityLiveRateItem
import com.hingoli.hub.data.model.Listing
import com.hingoli.hub.data.model.RealEstateListingItem
import com.hingoli.hub.data.model.SellOldItem
import com.hingoli.hub.data.model.ShopProduct
import com.hingoli.hub.data.repository.SharedDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class CategoryFilter(val displayName: String, val displayNameMr: String, val listingType: String?) {
    ALL("All", "सर्व", null),
    SERVICES("Services", "सेवा", "services"),
    BUSINESS("Business", "व्यवसाय", "business"),
    JOBS("Jobs", "नोकरी", "jobs")
}

data class HomeUiState(
    val servicesListings: List<Listing> = emptyList(),
    val businessListings: List<Listing> = emptyList(),
    val popularBusinesses: List<BusinessDirectoryItem> = emptyList(),
    val featuredPlots: List<RealEstateListingItem> = emptyList(),
    val sellOldItems: List<SellOldItem> = emptyList(),
    val jobsListings: List<Listing> = emptyList(),
    val shopProducts: List<ShopProduct> = emptyList(),
    val oldProducts: List<ShopProduct> = emptyList(), // Buy/Sell Old section - condition='old'
    val isLoading: Boolean = false,
    val isDataReady: Boolean = false, // True when data has been loaded at least once
    val error: String? = null,
    val selectedFilter: CategoryFilter = CategoryFilter.ALL,
    val searchQuery: String = "",
    val banners: List<Banner> = emptyList(),
    val bottomBanners: List<Banner> = emptyList(),
    val liveTickerItems: List<CityLiveRateItem> = emptyList(),
    val currentCity: String? = null,
    val stats: AppStats? = null
)

/**
 * HomeViewModel - uses SharedDataRepository cache exclusively.
 * No direct API calls - all data comes from prefetched cache.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val sharedDataRepository: SharedDataRepository,
    private val apiService: ApiService
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    
    private var currentCity: String? = null
    private var isInitialized = false
    private var lastHomeLoadAtMs = 0L
    private var lastHomeLoadCity: String? = null
    private val HOME_RELOAD_DEDUPE_MS = 30_000L
    
    // Debug tag for cache logging - filter with "tag:CacheDebug" in Logcat
    private val TAG = "CacheDebug"
    
    init {
        loadHomeData()
    }
    
    fun loadHomeData(city: String? = null, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && lastHomeLoadAtMs > 0L && lastHomeLoadCity == city && (now - lastHomeLoadAtMs) < HOME_RELOAD_DEDUPE_MS) {
            Log.d(TAG, "⏭️ Skipping duplicate loadHomeData(city=$city) within ${HOME_RELOAD_DEDUPE_MS / 1000}s")
            return
        }
        lastHomeLoadAtMs = now
        lastHomeLoadCity = city
        Log.d(TAG, "🏠 HomeViewModel.loadHomeData() called, city=$city, force=$force")
        currentCity = city
        viewModelScope.launch {
            // 1. Instant stale-while-revalidate: hydrate ALL disk caches on frame 1 (ZERO spinner if cached!)
            runCatching {
                sharedDataRepository.loadHomeExtrasCache()?.let { cached ->
                    _uiState.value = _uiState.value.copy(
                        popularBusinesses = cached.popularBusinesses.orEmpty().ifEmpty { _uiState.value.popularBusinesses },
                        featuredPlots = cached.featuredPlots.orEmpty().ifEmpty { _uiState.value.featuredPlots },
                        sellOldItems = cached.sellOldItems.orEmpty().ifEmpty { _uiState.value.sellOldItems },
                        liveTickerItems = cached.liveTickerItems.orEmpty().ifEmpty { _uiState.value.liveTickerItems }
                    )
                }
            }.onFailure { e ->
                Log.w(TAG, "Skipped corrupt home extras cache: ${e.message}")
            }
            if (sharedDataRepository.hydrateCacheFromDisk()) {
                loadFromCache()
            }

            // 2. ALWAYS refresh extras + live ticker silently in background (never blocks UI!)
            launch { loadStats() }
            launch { loadPopularBusinesses() }
            launch { loadFeaturedPlots() }
            launch { loadSellOldHome() }
            launch { loadCityPulseTicker() }

            // 3. Hydrate main prefetch silently (shows spinner ONLY on true first-ever empty launch)
            val hasAnyCached = _uiState.value.servicesListings.isNotEmpty() || _uiState.value.shopProducts.isNotEmpty()
            if (!hasAnyCached) {
                _uiState.value = _uiState.value.copy(isLoading = true, currentCity = city)
                sharedDataRepository.ensureDataFresh(city)
                loadFromCache()
                _uiState.value = _uiState.value.copy(isLoading = false)
            } else {
                // Always refresh silently in background so new banners, prices & listings show up seamlessly!
                _uiState.value = _uiState.value.copy(isLoading = false, currentCity = city)
                val refreshed = sharedDataRepository.refreshSilentlyInBackground(city)
                if (refreshed) {
                    loadFromCache()
                }
            }
            isInitialized = true
        }
    }
    
    private suspend fun loadStats() {
        try {
            val response = apiService.getAppStats()
            if (response.isSuccessful && response.body()?.success == true) {
                response.body()?.data?.let { stats ->
                    _uiState.value = _uiState.value.copy(stats = stats)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load stats: ${e.message}")
        }
    }

    private suspend fun loadPopularBusinesses() {
        try {
            val response = apiService.getPopularBusinesses(limit = 10)
            if (response.isSuccessful && response.body()?.success == true) {
                val items = response.body()?.data.orEmpty()
                if (items.isNotEmpty()) {
                    _uiState.value = _uiState.value.copy(popularBusinesses = items)
                    sharedDataRepository.saveHomeExtrasCache(popularBusinesses = items)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load popular businesses: ${e.message}")
        }
    }

    private suspend fun loadFeaturedPlots() {
        try {
            val response = apiService.getFeaturedRealEstate(limit = 4)
            if (response.isSuccessful && response.body()?.success == true) {
                val items = response.body()?.data.orEmpty()
                if (items.isNotEmpty()) {
                    val trimmed = items.take(4)
                    _uiState.value = _uiState.value.copy(featuredPlots = trimmed)
                    sharedDataRepository.saveHomeExtrasCache(featuredPlots = trimmed)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load featured plots: ${e.message}")
        }
    }

    private suspend fun loadSellOldHome() {
        try {
            val pt = com.hingoli.hub.ui.components.HingoliLiveLocationStore.currentLocation.value
            val response = apiService.getSellOldHome(
                limit = 8,
                lat = pt?.lat?.takeIf { it != 0.0 },
                lng = pt?.lng?.takeIf { it != 0.0 }
            )
            if (response.isSuccessful && response.body()?.success == true) {
                val items = response.body()?.data.orEmpty()
                if (items.isNotEmpty()) {
                    val trimmed = items.take(8)
                    _uiState.value = _uiState.value.copy(sellOldItems = trimmed)
                    sharedDataRepository.saveHomeExtrasCache(sellOldItems = trimmed)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load sell old home items: ${e.message}")
        }
    }

    private suspend fun loadCityPulseTicker() {
        try {
            val response = apiService.getCityPulse()
            if (response.isSuccessful && response.body()?.success == true) {
                val payload = response.body()?.data ?: return
                sharedDataRepository.saveCityPulseCache(payload)
                _uiState.value = _uiState.value.copy(liveTickerItems = payload.tickerItems)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load city pulse ticker: ${e.message}")
        }
    }
    
    private suspend fun loadFromCache() {
        // All data comes from SharedDataRepository cache
        // SharedDataRepository.getListings() will return cached data or fetch if empty
        _uiState.value = _uiState.value.copy(
            servicesListings = sharedDataRepository.getListings("services").take(10),
            businessListings = sharedDataRepository.getListings("business").take(10),
            jobsListings = sharedDataRepository.getListings("jobs").take(10),
            shopProducts = sharedDataRepository.getShopProducts().take(10),
            oldProducts = sharedDataRepository.getOldProducts().take(10),
            banners = sharedDataRepository.getBanners(),
            bottomBanners = sharedDataRepository.getBannersForPlacement("home_bottom"),
            isLoading = false,
            isDataReady = true
        )
    }
    
    fun onCityChanged(city: String) {
        currentCity = city
        isInitialized = false // Force refresh on city change
        
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, currentCity = city)
            // Refresh all data for new city
            sharedDataRepository.refreshAll(city)
            loadFromCache()
            _uiState.value = _uiState.value.copy(isLoading = false)
            isInitialized = true
        }
    }
    
    fun onFilterSelected(filter: CategoryFilter) {
        _uiState.value = _uiState.value.copy(selectedFilter = filter)
    }
    
    fun onSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }
    
    fun searchListings() {
        val query = _uiState.value.searchQuery
        if (query.isBlank()) {
            viewModelScope.launch {
                loadFromCache()
            }
            return
        }
        
        // For search, filter locally from cached data
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            val filter = _uiState.value.selectedFilter
            val allListings = listOf(
                sharedDataRepository.getListings("services"),
                sharedDataRepository.getListings("business"),
                sharedDataRepository.getListings("jobs")
            ).flatten()
            
            val filtered = allListings.filter { listing ->
                com.hingoli.core.search.BilingualSearch.matches(
                    query,
                    listing.title,
                    listing.description,
                    listing.location,
                    listing.categoryName
                )
            }
            val filteredOld = sharedDataRepository.getOldProducts().filter { product ->
                com.hingoli.core.search.BilingualSearch.matches(
                    query,
                    product.productName,
                    product.description,
                    product.categoryName,
                    product.businessName,
                    product.city
                )
            }
            
            // Apply category filter if selected
            val typeFiltered = if (filter.listingType != null) {
                filtered.filter { it.listingType == filter.listingType }
            } else {
                filtered
            }
            
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                servicesListings = if (filter.listingType == null || filter.listingType == "services") 
                    typeFiltered.filter { it.listingType == "services" } else emptyList(),
                businessListings = if (filter.listingType == null || filter.listingType == "business") 
                    typeFiltered.filter { it.listingType == "business" } else emptyList(),
                jobsListings = if (filter.listingType == null || filter.listingType == "jobs") 
                    typeFiltered.filter { it.listingType == "jobs" } else emptyList(),
                oldProducts = if (filter.listingType == null || filter.listingType == "old")
                    filteredOld else emptyList()
            )
        }
    }
    
    fun retry() {
        isInitialized = false
        loadHomeData(currentCity, force = true)
    }
}
