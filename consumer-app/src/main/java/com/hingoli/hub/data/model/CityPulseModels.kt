package com.hingoli.hub.data.model

import com.google.gson.annotations.SerializedName

data class CityLiveRateItem(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("rate_group") val rateGroup: String = "mandi",
    @SerializedName("code") val code: String = "",
    @SerializedName("label_mr") val labelMr: String = "",
    @SerializedName("label_en") val labelEn: String = "",
    @SerializedName("price_text") val priceText: String = "",
    @SerializedName("unit_mr") val unitMr: String? = null,
    @SerializedName("unit_en") val unitEn: String? = null,
    @SerializedName("change_text") val changeText: String? = null,
    @SerializedName("change_dir") val changeDir: String = "flat",
    @SerializedName("extra_note") val extraNote: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("source") val source: String = "admin",
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class CityTimetableItem(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("mode") val mode: String = "bus",
    @SerializedName("route_title_mr") val routeTitleMr: String = "",
    @SerializedName("route_title_en") val routeTitleEn: String = "",
    @SerializedName("service_name") val serviceName: String? = null,
    @SerializedName("depart_time") val departTime: String = "",
    @SerializedName("frequency_text") val frequencyText: String? = null,
    @SerializedName("platform_or_bay") val platformOrBay: String? = null,
    @SerializedName("note_mr") val noteMr: String? = null
)

data class CityBhartiAlertItem(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("title_mr") val titleMr: String = "",
    @SerializedName("title_en") val titleEn: String = "",
    @SerializedName("department") val department: String? = null,
    @SerializedName("vacancies_text") val vacanciesText: String? = null,
    @SerializedName("last_date") val lastDate: String? = null,
    @SerializedName("apply_url") val applyUrl: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class CityPulseJobItem(
    @SerializedName("listing_id") val listingId: Long = 0L,
    @SerializedName("title") val title: String = "",
    @SerializedName("location") val location: String? = null,
    @SerializedName("main_image_url") val mainImageUrl: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class CityPulseResponse(
    @SerializedName("ticker_items") val tickerItems: List<CityLiveRateItem> = emptyList(),
    @SerializedName("mandi") val mandi: List<CityLiveRateItem> = emptyList(),
    @SerializedName("metals") val metals: List<CityLiveRateItem> = emptyList(),
    @SerializedName("weather") val weather: CityLiveRateItem? = null,
    @SerializedName("timetables") val timetables: List<CityTimetableItem> = emptyList(),
    @SerializedName("bharti_alerts") val bhartiAlerts: List<CityBhartiAlertItem> = emptyList(),
    @SerializedName("jobs") val jobs: List<CityPulseJobItem> = emptyList(),
    @SerializedName("last_updated") val lastUpdated: String? = null
)
