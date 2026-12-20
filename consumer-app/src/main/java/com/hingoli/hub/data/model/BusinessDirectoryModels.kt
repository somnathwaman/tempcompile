package com.hingoli.hub.data.model

import com.google.gson.annotations.SerializedName

data class BusinessDirectoryItem(
    @SerializedName("listing_id") val listingId: Long = 0L,
    val title: String = "",
    @SerializedName("category_id") val categoryId: Int = 0,
    @SerializedName("parent_category_id") val parentCategoryId: Int = 0,
    @SerializedName("category_name") val categoryName: String = "",
    @SerializedName("category_name_mr") val categoryNameMr: String = "",
    @SerializedName("parent_category_name") val parentCategoryName: String = "",
    @SerializedName("parent_category_name_mr") val parentCategoryNameMr: String = "",
    val location: String = "",
    val city: String = "Hingoli",
    @SerializedName("main_image_url") val mainImageUrl: String? = null,
    @SerializedName("avg_rating") val avgRating: Double = 0.0,
    @SerializedName("review_count") val reviewCount: Int = 0,
    @SerializedName("is_verified") val isVerified: Boolean = false,
    @SerializedName("is_featured") val isFeatured: Boolean = false,
    @SerializedName("view_count") val viewCount: Int = 0,
    val phone: String? = null,
    @SerializedName("partner_id") val partnerId: Long? = null,
    @SerializedName("call_mode") val callMode: String = "direct"
) {
    fun displayCategory(isMarathi: Boolean): String =
        if (isMarathi && categoryNameMr.isNotBlank()) categoryNameMr else categoryName.ifBlank { parentCategoryName }
}

data class BusinessSubcategoryItem(
    @SerializedName("category_id") val categoryId: Int = 0,
    val name: String = "",
    @SerializedName("name_mr") val nameMr: String = "",
    val count: Int = 0
) {
    fun displayName(isMarathi: Boolean): String =
        if (isMarathi && nameMr.isNotBlank()) nameMr else name
}

data class BusinessCategoryItem(
    @SerializedName("category_id") val categoryId: Int = 0,
    val name: String = "",
    @SerializedName("name_mr") val nameMr: String = "",
    val count: Int = 0,
    val subcategories: List<BusinessSubcategoryItem> = emptyList()
) {
    fun displayName(isMarathi: Boolean): String =
        if (isMarathi && nameMr.isNotBlank()) nameMr else name
}

data class BusinessCategoriesResponse(
    @SerializedName("total_businesses") val totalBusinesses: Int = 0,
    val categories: List<BusinessCategoryItem> = emptyList()
)

data class BusinessListResponse(
    val items: List<BusinessDirectoryItem> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerializedName("per_page") val perPage: Int = 20,
    @SerializedName("has_more") val hasMore: Boolean = false
)
