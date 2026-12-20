package com.hingoli.hub.data.model

import com.google.gson.annotations.SerializedName

data class RealEstateListingItem(
    @SerializedName("property_id") val propertyId: Long = 0L,
    @SerializedName("partner_id") val partnerId: Long? = null,
    @SerializedName("user_id") val userId: Long? = null,
    @SerializedName("property_type") val propertyType: String = "plot",
    @SerializedName("deal_type") val dealType: String = "sale",
    val title: String = "",
    val description: String = "",
    val price: Double = 0.0,
    @SerializedName("price_label") val priceLabel: String = "",
    @SerializedName("area_text") val areaText: String = "",
    val location: String = "",
    val city: String = "Hingoli",
    @SerializedName("main_image_url") val mainImageUrl: String? = null,
    @SerializedName("additional_images") val additionalImages: List<String> = emptyList(),
    @SerializedName("owner_name") val ownerName: String = "Hingoli Owner",
    val phone: String? = null,
    @SerializedName("call_mode") val callMode: String = "direct",
    val status: String = "active",
    @SerializedName("is_featured") val isFeatured: Boolean = false,
    @SerializedName("sort_order") val sortOrder: Int = 999999,
    @SerializedName("view_count") val viewCount: Int = 0
) {
    fun allPhotos(): List<String> = buildList {
        mainImageUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
        additionalImages.filter { it.isNotBlank() && it !in this }.forEach { add(it) }
    }
    fun propertyTypeLabel(isMr: Boolean): String = when (propertyType) {
        "house" -> if (isMr) "घर / बंगला" else "House"
        "farm" -> if (isMr) "शेत जमीन" else "Farm"
        "shop" -> if (isMr) "दुकान / गाला" else "Shop"
        else -> if (isMr) "प्लॉट" else "Plot"
    }

    fun dealTypeLabel(isMr: Boolean): String = when (dealType) {
        "rent" -> if (isMr) "किरायाने देणे आहे" else "For Rent"
        else -> if (isMr) "विक्रीसाठी" else "For Sale"
    }
}

data class RealEstateListResponse(
    val items: List<RealEstateListingItem> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerializedName("per_page") val perPage: Int = 20,
    @SerializedName("has_more") val hasMore: Boolean = false
)

data class SellOldItem(
    @SerializedName("product_id") val productId: Long = 0L,
    @SerializedName("user_id") val userId: Long? = null,
    @SerializedName("partner_id") val partnerId: Long? = null,
    @SerializedName("product_name") val productName: String = "",
    val description: String = "",
    val price: Double = 0.0,
    @SerializedName("original_price") val originalPrice: Double? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("additional_images") val additionalImages: List<String> = emptyList(),
    val condition: String = "good",
    @SerializedName("age_months") val ageMonths: Int? = null,
    @SerializedName("has_bill") val hasBill: Boolean = false,
    @SerializedName("has_warranty") val hasWarranty: Boolean = false,
    val brand: String = "",
    val city: String = "Hingoli",
    @SerializedName("seller_lat") val sellerLat: Double? = null,
    @SerializedName("seller_lng") val sellerLng: Double? = null,
    @SerializedName("distance_km") val distanceKm: Double? = null,
    @SerializedName("category_id") val categoryId: Int = 0,
    @SerializedName("category_name") val categoryName: String = "",
    @SerializedName("category_name_mr") val categoryNameMr: String = "",
    @SerializedName("owner_name") val ownerName: String = "Hingoli Seller",
    @SerializedName("owner_avatar") val ownerAvatar: String? = null,
    @SerializedName("owner_phone") val ownerPhone: String? = null,
    @SerializedName("call_mode") val callMode: String = "direct",
    @SerializedName("is_verified") val isVerified: Boolean = false,
    val status: String = "active",
    @SerializedName("view_count") val viewCount: Int = 0
) {
    fun allPhotos(): List<String> = buildList {
        imageUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
        additionalImages.filter { it.isNotBlank() && it !in this }.forEach { add(it) }
    }

    fun formattedDistance(isMr: Boolean): String? {
        val d = distanceKm ?: return null
        if (d < 0.0 || d.isNaN()) return null
        return if (d < 1.0) {
            val meters = (d * 1000).toInt().coerceAtLeast(50)
            if (isMr) "$meters मी." else "$meters m"
        } else {
            val formatted = String.format(java.util.Locale.US, "%.1f", d)
            if (isMr) "$formatted किमी" else "$formatted km"
        }
    }

    fun displayCategory(isMr: Boolean): String =
        if (isMr && categoryNameMr.isNotBlank()) categoryNameMr else categoryName

    fun conditionLabel(isMr: Boolean): String = when (condition) {
        "like_new" -> if (isMr) "नवीनसारखी" else "Like New"
        "fair" -> if (isMr) "चांगली वापरलेली" else "Fair"
        "poor" -> if (isMr) "सामान्य" else "Used"
        else -> if (isMr) "उत्तम स्थिती" else "Good"
    }
}

data class SellOldCategoryItem(
    @SerializedName("category_id") val categoryId: Int = 0,
    val name: String = "",
    @SerializedName("name_mr") val nameMr: String = "",
    val count: Int = 0
) {
    fun displayName(isMr: Boolean): String =
        if (isMr && nameMr.isNotBlank()) nameMr else name
}

data class SellOldCategoriesResponse(
    @SerializedName("total_items") val totalItems: Int = 0,
    val categories: List<SellOldCategoryItem> = emptyList()
)

data class SellOldListResponse(
    val items: List<SellOldItem> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerializedName("per_page") val perPage: Int = 20,
    @SerializedName("has_more") val hasMore: Boolean = false
)
