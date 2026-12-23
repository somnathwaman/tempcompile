package com.hingoli.hub.data.repository

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.data.model.Category
import com.hingoli.hub.data.model.City
import com.hingoli.hub.data.model.Listing
import com.hingoli.hub.data.model.OldCategory
import com.hingoli.hub.data.model.OldProduct
import com.hingoli.hub.data.model.PrefetchBanners
import com.hingoli.hub.data.model.ShopCategory
import com.hingoli.hub.data.model.ShopProduct
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

private val Context.prefetchDataStore: DataStore<Preferences> by preferencesDataStore(name = "prefetch_cache")

/**
 * Shared repository that caches ALL API data from a single /prefetch endpoint.
 * 
 * Features:
 * - Single API call on startup fetches everything
 * - Categories with embedded subcategories (no separate calls needed)
 * - All banner placements cached
 * - 24-hour banner cache with DataStore persistence
 * - Listings by type
 * - Cities
 */
@Singleton
class SharedDataRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiService: ApiService
) {
    private val TAG = "SharedDataRepository"
    private val gson = Gson()
    
    companion object {
        private val LAST_BANNERS_FETCH = longPreferencesKey("last_banners_fetch")
        private val CACHED_BANNERS_JSON = stringPreferencesKey("cached_banners_json_v2")
        private const val BANNER_CACHE_DURATION_MS = 24 * 60 * 60 * 1000L // 24-hour banner cache (stale-while-revalidate)
        
        // Offline / instant cold-start mode: persist full prefetch data
        private val LAST_PREFETCH_TIME = longPreferencesKey("last_prefetch_time")
        private val PREFETCH_DATA_JSON = stringPreferencesKey("prefetch_data_json_v2")
        private const val OFFLINE_CACHE_DURATION_MS = 7 * 24 * 60 * 60 * 1000L // 7 days stale-while-revalidate disk snapshot
    }
    
    private val dataStore = context.prefetchDataStore
    
    private val isRefreshingBg = AtomicBoolean(false)

    // ==================== Synchronization ====================
    private val prefetchStarted = AtomicBoolean(false)
    private val prefetchCompleted = AtomicBoolean(false)
    @Volatile
    private var prefetchDeferred: kotlinx.coroutines.CompletableDeferred<Unit> = kotlinx.coroutines.CompletableDeferred()

    private suspend fun awaitPrefetchCompletion() {
        if (!prefetchCompleted.get()) {
            prefetchDeferred.await()
        }
    }
    
    // ==================== Cache Storage ====================
    
    // Banners cache (by placement)
    private val _bannersByPlacement = MutableStateFlow<Map<String, List<Banner>>>(emptyMap())
    val bannersByPlacement: StateFlow<Map<String, List<Banner>>> = _bannersByPlacement
    
    // For backward compatibility
    private val _banners = MutableStateFlow<List<Banner>>(emptyList())
    val banners: StateFlow<List<Banner>> = _banners
    
    // Category caches by type (includes subcategories)
    private val _servicesCategories = MutableStateFlow<List<Category>>(emptyList())
    val servicesCategories: StateFlow<List<Category>> = _servicesCategories
    
    private val _businessCategories = MutableStateFlow<List<Category>>(emptyList())
    val businessCategories: StateFlow<List<Category>> = _businessCategories
    
    private val _jobsCategories = MutableStateFlow<List<Category>>(emptyList())
    val jobsCategories: StateFlow<List<Category>> = _jobsCategories
    
    // Old categories cache (for used/second-hand items)
    private val _oldCategories = MutableStateFlow<List<OldCategory>>(emptyList())
    val oldCategories: StateFlow<List<OldCategory>> = _oldCategories
    
    // Old subcategories indexed by parent ID for quick lookup
    private val _oldSubcategoriesByParent = MutableStateFlow<Map<Int, List<OldCategory>>>(emptyMap())
    val oldSubcategoriesByParent: StateFlow<Map<Int, List<OldCategory>>> = _oldSubcategoriesByParent
    
    // Subcategories indexed by parent ID for quick lookup
    private val _subcategoriesByParent = MutableStateFlow<Map<Int, List<Category>>>(emptyMap())
    val subcategoriesByParent: StateFlow<Map<Int, List<Category>>> = _subcategoriesByParent
    
    // Listings cache by type
    private val _servicesListings = MutableStateFlow<List<Listing>>(emptyList())
    val servicesListings: StateFlow<List<Listing>> = _servicesListings
    
    private val _businessListings = MutableStateFlow<List<Listing>>(emptyList())
    val businessListings: StateFlow<List<Listing>> = _businessListings
    
    private val _jobsListings = MutableStateFlow<List<Listing>>(emptyList())
    val jobsListings: StateFlow<List<Listing>> = _jobsListings
    
    // Shop products cache (for selling screen)
    private val _shopProducts = MutableStateFlow<List<ShopProduct>>(emptyList())
    val shopProducts: StateFlow<List<ShopProduct>> = _shopProducts
    
    // Old products cache (for Buy/Sell Old section - condition='old')
    private val _oldProducts = MutableStateFlow<List<ShopProduct>>(emptyList())
    val oldProducts: StateFlow<List<ShopProduct>> = _oldProducts
    
    // Cities cache
    private val _cities = MutableStateFlow<List<City>>(emptyList())
    val cities: StateFlow<List<City>> = _cities
    
    // Loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading
    
    private var lastFetchTime = 0L
    private fun cacheValidityMs(): Long =
        com.hingoli.core.config.HingoliRemoteConfigStore.current.appSettings.memoryCacheMins.coerceAtLeast(1) * 60_000L
    private fun silentRefreshMinAgeMs(): Long =
        com.hingoli.core.config.HingoliRemoteConfigStore.current.appSettings.silentRefreshMins.coerceAtLeast(1) * 60_000L
    private fun bannerCacheDurationMs(): Long =
        com.hingoli.core.config.HingoliRemoteConfigStore.current.appSettings.bannerCacheHours.coerceAtLeast(1) * 3_600_000L
    
    // Dedicated tag for cache debugging - filter with "tag:CacheDebug" in Logcat
    private val CACHE_TAG = "CacheDebug"
    
    /**
     * Check if cache is valid (has data AND not expired)
     */
    fun isCacheValid(): Boolean {
        val hasData = prefetchCompleted.get() && 
                      (_servicesListings.value.isNotEmpty() || 
                       _businessListings.value.isNotEmpty() || 
                       _shopProducts.value.isNotEmpty())
        val elapsedMs = System.currentTimeMillis() - lastFetchTime
        val elapsedMins = elapsedMs / 60000
        val notExpired = elapsedMs < cacheValidityMs()
        val isValid = hasData && notExpired
        
        Log.d(CACHE_TAG, "📊 Cache check: hasData=$hasData, age=${elapsedMins}min, notExpired=$notExpired, isValid=$isValid")
        return isValid
    }
    
    /**
     * Ensure data is fresh - refreshes if cache is stale or empty.
     * This should be called before loading data from cache.
     */
    suspend fun ensureDataFresh(city: String? = null) {
        if (!isCacheValid()) {
            Log.d(CACHE_TAG, "🔄 Cache STALE or EMPTY - triggering API refresh...")
            Log.d(TAG, "🔄 Cache stale or empty, refreshing data...")
            // Reset atomic flags to allow re-fetch
            prefetchDeferred = kotlinx.coroutines.CompletableDeferred()
            prefetchStarted.set(false)
            prefetchCompleted.set(false)
            prefetchAllData(city)
            Log.d(CACHE_TAG, "✅ API refresh completed, cache updated")
        } else {
            Log.d(CACHE_TAG, "✅ Cache VALID - using cached data")
        }
    }
    
    /**
     * Silent stale-while-revalidate background refresh.
     * NEVER clears existing in-memory data and NEVER blocks UI — updates StateFlows & disk cache seamlessly.
     */
    suspend fun refreshSilentlyInBackground(city: String? = null, force: Boolean = false): Boolean {
        if (!force && lastFetchTime > 0L && (System.currentTimeMillis() - lastFetchTime) < silentRefreshMinAgeMs()) {
            return false
        }
        if (!isRefreshingBg.compareAndSet(false, true)) {
            return false
        }
        return try {
            val response = apiService.prefetch(city)
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()?.data
                if (data != null) {
                    val newSubcats = mutableMapOf<Int, List<Category>>()
                    fun processSilent(cats: List<com.hingoli.hub.data.model.CategoryWithSubcategories>): List<Category> {
                        val flat = mutableListOf<Category>()
                        cats.forEach { cw ->
                            flat.add(cw.toCategory())
                            cw.subcategories?.let { subs ->
                                flat.addAll(subs)
                                newSubcats[cw.categoryId] = subs
                            }
                        }
                        return flat
                    }
                    _servicesCategories.value = processSilent(data.categories.services)
                    _businessCategories.value = processSilent(data.categories.business)
                    _jobsCategories.value = processSilent(data.categories.jobs)
                    _subcategoriesByParent.value = newSubcats

                    val oldCats = data.categories.old ?: emptyList()
                    _oldCategories.value = oldCats.filter { it.parentId == null }
                    _oldSubcategoriesByParent.value = oldCats.filter { it.parentId != null }.groupBy { it.parentId!! }

                    _servicesListings.value = data.listings.services
                    _businessListings.value = data.listings.business
                    _jobsListings.value = data.listings.jobs

                    val bannersMap = mapOf(
                        "home_top" to data.banners.homeTop,
                        "home_bottom" to data.banners.homeBottom,
                        "services_top" to data.banners.servicesTop,
                        "services_bottom" to data.banners.servicesBottom,
                        "business_top" to data.banners.businessTop,
                        "business_bottom" to data.banners.businessBottom,
                        "selling_top" to data.banners.sellingTop,
                        "selling_bottom" to data.banners.sellingBottom,
                        "jobs_top" to data.banners.jobsTop,
                        "jobs_bottom" to data.banners.jobsBottom,
                        "listing_detail_bottom" to data.banners.listingDetailBottom,
                        "category_bottom" to data.banners.categoryBottom,
                        "search_bottom" to data.banners.searchBottom
                    )
                    _bannersByPlacement.value = bannersMap
                    _banners.value = data.banners.homeTop
                    saveBannersToCache(bannersMap)

                    _shopProducts.value = data.shopProducts ?: emptyList()
                    _oldProducts.value = data.oldProducts ?: emptyList()
                    _cities.value = data.cities
                    lastFetchTime = System.currentTimeMillis()
                    prefetchCompleted.set(true)
                    prefetchDeferred.complete(Unit)
                    savePrefetchToCache()
                    Log.d(TAG, "✅ Silent background refresh completed")
                    true
                } else false
            } else false
        } catch (e: Exception) {
            Log.w(TAG, "Silent background refresh skipped: ${e.message}")
            false
        } finally {
            isRefreshingBg.set(false)
        }
    }

    /**
     * Prefetch ALL data with a single API call.
     * Uses AtomicBoolean to ensure only one prefetch runs.
     */
    suspend fun prefetchAllData(city: String? = null) {
        // Quick check - if already started by another caller, just await completion
        if (!prefetchStarted.compareAndSet(false, true)) {
            Log.d(TAG, "⏳ Prefetch already started, awaiting completion...")
            awaitPrefetchCompletion()
            return
        }
        
        _isLoading.value = true
        Log.d(TAG, "🚀 Prefetching ALL data with single API call...")
        
        try {
            // Make single API call to get everything — ALWAYS refresh banners from server on prefetch
            val response = apiService.prefetch(city)
            
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()?.data
                if (data != null) {
                    // Process categories with embedded subcategories
                    processCategoriesWithSubcats(data.categories.services, "services") { _servicesCategories.value = it }
                    processCategoriesWithSubcats(data.categories.business, "business") { _businessCategories.value = it }
                    processCategoriesWithSubcats(data.categories.jobs, "jobs") { _jobsCategories.value = it }
                    
                    // Process old_categories (for used/second-hand items)
                    val oldCats = data.categories.old ?: emptyList()
                    _oldCategories.value = oldCats.filter { it.parentId == null }
                    val oldSubcatsMap = oldCats.filter { it.parentId != null }
                        .groupBy { it.parentId!! }
                    _oldSubcategoriesByParent.value = oldSubcatsMap
                    Log.d(TAG, "📦 Cached ${_oldCategories.value.size} old categories, ${oldSubcatsMap.size} subcategory groups")
                    
                    // Store listings
                    _servicesListings.value = data.listings.services
                    _businessListings.value = data.listings.business
                    _jobsListings.value = data.listings.jobs
                    
                    // Store fresh banners & persist for instant cold-start hydration
                    val bannersMap = mapOf(
                        "home_top" to data.banners.homeTop,
                        "home_bottom" to data.banners.homeBottom,
                        "services_top" to data.banners.servicesTop,
                        "services_bottom" to data.banners.servicesBottom,
                        "business_top" to data.banners.businessTop,
                        "business_bottom" to data.banners.businessBottom,
                        "selling_top" to data.banners.sellingTop,
                        "selling_bottom" to data.banners.sellingBottom,
                        "jobs_top" to data.banners.jobsTop,
                        "jobs_bottom" to data.banners.jobsBottom,
                        "listing_detail_bottom" to data.banners.listingDetailBottom,
                        "category_bottom" to data.banners.categoryBottom,
                        "search_bottom" to data.banners.searchBottom
                    )
                    _bannersByPlacement.value = bannersMap
                    _banners.value = data.banners.homeTop
                    saveBannersToCache(bannersMap)
                    
                    // Store shop products (handle null from API)
                    _shopProducts.value = data.shopProducts ?: emptyList()
                    
                    // Store old products (condition='old' for Buy/Sell Old section)
                    _oldProducts.value = data.oldProducts ?: emptyList()
                    
                    // Store cities
                    _cities.value = data.cities
                    
                    lastFetchTime = System.currentTimeMillis()
                    Log.d(TAG, "✅ Prefetch complete - loaded ${data.cities.size} cities, " +
                            "${_shopProducts.value.size} shop products, " +
                            "${_oldProducts.value.size} old products, " +
                            "${_servicesCategories.value.size} service cats, " +
                            "${_subcategoriesByParent.value.size} parents with subcats")
                    
                    // Save to offline cache for instant cold-start & offline access
                    savePrefetchToCache()
                }
            } else {
                Log.e(TAG, "Prefetch failed: ${response.message()}")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Prefetch error: ${e.message}", e)
            
            // OFFLINE MODE: Try loading from 24-hour cache if network fails
            if (loadPrefetchFromCache()) {
                Log.d(TAG, "📶 Network failed, using offline cache")
            } else {
                Log.w(TAG, "⚠️ No offline cache available")
            }
        } finally {
            _isLoading.value = false
            prefetchCompleted.set(true)
            prefetchDeferred.complete(Unit)
        }
    }
    
    /**
     * Process categories with embedded subcategories
     */
    private fun processCategoriesWithSubcats(
        categoriesWithSubs: List<com.hingoli.hub.data.model.CategoryWithSubcategories>,
        type: String,
        setter: (List<Category>) -> Unit
    ) {
        val allCategories = mutableListOf<Category>()
        val subcatsMap = _subcategoriesByParent.value.toMutableMap()
        
        categoriesWithSubs.forEach { catWithSubs ->
            // Add parent category
            val parent = catWithSubs.toCategory()
            allCategories.add(parent)
            
            // Add subcategories and index by parent
            catWithSubs.subcategories?.let { subs ->
                allCategories.addAll(subs)
                subcatsMap[catWithSubs.categoryId] = subs
            }
        }
        
        setter(allCategories)
        _subcategoriesByParent.value = subcatsMap
    }
    
    // ==================== Banner 24-hour Cache ====================
    
    private suspend fun loadBannersFromCache(): Map<String, List<Banner>>? {
        try {
            val prefs = dataStore.data.first()
            val lastFetch = prefs[LAST_BANNERS_FETCH] ?: 0L
            val now = System.currentTimeMillis()
            
            if (now - lastFetch < bannerCacheDurationMs()) {
                val json = prefs[CACHED_BANNERS_JSON] ?: return null
                val cached = gson.fromJson(json, CachedBanners::class.java)
                return cached?.banners?.takeIf { it.isNotEmpty() }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading banners from cache: ${e.message}")
        }
        return null
    }
    
    private suspend fun saveBannersToCache(banners: Map<String, List<Banner>>) {
        try {
            val json = gson.toJson(CachedBanners(banners))
            dataStore.edit { prefs ->
                prefs[LAST_BANNERS_FETCH] = System.currentTimeMillis()
                prefs[CACHED_BANNERS_JSON] = json
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saving banners to cache: ${e.message}")
        }
    }
    
    private data class CachedBanners(
        @com.google.gson.annotations.SerializedName("banners")
        val banners: Map<String, List<Banner>>? = null
    )
    
    // ==================== Offline Mode Cache ====================
    
    // ==================== Stale-While-Revalidate Disk Hydration ====================

    data class HomeExtrasCache(
        @com.google.gson.annotations.SerializedName("popularBusinesses")
        val popularBusinesses: List<com.hingoli.hub.data.model.BusinessDirectoryItem>? = emptyList(),
        @com.google.gson.annotations.SerializedName("featuredPlots")
        val featuredPlots: List<com.hingoli.hub.data.model.RealEstateListingItem>? = emptyList(),
        @com.google.gson.annotations.SerializedName("sellOldItems")
        val sellOldItems: List<com.hingoli.hub.data.model.SellOldItem>? = emptyList(),
        @com.google.gson.annotations.SerializedName("liveTickerItems")
        val liveTickerItems: List<com.hingoli.hub.data.model.CityLiveRateItem>? = emptyList()
    )

    private val homeExtrasPrefs by lazy {
        context.getSharedPreferences("hc_home_extras_cache", Context.MODE_PRIVATE)
    }

    fun loadHomeExtrasCache(): HomeExtrasCache? {
        return runCatching {
            val raw = homeExtrasPrefs.getString("json_v2", null) ?: return null
            val parsed = gson.fromJson(raw, HomeExtrasCache::class.java) ?: return null
            HomeExtrasCache(
                popularBusinesses = parsed.popularBusinesses.orEmpty(),
                featuredPlots = parsed.featuredPlots.orEmpty(),
                sellOldItems = parsed.sellOldItems.orEmpty(),
                liveTickerItems = parsed.liveTickerItems.orEmpty()
            )
        }.getOrNull()
    }

    fun saveHomeExtrasCache(
        popularBusinesses: List<com.hingoli.hub.data.model.BusinessDirectoryItem>? = null,
        featuredPlots: List<com.hingoli.hub.data.model.RealEstateListingItem>? = null,
        sellOldItems: List<com.hingoli.hub.data.model.SellOldItem>? = null,
        liveTickerItems: List<com.hingoli.hub.data.model.CityLiveRateItem>? = null
    ) {
        runCatching {
            val existing = loadHomeExtrasCache() ?: HomeExtrasCache()
            val merged = existing.copy(
                popularBusinesses = popularBusinesses ?: existing.popularBusinesses.orEmpty(),
                featuredPlots = featuredPlots ?: existing.featuredPlots.orEmpty(),
                sellOldItems = sellOldItems ?: existing.sellOldItems.orEmpty(),
                liveTickerItems = liveTickerItems ?: existing.liveTickerItems.orEmpty()
            )
            homeExtrasPrefs.edit()
                .remove("json")
                .putString("json_v2", gson.toJson(merged))
                .apply()
        }
    }

    // ==================== CityPulse & PrintRates Disk Cache (instant load + silent refresh) ====================

    fun loadCityPulseCache(): com.hingoli.hub.data.model.CityPulseResponse? {
        return runCatching {
            val raw = homeExtrasPrefs.getString("city_pulse_json", null) ?: return null
            gson.fromJson(raw, com.hingoli.hub.data.model.CityPulseResponse::class.java)
        }.getOrNull()
    }

    fun saveCityPulseCache(data: com.hingoli.hub.data.model.CityPulseResponse) {
        runCatching {
            homeExtrasPrefs.edit().putString("city_pulse_json", gson.toJson(data)).apply()
            if (data.tickerItems.isNotEmpty()) {
                saveHomeExtrasCache(liveTickerItems = data.tickerItems)
            }
        }
    }

    fun loadPrintRatesCache(): List<com.hingoli.hub.data.model.PrintRateRule> {
        return runCatching {
            val raw = homeExtrasPrefs.getString("print_rates_json", null) ?: return emptyList()
            val arr = gson.fromJson(raw, Array<com.hingoli.hub.data.model.PrintRateRule>::class.java)
            arr?.toList().orEmpty()
        }.getOrDefault(emptyList())
    }

    fun savePrintRatesCache(rates: List<com.hingoli.hub.data.model.PrintRateRule>) {
        runCatching {
            homeExtrasPrefs.edit().putString("print_rates_json", gson.toJson(rates)).apply()
        }
    }

    /**
     * Immediately hydrate all in-memory StateFlows from persisted disk cache on cold start
     * so every tab renders instantaneously while fresh data refreshes silently in background.
     */
    suspend fun hydrateCacheFromDisk(): Boolean {
        if (prefetchCompleted.get() && _servicesListings.value.isNotEmpty()) return true
        val loaded = loadPrefetchFromCache()
        val banners = loadBannersFromCache()
        if (banners != null && _bannersByPlacement.value.isEmpty()) {
            _bannersByPlacement.value = banners
            _banners.value = banners["home_top"] ?: emptyList()
        }
        if (loaded) {
            prefetchCompleted.set(true)
        }
        return loaded
    }

    /**
     * Data class for persisting full prefetch data to DataStore for instant cold start & offline mode
     */
    private data class CachedPrefetchData(
        @com.google.gson.annotations.SerializedName("servicesListings")
        val servicesListings: List<Listing>? = emptyList(),
        @com.google.gson.annotations.SerializedName("businessListings")
        val businessListings: List<Listing>? = emptyList(),
        @com.google.gson.annotations.SerializedName("jobsListings")
        val jobsListings: List<Listing>? = emptyList(),
        @com.google.gson.annotations.SerializedName("shopProducts")
        val shopProducts: List<ShopProduct>? = emptyList(),
        @com.google.gson.annotations.SerializedName("oldProducts")
        val oldProducts: List<ShopProduct>? = emptyList(),
        @com.google.gson.annotations.SerializedName("cities")
        val cities: List<City>? = emptyList(),
        @com.google.gson.annotations.SerializedName("servicesCategories")
        val servicesCategories: List<Category>? = null,
        @com.google.gson.annotations.SerializedName("businessCategories")
        val businessCategories: List<Category>? = null,
        @com.google.gson.annotations.SerializedName("jobsCategories")
        val jobsCategories: List<Category>? = null,
        @com.google.gson.annotations.SerializedName("oldCategories")
        val oldCategories: List<OldCategory>? = null,
        @com.google.gson.annotations.SerializedName("subcategoriesByParent")
        val subcategoriesByParent: Map<Int, List<Category>>? = null,
        @com.google.gson.annotations.SerializedName("oldSubcategoriesByParent")
        val oldSubcategoriesByParent: Map<Int, List<OldCategory>>? = null
    )
    
    /**
     * Load prefetch data from disk cache (7-day stale-while-revalidate validity)
     * Returns true if data was loaded successfully
     */
    private suspend fun loadPrefetchFromCache(): Boolean {
        try {
            val prefs = dataStore.data.first()
            val lastPrefetch = prefs[LAST_PREFETCH_TIME] ?: 0L
            val now = System.currentTimeMillis()
            
            if (now - lastPrefetch < OFFLINE_CACHE_DURATION_MS) {
                val json = prefs[PREFETCH_DATA_JSON] ?: return false
                val cached = gson.fromJson(json, CachedPrefetchData::class.java) ?: return false
                val svcList = cached.servicesListings.orEmpty()
                val bizList = cached.businessListings.orEmpty()
                val jobsList = cached.jobsListings.orEmpty()
                val shopList = cached.shopProducts.orEmpty()
                val oldList = cached.oldProducts.orEmpty()
                val cityList = cached.cities.orEmpty()
                
                // Restore listings, products, cities & all categories/subcategories
                if (svcList.isNotEmpty()) _servicesListings.value = svcList
                if (bizList.isNotEmpty()) _businessListings.value = bizList
                if (jobsList.isNotEmpty()) _jobsListings.value = jobsList
                if (shopList.isNotEmpty()) _shopProducts.value = shopList
                if (oldList.isNotEmpty()) _oldProducts.value = oldList
                if (cityList.isNotEmpty()) _cities.value = cityList
                cached.servicesCategories?.takeIf { it.isNotEmpty() }?.let { _servicesCategories.value = it }
                cached.businessCategories?.takeIf { it.isNotEmpty() }?.let { _businessCategories.value = it }
                cached.jobsCategories?.takeIf { it.isNotEmpty() }?.let { _jobsCategories.value = it }
                cached.oldCategories?.takeIf { it.isNotEmpty() }?.let { _oldCategories.value = it }
                cached.subcategoriesByParent?.takeIf { it.isNotEmpty() }?.let { _subcategoriesByParent.value = it }
                cached.oldSubcategoriesByParent?.takeIf { it.isNotEmpty() }?.let { _oldSubcategoriesByParent.value = it }
                
                lastFetchTime = lastPrefetch
                Log.d(TAG, "Hydrated disk cache: ${svcList.size} services, ${cached.servicesCategories?.size ?: 0} svc cats, ${shopList.size} products")
                return svcList.isNotEmpty() || shopList.isNotEmpty() || !cached.servicesCategories.isNullOrEmpty()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading prefetch from cache: ${e.message}")
        }
        return false
    }
    
    /**
     * Save full prefetch data (including categories & subcategories) to DataStore
     */
    private suspend fun savePrefetchToCache() {
        try {
            val data = CachedPrefetchData(
                servicesListings = _servicesListings.value,
                businessListings = _businessListings.value,
                jobsListings = _jobsListings.value,
                shopProducts = _shopProducts.value,
                oldProducts = _oldProducts.value,
                cities = _cities.value,
                servicesCategories = _servicesCategories.value,
                businessCategories = _businessCategories.value,
                jobsCategories = _jobsCategories.value,
                oldCategories = _oldCategories.value,
                subcategoriesByParent = _subcategoriesByParent.value,
                oldSubcategoriesByParent = _oldSubcategoriesByParent.value
            )
            val json = gson.toJson(data)
            dataStore.edit { prefs ->
                prefs[LAST_PREFETCH_TIME] = System.currentTimeMillis()
                prefs[PREFETCH_DATA_JSON] = json
            }
            Log.d(TAG, "Saved full prefetch snapshot to disk cache")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving prefetch to cache: ${e.message}")
        }
    }

    // ==================== Force Refresh ====================
    
    suspend fun refreshAll(city: String? = null) {
        // Reset flags
        prefetchDeferred = kotlinx.coroutines.CompletableDeferred()
        prefetchStarted.set(false)
        prefetchCompleted.set(false)
        lastFetchTime = 0L
        
        // Clear banner cache to force refresh
        dataStore.edit { prefs ->
            prefs[LAST_BANNERS_FETCH] = 0L
        }
        
        prefetchAllData(city)
    }
    
    // ==================== Public Accessors ====================
    
    /**
     * Get cached listings by type
     */
    suspend fun getListings(type: String, city: String? = null, forceRefresh: Boolean = false): List<Listing> {
        if (!prefetchCompleted.get()) {
            Log.d(TAG, "⏳ Waiting for prefetch to complete...")
            awaitPrefetchCompletion()
        }
        
        return when (type) {
            "services" -> _servicesListings.value
            "business" -> _businessListings.value
            "jobs" -> _jobsListings.value
            else -> emptyList()
        }
    }
    
    /**
     * Get cached categories by type (includes parent and subcategories)
     */
    suspend fun getCategories(type: String): List<Category> {
        if (!prefetchCompleted.get()) {
            Log.d(TAG, "⏳ Waiting for prefetch to complete...")
            awaitPrefetchCompletion()
        }
        
        return when (type) {
            "services" -> _servicesCategories.value
            "business" -> _businessCategories.value
            "jobs" -> _jobsCategories.value
            else -> emptyList()
        }
    }
    
    /**
     * Get subcategories for a parent category ID
     */
    fun getSubcategoriesForParent(parentId: Int): List<Category> {
        return _subcategoriesByParent.value[parentId] ?: emptyList()
    }
    
    /**
     * Get cached banners (home_top placement)
     */
    suspend fun getBanners(): List<Banner> {
        awaitPrefetchCompletion()
        return _banners.value
    }
    
    /**
     * Get banners for a specific placement
     */
    suspend fun getBannersForPlacement(placement: String): List<Banner> {
        awaitPrefetchCompletion()
        return _bannersByPlacement.value[placement] ?: emptyList()
    }
    
    /**
     * Get cached cities
     */
    suspend fun getCities(): List<City> {
        awaitPrefetchCompletion()
        return _cities.value
    }
    
    /**
     * Get cached shop products (for selling feed)
     */
    suspend fun getShopProducts(): List<ShopProduct> {
        awaitPrefetchCompletion()
        return _shopProducts.value
    }
    
    /**
     * Get cached old products (for Buy/Sell Old section)
     */
    suspend fun getOldProducts(): List<ShopProduct> {
        awaitPrefetchCompletion()
        return _oldProducts.value
    }
    
    /**
     * Get shop categories (for NEW products)
     * These are fetched from API, not prefetched.
     */
    suspend fun getShopCategories(): List<ShopCategory> {
        return try {
            val response = apiService.getShopCategories(level = 1)
            if (response.isSuccessful && response.body()?.success == true) {
                response.body()?.data ?: emptyList()
            } else {
                Log.e(TAG, "Failed to fetch shop categories: ${response.message()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching shop categories: ${e.message}", e)
            emptyList()
        }
    }
    
    /**
     * Get subcategories for a shop category (for NEW products)
     */
    suspend fun getShopSubcategories(parentId: Int): List<ShopCategory> {
        return try {
            val response = apiService.getShopSubcategories(parentId)
            if (response.isSuccessful && response.body()?.success == true) {
                response.body()?.data ?: emptyList()
            } else {
                Log.e(TAG, "Failed to fetch shop subcategories: ${response.message()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching shop subcategories: ${e.message}", e)
            emptyList()
        }
    }
    
    // ==================== OLD CATEGORIES (C2C marketplace) ====================
    
    /**
     * Get old categories (for used/second-hand items)
     * Uses prefetch cache if available, falls back to API call
     */
    suspend fun getOldCategories(): List<OldCategory> {
        // Wait for prefetch to complete
        if (!prefetchCompleted.get()) {
            Log.d(TAG, "⏳ Waiting for prefetch to complete for old categories...")
            awaitPrefetchCompletion()
        }
        
        // Return cached categories if available
        if (_oldCategories.value.isNotEmpty()) {
            Log.d(TAG, "📦 Using cached old categories: ${_oldCategories.value.size}")
            return _oldCategories.value
        }
        
        // Fallback to API if cache is empty
        Log.d(TAG, "🌐 Fetching old categories from API (cache empty)")
        return try {
            val response = apiService.getOldCategories(level = 1)
            if (response.isSuccessful && response.body()?.success == true) {
                val categories = response.body()?.data ?: emptyList()
                _oldCategories.value = categories.filter { it.parentId == null }
                categories.filter { it.parentId == null }
            } else {
                Log.e(TAG, "Failed to fetch old categories: ${response.message()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching old categories: ${e.message}", e)
            emptyList()
        }
    }
    
    /**
     * Get old subcategories for a parent category
     * Uses prefetch cache if available, falls back to API call
     */
    suspend fun getOldSubcategories(parentId: Int): List<OldCategory> {
        // Wait for prefetch to complete
        if (!prefetchCompleted.get()) {
            Log.d(TAG, "⏳ Waiting for prefetch to complete for old subcategories...")
            awaitPrefetchCompletion()
        }
        
        // Return cached subcategories if available
        val cached = _oldSubcategoriesByParent.value[parentId]
        if (cached != null) {
            Log.d(TAG, "📦 Using cached old subcategories for parent $parentId: ${cached.size}")
            return cached
        }
        
        // Fallback to API if not in cache
        Log.d(TAG, "🌐 Fetching old subcategories from API for parent $parentId")
        return try {
            val response = apiService.getOldSubcategories(parentId)
            if (response.isSuccessful && response.body()?.success == true) {
                val subcats = response.body()?.data ?: emptyList()
                // Update cache
                val updatedMap = _oldSubcategoriesByParent.value.toMutableMap()
                updatedMap[parentId] = subcats
                _oldSubcategoriesByParent.value = updatedMap
                subcats
            } else {
                Log.e(TAG, "Failed to fetch old subcategories: ${response.message()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching old subcategories: ${e.message}", e)
            emptyList()
        }
    }
    
    /**
     * Get old products with filters
     */
    suspend fun getOldProductsList(
        categoryId: Int? = null,
        city: String? = null,
        condition: String? = null,
        search: String? = null,
        page: Int = 1
    ): List<OldProduct> {
        return try {
            val response = apiService.getOldProducts(
                categoryId = categoryId,
                city = city,
                condition = condition,
                search = search,
                page = page
            )
            if (response.isSuccessful && response.body()?.success == true) {
                response.body()?.data?.products ?: emptyList()
            } else {
                Log.e(TAG, "Failed to fetch old products: ${response.message()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching old products: ${e.message}", e)
            emptyList()
        }
    }
    
    /**
     * Get single old product by ID
     */
    suspend fun getOldProductById(productId: Long): OldProduct? {
        return try {
            val response = apiService.getOldProductById(productId)
            if (response.isSuccessful && response.body()?.success == true) {
                response.body()?.data
            } else {
                Log.e(TAG, "Failed to fetch old product: ${response.message()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching old product: ${e.message}", e)
            null
        }
    }
    
    /**
     * Clear all cache (including DataStore persistence)
     */
    suspend fun clearCache() {
        prefetchStarted.set(false)
        prefetchCompleted.set(false)
        lastFetchTime = 0L
        
        _banners.value = emptyList()
        _bannersByPlacement.value = emptyMap()
        _servicesCategories.value = emptyList()
        _businessCategories.value = emptyList()
        _jobsCategories.value = emptyList()
        _oldCategories.value = emptyList()
        _oldSubcategoriesByParent.value = emptyMap()
        _subcategoriesByParent.value = emptyMap()
        _servicesListings.value = emptyList()
        _businessListings.value = emptyList()
        _jobsListings.value = emptyList()
        _shopProducts.value = emptyList()
        _oldProducts.value = emptyList()
        _cities.value = emptyList()
        
        // Clear DataStore persistence as well
        try {
            dataStore.edit { prefs ->
                prefs.remove(LAST_PREFETCH_TIME)
                prefs.remove(PREFETCH_DATA_JSON)
            }
            Log.d(TAG, "🗑️ Cache cleared (including DataStore)")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing DataStore: ${e.message}")
        }
    }
    
    /**
     * Delete a product (selling item) from shop_products
     * Calls DELETE /products/{id}
     */
    suspend fun deleteProduct(productId: Long): Result<Unit> {
        return try {
            android.util.Log.d("DebugDelete", "deleteProduct called with productId: $productId")
            val response = apiService.deleteBusinessProduct(productId)
            android.util.Log.d("DebugDelete", "API Response - code: ${response.code()}, success: ${response.body()?.success}, message: ${response.body()?.message}")
            if (response.isSuccessful && response.body()?.success == true) {
                // Remove from local cache
                _shopProducts.value = _shopProducts.value.filter { it.productId != productId }
                _oldProducts.value = _oldProducts.value.filter { it.productId != productId }
                Result.success(Unit)
            } else {
                val errorMsg = response.body()?.message ?: response.errorBody()?.string() ?: "Failed to delete product"
                android.util.Log.d("DebugDelete", "Delete API error: $errorMsg")
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            android.util.Log.d("DebugDelete", "Delete exception: ${e.message}")
            Result.failure(e)
        }
    }
    
    /**
     * Delete old product from old_products table
     */
    suspend fun deleteOldProduct(productId: Long): Result<Unit> {
        return try {
            android.util.Log.d("DebugDelete", "deleteOldProduct called with productId: $productId")
            val response = apiService.deleteOldProduct(productId)
            android.util.Log.d("DebugDelete", "API Response - code: ${response.code()}, success: ${response.body()?.success}, message: ${response.body()?.message}")
            if (response.isSuccessful && response.body()?.success == true) {
                // Remove from local cache
                _oldProducts.value = _oldProducts.value.filter { it.productId != productId }
                Result.success(Unit)
            } else {
                val errorMsg = response.body()?.message ?: response.errorBody()?.string() ?: "Failed to delete old product"
                android.util.Log.d("DebugDelete", "Delete API error: $errorMsg")
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            android.util.Log.d("DebugDelete", "Delete exception: ${e.message}")
            Result.failure(e)
        }
    }
}
