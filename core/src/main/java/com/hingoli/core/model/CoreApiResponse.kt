package com.hingoli.core.model

import com.google.gson.annotations.SerializedName

/**
 * Shared API envelope DTO matching Hingoli Connect API v1 JSON responses.
 */
data class CoreApiResponse<T>(
    @SerializedName("success")
    val success: Boolean = false,
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("data")
    val data: T? = null,
    @SerializedName("pagination")
    val pagination: CorePagination? = null
)

data class CorePagination(
    @SerializedName("page")
    val page: Int = 1,
    @SerializedName("per_page")
    val perPage: Int = 20,
    @SerializedName("total")
    val total: Int = 0,
    @SerializedName("total_pages")
    val totalPages: Int = 1
)
