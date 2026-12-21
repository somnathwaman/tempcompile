package com.hingoli.hub.data.model

import com.google.gson.annotations.SerializedName

data class PrintRateRule(
    @SerializedName("print_type") val printType: String,
    @SerializedName("title_mr") val titleMr: String,
    @SerializedName("title_en") val titleEn: String,
    @SerializedName("bw_rate") val bwRate: Double,
    @SerializedName("color_rate") val colorRate: Double,
    @SerializedName("double_side_factor") val doubleSideFactor: Double = 0.85,
    @SerializedName("paper_multipliers") val paperMultipliers: Map<String, Double> = mapOf("normal" to 1.0),
    @SerializedName("sizes") val sizes: List<String> = emptyList(),
    @SerializedName("min_order_amount") val minOrderAmount: Double = 10.0,
    @SerializedName("delivery_fee") val deliveryFee: Double = 20.0,
    @SerializedName("free_delivery_above") val freeDeliveryAbove: Double = 199.0,
    @SerializedName("unit_label_mr") val unitLabelMr: String = "प्रति पान",
    @SerializedName("unit_label_en") val unitLabelEn: String = "per page",
    @SerializedName("sort_order") val sortOrder: Int = 1
)

data class PrintUploadResponse(
    @SerializedName("file_url") val fileUrl: String,
    @SerializedName("file_name") val fileName: String,
    @SerializedName("file_size_kb") val fileSizeKb: Int
)

data class PrintOrderRequest(
    @SerializedName("print_type") val printType: String,
    @SerializedName("color_mode") val colorMode: String,
    @SerializedName("sides") val sides: String,
    @SerializedName("paper_type") val paperType: String,
    @SerializedName("size_label") val sizeLabel: String,
    @SerializedName("pages") val pages: Int,
    @SerializedName("copies") val copies: Int,
    @SerializedName("width_ft") val widthFt: Double? = null,
    @SerializedName("height_ft") val heightFt: Double? = null,
    @SerializedName("binding") val binding: String = "none",
    @SerializedName("file_url") val fileUrl: String? = null,
    @SerializedName("file_name") val fileName: String? = null,
    @SerializedName("file_size_kb") val fileSizeKb: Int? = null,
    @SerializedName("customer_name") val customerName: String? = null,
    @SerializedName("phone") val phone: String,
    @SerializedName("address") val address: String,
    @SerializedName("notes") val notes: String? = null
)

data class PrintOrderResponse(
    @SerializedName("order_id") val orderId: Long,
    @SerializedName("status") val status: String,
    @SerializedName("estimated_price") val estimatedPrice: Double,
    @SerializedName("delivery_fee") val deliveryFee: Double,
    @SerializedName("total_price") val totalPrice: Double,
    @SerializedName("message") val message: String? = null
)
