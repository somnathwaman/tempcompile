package com.hingoli.delivery.data.model

import com.google.gson.annotations.SerializedName
import com.hingoli.core.config.HingoliConfig
import com.hingoli.core.config.HingoliRemoteConfigStore

enum class PartnerRole(
    val code: String,
    val titleEn: String,
    val titleMr: String,
    val subtitleEn: String,
    val subtitleMr: String
) {
    BIKE_RIDER(
        code = "bike_rider",
        titleEn = "Bike Rider",
        titleMr = "बाईक चालक",
        subtitleEn = "Fast city bike rides",
        subtitleMr = "शहरातील बाईक राईड"
    ),
    AUTO_RIDER(
        code = "auto_rider",
        titleEn = "Auto Rider",
        titleMr = "ऑटो चालक",
        subtitleEn = "City rickshaw rides",
        subtitleMr = "शहरातील ऑटो राईड"
    ),
    CAB_RIDER(
        code = "cab_rider",
        titleEn = "Cab Rider",
        titleMr = "कॅब चालक",
        subtitleEn = "Local cab rides",
        subtitleMr = "शहरातील कॅब राईड"
    ),
    TEMPO_DRIVER(
        code = "tempo_driver",
        titleEn = "Tempo Driver",
        titleMr = "टेम्पो चालक",
        subtitleEn = "Shifting & cargo rides",
        subtitleMr = "शिफ्टिंग व टेम्पो राईड"
    ),
    DELIVERY_BOY(
        code = "delivery_boy",
        titleEn = "Delivery Boy",
        titleMr = "डिलिव्हरी पार्टनर",
        subtitleEn = "Bazaar shopping orders",
        subtitleMr = "बाजार ऑर्डर्स डिलिव्हरी"
    ),
    TRAVEL_AGENCY(
        code = "travel_agency",
        titleEn = "Travel Agency",
        titleMr = "ट्रॅव्हल्स एजन्सी",
        subtitleEn = "Fleet, rates & tours",
        subtitleMr = "गाड्या, दर व टूर बुकिंग"
    ),
    SERVICE_PROVIDER(
        code = "service_provider",
        titleEn = "Service Provider",
        titleMr = "सेवा तज्ञ",
        subtitleEn = "Plumber, Electrician, AC",
        subtitleMr = "प्लंबर, इलेक्ट्रिशियन, AC"
    ),
    SHOP_SELLER(
        code = "shop_seller",
        titleEn = "Bazaar Seller",
        titleMr = "बाजार विक्रेता",
        subtitleEn = "Shop products & orders",
        subtitleMr = "दुकान वस्तू व ऑर्डर्स"
    ),
    BUSINESS_DIRECTORY(
        code = "business_directory",
        titleEn = "Business Listing",
        titleMr = "व्यवसाय लिस्टिंग",
        subtitleEn = "Profile, leads & jobs",
        subtitleMr = "प्रोफाइल, चौकशी व नोकऱ्या"
    ),
    REAL_ESTATE(
        code = "real_estate",
        titleEn = "Real Estate",
        titleMr = "रिअल इस्टेट",
        subtitleEn = "Plots, homes, farms & shops",
        subtitleMr = "प्लॉट, घर, शेत व दुकान"
    ),
    SELL_OLD(
        code = "sell_old",
        titleEn = "Sell Old",
        titleMr = "जुन्या वस्तू विका",
        subtitleEn = "Post multiple used items",
        subtitleMr = "अनेक जुन्या वस्तू विका"
    );

    val isRider: Boolean
        get() = this == BIKE_RIDER || this == AUTO_RIDER || this == CAB_RIDER || this == TEMPO_DRIVER

    val isDeliveryBoy: Boolean
        get() = this == DELIVERY_BOY

    val isCaptain: Boolean
        get() = isRider

    companion object {
        fun fromCode(code: String?): PartnerRole {
            return when (code?.lowercase()) {
                "bike_rider", "captain_bike", "bike" -> BIKE_RIDER
                "auto_rider", "captain_auto" -> AUTO_RIDER
                "cab_rider", "captain_cab" -> CAB_RIDER
                "tempo_driver", "captain_tempo" -> TEMPO_DRIVER
                "delivery_boy" -> DELIVERY_BOY
                "travel_agency" -> TRAVEL_AGENCY
                "service_provider", "service" -> SERVICE_PROVIDER
                "shop_seller", "shop" -> SHOP_SELLER
                "business_directory", "business" -> BUSINESS_DIRECTORY
                "real_estate", "realestate", "property" -> REAL_ESTATE
                "sell_old", "old_seller", "old" -> SELL_OLD
                else -> SERVICE_PROVIDER
            }
        }
    }
}

