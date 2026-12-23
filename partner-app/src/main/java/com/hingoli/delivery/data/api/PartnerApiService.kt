package com.hingoli.delivery.data.api

import com.hingoli.delivery.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface PartnerApiService {

    @POST("partner/auth/login")
    suspend fun loginWithPassword(@Body request: PartnerPasswordLoginRequest): Response<ApiResponse<PartnerAuthResponse>>

    @POST("partner/auth/register")
    suspend fun registerPartner(@Body request: PartnerRegisterRequest): Response<ApiResponse<PartnerRegisterResponse>>

    @POST("partner/auth/change-pin")
    suspend fun changePin(@Body body: Map<String, String>): Response<ApiResponse<Map<String, Any>>>

    @POST("partner/auth/reviewer-login")
    suspend fun reviewerLogin(@Body body: Map<String, String> = emptyMap()): Response<ApiResponse<PartnerAuthResponse>>

    @POST("partner/auth/send-otp")
    suspend fun sendOtp(@Body request: PartnerSendOtpRequest): Response<ApiResponse<PartnerSendOtpResponse>>

    @POST("partner/auth/verify-otp")
    suspend fun verifyOtp(@Body request: PartnerVerifyOtpRequest): Response<ApiResponse<PartnerAuthResponse>>

    @GET("partner/profile")
    suspend fun getProfile(): Response<ApiResponse<PartnerProfile>>

    @PUT("partner/profile")
    suspend fun updateProfile(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<ApiResponse<PartnerProfile>>

    @POST("partner/duty")
    suspend fun updateDuty(@Body request: PartnerDutyRequest): Response<ApiResponse<Map<String, Any>>>

    @POST("partner/location")
    suspend fun updateLocation(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<ApiResponse<Map<String, Any>>>

    @POST("partner/fcm-token")
    suspend fun registerFcmToken(@Body body: Map<String, String>): Response<ApiResponse<Map<String, Any>>>

    @GET("partner/config")
    suspend fun getConfig(): Response<ApiResponse<PartnerConfigData>>

    @GET("config/bootstrap")
    suspend fun getRemoteConfigBootstrap(): Response<ApiResponse<com.hingoli.core.config.RemoteBootstrapData>>

    @GET("categories")
    suspend fun getCategories(
        @Query("type") type: String,
        @Query("parent_id") parentId: Int? = null
    ): Response<ApiResponse<List<PartnerCategoryDto>>>

    @GET("partner/wallet")
    suspend fun getWallet(): Response<ApiResponse<PartnerWalletData>>

    @POST("partner/wallet/withdraw")
    suspend fun requestWithdrawal(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<ApiResponse<Map<String, Any>>>

    @POST("partner/pass/activate")
    suspend fun activatePass(@Body body: Map<String, String>): Response<ApiResponse<PartnerConfigData>>

    @GET("partner/rides/nearby")
    suspend fun getNearbyRides(
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null
    ): Response<ApiResponse<PartnerNearbyRidesData>>

    @GET("partner/rides/today")
    suspend fun getTodayRides(): Response<ApiResponse<PartnerTodayRidesData>>

    @GET("partner/rides/history")
    suspend fun getRideHistory(): Response<ApiResponse<PartnerTodayRidesData>>

    @GET("partner/rides/daily-target")
    suspend fun getDailyRideTarget(): Response<ApiResponse<Map<String, @JvmSuppressWildcards Any>>>

    @POST("partner/rides/{id}/arrived")
    suspend fun markRideArrived(@Path("id") bookingId: Long, @Body body: Map<String, String> = emptyMap()): Response<ApiResponse<Map<String, @JvmSuppressWildcards Any>>>

    @POST("partner/rides/{id}/accept")
    suspend fun acceptRide(@Path("id") bookingId: Long, @Body body: Map<String, String> = emptyMap()): Response<ApiResponse<PartnerRequestItem>>

    @POST("partner/rides/{id}/decline")
    suspend fun declineRide(@Path("id") bookingId: Long, @Body body: Map<String, String>): Response<ApiResponse<Map<String, Any>>>

    @POST("partner/rides/{id}/start")
    suspend fun startRide(@Path("id") bookingId: Long, @Body body: Map<String, String>): Response<ApiResponse<PartnerRequestItem>>

    @POST("partner/rides/{id}/complete")
    suspend fun completeRide(@Path("id") bookingId: Long, @Body body: Map<String, @JvmSuppressWildcards Any?> = emptyMap()): Response<ApiResponse<PartnerRequestItem>>

    @POST("partner/rides/{id}/cancel")
    suspend fun cancelRide(@Path("id") bookingId: Long, @Body body: Map<String, String>): Response<ApiResponse<PartnerRequestItem>>

    // Delivery Boy dispatch endpoints
    @GET("partner/deliveries/nearby")
    suspend fun getNearbyDeliveries(): Response<ApiResponse<PartnerNearbyDeliveriesData>>

    @GET("partner/deliveries/history")
    suspend fun getDeliveryHistory(): Response<ApiResponse<List<PartnerDeliveryOrder>>>

    @POST("partner/deliveries/{id}/accept")
    suspend fun acceptDelivery(@Path("id") orderId: Long, @Body body: Map<String, String> = emptyMap()): Response<ApiResponse<PartnerDeliveryOrder>>

    @POST("partner/deliveries/{id}/decline")
    suspend fun declineDelivery(@Path("id") orderId: Long, @Body body: Map<String, String>): Response<ApiResponse<Map<String, Any>>>

    @POST("partner/deliveries/{id}/pickup")
    suspend fun pickupDelivery(@Path("id") orderId: Long, @Body body: Map<String, String> = emptyMap()): Response<ApiResponse<Map<String, Any>>>

    @POST("partner/deliveries/{id}/complete")
    suspend fun completeDelivery(@Path("id") orderId: Long, @Body body: Map<String, String> = emptyMap()): Response<ApiResponse<Map<String, Any>>>

    // Delivery Boy Xerox & Print Order dispatch endpoints
    @GET("partner/print-orders")
    suspend fun getPrintOrders(): Response<ApiResponse<PartnerPrintOrdersData>>

    @POST("partner/print-orders/{id}/accept")
    suspend fun acceptPrintOrder(@Path("id") orderId: Long, @Body body: Map<String, String> = emptyMap()): Response<ApiResponse<PartnerPrintOrder>>

    @POST("partner/print-orders/{id}/decline")
    suspend fun declinePrintOrder(@Path("id") orderId: Long, @Body body: Map<String, String>): Response<ApiResponse<Map<String, Any>>>

    @POST("partner/print-orders/{id}/status")
    suspend fun updatePrintOrderStatus(@Path("id") orderId: Long, @Body body: Map<String, String>): Response<ApiResponse<Map<String, Any>>>

    @GET("partner/pending-edits")
    suspend fun getPendingEdits(): Response<ApiResponse<List<PartnerPendingEditItem>>>

    @GET("chat/threads")
    suspend fun getChatThreads(@Query("role") role: String = "partner"): Response<ApiResponse<List<RtcChatThread>>>

    @GET("chat/threads/{id}/messages")
    suspend fun getChatMessages(
        @Path("id") threadId: Long,
        @Query("role") role: String = "partner",
        @Query("after_id") afterId: Long = 0
    ): Response<ApiResponse<List<RtcChatMessage>>>

    @POST("chat/threads/send")
    suspend fun sendChatMessage(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<ApiResponse<Map<String, Any>>>

    @GET("calls/incoming")
    suspend fun getIncomingCalls(): Response<ApiResponse<List<WebRtcCallInfo>>>

    @POST("calls/initiate")
    suspend fun initiateCall(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<ApiResponse<Map<String, Any>>>

    @POST("calls/{id}/answer")
    suspend fun answerCall(@Path("id") callId: Long, @Body body: Map<String, String>): Response<ApiResponse<Map<String, Any>>>

    @POST("calls/{id}/ice")
    suspend fun sendIceCandidate(@Path("id") callId: Long, @Body body: Map<String, @JvmSuppressWildcards Any?>): Response<ApiResponse<Map<String, Any>>>

    @GET("calls/{id}/state")
    suspend fun getCallState(
        @Path("id") callId: Long,
        @Query("for_side") forSide: String = "callee",
        @Query("after_ice_id") afterIceId: Long = 0
    ): Response<ApiResponse<WebRtcCallStateResponse>>

    @POST("firebase/custom-token")
    suspend fun getFirebaseCustomToken(): Response<ApiResponse<Map<String, Any>>>

    @POST("calls/{id}/end")
    suspend fun endCall(@Path("id") callId: Long, @Body body: Map<String, String>): Response<ApiResponse<Map<String, Any>>>

    @GET("partner/dashboard")
    suspend fun getDashboard(): Response<ApiResponse<PartnerDashboardData>>

    @GET("partner/requests")
    suspend fun getRequests(@Query("status") status: String = "all"): Response<ApiResponse<List<PartnerRequestItem>>>

    @POST("partner/requests/{id}/status")
    suspend fun updateRequestStatus(
        @Path("id") bookingId: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ApiResponse<PartnerRequestItem>>

    @GET("partner/orders")
    suspend fun getOrders(): Response<ApiResponse<List<PartnerOrderItem>>>

    @POST("partner/orders/{id}/status")
    suspend fun updateOrderStatus(
        @Path("id") orderId: Long,
        @Body body: Map<String, String>
    ): Response<ApiResponse<Map<String, Any>>>

    @GET("partner/catalog/products")
    suspend fun getProducts(@Query("search") search: String? = null): Response<ApiResponse<List<PartnerProductItem>>>

    @POST("partner/catalog/products")
    suspend fun addProduct(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<ApiResponse<Map<String, Any>>>

    @PUT("partner/catalog/products/{id}")
    suspend fun updateProduct(
        @Path("id") productId: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ApiResponse<Map<String, Any>>>

    @PUT("partner/catalog/products/{id}/availability")
    suspend fun setProductAvailability(
        @Path("id") productId: Long,
        @Body body: Map<String, Boolean>
    ): Response<ApiResponse<Map<String, Any>>>

    @GET("partner/catalog/fleet")
    suspend fun getFleet(): Response<ApiResponse<List<PartnerFleetVehicle>>>

    @POST("partner/catalog/fleet")
    suspend fun addFleetVehicle(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<ApiResponse<Map<String, Any>>>

    @PUT("partner/catalog/fleet/{id}")
    suspend fun updateFleetVehicle(
        @Path("id") vehicleId: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ApiResponse<Map<String, Any>>>

    @PUT("partner/catalog/fleet/{id}/availability")
    suspend fun setFleetAvailability(
        @Path("id") vehicleId: Long,
        @Body body: Map<String, Boolean>
    ): Response<ApiResponse<Map<String, Any>>>

    @GET("partner/catalog/rate-card")
    suspend fun getRateCard(): Response<ApiResponse<List<PartnerRateItem>>>

    @POST("partner/catalog/rate-card")
    suspend fun addRateItem(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<ApiResponse<Map<String, Any>>>

    @PUT("partner/catalog/rate-card/{id}")
    suspend fun updateRateItem(
        @Path("id") id: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ApiResponse<Map<String, Any>>>

    @PUT("partner/catalog/rate-card/{id}/availability")
    suspend fun setRateItemAvailability(
        @Path("id") id: Long,
        @Body body: Map<String, Boolean>
    ): Response<ApiResponse<Map<String, Any>>>

    @DELETE("partner/catalog/rate-card/{id}")
    suspend fun deleteRateItem(@Path("id") id: Long): Response<ApiResponse<Map<String, Any>>>

    @GET("partner/earnings")
    suspend fun getEarnings(): Response<ApiResponse<PartnerEarningsData>>

    @POST("partner/kyc")
    suspend fun submitKyc(@Body body: Map<String, String>): Response<ApiResponse<Map<String, Any>>>

    @GET("partner/inbox")
    suspend fun getInbox(): Response<ApiResponse<PartnerInboxData>>

    @GET("partner/listings")
    suspend fun getListings(): Response<ApiResponse<List<PartnerListingItem>>>

    @POST("partner/listings")
    suspend fun createListing(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<ApiResponse<Map<String, Any>>>

    @PUT("partner/listings/{id}")
    suspend fun updateListing(
        @Path("id") listingId: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ApiResponse<Map<String, Any>>>

    @PUT("partner/listings/{id}/availability")
    suspend fun setListingAvailability(
        @Path("id") listingId: Long,
        @Body body: Map<String, Boolean>
    ): Response<ApiResponse<Map<String, Any>>>

    @GET("partner/jobs")
    suspend fun getJobs(): Response<ApiResponse<List<PartnerJobItem>>>

    @POST("partner/jobs")
    suspend fun postJob(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<ApiResponse<Map<String, Any>>>

    @DELETE("partner/jobs/{id}")
    suspend fun closeJob(@Path("id") listingId: Long): Response<ApiResponse<Map<String, Any>>>

    @GET("partner/reviews")
    suspend fun getReviews(): Response<ApiResponse<List<PartnerReviewItem>>>

    @POST("partner/reviews/{id}/reply")
    suspend fun replyReview(
        @Path("id") reviewId: Long,
        @Body body: Map<String, String>
    ): Response<ApiResponse<Map<String, Any>>>

    @GET("popup-ads")
    suspend fun getPopupAds(
        @Query("app") app: String = "partner"
    ): Response<com.hingoli.core.ads.PopupAdsResponse>

    @POST("popup-ads/{id}/event")
    suspend fun logPopupAdEvent(
        @Path("id") adId: Long,
        @Body body: com.hingoli.core.ads.PopupAdEventRequest
    ): Response<com.hingoli.core.ads.PopupAdEventResponse>

    // Real Estate Partner Endpoints (always saved as pending for admin approval)
    @GET("partner/real-estate")
    suspend fun getRealEstateListings(): Response<ApiResponse<List<PartnerRealEstateItem>>>

    @POST("partner/real-estate")
    suspend fun createRealEstateListing(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ApiResponse<PartnerRealEstateItem>>

    @PUT("partner/real-estate/{id}/status")
    suspend fun updateRealEstateStatus(
        @Path("id") propertyId: Long,
        @Body body: Map<String, String>
    ): Response<ApiResponse<Map<String, Any>>>

    // Sell Old Partner Endpoints (always saved as pending for admin approval)
    @GET("sell-old/categories")
    suspend fun getOldCategories(): Response<ApiResponse<PartnerOldCategoriesData>>

    @GET("partner/old-products")
    suspend fun getOldProducts(): Response<ApiResponse<List<PartnerSellOldItem>>>

    @POST("partner/old-products")
    suspend fun createOldProduct(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ApiResponse<PartnerSellOldItem>>

    @PUT("partner/old-products/{id}/status")
    suspend fun updateOldProductStatus(
        @Path("id") productId: Long,
        @Body body: Map<String, String>
    ): Response<ApiResponse<Map<String, Any>>>
}
