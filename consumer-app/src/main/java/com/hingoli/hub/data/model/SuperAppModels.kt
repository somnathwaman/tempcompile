package com.hingoli.hub.data.model

import com.google.gson.annotations.SerializedName

data class CityNotice(
    @SerializedName("notice_id") val noticeId: Long,
    val category: String,
    val title: String,
    @SerializedName("title_mr") val titleMr: String? = null,
    val subtitle: String? = null,
    val body: String? = null,
    @SerializedName("contact_number") val contactNumber: String? = null,
    @SerializedName("badge_text") val badgeText: String? = null,
    @SerializedName("is_pinned") val isPinned: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null
)

data class CivicComplaint(
    @SerializedName("complaint_id") val complaintId: Long,
    val category: String,
    val title: String,
    val locality: String? = null,
    val description: String? = null,
    val status: String = "submitted",
    @SerializedName("created_at") val createdAt: String? = null
)

data class CreateComplaintRequest(
    val category: String,
    val title: String,
    val locality: String,
    val description: String = ""
)

data class B2bRequirement(
    @SerializedName("requirement_id") val requirementId: Long,
    @SerializedName("category_name") val categoryName: String,
    val title: String,
    @SerializedName("quantity_text") val quantityText: String? = null,
    @SerializedName("budget_text") val budgetText: String? = null,
    val locality: String? = null,
    @SerializedName("contact_phone") val contactPhone: String? = null,
    val status: String = "open",
    @SerializedName("quotes_count") val quotesCount: Int = 0,
    @SerializedName("created_at") val createdAt: String? = null
)

data class CreateB2bRequest(
    @SerializedName("category_name") val categoryName: String,
    val title: String,
    @SerializedName("quantity_text") val quantityText: String,
    @SerializedName("budget_text") val budgetText: String = "",
    val locality: String = "Hingoli",
    @SerializedName("contact_phone") val contactPhone: String = ""
)