enum class PriceUnit(val code: String, val labelEn: String, val labelMr: String) {
    PER_SERVICE("per_service", "per service", "प्रति सेवा"),
    PER_DAY("per_day", "per day", "प्रति दिवस"),
    PER_HOUR("per_hour", "per hour", "प्रति तास"),
    PER_VISIT("per_visit", "per visit", "प्रति व्हिजिट"),
    PER_SQFT("per_sqft", "per sq.ft", "प्रति चौ.फूट"),
    PER_POINT("per_point", "per point", "प्रति पॉईंट"),
    STARTING_FROM("starting_from", "starting from", "सुरुवातीचा दर");

    companion object {
        fun fromCode(code: String?): PriceUnit =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PER_SERVICE
    }
}

data class PartnerPasswordLoginRequest(
    val phone: String,
    val password: String
)

data class PartnerCategoryDto(
    @SerializedName("category_id") val categoryId: Int = 0,
    @SerializedName("parent_id") val parentId: Int? = null,
    val name: String = "",
    @SerializedName("name_mr") val nameMr: String? = null,
    @SerializedName("listing_type") val listingType: String = "services"
) {
    fun displayName(isMarathi: Boolean): String =
        if (isMarathi && !nameMr.isNullOrBlank()) nameMr else name
}

data class PartnerRegisterRequest(
    val phone: String,
    val name: String,
    val role: String,
    @SerializedName("business_name") val businessName: String = "",
    val address: String = "",
    @SerializedName("category_id") val categoryId: Int? = null,
    @SerializedName("subcategory_id") val subcategoryId: Int? = null,
    @SerializedName("category_name") val categoryName: String = "",
    @SerializedName("subcategory_name") val subcategoryName: String = "",
    @SerializedName("vehicle_type") val vehicleType: String = "",
    @SerializedName("vehicle_number") val vehicleNumber: String = "",
    @SerializedName("identity_type") val identityType: String = "aadhaar",
    @SerializedName("identity_number") val identityNumber: String = "",
    val password: String = "",
    @SerializedName("kyc_photo_base64") val kycPhotoBase64: String = "",
    @SerializedName("selfie_photo_base64") val selfiePhotoBase64: String = "",
    @SerializedName("vehicle_photo_base64") val vehiclePhotoBase64: String = ""
)

data class PartnerRegisterResponse(
    @SerializedName("partner_id") val partnerId: Long = 0,
    val phone: String = "",
    val name: String = "",
    val role: String = "",
    @SerializedName("kyc_status") val kycStatus: String = "pending",
    @SerializedName("photo_uploaded") val photoUploaded: Boolean = false,
    @SerializedName("auto_login") val autoLogin: Boolean = false,
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    val partner: PartnerProfile? = null
)

data class PartnerSendOtpRequest(val phone: String)
data class PartnerVerifyOtpRequest(
    val phone: String,
    val otp: String,
    val name: String? = null,
    val role: String = "service",
    @SerializedName("business_name") val businessName: String? = null
)

data class PartnerSendOtpResponse(
    val phone: String,
    @SerializedName("is_new_partner") val isNewPartner: Boolean = false,
    @SerializedName("existing_role") val existingRole: String? = null,
    @SerializedName("sms_dispatched") val smsDispatched: Boolean = false
)

data class PartnerAuthResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("is_new_partner") val isNewPartner: Boolean = false,
    val partner: PartnerProfile
)

