package com.hingoli.hub.ui.old

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.model.OldProduct
import com.hingoli.hub.data.model.ShopProduct
import com.hingoli.hub.data.repository.SharedDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class BazaarSortOption(val labelMr: String, val labelEn: String) {
    POPULAR("लोकप्रिय", "Popular"),
    DISCOUNT("जास्त सूट", "Max Discount"),
    PRICE_LOW("कमी किंमत", "Price: Low-High"),
    PRICE_HIGH("जास्त किंमत", "Price: High-Low")
}

data class OldProductListUiState(
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val error: String? = null,
    val allProducts: List<ShopProduct> = emptyList(),
    val filteredProducts: List<ShopProduct> = emptyList(),
    val selectedCategoryId: Int = -1,
    val searchQuery: String = "",
    val sortOption: BazaarSortOption = BazaarSortOption.POPULAR,
    val hotDealsOnly: Boolean = false,
    val isShowingFallbackCatalog: Boolean = false
)

@HiltViewModel
class OldProductListViewModel @Inject constructor(
    private val apiService: ApiService,
    private val sharedDataRepository: SharedDataRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OldProductListUiState())
    val uiState: StateFlow<OldProductListUiState> = _uiState.asStateFlow()

    private var loadedForCategory: Int? = null
    private var nextPageToLoad: Int = 1
    private var totalPagesAvailable: Int = 1

    fun loadProducts(categoryId: Int, categoryName: String) {
        if (loadedForCategory == categoryId && _uiState.value.allProducts.isNotEmpty()) {
            return
        }
        loadedForCategory = categoryId
        nextPageToLoad = 1
        totalPagesAvailable = 1
        _uiState.value = _uiState.value.copy(
            isLoading = true,
            isLoadingMore = false,
            hasMore = false,
            error = null,
            selectedCategoryId = categoryId,
            hotDealsOnly = categoryId == -1 && categoryName.contains("डील्स", ignoreCase = true)
        )

        viewModelScope.launch {
            try {
                // Load initial batch of 100 products (pages 1..2 of 50)
                val cached = runCatching { sharedDataRepository.getShopProducts() }.getOrDefault(emptyList())
                var pages = 1
                val apiProducts = runCatching {
                    val p1 = apiService.getShopProducts(page = 1, perPage = 50)
                    val body1 = if (p1.isSuccessful && p1.body()?.success == true) p1.body()?.data else null
                    val combined = (body1?.products ?: emptyList()).toMutableList()
                    pages = body1?.pagination?.totalPages ?: 1
                    if (pages >= 2) {
                        val p2 = apiService.getShopProducts(page = 2, perPage = 50)
                        val batch2 = if (p2.isSuccessful && p2.body()?.success == true) {
                            p2.body()?.data?.products.orEmpty()
                        } else {
                            emptyList()
                        }
                        combined.addAll(batch2)
                    }
                    combined
                }.getOrDefault(emptyList())

                totalPagesAvailable = pages
                nextPageToLoad = 3
                var catalog = if (apiProducts.isNotEmpty()) {
                    apiProducts.distinctBy { it.productId }
                } else {
                    cached.take(100).distinctBy { it.productId }
                }

                // Legacy positive categoryId support if catalog is empty or categoryId > 0
                if (categoryId > 0 && catalog.none { it.categoryId == categoryId || it.shopCategoryId == categoryId }) {
                    val legacyItems = runCatching {
                        sharedDataRepository.getOldProductsList(categoryId = categoryId, page = 1)
                    }.getOrDefault(emptyList())
                    if (legacyItems.isNotEmpty()) {
                        catalog = (catalog + legacyItems.map { it.toShopProduct(categoryId) })
                            .distinctBy { it.productId }
                    }
                }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    hasMore = nextPageToLoad <= totalPagesAvailable,
                    allProducts = catalog
                )
                applyFiltersAndSort()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load Bazaar products"
                )
            }
        }
    }

    /**
     * Loads the next batch of up to 100 products (2 pages x 50) when user reaches the end of the grid.
     */
    fun loadMoreProducts() {
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMore || nextPageToLoad > totalPagesAvailable) return
        _uiState.value = current.copy(isLoadingMore = true)

        viewModelScope.launch {
            try {
                val startPage = nextPageToLoad
                val endPage = minOf(startPage + 1, totalPagesAvailable)
                val newItems = mutableListOf<ShopProduct>()
                var fetchedPages = 0
                for (page in startPage..endPage) {
                    val res = apiService.getShopProducts(page = page, perPage = 50)
                    val body = if (res.isSuccessful && res.body()?.success == true) res.body()?.data else null
                    val batch = body?.products.orEmpty()
                    body?.pagination?.totalPages?.let { tp -> totalPagesAvailable = tp }
                    fetchedPages++
                    if (batch.isEmpty()) break
                    newItems.addAll(batch)
                }
                nextPageToLoad = startPage + fetchedPages
                val merged = (_uiState.value.allProducts + newItems).distinctBy { it.productId }
                _uiState.value = _uiState.value.copy(
                    isLoadingMore = false,
                    hasMore = nextPageToLoad <= totalPagesAvailable && newItems.isNotEmpty(),
                    allProducts = merged
                )
                applyFiltersAndSort()
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(isLoadingMore = false)
            }
        }
    }

    fun selectCategory(categoryId: Int) {
        _uiState.value = _uiState.value.copy(
            selectedCategoryId = categoryId,
            hotDealsOnly = if (categoryId != -1) false else _uiState.value.hotDealsOnly
        )
        applyFiltersAndSort()
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        applyFiltersAndSort()
    }

    fun updateSortOption(option: BazaarSortOption) {
        _uiState.value = _uiState.value.copy(sortOption = option)
        applyFiltersAndSort()
    }

    fun toggleHotDealsOnly() {
        _uiState.value = _uiState.value.copy(hotDealsOnly = !_uiState.value.hotDealsOnly)
        applyFiltersAndSort()
    }

    private fun applyFiltersAndSort() {
        val state = _uiState.value
        val catalog = state.allProducts
        val selectedCat = findBazaarCategoryByIdOrName(state.selectedCategoryId, "")

        val categoryMatched: List<ShopProduct>
        var showingFallback = false

        when {
            state.selectedCategoryId == -1 -> {
                categoryMatched = catalog
            }
            selectedCat != null -> {
                val exact = catalog.filter { it.matchesBazaarCategory(selectedCat) }
                if (exact.isNotEmpty() || state.searchQuery.isNotBlank()) {
                    categoryMatched = exact
                } else {
                    categoryMatched = catalog
                    showingFallback = true
                }
            }
            state.selectedCategoryId > 0 -> {
                val exact = catalog.filter {
                    it.categoryId == state.selectedCategoryId || it.shopCategoryId == state.selectedCategoryId
                }
                if (exact.isNotEmpty() || state.searchQuery.isNotBlank()) {
                    categoryMatched = exact
                } else {
                    categoryMatched = catalog
                    showingFallback = true
                }
            }
            else -> categoryMatched = catalog
        }

        val query = state.searchQuery.trim().lowercase()
        val searchFiltered = if (query.isBlank()) {
            categoryMatched
        } else {
            categoryMatched.filter { p ->
                p.productName.lowercase().contains(query) ||
                    p.categoryName.orEmpty().lowercase().contains(query) ||
                    p.subcategoryName.orEmpty().lowercase().contains(query) ||
                    p.businessName.orEmpty().lowercase().contains(query)
            }
        }

        val dealFiltered = if (state.hotDealsOnly) {
            val discounted = searchFiltered.filter { it.bazaarDiscountPercent() > 0 }
            discounted.ifEmpty { searchFiltered }
        } else {
            searchFiltered
        }

        val sorted = when (state.sortOption) {
            BazaarSortOption.POPULAR -> {
                if (state.selectedCategoryId == -1) {
                    dealFiltered.sortedByDescending { it.bazaarDiscountPercent() }
                } else {
                    dealFiltered
                }
            }
            BazaarSortOption.DISCOUNT -> dealFiltered.sortedByDescending { it.bazaarDiscountPercent() }
            BazaarSortOption.PRICE_LOW -> dealFiltered.sortedBy { it.bazaarPrices().first }
            BazaarSortOption.PRICE_HIGH -> dealFiltered.sortedByDescending { it.bazaarPrices().first }
        }

        _uiState.value = state.copy(
            filteredProducts = sorted,
            isShowingFallbackCatalog = showingFallback
        )
    }

    private fun OldProduct.toShopProduct(catId: Int): ShopProduct {
        return ShopProduct(
            productId = productId,
            listingId = 0L,
            productName = productName,
            description = description,
            categoryId = catId,
            shopCategoryId = null,
            categoryName = categoryName,
            subcategoryId = null,
            subcategoryName = null,
            price = price,
            discountedPrice = originalPrice,
            imageUrl = imageUrl,
            stockQty = 1,
            minQty = 1,
            sellOnline = true,
            condition = condition,
            isOldProduct = false,
            productSource = "bazaar",
            businessName = sellerName,
            businessPhone = null,
            city = city,
            userId = userId,
            deliveryBy = deliveryBy,
            deliveryEtaEn = deliveryEtaEn,
            deliveryEtaMr = deliveryEtaMr,
            deliveryCutoffTime = deliveryCutoffTime,
            deliveryLabelEn = deliveryLabelEn,
            deliveryLabelMr = deliveryLabelMr,
            createdAt = createdAt
        )
    }
}
