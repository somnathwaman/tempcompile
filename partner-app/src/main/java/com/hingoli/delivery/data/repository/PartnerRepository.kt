package com.hingoli.delivery.data.repository

import android.content.Context
import com.hingoli.delivery.data.api.PartnerApiService
import com.hingoli.core.config.HingoliConfig
import com.hingoli.delivery.data.model.*
import com.hingoli.delivery.di.TokenManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PartnerRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: PartnerApiService,
    private val tokenManager: TokenManager
) {
    private val cacheGson = com.google.gson.Gson()
    private val cachePrefs by lazy {
        context.getSharedPreferences("hc_partner_ui_cache", Context.MODE_PRIVATE)
    }

    data class PartnerCachedSnapshot(
        @com.google.gson.annotations.SerializedName("dashboard")
        val dashboard: PartnerDashboardData? = null,
        @com.google.gson.annotations.SerializedName("earnings")
        val earnings: PartnerEarningsData? = null,
        @com.google.gson.annotations.SerializedName("listings")
        val listings: List<PartnerListingItem>? = emptyList(),
        @com.google.gson.annotations.SerializedName("products")
        val products: List<PartnerProductItem>? = emptyList(),
        @com.google.gson.annotations.SerializedName("fleet")
        val fleet: List<PartnerFleetVehicle>? = emptyList(),
        @com.google.gson.annotations.SerializedName("rateCard")
        val rateCard: List<PartnerRateItem>? = emptyList(),
        @com.google.gson.annotations.SerializedName("realEstateListings")
        val realEstateListings: List<PartnerRealEstateItem>? = emptyList(),
        @com.google.gson.annotations.SerializedName("oldProducts")
        val oldProducts: List<PartnerSellOldItem>? = emptyList(),
        @com.google.gson.annotations.SerializedName("oldCategories")
        val oldCategories: List<PartnerOldCategoryDto>? = emptyList()
    )

    fun loadCachedSnapshot(): PartnerCachedSnapshot? {
        return runCatching {
            val raw = cachePrefs.getString("snapshot_v2", null) ?: return null
            val parsed = cacheGson.fromJson(raw, PartnerCachedSnapshot::class.java) ?: return null
            PartnerCachedSnapshot(
                dashboard = parsed.dashboard,
                earnings = parsed.earnings,
                listings = parsed.listings.orEmpty(),
                products = parsed.products.orEmpty(),
                fleet = parsed.fleet.orEmpty(),
                rateCard = parsed.rateCard.orEmpty(),
                realEstateListings = parsed.realEstateListings.orEmpty(),
                oldProducts = parsed.oldProducts.orEmpty(),
                oldCategories = parsed.oldCategories.orEmpty()
            )
        }.getOrNull()
    }

    fun saveCachedSnapshot(snapshot: PartnerCachedSnapshot) {
        runCatching {
            cachePrefs.edit()
                .remove("snapshot")
                .putString("snapshot_v2", cacheGson.toJson(snapshot))
                .apply()
        }
    }

    // Persist unauthenticated auth flow screen & selected role so Android killing the process
    // while the user clicks a KYC photo restores them straight back to the exact registration form.
    fun saveAuthDraftNav(mode: String, roleCode: String) {
        runCatching {
            context.getSharedPreferences("hc_partner_auth_nav", Context.MODE_PRIVATE)
                .edit()
                .putString("mode", mode)
                .putString("role", roleCode)
                .apply()
        }
    }

    fun loadAuthDraftNav(): Pair<String, String>? {
        return runCatching {
            val p = context.getSharedPreferences("hc_partner_auth_nav", Context.MODE_PRIVATE)
            val m = p.getString("mode", null) ?: return null
            val r = p.getString("role", null) ?: return null
            m to r
        }.getOrNull()
    }

    fun clearAuthDraftNav() {
        runCatching {
            context.getSharedPreferences("hc_partner_auth_nav", Context.MODE_PRIVATE).edit().clear().apply()
        }
    }

    fun clearKycDraft(roleCode: String) {
        com.hingoli.core.state.FormDraftStore.clearAll(
            context,
            "kyc_$roleCode",
            listOf("selfie", "id", "vehicle")
        )
    }

    suspend fun isLoggedIn(): Boolean = tokenManager.isLoggedIn()
    suspend fun getSavedLanguage(): String = tokenManager.getLanguage()
    suspend fun saveLanguage(lang: String) = tokenManager.saveLanguage(lang)
    suspend fun getSavedRole(): String = tokenManager.getRole()
    suspend fun logout() {
        cachePrefs.edit().clear().apply()
        tokenManager.clearTokens()
    }

    private fun extractErrorMessage(res: Response<*>, bodyMessage: String?, fallback: String): String {
        return try {
            val raw = res.errorBody()?.string()
            if (!raw.isNullOrBlank()) {
                val msg = JSONObject(raw).optString("message")
                if (msg.isNotBlank()) return msg
            }
            if (!bodyMessage.isNullOrBlank()) bodyMessage else fallback
        } catch (_: Exception) {
            if (!bodyMessage.isNullOrBlank()) bodyMessage else fallback
        }
    }

    suspend fun loginWithPassword(
        phone: String,
        password: String
    ): Result<PartnerAuthResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.loginWithPassword(PartnerPasswordLoginRequest(phone = phone, password = password))
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                val auth = res.body()!!.data!!
                tokenManager.saveTokens(auth.accessToken, auth.refreshToken)
                tokenManager.saveUser(auth.partner.partnerId, auth.partner.name, auth.partner.phone, auth.partner.role)
                Result.Success(auth)
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "Invalid mobile number or PIN."))
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun changePin(currentPin: String, newPin: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.changePin(mapOf("current_pin" to currentPin, "new_pin" to newPin))
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.message ?: "Login PIN updated!")
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "PIN update failed."))
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun loginAsReviewer(roleCode: String = "auto_rider"): Result<PartnerAuthResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.reviewerLogin(mapOf("role" to roleCode))
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                val auth = res.body()!!.data!!
                tokenManager.saveTokens(auth.accessToken, auth.refreshToken)
                tokenManager.saveUser(auth.partner.partnerId, auth.partner.name, auth.partner.phone, auth.partner.role)
                Result.Success(auth)
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "Reviewer login failed."))
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun registerPartner(
        request: PartnerRegisterRequest
    ): Result<PartnerRegisterResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.registerPartner(request)
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                val data = res.body()!!.data!!
                if (data.autoLogin && !data.accessToken.isNullOrBlank() && !data.refreshToken.isNullOrBlank() && data.partner != null) {
                    tokenManager.saveTokens(data.accessToken, data.refreshToken)
                    tokenManager.saveUser(data.partner.partnerId, data.partner.name, data.partner.phone, data.partner.role)
                }
                Result.Success(data)
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "Registration failed. Please check your details."))
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun sendOtp(phone: String): Result<PartnerSendOtpResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.sendOtp(PartnerSendOtpRequest(phone))
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                Result.Success(res.body()!!.data!!)
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to send OTP"))
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun verifyOtp(
        phone: String,
        otp: String,
        name: String,
        role: PartnerRole,
        businessName: String
    ): Result<PartnerAuthResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.verifyOtp(
                PartnerVerifyOtpRequest(
                    phone = phone,
                    otp = otp,
                    name = name.ifBlank { null },
                    role = role.code,
                    businessName = businessName.ifBlank { null }
                )
            )
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                val auth = res.body()!!.data!!
                tokenManager.saveTokens(auth.accessToken, auth.refreshToken)
                tokenManager.saveUser(auth.partner.partnerId, auth.partner.name, auth.partner.phone, auth.partner.role)
                Result.Success(auth)
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "Invalid OTP"))
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun getDashboard(): Result<PartnerDashboardData> = withContext(Dispatchers.IO) {
        try {
            val res = api.getDashboard()
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                val data = res.body()!!.data!!
                tokenManager.saveRole(data.profile.role)
                Result.Success(data)
            } else {
                Result.Error(res.body()?.message ?: "Could not load dashboard")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun updateDuty(isOnline: Boolean, lat: Double = HingoliConfig.HINGOLI_LAT, lng: Double = HingoliConfig.HINGOLI_LNG): Result<Boolean> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.updateDuty(PartnerDutyRequest(isOnline = isOnline, lat = lat, lng = lng))
                if (res.isSuccessful && res.body()?.success == true) {
                    Result.Success(isOnline)
                } else {
                    Result.Error(res.body()?.message ?: "Failed to update duty status")
                }
            } catch (e: Exception) {
                Result.Error(e.message ?: "Network error")
            }
        }

    suspend fun updateProfile(
        name: String,
        role: PartnerRole,
        businessName: String,
        address: String,
        vehicleType: String,
        vehicleNumber: String,
        upiId: String
    ): Result<PartnerProfile> = withContext(Dispatchers.IO) {
        try {
            val body = mapOf<String, Any?>(
                "name" to name,
                "role" to role.code,
                "business_name" to businessName,
                "address" to address,
                "vehicle_type" to vehicleType,
                "vehicle_number" to vehicleNumber,
                "upi_id" to upiId
            )
            val res = api.updateProfile(body)
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                tokenManager.saveRole(role.code)
                Result.Success(res.body()!!.data!!)
            } else {
                Result.Error(res.body()?.message ?: "Could not update profile")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun getRequests(status: String = "all"): Result<List<PartnerRequestItem>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getRequests(status)
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.data ?: emptyList())
            } else {
                Result.Error(res.body()?.message ?: "Failed to fetch requests")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun updateRequestStatus(bookingId: Long, status: String, finalAmount: Double? = null): Result<PartnerRequestItem> =
        withContext(Dispatchers.IO) {
            try {
                val payload = mutableMapOf<String, Any?>("status" to status)
                if (finalAmount != null) payload["final_amount"] = finalAmount
                val res = api.updateRequestStatus(bookingId, payload)
                if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                    Result.Success(res.body()!!.data!!)
                } else {
                    Result.Error(res.body()?.message ?: "Failed to update request")
                }
            } catch (e: Exception) {
                Result.Error(e.message ?: "Network error")
            }
        }

    suspend fun getOrders(): Result<List<PartnerOrderItem>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getOrders()
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.data ?: emptyList())
            } else {
                Result.Error(res.body()?.message ?: "Failed to fetch orders")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun updateOrderStatus(orderId: Long, status: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.updateOrderStatus(orderId, mapOf("status" to status))
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.message ?: "Order updated")
            } else {
                Result.Error(res.body()?.message ?: "Failed to update order")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun getProducts(): Result<List<PartnerProductItem>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getProducts()
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.data ?: emptyList())
            } else {
                Result.Error(res.body()?.message ?: "Failed to load products")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun toggleProductStock(productId: Long, inStock: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val res = api.setProductAvailability(productId, mapOf("is_active" to inStock))
            if (res.isSuccessful && res.body()?.success == true) Result.Success(inStock)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Update failed"))
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun addProduct(
        name: String,
        price: Double,
        discounted: Double?,
        stockQty: Int,
        description: String = "",
        imageBase64: String = "",
        shopCategoryId: Int = 1,
        sellOnline: Boolean = false
    ): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val payload = mutableMapOf<String, Any?>(
                    "product_name" to name,
                    "price" to price,
                    "discounted_price" to discounted,
                    "stock_qty" to stockQty,
                    "shop_category_id" to shopCategoryId,
                    "sell_online" to if (sellOnline) 1 else 0
                )
                if (description.isNotBlank()) payload["description"] = description
                if (imageBase64.isNotBlank()) payload["image_base64"] = imageBase64
                val res = api.addProduct(payload)
                if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.message ?: "Product submitted for approval")
                else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to add product"))
            } catch (e: Exception) {
                Result.Error(e.message ?: "Network error")
            }
        }

    suspend fun getFleet(): Result<List<PartnerFleetVehicle>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getFleet()
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.data ?: emptyList())
            } else {
                Result.Error(res.body()?.message ?: "Failed to load fleet")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun updateFleetVehicle(
        vehicleId: Long,
        isAvailable: Boolean? = null,
        acRate: Int? = null,
        nonAcRate: Int? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val map = mutableMapOf<String, Any?>()
            if (isAvailable != null) map["is_available"] = isAvailable
            if (acRate != null) map["ac_rate_per_km"] = acRate
            if (nonAcRate != null) map["non_ac_rate_per_km"] = nonAcRate
            val res = api.updateFleetVehicle(vehicleId, map)
            if (res.isSuccessful && res.body()?.success == true) Result.Success("Updated")
            else Result.Error(res.body()?.message ?: "Update failed")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun addFleetVehicle(
        name: String,
        seats: String,
        isTempo: Boolean,
        acRate: Int,
        nonAcRate: Int? = null,
        minKmPerDay: Int = 300,
        flatPriceLabel: String? = null,
        imageBase64: String = ""
    ): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val payload = mutableMapOf<String, Any?>(
                    "vehicle_name" to name,
                    "seats_or_capacity" to seats,
                    "is_tempo" to isTempo,
                    "ac_rate_per_km" to acRate,
                    "min_km_per_day" to minKmPerDay
                )
                if (nonAcRate != null && nonAcRate > 0) payload["non_ac_rate_per_km"] = nonAcRate
                if (!flatPriceLabel.isNullOrBlank()) payload["flat_price_label"] = flatPriceLabel
                if (imageBase64.isNotBlank()) payload["image_base64"] = imageBase64
                val res = api.addFleetVehicle(payload)
                if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.message ?: "Vehicle submitted for verification")
                else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to add vehicle"))
            } catch (e: Exception) {
                Result.Error(e.message ?: "Network error")
            }
        }

    suspend fun getRateCard(): Result<List<PartnerRateItem>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getRateCard()
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.data ?: emptyList())
            } else {
                Result.Error(res.body()?.message ?: "Failed to load rate card")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun setFleetAvailability(vehicleId: Long, available: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val res = api.setFleetAvailability(vehicleId, mapOf("is_available" to available))
            if (res.isSuccessful && res.body()?.success == true) Result.Success(available)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Update failed"))
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun addRateItem(
        name: String,
        price: Double,
        priceUnit: String = "per_service",
        discountedPrice: Double? = null,
        description: String = "",
        itemCategory: String = "",
        durationMinutes: Int? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val payload = mutableMapOf<String, Any?>(
                "name" to name,
                "price" to price,
                "price_unit" to priceUnit,
                "discounted_price" to discountedPrice,
                "description" to description
            )
            if (itemCategory.isNotBlank()) payload["item_category"] = itemCategory
            if (durationMinutes != null && durationMinutes > 0) payload["duration_minutes"] = durationMinutes
            val res = api.addRateItem(payload)
            if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.message ?: "Submitted for approval")
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to add rate"))
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun updateRateItem(
        id: Long,
        name: String,
        price: Double,
        priceUnit: String,
        discountedPrice: Double?,
        description: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.updateRateItem(
                id,
                mapOf(
                    "name" to name,
                    "price" to price,
                    "price_unit" to priceUnit,
                    "discounted_price" to discountedPrice,
                    "description" to description
                )
            )
            if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.message ?: "Submitted for approval")
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to update rate"))
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun toggleRateItemActive(id: Long, active: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val res = api.setRateItemAvailability(id, mapOf("is_active" to active))
            if (res.isSuccessful && res.body()?.success == true) Result.Success(active)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Update failed"))
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun deleteRateItem(id: Long): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.deleteRateItem(id)
            if (res.isSuccessful && res.body()?.success == true) Result.Success("Removed")
            else Result.Error(res.body()?.message ?: "Failed to remove rate")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun getEarnings(): Result<PartnerEarningsData> = withContext(Dispatchers.IO) {
        try {
            val res = api.getEarnings()
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                Result.Success(res.body()!!.data!!)
            } else {
                Result.Error(res.body()?.message ?: "Failed to load earnings")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun submitKyc(docRef: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.submitKyc(mapOf("doc_ref" to docRef))
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.message ?: "KYC submitted")
            } else {
                Result.Error(res.body()?.message ?: "KYC failed")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun getInbox(): Result<PartnerInboxData> = withContext(Dispatchers.IO) {
        try {
            val res = api.getInbox()
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                Result.Success(res.body()!!.data!!)
            } else {
                Result.Error(res.body()?.message ?: "Failed to load inbox")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun getListings(): Result<List<PartnerListingItem>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getListings()
            if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.data ?: emptyList())
            else Result.Error(res.body()?.message ?: "Failed to load listings")
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getCategories(type: String, parentId: Int? = null): Result<List<PartnerCategoryDto>> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.getCategories(type = type, parentId = parentId)
                if (res.isSuccessful && res.body()?.success == true) {
                    Result.Success(res.body()?.data ?: emptyList())
                } else {
                    Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to load categories"))
                }
            } catch (e: Exception) {
                Result.Error(e.message ?: "Network error")
            }
        }

    suspend fun createListing(
        title: String,
        type: String,
        description: String,
        location: String,
        phone: String,
        categoryId: Int? = null,
        parentCategoryId: Int? = null
    ): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val body = mutableMapOf<String, Any?>(
                    "title" to title,
                    "listing_type" to type,
                    "description" to description,
                    "location" to location,
                    "phone" to phone
                )
                if (categoryId != null && categoryId > 0) body["category_id"] = categoryId
                if (parentCategoryId != null && parentCategoryId > 0) body["parent_category_id"] = parentCategoryId
                val res = api.createListing(body)
                if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.message ?: "Listing live")
                else Result.Error(res.body()?.message ?: "Failed to create listing")
            } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
        }

    suspend fun toggleListingStatus(listingId: Long, active: Boolean): Result<Boolean> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.setListingAvailability(listingId, mapOf("is_active" to active))
                if (res.isSuccessful && res.body()?.success == true) Result.Success(active)
                else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to update listing"))
            } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
        }

    suspend fun getJobs(): Result<List<PartnerJobItem>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getJobs()
            if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.data ?: emptyList())
            else Result.Error(res.body()?.message ?: "Failed to load jobs")
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun postJob(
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
    ): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val payload = mutableMapOf<String, Any?>(
                    "title" to title,
                    "location" to location,
                    "salary_min" to salMin,
                    "salary_max" to salMax,
                    "vacancies" to vacancies,
                    "description" to description,
                    "employment_type" to employmentType,
                    "salary_period" to salaryPeriod,
                    "remote_option" to remoteOption,
                    "experience_required" to experienceRequired,
                    "education_required" to educationRequired
                )
                val res = api.postJob(payload)
                if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.message ?: "Job submitted for approval")
                else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to post job"))
            } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
        }

    suspend fun closeJob(listingId: Long): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.closeJob(listingId)
            if (res.isSuccessful && res.body()?.success == true) Result.Success("Job closed")
            else Result.Error(res.body()?.message ?: "Failed to close job")
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getReviews(): Result<List<PartnerReviewItem>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getReviews()
            if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.data ?: emptyList())
            else Result.Error(res.body()?.message ?: "Failed to load reviews")
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun replyReview(reviewId: Long, reply: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.replyReview(reviewId, mapOf("reply" to reply))
            if (res.isSuccessful && res.body()?.success == true) Result.Success("Reply posted")
            else Result.Error(res.body()?.message ?: "Failed to post reply")
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getConfig(): Result<PartnerConfigData> = withContext(Dispatchers.IO) {
        try {
            val res = api.getConfig()
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to load config"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun activatePass(paymentRef: String): Result<PartnerConfigData> = withContext(Dispatchers.IO) {
        try {
            val res = api.activatePass(mapOf("payment_ref" to paymentRef))
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Pass activation failed"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun updateLocation(lat: Double, lng: Double): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val res = api.updateLocation(mapOf("lat" to lat, "lng" to lng))
            if (res.isSuccessful && res.body()?.success == true) Result.Success(true)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Location update failed"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun registerFcmToken(token: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val res = api.registerFcmToken(mapOf("fcm_token" to token))
            Result.Success(res.isSuccessful)
        } catch (e: Exception) { Result.Error(e.message ?: "Token sync failed") }
    }

    suspend fun getNearbyRides(lat: Double?, lng: Double?): Result<PartnerNearbyRidesData> = withContext(Dispatchers.IO) {
        try {
            val res = api.getNearbyRides(lat, lng)
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to load nearby rides"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getTodayRides(): Result<PartnerTodayRidesData> = withContext(Dispatchers.IO) {
        try {
            val res = api.getTodayRides()
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to load today's rides"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getRideHistory(): Result<PartnerTodayRidesData> = withContext(Dispatchers.IO) {
        try {
            val res = api.getRideHistory()
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to load ride history"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun declineRide(bookingId: Long, reason: String = "declined"): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val res = api.declineRide(bookingId, mapOf("reason" to reason))
            Result.Success(res.isSuccessful)
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getNearbyDeliveries(): Result<PartnerNearbyDeliveriesData> = withContext(Dispatchers.IO) {
        try {
            val res = api.getNearbyDeliveries()
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to load deliveries"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getDeliveryHistory(): Result<List<PartnerDeliveryOrder>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getDeliveryHistory()
            if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.data ?: emptyList())
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to load delivery history"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun acceptDelivery(orderId: Long): Result<PartnerDeliveryOrder> = withContext(Dispatchers.IO) {
        try {
            val res = api.acceptDelivery(orderId)
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Could not accept delivery"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun declineDelivery(orderId: Long, reason: String = "declined"): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val res = api.declineDelivery(orderId, mapOf("reason" to reason))
            Result.Success(res.isSuccessful)
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun pickupDelivery(orderId: Long): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val res = api.pickupDelivery(orderId)
            if (res.isSuccessful && res.body()?.success == true) Result.Success(true)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Could not mark picked up"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun completeDelivery(orderId: Long): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.completeDelivery(orderId)
            if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.message ?: "Delivered!")
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Could not complete delivery"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getPrintOrders(): Result<PartnerPrintOrdersData> = withContext(Dispatchers.IO) {
        try {
            val res = api.getPrintOrders()
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to load print orders"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun acceptPrintOrder(orderId: Long): Result<PartnerPrintOrder> = withContext(Dispatchers.IO) {
        try {
            val res = api.acceptPrintOrder(orderId)
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Could not accept print order"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun declinePrintOrder(orderId: Long, reason: String = "declined"): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val res = api.declinePrintOrder(orderId, mapOf("reason" to reason))
            Result.Success(res.isSuccessful)
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun updatePrintOrderStatus(orderId: Long, status: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.updatePrintOrderStatus(orderId, mapOf("status" to status))
            if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.message ?: "Updated!")
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Could not update status"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun acceptRide(bookingId: Long): Result<PartnerRequestItem> = withContext(Dispatchers.IO) {
        try {
            val res = api.acceptRide(bookingId)
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Could not accept ride"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun markRideArrived(bookingId: Long): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.markRideArrived(bookingId)
            val at = res.body()?.data?.get("arrived_at")?.toString().orEmpty()
            if (res.isSuccessful && res.body()?.success == true) Result.Success(at)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Could not mark arrived"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun startRideWithPin(bookingId: Long, pin: String): Result<PartnerRequestItem> = withContext(Dispatchers.IO) {
        try {
            val res = api.startRide(bookingId, mapOf("pin" to pin))
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Invalid 4-digit Ride PIN"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun completeRide(bookingId: Long, finalAmount: Double): Result<PartnerRequestItem> = withContext(Dispatchers.IO) {
        try {
            val res = api.completeRide(bookingId, mapOf("final_amount" to finalAmount))
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Could not complete ride"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getWallet(): Result<PartnerWalletData> = withContext(Dispatchers.IO) {
        try {
            val res = api.getWallet()
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "वॉलेट माहिती लोड करता आली नाही."))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun requestWithdrawal(amount: Double, upiId: String, bankDetails: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.requestWithdrawal(mapOf("amount" to amount, "upi_id" to upiId, "bank_details" to bankDetails))
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.message ?: "पैसे काढण्याची विनंती पाठवली!")
            } else Result.Error(extractErrorMessage(res, res.body()?.message, "विनंती पाठवताना अडचण आली."))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun updateUpiOnly(upiId: String): Result<PartnerProfile> = withContext(Dispatchers.IO) {
        try {
            val res = api.updateProfile(mapOf("upi_id" to upiId))
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "UPI ID अवैध आहे."))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun cancelRide(bookingId: Long, reason: String): Result<PartnerRequestItem> = withContext(Dispatchers.IO) {
        try {
            val res = api.cancelRide(bookingId, mapOf("reason" to reason))
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Could not cancel ride"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getPendingEdits(): Result<List<PartnerPendingEditItem>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getPendingEdits()
            if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.data ?: emptyList())
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to load verification queue"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getChatThreads(): Result<List<RtcChatThread>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getChatThreads("partner")
            if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.data ?: emptyList())
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to load chats"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getChatMessages(threadId: Long, afterId: Long = 0): Result<List<RtcChatMessage>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getChatMessages(threadId, "partner", afterId)
            if (res.isSuccessful && res.body()?.success == true) Result.Success(res.body()?.data ?: emptyList())
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to load messages"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun sendPartnerReply(threadId: Long, text: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val res = api.sendChatMessage(mapOf("sender_type" to "partner", "thread_id" to threadId, "message_text" to text))
            if (res.isSuccessful && res.body()?.success == true) Result.Success(true)
            else Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to send message"))
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun startPartnerSupportChat(supportPartnerId: Long, text: String): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val res = api.sendChatMessage(
                mapOf(
                    "sender_type" to "partner",
                    "thread_id" to 0,
                    "partner_id" to supportPartnerId,
                    "message_text" to text
                )
            )
            if (res.isSuccessful && res.body()?.success == true) {
                val rawTid = res.body()?.data?.get("thread_id")
                val tid = when (rawTid) {
                    is Number -> rawTid.toLong()
                    is String -> rawTid.toLongOrNull() ?: 0L
                    else -> 0L
                }
                Result.Success(tid)
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "Failed to start support chat"))
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun getIncomingCalls(): Result<List<WebRtcCallInfo>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getIncomingCalls()
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.data ?: emptyList())
            } else {
                android.util.Log.w("PartnerRepo", "getIncomingCalls HTTP ${res.code()}: ${res.body()?.message}")
                Result.Error(res.body()?.message ?: "HTTP ${res.code()}")
            }
        } catch (e: Exception) {
            android.util.Log.w("PartnerRepo", "getIncomingCalls failed", e)
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun initiateCall(
        callerId: Long,
        callerName: String,
        calleePhone: String,
        calleeName: String,
        listingTitle: String,
        sdpOffer: String
    ): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val res = api.initiateCall(
                mapOf(
                    "caller_type" to "partner",
                    "callee_type" to "customer",
                    "caller_id" to callerId,
                    "caller_name" to callerName,
                    "callee_phone" to calleePhone,
                    "callee_name" to calleeName,
                    "listing_title" to listingTitle,
                    "sdp_offer" to sdpOffer
                )
            )
            if (res.isSuccessful && res.body()?.success == true) {
                val cid = (res.body()?.data?.get("call_id") as? Number)?.toLong() ?: 0L
                if (cid > 0L) Result.Success(cid) else Result.Error("Invalid call_id")
            } else {
                Result.Error("HTTP_${res.code()}: ${res.body()?.message ?: "Call unavailable"}")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Call failed")
        }
    }

    suspend fun answerCall(callId: Long, sdpAnswer: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val res = api.answerCall(callId, mapOf("sdp_answer" to sdpAnswer))
            Result.Success(res.isSuccessful)
        } catch (e: Exception) { Result.Error(e.message ?: "Answer failed") }
    }

    suspend fun sendIce(callId: Long, side: String, sdpMid: String?, mLineIndex: Int, candSdp: String) = withContext(Dispatchers.IO) {
        try {
            api.sendIceCandidate(callId, mapOf("sender_side" to side, "sdp_mid" to sdpMid, "sdp_mline_index" to mLineIndex, "candidate_sdp" to candSdp))
        } catch (_: Exception) {}
    }

    suspend fun getCallState(callId: Long, forSide: String, afterIceId: Long): Result<WebRtcCallStateResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.getCallState(callId, forSide, afterIceId)
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) Result.Success(res.body()!!.data!!)
            else Result.Error("Call state unavailable")
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getFirebaseCustomToken(): String? = withContext(Dispatchers.IO) {
        try {
            val res = api.getFirebaseCustomToken()
            if (res.isSuccessful && res.body()?.success == true) {
                res.body()?.data?.get("custom_token") as? String
            } else null
        } catch (_: Exception) { null }
    }

    suspend fun endCall(callId: Long, status: String = "ended") = withContext(Dispatchers.IO) {
        try { api.endCall(callId, mapOf("status" to status)) } catch (_: Exception) {}
    }

    suspend fun getRealEstateListings(): Result<List<PartnerRealEstateItem>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getRealEstateListings()
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.data.orEmpty())
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "प्रॉपर्टी लोड करताना अडचण आली."))
            }
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun createRealEstateListing(payload: Map<String, Any?>): Result<PartnerRealEstateItem> = withContext(Dispatchers.IO) {
        try {
            val res = api.createRealEstateListing(payload)
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                Result.Success(res.body()!!.data!!)
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "प्रॉपर्टी जोडताना अडचण आली."))
            }
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun updateRealEstateStatus(propertyId: Long, status: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.updateRealEstateStatus(propertyId, mapOf("status" to status))
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.message ?: "Status updated")
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "अपडेट करता आले नाही."))
            }
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getOldCategories(): Result<List<PartnerOldCategoryDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getOldCategories()
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.data?.categories.orEmpty())
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "श्रेण्या लोड करता आल्या नाहीत."))
            }
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun getOldProducts(): Result<List<PartnerSellOldItem>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getOldProducts()
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.data.orEmpty())
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "वस्तू लोड करताना अडचण आली."))
            }
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun createOldProduct(payload: Map<String, Any?>): Result<PartnerSellOldItem> = withContext(Dispatchers.IO) {
        try {
            val res = api.createOldProduct(payload)
            if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                Result.Success(res.body()!!.data!!)
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "वस्तू जोडताना अडचण आली."))
            }
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }

    suspend fun updateOldProductStatus(productId: Long, status: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val res = api.updateOldProductStatus(productId, mapOf("status" to status))
            if (res.isSuccessful && res.body()?.success == true) {
                Result.Success(res.body()?.message ?: "Status updated")
            } else {
                Result.Error(extractErrorMessage(res, res.body()?.message, "अपडेट करता आले नाही."))
            }
        } catch (e: Exception) { Result.Error(e.message ?: "Network error") }
    }
}