data class PartnerProfile(
    @SerializedName("partner_id") val partnerId: Long = 0,
    @SerializedName("user_id") val userId: Long? = null,
    val phone: String = "",
    val name: String = "Hingoli Partner",
    val role: String = "service",
    @SerializedName("secondary_roles") val secondaryRoles: List<String> = emptyList(),
    @SerializedName("business_name") val businessName: String = "",
    val address: String = "",
    val city: String = "Hingoli",
    @SerializedName("vehicle_type") val vehicleType: String = "",
    @SerializedName("vehicle_number") val vehicleNumber: String = "",
    @SerializedName("upi_id") val upiId: String = "",
    @SerializedName("linked_listing_id") val linkedListingId: Long? = null,
    @SerializedName("is_online") val isOnline: Boolean = true,
    @SerializedName("last_lat") val lastLat: Double = HingoliConfig.HINGOLI_LAT,
    @SerializedName("last_lng") val lastLng: Double = HingoliConfig.HINGOLI_LNG,
    @SerializedName("kyc_status") val kycStatus: String = "pending",
    @SerializedName("kyc_doc_ref") val kycDocRef: String = "",
    val rating: Double = 4.8,
    @SerializedName("total_jobs") val totalJobs: Int = 0,
    @SerializedName("total_earnings") val totalEarnings: Double = 0.0,
    @SerializedName("wallet_balance") val walletBalance: Double = 0.0
) {
    val roleEnum: PartnerRole get() = PartnerRole.fromCode(role)
}

data class PartnerWalletTransaction(
    @SerializedName("tx_id") val txId: Long = 0,
    @SerializedName("tx_type") val txType: String = "reward",
    val amount: Double = 0.0,
    @SerializedName("reference_id") val referenceId: Long? = null,
    val description: String = "",
    val status: String = "completed",
    @SerializedName("created_at") val createdAt: String? = null
)

data class PartnerWithdrawalItem(
    @SerializedName("withdrawal_id") val withdrawalId: Long = 0,
    val amount: Double = 0.0,
    @SerializedName("upi_id") val upiId: String = "",
    @SerializedName("bank_details") val bankDetails: String = "",
    val status: String = "pending",
    @SerializedName("admin_note") val adminNote: String? = null,
    @SerializedName("requested_at") val requestedAt: String? = null
)

data class PartnerWalletData(
    val balance: Double = 0.0,
    @SerializedName("reward_per_ride") val rewardPerRide: Double = HingoliRemoteConfigStore.current.monetization.riderRewardPerRideInr.toDouble(),
    @SerializedName("min_withdrawal") val minWithdrawal: Double = HingoliRemoteConfigStore.current.monetization.walletMinWithdrawalInr.toDouble(),
    @SerializedName("upi_id") val upiId: String = "",
    @SerializedName("can_withdraw") val canWithdraw: Boolean = false,
    val transactions: List<PartnerWalletTransaction> = emptyList(),
    val withdrawals: List<PartnerWithdrawalItem> = emptyList()
)

data class PartnerDutyRequest(
    @SerializedName("is_online") val isOnline: Boolean,
    val lat: Double? = null,
    val lng: Double? = null
)

data class PartnerDashboardData(
    val profile: PartnerProfile,
    @SerializedName("today_earnings") val todayEarnings: Double = 0.0,
    @SerializedName("week_earnings") val weekEarnings: Double = 0.0,
    @SerializedName("total_earnings") val totalEarnings: Double = 0.0,
    @SerializedName("total_jobs") val totalJobs: Int = 0,
    @SerializedName("pending_requests") val pendingRequests: Int = 0,
    @SerializedName("pending_orders") val pendingOrders: Int = 0,
    @SerializedName("active_products") val activeProducts: Int = 0,
    @SerializedName("active_fleet") val activeFleet: Int = 0,
    @SerializedName("total_enquiries") val totalEnquiries: Int = 0
)