data class ServiceBooking(
    @SerializedName("booking_id") val bookingId: Long,
    @SerializedName("listing_id") val listingId: Long? = null,
    @SerializedName("listing_title") val listingTitle: String,
    @SerializedName("booking_type") val bookingType: String = "service",
    @SerializedName("selected_items") val selectedItems: String? = null,
    @SerializedName("scheduled_date") val scheduledDate: String? = null,
    @SerializedName("time_slot") val timeSlot: String? = null,
    @SerializedName("pickup_location") val pickupLocation: String? = null,
    @SerializedName("drop_location") val dropLocation: String? = null,
    @SerializedName("vehicle_type") val vehicleType: String? = null,
    @SerializedName("ride_pin") val ridePin: String? = null,
    @SerializedName("assigned_partner_id") val assignedPartnerId: Long? = null,
    @SerializedName("driver_name") val driverName: String? = null,
    @SerializedName("driver_phone") val driverPhone: String? = null,
    @SerializedName("driver_vehicle") val driverVehicle: String? = null,
    @SerializedName("driver_vehicle_number") val driverVehicleNumber: String? = null,
    @SerializedName("pickup_lat") val pickupLat: Double? = null,
    @SerializedName("pickup_lng") val pickupLng: Double? = null,
    @SerializedName("drop_lat") val dropLat: Double? = null,
    @SerializedName("drop_lng") val dropLng: Double? = null,
    @SerializedName("distance_km") val distanceKm: Double? = null,
    @SerializedName("estimated_amount") val estimatedAmount: Double = 0.0,
    @SerializedName("tip_amount") val tipAmount: Double = 0.0,
    @SerializedName("coupon_code") val couponCode: String? = null,
    @SerializedName("discount_amount") val discountAmount: Double = 0.0,
    @SerializedName("scheduled_at") val scheduledAt: String? = null,
    @SerializedName("cancel_reason") val cancelReason: String? = null,
    @SerializedName("arrived_at") val arrivedAt: String? = null,
    @SerializedName("payment_mode") val paymentMode: String = "pay_after_service",
    val status: String = "confirmed",
    val notes: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class CreateBookingRequest(
    @SerializedName("listing_id") val listingId: Long? = null,
    @SerializedName("listing_title") val listingTitle: String,
    @SerializedName("booking_type") val bookingType: String = "service",
    @SerializedName("selected_items") val selectedItems: String = "",
    @SerializedName("scheduled_date") val scheduledDate: String = "Today",
    @SerializedName("time_slot") val timeSlot: String = "12:00 PM - 02:00 PM",
    @SerializedName("pickup_location") val pickupLocation: String = "",
    @SerializedName("drop_location") val dropLocation: String = "",
    @SerializedName("vehicle_type") val vehicleType: String = "",
    @SerializedName("passenger_count") val passengerCount: Int? = null,
    @SerializedName("pickup_lat") val pickupLat: Double? = null,
    @SerializedName("pickup_lng") val pickupLng: Double? = null,
    @SerializedName("drop_lat") val dropLat: Double? = null,
    @SerializedName("drop_lng") val dropLng: Double? = null,
    @SerializedName("distance_km") val distanceKm: Double? = null,
    @SerializedName("estimated_amount") val estimatedAmount: Double = 0.0,
    val notes: String = ""
)

data class RideFareRuleDto(
    @SerializedName("vehicle_type") val vehicleType: String = "auto",
    @SerializedName("base_fare") val baseFare: Double = 25.0,
    @SerializedName("base_distance_km") val baseDistanceKm: Double = 1.5,
    @SerializedName("per_km_rate") val perKmRate: Double = 12.0,
    @SerializedName("min_fare") val minFare: Double = 25.0,
    @SerializedName("night_multiplier") val nightMultiplier: Double = 1.0,
    @SerializedName("default_passengers") val defaultPassengers: Int = 3,
    @SerializedName("max_passengers") val maxPassengers: Int = 3,
    @SerializedName("base_passengers") val basePassengers: Int = 3,
    @SerializedName("per_passenger_delta") val perPassengerDelta: Double = 0.0
)

data class RideStopFareDto(
    @SerializedName("override_id") val overrideId: Int = 0,
    @SerializedName("vehicle_type") val vehicleType: String = "auto",
    @SerializedName("from_label") val fromLabel: String = "",
    @SerializedName("to_label") val toLabel: String = "",
    @SerializedName("from_lat") val fromLat: Double = 0.0,
    @SerializedName("from_lng") val fromLng: Double = 0.0,
    @SerializedName("to_lat") val toLat: Double = 0.0,
    @SerializedName("to_lng") val toLng: Double = 0.0,
    @SerializedName("radius_km") val radiusKm: Double = 0.6,
    @SerializedName("fixed_fare") val fixedFare: Double = 25.0,
    @SerializedName("base_passengers") val basePassengers: Int = 3,
    @SerializedName("per_passenger_delta") val perPassengerDelta: Double = 0.0
)

data class RideFareConfigDto(
    val rules: List<RideFareRuleDto> = emptyList(),
    @SerializedName("stop_fares") val stopFares: List<RideStopFareDto> = emptyList()
)

data class LiveCaptainDto(
    @SerializedName("partner_id") val partnerId: Long,
    val name: String = "Captain",
    val role: String = "auto_rider",
    @SerializedName("business_name") val businessName: String? = null,
    @SerializedName("vehicle_type") val vehicleType: String? = null,
    @SerializedName("vehicle_number") val vehicleNumber: String? = null,
    val lat: Double = 19.7173,
    val lng: Double = 77.1489,
    val rating: Double = 4.8,
    val heading: Float = 0f
)

data class CallModeResponse(
    @SerializedName("call_mode") val callMode: String = "direct",
    @SerializedName("partner_id") val partnerId: Long = 1,
    @SerializedName("owner_name") val ownerName: String = "Business Owner"
)

data class WebRtcCallInitResponse(
    @SerializedName("call_id") val callId: Long,
    val status: String = "ringing",
    @SerializedName("callee_id") val calleeId: Long = 1,
    @SerializedName("callee_name") val calleeName: String = "Business Owner",
    @SerializedName("fcm_pushed") val fcmPushed: Boolean = true
)

data class CustomerRtcThreadDto(
    @SerializedName("thread_id") val threadId: Long,
    @SerializedName("partner_id") val partnerId: Long = 0,
    @SerializedName("partner_name") val partnerName: String? = null,
    @SerializedName("partner_business_name") val partnerBusinessName: String? = null,
    @SerializedName("partner_phone") val partnerPhone: String? = null,
    @SerializedName("listing_id") val listingId: Long? = null,
    @SerializedName("listing_title") val listingTitle: String? = null,
    @SerializedName("last_message") val lastMessage: String? = null,
    @SerializedName("last_sender") val lastSender: String = "customer",
    @SerializedName("unread_user") val unreadUser: Int = 0,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class CustomerRtcMessageDto(
    @SerializedName("message_id") val messageId: Long,
    @SerializedName("thread_id") val threadId: Long = 0,
    @SerializedName("sender_type") val senderType: String = "customer",
    @SerializedName("sender_name") val senderName: String = "",
    @SerializedName("message_text") val messageText: String = "",
    @SerializedName("is_read") val isRead: Int = 0,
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

data class NearbyListing(
    @SerializedName("listing_id") val listingId: Long,
    @SerializedName("listing_type") val listingType: String,
    val title: String,
    val description: String? = null,
    @SerializedName("category_id") val categoryId: Int = 0,
    @SerializedName("subcategory_id") val subcategoryId: Int? = null,
    @SerializedName("category_name") val categoryName: String? = null,
    val location: String? = null,
    val city: String? = null,
    val state: String? = null,
    val latitude: Double = 19.7173,
    val longitude: Double = 77.1489,
    @SerializedName("main_image_url") val mainImageUrl: String? = null,
    @SerializedName("is_verified") val isVerified: Boolean = false,
    @SerializedName("is_featured") val isFeatured: Boolean = false,
    @SerializedName("subscription_status") val subscriptionStatus: String? = null,
    @SerializedName("bid_amount") val bidAmount: Double = 0.0,
    @SerializedName("bid_positions") val bidPositions: Int = 0,
    @SerializedName("rank_position") val rankPosition: Int = 1,
    @SerializedName("view_count") val viewCount: Int = 0,
    @SerializedName("review_count") val reviewCount: Int = 0,
    @SerializedName("avg_rating") val avgRating: Double = 0.0,
    @SerializedName("distance_km") val distanceKm: Double = 0.5,
    @SerializedName("created_at") val createdAt: String? = null
)

data class FavoriteToggleRequest(
    @SerializedName("listing_id") val listingId: Long
)

data class FavoriteToggleResponse(
    @SerializedName("listing_id") val listingId: Long,
    @SerializedName("is_favorite") val isFavorite: Boolean
)

data class PartnerListingItem(
    @SerializedName("listing_id") val listingId: Long,
    @SerializedName("listing_type") val listingType: String,
    val title: String,
    @SerializedName("category_id") val categoryId: Int = 0,
    @SerializedName("category_name") val categoryName: String? = null,
    val location: String? = null,
    val city: String? = null,
    @SerializedName("main_image_url") val mainImageUrl: String? = null,
    @SerializedName("is_verified") val isVerified: Boolean = false,
    @SerializedName("is_featured") val isFeatured: Boolean = false,
    @SerializedName("subscription_status") val subscriptionStatus: String? = null,
    @SerializedName("subscription_fee") val subscriptionFee: Double = 199.0,
    @SerializedName("bid_amount") val bidAmount: Double = 0.0,
    @SerializedName("bid_positions") val bidPositions: Int = 0,
    @SerializedName("rank_position") val rankPosition: Int = 1,
    @SerializedName("view_count") val viewCount: Int = 0,
    @SerializedName("review_count") val reviewCount: Int = 0,
    @SerializedName("avg_rating") val avgRating: Double = 0.0,
    @SerializedName("created_at") val createdAt: String? = null
)

data class PartnerSummaryResponse(
    @SerializedName("active_plans") val activePlans: Int = 0,
    @SerializedName("boosted_count") val boostedCount: Int = 0,
    @SerializedName("total_views") val totalViews: Int = 0,
    @SerializedName("total_enquiries") val totalEnquiries: Int = 0,
    @SerializedName("total_bookings") val totalBookings: Int = 0,
    @SerializedName("platform_revenue") val platformRevenue: Double = 0.0,
    @SerializedName("monthly_fee") val monthlyFee: Double = 199.0,
    @SerializedName("bid_step_fee") val bidStepFee: Double = 99.0,
    @SerializedName("old_listing_fee") val oldListingFee: Double = 99.0,
    val listings: List<PartnerListingItem> = emptyList(),
    @SerializedName("recent_bookings") val recentBookings: List<ServiceBooking> = emptyList()
)

data class SuperAppHubResponse(
    val notices: List<CityNotice> = emptyList(),
    @SerializedName("b2b_requirements") val b2bRequirements: List<B2bRequirement> = emptyList(),
    val bookings: List<ServiceBooking> = emptyList(),
    val complaints: List<CivicComplaint> = emptyList(),
    @SerializedName("favorites_count") val favoritesCount: Int = 0
)
