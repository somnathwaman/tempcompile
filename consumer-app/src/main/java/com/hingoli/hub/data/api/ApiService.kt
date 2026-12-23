package com.hingoli.hub.data.api

import com.hingoli.hub.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    
    // ==================== PREFETCH (Batch endpoint) ====================
    
    @GET("prefetch")
    suspend fun prefetch(
        @Query("city") city: String? = null
    ): Response<PrefetchResponse>
    
    // ==================== APP CONFIG / FORCE UPDATE ====================
    
    @GET("app-config")
    suspend fun getAppConfig(
        @Header("X-App-Version") appVersion: String = ""
    ): Response<AppConfigResponse>
    
    // ==================== AUTH ====================
    
    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<LoginResponse>
    
    @POST("auth/refresh")
    suspend fun refreshToken(
        @Header("Authorization") refreshToken: String
    ): Response<LoginResponse>
    
    @POST("auth/check-phone")
    suspend fun checkPhone(
        @Body request: CheckPhoneRequest
    ): Response<ApiResponse<CheckPhoneData>>
    
    @POST("auth/send-otp")
    suspend fun sendOtp(
        @Body request: SendOtpRequest
    ): Response<ApiResponse<SendOtpData>>

    @POST("auth/reviewer-login")
    suspend fun reviewerLogin(): Response<ApiResponse<SendOtpData>>
    
    @POST("auth/verify-otp")
    suspend fun verifyOtp(
        @Body request: VerifyOtpRequest
    ): Response<OtpLoginResponse>
    
    @POST("auth/reset-password")
    suspend fun resetPassword(
        @Body request: ResetPasswordRequest
    ): Response<ApiResponse<ResetPasswordData>>
    
    @POST("auth/verify-otp")
    suspend fun signupWithOtp(
        @Body request: SignupWithOtpRequest
    ): Response<OtpLoginResponse>
    
    // ==================== CATEGORIES ====================
    
    @GET("categories")
    suspend fun getCategories(
        @Query("type") listingType: String, // "services" or "business"
        @Query("parent_id") parentId: Int? = null
    ): Response<ApiResponse<List<Category>>>
    
    @GET("categories/{id}")
    suspend fun getCategoryById(
        @Path("id") categoryId: Int
    ): Response<ApiResponse<Category>>
    
    @GET("categories/{id}/subcategories")
    suspend fun getSubcategories(
        @Path("id") categoryId: Int
    ): Response<ApiResponse<List<Category>>>
    
    // ==================== SHOP CATEGORIES (for new products) ====================
    
    @GET("shop-categories")
    suspend fun getShopCategories(
        @Query("level") level: Int? = null,
        @Query("parent_id") parentId: Int? = null,
        @Query("with_subcategories") withSubcategories: Int? = null
    ): Response<ApiResponse<List<ShopCategory>>>
    
    @GET("shop-categories/{id}")
    suspend fun getShopCategoryById(
        @Path("id") categoryId: Int
    ): Response<ApiResponse<ShopCategory>>
    
    @GET("shop-categories/{id}/subcategories")
    suspend fun getShopSubcategories(
        @Path("id") categoryId: Int
    ): Response<ApiResponse<List<ShopCategory>>>
    
    // ==================== OLD CATEGORIES (for used/second-hand items) ====================
    
    @GET("old-categories")
    suspend fun getOldCategories(
        @Query("level") level: Int? = null,
        @Query("parent_id") parentId: Int? = null,
        @Query("with_subcategories") withSubcategories: Int? = null
    ): Response<ApiResponse<List<OldCategory>>>
    
    @GET("old-categories/{id}")
    suspend fun getOldCategoryById(
        @Path("id") categoryId: Int
    ): Response<ApiResponse<OldCategory>>
    
    @GET("old-categories/{id}/subcategories")
    suspend fun getOldSubcategories(
        @Path("id") categoryId: Int
    ): Response<ApiResponse<List<OldCategory>>>
    
    // ==================== OLD PRODUCTS (used items C2C marketplace) ====================
    
    @GET("old-products")
    suspend fun getOldProducts(
        @Query("category_id") categoryId: Int? = null,
        @Query("city") city: String? = null,
        @Query("condition") condition: String? = null,
        @Query("search") search: String? = null,
        @Query("user_id") userId: Long? = null,
        @Query("min_price") minPrice: Double? = null,
        @Query("max_price") maxPrice: Double? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<OldProductsResponse>>
    
    @GET("old-products/{id}")
    suspend fun getOldProductById(
        @Path("id") productId: Long
    ): Response<ApiResponse<OldProduct>>
    
    @Multipart
    @POST("old-products")
    suspend fun createOldProduct(
        @PartMap fields: Map<String, @JvmSuppressWildcards okhttp3.RequestBody>,
        @Part image: okhttp3.MultipartBody.Part? = null
    ): Response<ApiResponse<Any>>
    
    @Multipart
    @PUT("old-products/{id}")
    suspend fun updateOldProduct(
        @Path("id") productId: Long,
        @PartMap fields: Map<String, @JvmSuppressWildcards okhttp3.RequestBody>,
        @Part image: okhttp3.MultipartBody.Part? = null
    ): Response<ApiResponse<Any>>
    
    @DELETE("old-products/{id}")
    suspend fun deleteOldProduct(
        @Path("id") productId: Long
    ): Response<ApiResponse<Any>>
    
    // ==================== LISTINGS ====================
    
    @GET("listings")
    suspend fun getListings(
        @Query("type") listingType: String? = null,
        @Query("category_id") categoryId: Int? = null,
        @Query("subcategory_id") subcategoryId: Int? = null,
        @Query("city") city: String? = null,
        @Query("search") search: String? = null,
        @Query("condition") condition: String? = null, // "old" or "new"
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): Response<ApiResponse<List<Listing>>>
    
    @GET("listings")
    suspend fun getFeaturedListings(
        @Query("featured") featured: Int = 1,
        @Query("per_page") limit: Int = 10
    ): Response<ApiResponse<List<Listing>>>
    
    @GET("listings/{id}")
    suspend fun getListingById(
        @Path("id") listingId: Long
    ): Response<ApiResponse<Listing>>
    
    @GET("listings/{id}/price-list")
    suspend fun getListingPriceList(
        @Path("id") listingId: Long
    ): Response<ApiResponse<List<PriceListItem>>>
    
    @GET("listings/{id}/reviews")
    suspend fun getListingReviews(
        @Path("id") listingId: Long,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 10
    ): Response<ApiResponse<List<Review>>>
    
    @POST("listings/{id}/reviews")
    suspend fun addReview(
        @Path("id") listingId: Long,
        @Body request: AddReviewRequest
    ): Response<ApiResponse<Review>>
    
    @Multipart
    @POST("listings")
    suspend fun createListing(
        @PartMap fields: Map<String, @JvmSuppressWildcards okhttp3.RequestBody>,
        @Part image: okhttp3.MultipartBody.Part? = null
    ): Response<ApiResponse<Listing>>
    
    @Multipart
    @PUT("listings/{id}")
    suspend fun updateListing(
        @Path("id") listingId: Long,
        @PartMap fields: Map<String, @JvmSuppressWildcards okhttp3.RequestBody>,
        @Part image: okhttp3.MultipartBody.Part? = null
    ): Response<ApiResponse<Listing>>
    
    // ==================== CITIES ====================
    
    @GET("cities")
    suspend fun getCities(
        @Query("state_id") stateId: Int? = null
    ): Response<ApiResponse<List<City>>>
    
    // ==================== BANNERS ====================
    
    @GET("banners")
    suspend fun getBanners(
        @Query("placement") placement: String? = null,
        @Query("city") city: String? = null
    ): Response<ApiResponse<List<Banner>>>


    // ==================== USER LISTINGS ====================
    
    @DELETE("listings/{id}")
    suspend fun deleteListing(
        @Path("id") listingId: Long
    ): Response<ApiResponse<Unit>>

    // ==================== SUBSCRIPTION (₹199/mo) & POSITION BID (₹99/step) ====================

    @GET("listings/{id}/competitors")
    suspend fun getListingCompetitors(
        @Path("id") listingId: Long
    ): Response<ApiResponse<CompetitorsResponse>>

    @POST("listings/{id}/subscribe")
    suspend fun subscribeListing(
        @Path("id") listingId: Long
    ): Response<ApiResponse<SubscribeResponse>>

    @POST("listings/{id}/bid")
    suspend fun bidListingPosition(
        @Path("id") listingId: Long,
        @Body request: BidPositionRequest
    ): Response<ApiResponse<BidPositionResponse>>
    
    // ==================== PRICE LIST ====================
    
    @POST("listings/{id}/price-list")
    suspend fun addPriceListItem(
        @Path("id") listingId: Long,
        @Body request: AddPriceListItemRequest
    ): Response<ApiResponse<PriceListItem>>
    
    @DELETE("listings/{id}/price-list/{itemId}")
    suspend fun deletePriceListItem(
        @Path("id") listingId: Long,
        @Path("itemId") itemId: Long
    ): Response<ApiResponse<Unit>>
    
    // ==================== GALLERY IMAGES ====================
    
    @Multipart
    @POST("listings/{id}/images")
    suspend fun addListingImage(
        @Path("id") listingId: Long,
        @Part image: okhttp3.MultipartBody.Part
    ): Response<ApiResponse<ListingImage>>
    
    @DELETE("listings/{id}/images/{imageId}")
    suspend fun deleteListingImage(
        @Path("id") listingId: Long,
        @Path("imageId") imageId: Long
    ): Response<ApiResponse<Unit>>
    
    // ==================== USER PROFILE ====================
    
    @GET("user/profile")
    suspend fun getProfile(): Response<ApiResponse<UserProfile>>
    
    @PUT("user/profile")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest
    ): Response<ApiResponse<UserProfile>>
    
    // ==================== NOTIFICATIONS ====================
    
    @POST("notifications/register-token")
    suspend fun registerFcmToken(
        @Body request: RegisterFcmTokenRequest
    ): Response<ApiResponse<Any>>
    
    @GET("notifications/history")
    suspend fun getNotificationHistory(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<NotificationHistoryResponse>
    
    @GET("notifications/unread-count")
    suspend fun getUnreadCount(): Response<UnreadCountResponse>
    
    @POST("notifications/mark-read")
    suspend fun markNotificationsRead(
        @Body request: MarkReadRequest? = null
    ): Response<ApiResponse<Any>>
    
    // ==================== CART ====================
    
    @GET("cart")
    suspend fun getCart(): Response<ApiResponse<CartResponse>>
    
    @POST("cart")
    suspend fun addToCart(
        @Body request: AddToCartRequest
    ): Response<ApiResponse<Any>>
    
    @PUT("cart/{id}")
    suspend fun updateCartItem(
        @Path("id") cartItemId: Long,
        @Body request: UpdateCartRequest
    ): Response<ApiResponse<Any>>
    
    @DELETE("cart/{id}")
    suspend fun removeCartItem(
        @Path("id") cartItemId: Long
    ): Response<ApiResponse<Any>>
    
    @DELETE("cart")
    suspend fun clearCart(): Response<ApiResponse<Any>>
    
    // ==================== ADDRESSES ====================
    
    @GET("addresses")
    suspend fun getAddresses(): Response<ApiResponse<List<UserAddress>>>
    
    @POST("addresses")
    suspend fun addAddress(
        @Body request: AddAddressRequest
    ): Response<ApiResponse<Any>>
    
    @PUT("addresses/{id}")
    suspend fun updateAddress(
        @Path("id") addressId: Int,
        @Body request: AddAddressRequest
    ): Response<ApiResponse<Any>>
    
    @DELETE("addresses/{id}")
    suspend fun deleteAddress(
        @Path("id") addressId: Int
    ): Response<ApiResponse<Any>>
    
    @PUT("addresses/{id}/default")
    suspend fun setDefaultAddress(
        @Path("id") addressId: Int
    ): Response<ApiResponse<Any>>
    
    // ==================== ORDERS ====================
    
    @GET("orders")
    suspend fun getOrders(): Response<ApiResponse<List<Order>>>
    
    @GET("orders/{id}")
    suspend fun getOrderById(
        @Path("id") orderId: Long
    ): Response<ApiResponse<OrderDetail>>
    
    @POST("orders")
    suspend fun createOrder(
        @Body request: CreateOrderRequest
    ): Response<ApiResponse<CreateOrderResponse>>
    
    @POST("orders/{id}/verify")
    suspend fun verifyPayment(
        @Path("id") orderId: Long,
        @Body request: VerifyPaymentRequest
    ): Response<ApiResponse<Any>>
    
    // ==================== DELIVERY ====================
    
    @GET("delivery/check")
    suspend fun checkDelivery(
        @Query("pincode") pincode: String
    ): Response<ApiResponse<DeliveryEstimate>>
    
    // ==================== ENQUIRIES ====================
    
    @POST("enquiries")
    suspend fun logEnquiry(
        @Body request: LogEnquiryRequest
    ): Response<ApiResponse<Any>>
    
    // ==================== SHOP PRODUCTS ====================
    
    @GET("products")
    suspend fun getShopProducts(
        @Query("listing_id") listingId: Long? = null,
        // Note: condition param removed - shop_products is ALWAYS for new products
        // Old/used products use the old-products API which reads from old_products table
        @Query("shop_category_id") shopCategoryId: Int? = null, // Uses shop_categories table
        @Query("city") city: String? = null,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): Response<ApiResponse<ShopProductsResponse>>
    
    @GET("products/{id}")
    suspend fun getShopProduct(
        @Path("id") productId: Long
    ): Response<ApiResponse<ShopProduct>>
    
    // Add product to business listing (showcase only, sell_online=0)
    @Multipart
    @POST("products")
    suspend fun addBusinessProduct(
        @PartMap fields: Map<String, @JvmSuppressWildcards okhttp3.RequestBody>,
        @Part image: okhttp3.MultipartBody.Part? = null
    ): Response<ApiResponse<ShopProduct>>
    
    // Delete product from business listing
    @DELETE("products/{id}")
    suspend fun deleteBusinessProduct(
        @Path("id") productId: Long
    ): Response<ApiResponse<Any>>
    
    // Add shop product to cart (uses same endpoint with product_id)
    @POST("cart")
    suspend fun addShopProductToCart(
        @Body request: AddToCartRequest
    ): Response<ApiResponse<Any>>
    
    // ==================== PRODUCT REVIEWS ====================
    
    @GET("products/{id}/reviews")
    suspend fun getProductReviews(
        @Path("id") productId: Long,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 10
    ): Response<ApiResponse<List<Review>>>
    
    @Multipart
    @POST("products/{id}/reviews")
    suspend fun addProductReview(
        @Path("id") productId: Long,
        @PartMap fields: Map<String, @JvmSuppressWildcards okhttp3.RequestBody>,
        @Part images: List<okhttp3.MultipartBody.Part>? = null
    ): Response<ApiResponse<Review>>
    
    // Simple JSON version without images
    @POST("products/{id}/reviews")
    suspend fun addProductReviewSimple(
        @Path("id") productId: Long,
        @Body request: AddReviewRequest
    ): Response<ApiResponse<Review>>
    
    // ==================== OLD PRODUCT REVIEWS (used items) ====================
    
    @GET("old-products/{id}/reviews")
    suspend fun getOldProductReviews(
        @Path("id") productId: Long,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 10
    ): Response<ApiResponse<List<Review>>>
    
    @POST("old-products/{id}/reviews")
    suspend fun addOldProductReviewSimple(
        @Path("id") productId: Long,
        @Body request: AddReviewRequest
    ): Response<ApiResponse<Review>>
    
    // ==================== APP STATS ====================
    
    @GET("stats")
    suspend fun getAppStats(): Response<ApiResponse<AppStats>>

    // ==================== HINGOLI SUPER APP ENDPOINTS ====================

    @GET("super-app-hub")
    suspend fun getSuperAppHub(): Response<ApiResponse<SuperAppHubResponse>>

    @GET("city-notices")
    suspend fun getCityNotices(
        @Query("category") category: String? = null
    ): Response<ApiResponse<List<CityNotice>>>

    @GET("civic-complaints")
    suspend fun getCivicComplaints(): Response<ApiResponse<List<CivicComplaint>>>

    @POST("civic-complaints")
    suspend fun createCivicComplaint(
        @Body request: CreateComplaintRequest
    ): Response<ApiResponse<CivicComplaint>>

    @GET("b2b/requirements")
    suspend fun getB2bRequirements(): Response<ApiResponse<List<B2bRequirement>>>

    @POST("b2b/requirements")
    suspend fun createB2bRequirement(
        @Body request: CreateB2bRequest
    ): Response<ApiResponse<B2bRequirement>>

    @GET("bookings")
    suspend fun getBookings(
        @Query("type") type: String? = null
    ): Response<ApiResponse<List<ServiceBooking>>>

    @POST("bookings")
    suspend fun createBooking(
        @Body request: CreateBookingRequest
    ): Response<ApiResponse<ServiceBooking>>

    @GET("nearby")
    suspend fun getNearbyListings(
        @Query("lat") lat: Double = 19.7173,
        @Query("lng") lng: Double = 77.1489,
        @Query("filter") filter: String = "all",
        @Query("city") city: String? = null
    ): Response<ApiResponse<List<NearbyListing>>>

    @GET("favorites")
    suspend fun getFavorites(): Response<ApiResponse<List<Listing>>>

    @POST("favorites/toggle")
    suspend fun toggleFavorite(
        @Body request: FavoriteToggleRequest
    ): Response<ApiResponse<FavoriteToggleResponse>>

    @GET("partner/summary")
    suspend fun getPartnerSummary(): Response<ApiResponse<PartnerSummaryResponse>>

    @GET("partner/captains/online")
    suspend fun getOnlineCaptains(
        @Query("role") role: String? = null
    ): Response<ApiResponse<List<LiveCaptainDto>>>

    @GET("call/mode")
    suspend fun getCallMode(
        @Query("listing_id") listingId: Long? = null,
        @Query("owner_user_id") ownerUserId: Long? = null,
        @Query("partner_id") partnerId: Long? = null
    ): Response<ApiResponse<CallModeResponse>>

    @GET("bookings/{id}")
    suspend fun getBookingDetail(@Path("id") bookingId: Long): Response<ApiResponse<ServiceBooking>>

    @GET("rides/fare-config")
    suspend fun getRideFareConfig(): Response<ApiResponse<RideFareConfigDto>>

    @POST("bookings/{id}/cancel")
    suspend fun cancelBooking(
        @Path("id") bookingId: Long,
        @Body body: Map<String, String> = emptyMap()
    ): Response<ApiResponse<Map<String, Any>>>

    @POST("bookings/{id}/rate")
    suspend fun rateRideBooking(
        @Path("id") bookingId: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<ApiResponse<Map<String, Any>>>

    @POST("bookings/{id}/share")
    suspend fun shareRideBooking(
        @Path("id") bookingId: Long
    ): Response<ApiResponse<Map<String, String>>>

    @POST("bookings/{id}/boost-tip")
    suspend fun boostRideTip(
        @Path("id") bookingId: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<ApiResponse<Map<String, Any>>>

    @POST("rides/validate-coupon")
    suspend fun validateRideCoupon(
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<ApiResponse<Map<String, Any>>>

    @POST("rides/demand-log")
    suspend fun logRideDemand(
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<ApiResponse<Map<String, Any>>>

    @GET("chat/threads")
    suspend fun getCustomerChatThreads(
        @Query("role") role: String = "customer",
        @Query("user_id") userId: Long
    ): Response<ApiResponse<List<CustomerRtcThreadDto>>>

    @GET("chat/threads/{id}/messages")
    suspend fun getCustomerChatMessages(
        @Path("id") threadId: Long,
        @Query("role") role: String = "customer",
        @Query("after_id") afterId: Long = 0
    ): Response<ApiResponse<List<CustomerRtcMessageDto>>>

    @POST("chat/threads/send")
    suspend fun sendPartnerChatMessage(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ApiResponse<Map<String, Any>>>

    @POST("calls/initiate")
    suspend fun initiateWebRtcCall(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ApiResponse<WebRtcCallInitResponse>>

    @GET("calls/incoming")
    suspend fun getIncomingCustomerCalls(
        @Query("for") forSide: String = "customer",
        @Query("user_id") userId: Long
    ): Response<ApiResponse<List<WebRtcCallStateResponse>>>

    @POST("calls/{id}/answer")
    suspend fun answerWebRtcCall(
        @Path("id") callId: Long,
        @Body body: Map<String, String>
    ): Response<ApiResponse<Map<String, Any>>>

    @POST("calls/{id}/ice")
    suspend fun sendWebRtcIce(
        @Path("id") callId: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ApiResponse<Map<String, Any>>>

    @GET("calls/{id}/state")
    suspend fun getWebRtcCallState(
        @Path("id") callId: Long,
        @Query("for_side") forSide: String = "caller",
        @Query("after_ice_id") afterIceId: Long = 0
    ): Response<ApiResponse<WebRtcCallStateResponse>>

    @POST("firebase/custom-token")
    suspend fun getFirebaseCustomToken(): Response<ApiResponse<Map<String, Any>>>

    @POST("calls/{id}/end")
    suspend fun endWebRtcCall(
        @Path("id") callId: Long,
        @Body body: Map<String, String>
    ): Response<ApiResponse<Map<String, Any>>>

    @POST("old-products/{id}/bid")
    suspend fun bidOldProductPosition(
        @Path("id") productId: Long,
        @Body request: BidPositionRequest
    ): Response<ApiResponse<BidPositionResponse>>

    @GET("popup-ads")
    suspend fun getPopupAds(
        @Query("app") app: String = "connect"
    ): Response<com.hingoli.core.ads.PopupAdsResponse>

    @GET("bazaar/delivery-config")
    suspend fun getBazaarDeliveryConfig(): Response<ApiResponse<com.hingoli.hub.ui.old.BazaarDeliveryConfigDto>>

    @GET("config/bootstrap")
    suspend fun getRemoteConfigBootstrap(): Response<ApiResponse<com.hingoli.core.config.RemoteBootstrapData>>

    @POST("popup-ads/{id}/event")
    suspend fun logPopupAdEvent(
        @Path("id") adId: Long,
        @Body body: com.hingoli.core.ads.PopupAdEventRequest
    ): Response<com.hingoli.core.ads.PopupAdEventResponse>

    @GET("businesses/popular")
    suspend fun getPopularBusinesses(
        @Query("limit") limit: Int = 10
    ): Response<ApiResponse<List<BusinessDirectoryItem>>>

    @GET("businesses/categories")
    suspend fun getBusinessCategories(): Response<ApiResponse<BusinessCategoriesResponse>>

    @GET("businesses")
    suspend fun getBusinessDirectory(
        @Query("q") query: String? = null,
        @Query("category_id") categoryId: Int? = null,
        @Query("subcategory_id") subcategoryId: Int? = null,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): Response<ApiResponse<BusinessListResponse>>

    @GET("real-estate/featured")
    suspend fun getFeaturedRealEstate(
        @Query("limit") limit: Int = 4
    ): Response<ApiResponse<List<RealEstateListingItem>>>

    @GET("real-estate")
    suspend fun getRealEstateListings(
        @Query("type") propertyType: String? = null,
        @Query("deal") dealType: String? = null,
        @Query("q") query: String? = null,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): Response<ApiResponse<RealEstateListResponse>>

    @GET("sell-old/home")
    suspend fun getSellOldHome(
        @Query("limit") limit: Int = 8,
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null
    ): Response<ApiResponse<List<SellOldItem>>>

    @GET("sell-old/categories")
    suspend fun getSellOldCategories(): Response<ApiResponse<SellOldCategoriesResponse>>

    @GET("sell-old")
    suspend fun getSellOldListings(
        @Query("q") query: String? = null,
        @Query("category_id") categoryId: Int? = null,
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): Response<ApiResponse<SellOldListResponse>>

    @GET("print-orders/rates")
    suspend fun getPrintOrderRates(): Response<ApiResponse<List<PrintRateRule>>>

    @Multipart
    @POST("print-orders/upload")
    suspend fun uploadPrintFile(
        @Part file: okhttp3.MultipartBody.Part
    ): Response<ApiResponse<PrintUploadResponse>>

    @POST("print-orders")
    suspend fun createPrintOrder(
        @Body request: PrintOrderRequest
    ): Response<ApiResponse<PrintOrderResponse>>

    @GET("print-orders/mine")
    suspend fun getMyPrintOrders(): Response<ApiResponse<List<MyPrintOrderItem>>>

    @GET("city-pulse")
    suspend fun getCityPulse(): Response<ApiResponse<CityPulseResponse>>
}