data class PartnerRequestItem(
    @SerializedName("booking_id") val bookingId: Long,
    @SerializedName("listing_id") val listingId: Long? = null,
    @SerializedName("listing_title") val listingTitle: String = "",
    @SerializedName("booking_type") val bookingType: String = "service",
    @SerializedName("selected_items") val selectedItems: String? = null,
    @SerializedName("scheduled_date") val scheduledDate: String? = null,
    @SerializedName("time_slot") val timeSlot: String? = null,
    @SerializedName("pickup_location") val pickupLocation: String? = null,
    @SerializedName("drop_location") val dropLocation: String? = null,
    @SerializedName("vehicle_type") val vehicleType: String? = null,
    @SerializedName("assigned_partner_id") val assignedPartnerId: Long? = null,
    @SerializedName("pickup_lat") val pickupLat: Double? = null,
    @SerializedName("pickup_lng") val pickupLng: Double? = null,
    @SerializedName("drop_lat") val dropLat: Double? = null,
    @SerializedName("drop_lng") val dropLng: Double? = null,
    @SerializedName("distance_km") val distanceKm: Double? = null,
    @SerializedName("pickup_distance_km") val pickupDistanceKm: Double? = null,
    @SerializedName("vehicle_category") val vehicleCategory: String? = null,
    @SerializedName("offer_expires_at") val offerExpiresAt: String? = null,
    @SerializedName("seconds_remaining") val secondsRemaining: Int = 30,
    @SerializedName("estimated_amount") val estimatedAmount: Double = 0.0,
    @SerializedName("payment_mode") val paymentMode: String? = null,
    val status: String = "confirmed",
    val notes: String? = null,
    @SerializedName("ride_started_at") val rideStartedAt: String? = null,
    @SerializedName("ride_completed_at") val rideCompletedAt: String? = null,
    @SerializedName("customer_name") val customerName: String? = null,
    @SerializedName("customer_phone") val customerPhone: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class PartnerProductItem(
    @SerializedName("product_id") val productId: Long,
    @SerializedName("listing_id") val listingId: Long? = null,
    @SerializedName("product_name") val productName: String = "",
    @SerializedName("shop_category_id") val shopCategoryId: Int? = null,
    val price: Double = 0.0,
    @SerializedName("discounted_price") val discountedPrice: Double? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("stock_qty") val stockQty: Int = 10,
    @SerializedName("sell_online") val sellOnline: Boolean = false,
    @SerializedName("is_active") val isActive: Boolean = true
)

data class PartnerFleetVehicle(
    @SerializedName("vehicle_id") val vehicleId: Long,
    @SerializedName("partner_id") val partnerId: Long = 0,
    @SerializedName("vehicle_name") val vehicleName: String = "",
    @SerializedName("seats_or_capacity") val seatsOrCapacity: String = "5 Seater",
    @SerializedName("is_tempo") val isTempo: Boolean = false,
    @SerializedName("non_ac_rate_per_km") val nonAcRatePerKm: Int? = null,
    @SerializedName("ac_rate_per_km") val acRatePerKm: Int = 12,
    @SerializedName("min_km_per_day") val minKmPerDay: Int = 300,
    @SerializedName("flat_price_label") val flatPriceLabel: String? = null,
    @SerializedName("is_available") val isAvailable: Boolean = true,
    @SerializedName("image_url") val imageUrl: String? = null
)

data class PartnerRateItem(
    val id: Long,
    @SerializedName("listing_id") val listingId: Long = 0,
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    @SerializedName("discounted_price") val discountedPrice: Double? = null,
    @SerializedName("price_unit") val priceUnit: String = "per_service",
    @SerializedName("is_active") val isActive: Boolean = true
) {
    val unitEnum: PriceUnit get() = PriceUnit.fromCode(priceUnit)
}

data class PartnerDeliveryOrder(
    @SerializedName("order_id") val orderId: Long,
    @SerializedName("order_number") val orderNumber: String = "",
    @SerializedName("total_amount") val totalAmount: Double = 0.0,
    @SerializedName("payment_method") val paymentMethod: String = "razorpay",
    @SerializedName("payment_status") val paymentStatus: String = "pending",
    @SerializedName("order_status") val orderStatus: String = "packed",
    @SerializedName("delivery_earnings") val deliveryEarnings: Double = 40.0,
    @SerializedName("shop_name") val shopName: String = "Hingoli Bazaar Shop",
    @SerializedName("shop_address") val shopAddress: String = "Gandhi Chowk, Hingoli",
    @SerializedName("customer_name") val customerName: String = "Hingoli Customer",
    @SerializedName("customer_phone") val customerPhone: String = "",
    @SerializedName("delivery_address") val deliveryAddress: String = "Hingoli",
    @SerializedName("item_count") val itemCount: Int = 1,
    @SerializedName("offer_expires_at") val offerExpiresAt: String? = null,
    @SerializedName("seconds_remaining") val secondsRemaining: Int = 30,
    @SerializedName("created_at") val createdAt: String? = null
)

data class PartnerNearbyDeliveriesData(
    @SerializedName("active_deliveries") val activeDeliveries: List<PartnerDeliveryOrder> = emptyList(),
    @SerializedName("nearby_deliveries") val nearbyDeliveries: List<PartnerDeliveryOrder> = emptyList()
)

data class PartnerOrderItem(
    @SerializedName("order_id") val orderId: Long,
    @SerializedName("order_number") val orderNumber: String = "",
    @SerializedName("total_amount") val totalAmount: Double = 0.0,
    @SerializedName("payment_method") val paymentMethod: String = "razorpay",
    @SerializedName("payment_status") val paymentStatus: String = "pending",
    @SerializedName("order_status") val orderStatus: String = "pending",
    @SerializedName("delivery_earnings") val deliveryEarnings: Double = 40.0,
    @SerializedName("customer_name") val customerName: String = "Hingoli Customer",
    @SerializedName("customer_phone") val customerPhone: String = "",
    @SerializedName("delivery_address") val deliveryAddress: String = "Hingoli",
    @SerializedName("created_at") val createdAt: String? = null
)

data class PartnerPayoutItem(
    @SerializedName("payout_id") val payoutId: Long,
    @SerializedName("reference_type") val referenceType: String = "booking",
    val title: String = "",
    val amount: Double = 0.0,
    val status: String = "completed",
    @SerializedName("created_at") val createdAt: String? = null
)

data class PartnerEarningsData(
    val today: Double = 0.0,
    @SerializedName("this_week") val thisWeek: Double = 0.0,
    @SerializedName("this_month") val thisMonth: Double = 0.0,
    val total: Double = 0.0,
    @SerializedName("total_jobs") val totalJobs: Int = 0,
    @SerializedName("upi_id") val upiId: String = "",
    val payouts: List<PartnerPayoutItem> = emptyList()
)

data class PartnerEnquiryItem(
    val id: Long,
    @SerializedName("listing_id") val listingId: Long? = null,
    val title: String = "",
    @SerializedName("customer_name") val customerName: String = "",
    val phone: String = "",
    val message: String = "",
    @SerializedName("created_at") val createdAt: String? = null
)

data class PartnerInboxBooking(
    @SerializedName("booking_id") val bookingId: Long,
    val title: String = "",
    val type: String = "service",
    val summary: String = "",
    val status: String = "confirmed",
    @SerializedName("created_at") val createdAt: String? = null
)

data class PartnerInboxData(
    val enquiries: List<PartnerEnquiryItem> = emptyList(),
    val bookings: List<PartnerInboxBooking> = emptyList()
)

data class PartnerListingItem(
    @SerializedName("listing_id") val listingId: Long,
    @SerializedName("listing_type") val listingType: String = "services",
    val title: String = "",
    val description: String = "",
    @SerializedName("category_name") val categoryName: String = "",
    val location: String = "",
    val city: String = "Hingoli",
    val phone: String = "",
    val availability: String = "9 AM - 9 PM",
    @SerializedName("hourly_rate") val hourlyRate: Double = 0.0,
    @SerializedName("main_image_url") val mainImageUrl: String? = null,
    val status: String = "active",
    @SerializedName("is_verified") val isVerified: Boolean = false,
    @SerializedName("view_count") val viewCount: Int = 0,
    @SerializedName("review_count") val reviewCount: Int = 0,
    @SerializedName("avg_rating") val avgRating: Double = 0.0
)

data class PartnerJobItem(
    @SerializedName("listing_id") val listingId: Long,
    val title: String = "",
    val description: String = "",
    val location: String = "Hingoli",
    @SerializedName("employment_type") val employmentType: String = "full_time",
    @SerializedName("salary_min") val salaryMin: Double = 0.0,
    @SerializedName("salary_max") val salaryMax: Double = 0.0,
    val vacancies: Int = 1,
    @SerializedName("education_required") val educationRequired: String = "",
    val status: String = "active",
    @SerializedName("created_at") val createdAt: String? = null
)

data class PartnerReviewItem(
    @SerializedName("review_id") val reviewId: Long,
    @SerializedName("listing_id") val listingId: Long = 0,
    @SerializedName("listing_title") val listingTitle: String = "",
    @SerializedName("reviewer_name") val reviewerName: String = "Hingoli User",
    val rating: Int = 5,
    val content: String = "",
    @SerializedName("seller_response") val sellerResponse: String = "",
    @SerializedName("created_at") val createdAt: String? = null
)

data class PartnerConfigData(
    @SerializedName("daily_pass_enabled") val dailyPassEnabled: Boolean = false,
    @SerializedName("daily_pass_amount_inr") val dailyPassAmountInr: Double = 20.0,
    @SerializedName("dispatch_radius_km") val dispatchRadiusKm: Double = 1.0,
    @SerializedName("has_active_pass_today") val hasActivePassToday: Boolean = false,
    @SerializedName("can_go_online") val canGoOnline: Boolean = true
)

data class PartnerNearbyRidesData(
    @SerializedName("radius_km") val radiusKm: Double = 1.0,
    @SerializedName("active_rides") val activeRides: List<PartnerRequestItem> = emptyList(),
    @SerializedName("nearby_rides") val nearbyRides: List<PartnerRequestItem> = emptyList()
)

data class PartnerTodayRidesData(
    @SerializedName("total_rides") val totalRides: Int = 0,
    @SerializedName("completed_rides") val completedRides: Int = 0,
    @SerializedName("today_fare_total") val todayFareTotal: Double = 0.0,
    val rides: List<PartnerRequestItem> = emptyList()
)

data class PartnerPendingEditItem(
    @SerializedName("edit_id") val editId: Long,
    @SerializedName("entity_type") val entityType: String = "",
    @SerializedName("entity_id") val entityId: Long? = null,
    val action: String = "update",
    val status: String = "pending",
    @SerializedName("review_note") val reviewNote: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    val payload: Map<String, Any?> = emptyMap()
)

data class RtcChatThread(
    @SerializedName("thread_id") val threadId: Long,
    @SerializedName("partner_id") val partnerId: Long = 0,
    @SerializedName("user_id") val userId: Long? = null,
    @SerializedName("customer_name") val customerName: String = "Hingoli Customer",
    @SerializedName("customer_phone") val customerPhone: String? = null,
    @SerializedName("listing_id") val listingId: Long? = null,
    @SerializedName("listing_title") val listingTitle: String? = null,
    @SerializedName("last_message") val lastMessage: String? = null,
    @SerializedName("last_sender") val lastSender: String = "customer",
    @SerializedName("unread_partner") val unreadPartner: Int = 0,
    @SerializedName("unread_user") val unreadUser: Int = 0,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class RtcChatMessage(
    @SerializedName("message_id") val messageId: Long,
    @SerializedName("thread_id") val threadId: Long = 0,
    @SerializedName("sender_type") val senderType: String = "customer",
    @SerializedName("sender_name") val senderName: String = "",
    @SerializedName("message_text") val messageText: String = "",
    @SerializedName("is_read") val isRead: Int = 0,
    @SerializedName("created_at") val createdAt: String? = null
)

data class WebRtcCallInfo(
    @SerializedName("call_id") val callId: Long,
    @SerializedName("caller_type") val callerType: String = "customer",
    @SerializedName("caller_id") val callerId: Long = 0,
    @SerializedName("caller_name") val callerName: String = "Hingoli Customer",
    @SerializedName("callee_id") val calleeId: Long = 0,
    @SerializedName("callee_name") val calleeName: String = "Business Owner",
    @SerializedName("listing_id") val listingId: Long? = null,
    @SerializedName("listing_title") val listingTitle: String? = null,
    val status: String = "ringing",
    @SerializedName("sdp_offer") val sdpOffer: String? = null,
    @SerializedName("sdp_answer") val sdpAnswer: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class WebRtcIceCandidateDto(
    @SerializedName("candidate_id") val candidateId: Long = 0,
    @SerializedName("sdp_mid") val sdpMid: String? = null,
    @SerializedName("sdp_mline_index") val sdpMLineIndex: Int = 0,
    @SerializedName("candidate_sdp") val candidateSdp: String = ""
)

data class WebRtcCallStateResponse(
    @SerializedName("call_id") val callId: Long,
    val status: String = "ringing",
    @SerializedName("sdp_offer") val sdpOffer: String? = null,
    @SerializedName("sdp_answer") val sdpAnswer: String? = null,
    @SerializedName("caller_name") val callerName: String? = null,
    @SerializedName("callee_name") val calleeName: String? = null,
    @SerializedName("listing_title") val listingTitle: String? = null,
    @SerializedName("peer_ice") val peerIce: List<WebRtcIceCandidateDto> = emptyList()
)

data class PartnerRealEstateItem(
    @SerializedName("property_id") val propertyId: Long = 0L,
    @SerializedName("partner_id") val partnerId: Long? = null,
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
    val status: String = "pending",
    @SerializedName("view_count") val viewCount: Int = 0
)

data class PartnerOldCategoryDto(
    @SerializedName("category_id") val categoryId: Int = 0,
    val name: String = "",
    @SerializedName("name_mr") val nameMr: String = "",
    val count: Int = 0
) {
    fun displayName(isMr: Boolean): String = if (isMr && nameMr.isNotBlank()) nameMr else name
}

data class PartnerOldCategoriesData(
    @SerializedName("total_items") val totalItems: Int = 0,
    val categories: List<PartnerOldCategoryDto> = emptyList()
)

data class PartnerSellOldItem(
    @SerializedName("product_id") val productId: Long = 0L,
    @SerializedName("partner_id") val partnerId: Long? = null,
    @SerializedName("product_name") val productName: String = "",
    val description: String = "",
    val price: Double = 0.0,
    @SerializedName("image_url") val imageUrl: String? = null,
    val condition: String = "good",
    @SerializedName("age_months") val ageMonths: Int? = null,
    @SerializedName("has_bill") val hasBill: Boolean = false,
    val brand: String = "",
    val city: String = "Hingoli",
    @SerializedName("category_id") val categoryId: Int = 0,
    @SerializedName("category_name") val categoryName: String = "",
    @SerializedName("category_name_mr") val categoryNameMr: String = "",
    val status: String = "pending",
    @SerializedName("view_count") val viewCount: Int = 0
)

data class PartnerPrintOrder(
    @SerializedName("order_id") val orderId: Long = 0L,
    @SerializedName("user_id") val userId: Long? = null,
    @SerializedName("print_type") val printType: String = "xerox",
    @SerializedName("print_title_mr") val printTitleMr: String = "झेरॉक्स कॉपी",
    @SerializedName("print_title_en") val printTitleEn: String = "Xerox Copy",
    @SerializedName("color_mode") val colorMode: String = "bw",
    val sides: String = "single",
    @SerializedName("paper_type") val paperType: String = "normal",
    @SerializedName("size_label") val sizeLabel: String = "A4",
    val pages: Int = 1,
    val copies: Int = 1,
    @SerializedName("width_ft") val widthFt: Double? = null,
    @SerializedName("height_ft") val heightFt: Double? = null,
    val binding: String = "none",
    @SerializedName("file_url") val fileUrl: String? = null,
    @SerializedName("file_name") val fileName: String? = null,
    @SerializedName("file_size_kb") val fileSizeKb: Int? = null,
    @SerializedName("estimated_price") val estimatedPrice: Double = 0.0,
    @SerializedName("delivery_fee") val deliveryFee: Double = 0.0,
    @SerializedName("total_price") val totalPrice: Double = 0.0,
    @SerializedName("customer_name") val customerName: String = "Hingoli Customer",
    val phone: String = "",
    val address: String = "",
    val notes: String? = null,
    val status: String = "pending",
    @SerializedName("assigned_partner_id") val assignedPartnerId: Long? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class PartnerPrintOrdersData(
    @SerializedName("available_orders") val availableOrders: List<PartnerPrintOrder> = emptyList(),
    @SerializedName("my_orders") val myOrders: List<PartnerPrintOrder> = emptyList()
)
