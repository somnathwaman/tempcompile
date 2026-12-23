package com.hingoli.hub.ui.old

import android.app.Activity
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.hingoli.hub.R
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.api.TokenManager
import com.hingoli.hub.data.model.AddAddressRequest
import com.hingoli.hub.data.model.AddToCartRequest
import com.hingoli.hub.data.model.CreateOrderRequest
import com.hingoli.hub.data.model.ShopProduct
import com.hingoli.hub.data.model.VerifyPaymentRequest
import com.hingoli.hub.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

val BazaarOrange = BazaarThemeColor
val BazaarOrangeBright = Color(0xFFF97316)
val BazaarOrangeDark = BazaarThemeDark
val BazaarOrangeSoft = Color(0xFFFFF7ED)
val BazaarDealGreen = StatusSuccess
val BazaarCanvas = CanvasLight

/**
 * Normalizes unit selling price and optional MRP for any ShopProduct regardless of
 * whether the backend row put the discounted price lower or higher than `price`.
 */
fun ShopProduct.bazaarPrices(): Pair<Double, Double?> {
    val dp = discountedPrice
    return when {
        dp != null && dp > 0.0 && dp < price -> dp to price
        dp != null && dp > price -> price to dp
        else -> price to null
    }
}

fun ShopProduct.bazaarDiscountPercent(): Int {
    val (selling, mrp) = bazaarPrices()
    if (mrp == null || mrp <= selling) return 0
    return (((mrp - selling) / mrp) * 100).toInt().coerceIn(1, 90)
}

/**
 * Horizontal scrollable quick-commerce shopping categories inside Bazaar.
 * Explicitly excludes Auto Ride & Bill Pay per product direction.
 */
data class BazaarShoppingCategory(
    val id: Int,
    val titleMr: String,
    val titleEn: String,
    @DrawableRes val iconRes: Int,
    val gradientTop: Color,
    val gradientBottom: Color,
    val keywords: List<String>,
    val iconKey: String = ""
) {
    fun resolvedIconUrl(): String =
        com.hingoli.core.config.HingoliRemoteConfigStore.current.assets.bazaarCategoryIcons[iconKey].orEmpty()
}

val BAZAAR_SHOPPING_CATEGORIES = listOf(
    BazaarShoppingCategory(
        id = -2,
        titleMr = "किराणा व भाजी",
        titleEn = "Grocery",
        iconRes = R.drawable.img_bz_cat_grocery,
        gradientTop = Color(0xFFDDF6CC),
        gradientBottom = Color(0xFFBCE8A2),
        keywords = listOf("grocery", "kirana", "veg", "vegetable", "fruit", "dal", "rice", "oil", "tea", "coffee", "milk", "sugar", "atta", "flour", "poha", "ghee", "honey", "almond", "cashew", "dry fruit", "masala", "turmeric", "spice", "juice", "food", "bakery", "sweet", "किराणा", "भाजी"),
        iconKey = "grocery"
    ),
    BazaarShoppingCategory(
        id = -3,
        titleMr = "मोबाईल",
        titleEn = "Mobiles",
        iconRes = R.drawable.img_bz_cat_mobile,
        gradientTop = StatusSkyBg,
        gradientBottom = Color(0xFFBAE6FD),
        keywords = listOf("mobile", "smartphone", "phone", "5g", "iphone", "samsung", "redmi", "realme", "vivo", "oppo", "charger", "power bank", "earbud", "neckband", "मोबाईल"),
        iconKey = "mobile"
    ),
    BazaarShoppingCategory(
        id = -4,
        titleMr = "इलेक्ट्रॉनिक्स",
        titleEn = "Electronics",
        iconRes = R.drawable.img_bz_cat_electronics,
        gradientTop = Color(0xFFEDE9FE),
        gradientBottom = Color(0xFFDDD6FE),
        keywords = listOf("electronic", "headphone", "earbud", "neckband", "power bank", "tv", "laptop", "speaker", "watch", "fridge", "cooler", "fan", "appliance", "kettle", "iron", "steam", "immersion", "water heater", "purifier", "vacuum", "इलेक्ट्रॉनिक्स"),
        iconKey = "electronics"
    ),
    BazaarShoppingCategory(
        id = -5,
        titleMr = "फॅशन",
        titleEn = "Fashion",
        iconRes = R.drawable.img_bz_cat_fashion,
        gradientTop = Color(0xFFFFE4E6),
        gradientBottom = Color(0xFFFECDD3),
        keywords = listOf("fashion", "cloth", "shirt", "t-shirt", "polo", "saree", "kurta", "kurti", "shoe", "sneaker", "footwear", "dress", "jeans", "apparel", "फॅशन"),
        iconKey = "fashion"
    ),
    BazaarShoppingCategory(
        id = -6,
        titleMr = "फर्निचर",
        titleEn = "Furniture",
        iconRes = R.drawable.img_bz_cat_furniture,
        gradientTop = StatusWarningBg,
        gradientBottom = Color(0xFFFDE68A),
        keywords = listOf("furniture", "chair", "sofa", "study table", "laptop table", "table", "bed", "wardrobe", "cupboard", "shoe rack", "rack", "lamp", "decor", "फर्निचर"),
        iconKey = "furniture"
    ),
    BazaarShoppingCategory(
        id = -7,
        titleMr = "औषधे",
        titleEn = "Medicines",
        iconRes = R.drawable.img_bz_cat_medicine,
        gradientTop = Color(0xFFCCFBF1),
        gradientBottom = Color(0xFF99F6E4),
        keywords = listOf("medicine", "medical", "pharma", "wellness", "health", "tablet", "capsule", "syrup", "vitamin", "multivitamin", "chyawanprash", "thermometer", "oximeter", "bp monitor", "protein", "first aid", "supplement", "औषध"),
        iconKey = "medicine"
    ),
    BazaarShoppingCategory(
        id = -8,
        titleMr = "सौंदर्य व केअर",
        titleEn = "Beauty",
        iconRes = R.drawable.img_bz_cat_beauty,
        gradientTop = Color(0xFFFCE7F3),
        gradientBottom = Color(0xFFFBCFE8),
        keywords = listOf("beauty", "skincare", "cosmetic", "skin", "face wash", "sunscreen", "moisturizer", "lotion", "serum", "cream", "shampoo", "soap", "perfume", "grooming", "personal care", "trimmer", "shaver", "hair dryer", "styler", "सौंदर्य"),
        iconKey = "beauty"
    ),
    BazaarShoppingCategory(
        id = -9,
        titleMr = "घर व किचन",
        titleEn = "Kitchen",
        iconRes = R.drawable.img_bz_cat_kitchen,
        gradientTop = Color(0xFFFFEDD5),
        gradientBottom = Color(0xFFFED7AA),
        keywords = listOf("kitchen", "mixer", "grinder", "cooker", "utensil", "pan", "bottle", "steel", "induction", "sandwich", "fryer", "grill", "toast", "blender", "chopper", "किचन", "घर"),
        iconKey = "kitchen"
    ),
    BazaarShoppingCategory(
        id = -10,
        titleMr = "क्रीडा व खेळणी",
        titleEn = "Sports & Toys",
        iconRes = R.drawable.img_bz_cat_sports,
        gradientTop = Color(0xFFDBEAFE),
        gradientBottom = Color(0xFFBFDBFE),
        keywords = listOf("sport", "toy", "badminton", "racket", "shuttle", "cricket", "bat", "football", "gym", "fitness", "puzzle", "blocks", "remote control", "game", "क्रीडा", "खेळ"),
        iconKey = "sports"
    ),
    BazaarShoppingCategory(
        id = -11,
        titleMr = "पुस्तके व स्टेशनरी",
        titleEn = "Books",
        iconRes = R.drawable.img_bz_cat_books,
        gradientTop = StatusSuccessSoft,
        gradientBottom = Color(0xFFBBF7D0),
        keywords = listOf("book", "stationery", "notebook", "long book", "diary", "pen", "pencil", "geometry box", "backpack", "school bag", "exam", "पुस्तक"),
        iconKey = "books"
    )
)

fun findBazaarCategoryByIdOrName(categoryId: Int, categoryName: String): BazaarShoppingCategory? {
    return BAZAAR_SHOPPING_CATEGORIES.firstOrNull { it.id == categoryId }
        ?: BAZAAR_SHOPPING_CATEGORIES.firstOrNull {
            it.titleMr.equals(categoryName, ignoreCase = true) ||
                it.titleEn.equals(categoryName, ignoreCase = true)
        }
}

private val FURNITURE_KEYWORDS = listOf("furniture", "chair", "sofa", "table", "bed", "wardrobe", "cupboard", "shoe rack", "rack")

fun ShopProduct.matchesBazaarCategory(category: BazaarShoppingCategory): Boolean {
    val nameAndDesc = "${productName} ${description.orEmpty()}".lowercase()
    val scId = shopCategoryId
    if (scId != null && scId > 0) {
        return when (category.id) {
            -2 -> scId in listOf(1, 2, 3, 4, 5, 6)
            -3 -> scId == 7
            -4 -> scId == 8 || (scId == 7 && (nameAndDesc.contains("earbud") || nameAndDesc.contains("neckband") || nameAndDesc.contains("power bank")))
            -5 -> scId == 10
            -6 -> scId == 9 && FURNITURE_KEYWORDS.any { nameAndDesc.contains(it) }
            -7 -> scId == 12
            -8 -> scId == 11
            -9 -> scId == 9 && FURNITURE_KEYWORDS.none { nameAndDesc.contains(it) }
            -10 -> scId == 13
            -11 -> scId == 16
            else -> false
        }
    }
    val haystack = "${productName} ${categoryName.orEmpty()} ${subcategoryName.orEmpty()} ${description.orEmpty()}".lowercase()
    return category.keywords.any { kw -> haystack.contains(kw.lowercase()) }
}

data class BazaarCartItem(
    val product: ShopProduct,
    val quantity: Int
)

@Singleton
class BazaarCartManager @Inject constructor(
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
    private val razorpayCheckoutManager: RazorpayCheckoutManager
) {
    private val _items = MutableStateFlow<List<BazaarCartItem>>(emptyList())
    val items: StateFlow<List<BazaarCartItem>> = _items.asStateFlow()
    private val verifyScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun addProduct(product: ShopProduct, qty: Int = 1) {
        val current = _items.value.toMutableList()
        val idx = current.indexOfFirst { it.product.productId == product.productId }
        if (idx >= 0) {
            current[idx] = current[idx].copy(quantity = (current[idx].quantity + qty).coerceAtLeast(1))
        } else {
            current.add(BazaarCartItem(product = product, quantity = qty.coerceAtLeast(1)))
        }
        _items.value = current
    }

    fun increment(productId: Long) {
        _items.value = _items.value.map {
            if (it.product.productId == productId) it.copy(quantity = it.quantity + 1) else it
        }
    }

    fun decrement(productId: Long) {
        _items.value = _items.value.mapNotNull {
            if (it.product.productId != productId) {
                it
            } else if (it.quantity > 1) {
                it.copy(quantity = it.quantity - 1)
            } else {
                null
            }
        }
    }

    fun remove(productId: Long) {
        _items.value = _items.value.filterNot { it.product.productId == productId }
    }

    fun clearCart() {
        _items.value = emptyList()
    }

    suspend fun getCustomerDefaults(): Pair<String, String> {
        val name = tokenManager.getUserName()?.takeIf { it.isNotBlank() && it != "User" } ?: ""
        val phone = tokenManager.getUserPhone().orEmpty()
        return name to phone
    }

    suspend fun startRazorpayOnlineOrder(
        activity: Activity,
        buyerName: String,
        buyerPhone: String,
        addressLine: String,
        pincode: String,
        onStatusUpdate: (String) -> Unit,
        onComplete: (Result<String>) -> Unit
    ) {
        val snapshot = _items.value
        if (snapshot.isEmpty()) {
            onComplete(Result.failure(IllegalStateException("Cart is empty")))
            return
        }

        try {
            onStatusUpdate("डिलिव्हरी पत्ता जतन करत आहे...")
            var addressId = runCatching {
                apiService.getAddresses().body()?.data?.firstOrNull()?.addressId
            }.getOrNull()

            val addRes = runCatching {
                apiService.addAddress(
                    AddAddressRequest(
                        name = buyerName.ifBlank { "Hingoli Customer" },
                        phone = buyerPhone.filter { it.isDigit() }.takeLast(10).ifBlank { "9999999999" },
                        addressLine1 = addressLine.ifBlank { "Gandhi Chowk, Hingoli" },
                        city = "Hingoli",
                        state = "Maharashtra",
                        pincode = pincode.filter { it.isDigit() }.take(6).ifBlank { "431513" }
                    )
                )
            }.getOrNull()

            if (addRes?.isSuccessful == true || addressId == null) {
                addressId = runCatching {
                    apiService.getAddresses().body()?.data?.lastOrNull()?.addressId
                }.getOrNull() ?: addressId
            }

            if (addressId == null) {
                onComplete(Result.failure(IllegalStateException("डिलिव्हरी पत्ता तयार होऊ शकला नाही. कृपया पुन्हा प्रयत्न करा.")))
                return
            }

            onStatusUpdate("कार्ट सर्व्हरशी सिंक होत आहे...")
            runCatching { apiService.clearCart() }
            var addedCount = 0
            for (item in snapshot) {
                val res = runCatching {
                    apiService.addToCart(
                        AddToCartRequest(
                            listingId = item.product.listingId.takeIf { it > 0L },
                            productId = item.product.productId,
                            quantity = item.quantity
                        )
                    )
                }.getOrNull()
                if (res?.isSuccessful == true && res.body()?.success == true) {
                    addedCount++
                }
            }
            if (addedCount == 0) {
                onComplete(Result.failure(IllegalStateException("कार्ट मधील वस्तू ऑनलाइन ऑर्डरसाठी तयार नाहीत. कृपया लॉगिन तपासा.")))
                return
            }

            onStatusUpdate("Razorpay ऑर्डर तयार होत आहे...")
            val orderRes = apiService.createOrder(
                CreateOrderRequest(
                    addressId = addressId,
                    paymentMethod = "razorpay"
                )
            )
            val orderData = orderRes.body()?.data
            if (!orderRes.isSuccessful || orderRes.body()?.success != true || orderData == null) {
                onComplete(Result.failure(IllegalStateException(orderRes.body()?.message ?: "ऑर्डर तयार होऊ शकली नाही")))
                return
            }

            val rzpOrderId = orderData.razorpayOrderId
            if (rzpOrderId.isNullOrBlank()) {
                onComplete(Result.failure(IllegalStateException(orderData.razorpayError ?: "Razorpay Order ID उपलब्ध नाही")))
                return
            }

            onStatusUpdate("Razorpay पेमेंट विंडो उघडत आहे...")
            razorpayCheckoutManager.startCheckout(
                activity = activity,
                razorpayOrderId = rzpOrderId,
                amountRupees = orderData.totalAmount,
                orderNumber = orderData.orderNumber,
                customerName = buyerName,
                customerPhone = buyerPhone,
                razorpayKeyId = orderData.razorpayKeyId,
                onSuccess = { paymentId, signature ->
                    verifyScope.launch {
                        val verifyRes = runCatching {
                            apiService.verifyPayment(
                                orderId = orderData.orderId,
                                request = VerifyPaymentRequest(
                                    razorpayPaymentId = paymentId,
                                    razorpaySignature = signature
                                )
                            )
                        }.getOrNull()
                        if (verifyRes?.isSuccessful == true && verifyRes.body()?.success == true) {
                            clearCart()
                            runCatching { apiService.clearCart() }
                            kotlinx.coroutines.withContext(Dispatchers.Main) {
                                onComplete(
                                    Result.success("ऑनलाइन पेमेंट यशस्वी! ऑर्डर #${orderData.orderNumber} (₹${String.format("%,.0f", orderData.totalAmount)}) कन्फर्म झाली.")
                                )
                            }
                        } else {
                            kotlinx.coroutines.withContext(Dispatchers.Main) {
                                onComplete(Result.failure(IllegalStateException(verifyRes?.body()?.message ?: "पेमेंट पडताळणी प्रलंबित ($paymentId)")))
                            }
                        }
                    }
                },
                onError = { msg ->
                    onComplete(Result.failure(IllegalStateException(msg)))
                }
            )
        } catch (e: Exception) {
            onComplete(Result.failure(e))
        }
    }
}

@HiltViewModel
class BazaarCartViewModel @Inject constructor(
    private val cartManager: BazaarCartManager
) : ViewModel() {

    val items: StateFlow<List<BazaarCartItem>> = cartManager.items

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _paymentStatusText = MutableStateFlow<String?>(null)
    val paymentStatusText: StateFlow<String?> = _paymentStatusText.asStateFlow()

    private val _customerDefaults = MutableStateFlow("" to "")
    val customerDefaults: StateFlow<Pair<String, String>> = _customerDefaults.asStateFlow()

    init {
        viewModelScope.launch {
            _customerDefaults.value = cartManager.getCustomerDefaults()
        }
    }

    fun addProduct(product: ShopProduct, qty: Int = 1) = cartManager.addProduct(product, qty)
    fun increment(productId: Long) = cartManager.increment(productId)
    fun decrement(productId: Long) = cartManager.decrement(productId)
    fun remove(productId: Long) = cartManager.remove(productId)
    fun clearCart() = cartManager.clearCart()

    fun placeOnlineOrderWithRazorpay(
        activity: Activity,
        buyerName: String,
        buyerPhone: String,
        addressLine: String,
        pincode: String,
        onResult: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            _paymentStatusText.value = null
            cartManager.startRazorpayOnlineOrder(
                activity = activity,
                buyerName = buyerName,
                buyerPhone = buyerPhone,
                addressLine = addressLine,
                pincode = pincode,
                onStatusUpdate = { status -> _paymentStatusText.value = status },
                onComplete = { result ->
                    _isSubmitting.value = false
                    _paymentStatusText.value = null
                    onResult(result)
                }
            )
        }
    }
}

@Composable
fun BazaarCartBadgeButton(
    itemCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White,
    iconTint: Color = Color(0xFF1F2937)
) {
    Box(
        modifier = modifier.size(44.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(40.dp)
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = containerColor,
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.ShoppingCart,
                    contentDescription = "Cart",
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (itemCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(BazaarOrangeDark)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (itemCount > 99) "99" else itemCount.toString(),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 10.sp
                )
            }
        }
    }
}

@Composable
fun BazaarFloatingCartBar(
    itemCount: Int,
    totalAmount: Double,
    isMarathi: Boolean,
    onViewCartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (itemCount <= 0) return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clickable(onClick = onViewCartClick),
        shape = RoundedCornerShape(16.dp),
        color = BazaarOrangeDark,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.20f)
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingBag,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(8.dp).size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isMarathi) "$itemCount वस्तू • ₹${String.format("%,.0f", totalAmount)}" else "$itemCount items • ₹${String.format("%,.0f", totalAmount)}",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val deliveryCfg by BazaarDeliveryConfigStore.config.collectAsState()
                    Text(
                        text = "${deliveryCfg.displayLabel(isMarathi)} • ${deliveryCfg.feeLabel(isMarathi)}",
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 11.sp
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isMarathi) "कार्ट पहा" else "View Cart",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BazaarCartBottomSheet(
    onDismiss: () -> Unit,
    isMarathi: Boolean = true,
    viewModel: BazaarCartViewModel = hiltViewModel(),
    onOpenCartScreen: () -> Unit = {}
) {
    // Redirect cleanly to the dedicated BazaarCartScreen for online Razorpay checkout
    LaunchedEffect(Unit) {
        onDismiss()
        onOpenCartScreen()
    }
}

@Composable
fun BazaarProductQuickCard(
    product: ShopProduct,
    quantityInCart: Int,
    isMarathi: Boolean,
    onCardClick: () -> Unit,
    onAddClick: () -> Unit,
    onIncrementClick: () -> Unit,
    onDecrementClick: () -> Unit,
    modifier: Modifier = Modifier,
    compactThreeGrid: Boolean = false
) {
    val (sellingPrice, mrp) = product.bazaarPrices()
    val discountPercent = product.bazaarDiscountPercent()
    val deliveryCfg by BazaarDeliveryConfigStore.config.collectAsState()
    val etaLabel = product.resolvedDeliveryEta(isMarathi, deliveryCfg)
        .replace("Arriving by ", "")
        .replace(" डिलिव्हरी", "")
    val badgeColor = if (discountPercent >= 40) BazaarDealGreen else BazaarOrange

    Surface(
        modifier = modifier.clickable(onClick = onCardClick),
        shape = RoundedCornerShape(if (compactThreeGrid) 11.dp else 14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactThreeGrid) 82.dp else 106.dp)
                    .background(CanvasLight)
            ) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.productName,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (compactThreeGrid) 4.dp else 6.dp)
                        .clip(RoundedCornerShape(if (compactThreeGrid) 8.dp else 10.dp)),
                    contentScale = ContentScale.Crop
                )

                if (discountPercent > 0) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopStart),
                        shape = RoundedCornerShape(topStart = if (compactThreeGrid) 10.dp else 12.dp, bottomEnd = 8.dp),
                        color = badgeColor
                    ) {
                        Text(
                            text = if (compactThreeGrid) "$discountPercent%" else if (isMarathi) "$discountPercent%\nसूट" else "$discountPercent%\nOFF",
                            color = Color.White,
                            fontSize = if (compactThreeGrid) 8.5.sp else 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 10.sp,
                            modifier = Modifier.padding(
                                horizontal = if (compactThreeGrid) 5.dp else 7.dp,
                                vertical = if (compactThreeGrid) 2.5.dp else 4.dp
                            )
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compactThreeGrid) 6.dp else 9.dp, vertical = if (compactThreeGrid) 6.dp else 8.dp)
            ) {
                Text(
                    text = product.productName,
                    fontSize = if (compactThreeGrid) 10.5.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 2,
                    minLines = 2,
                    lineHeight = if (compactThreeGrid) 13.sp else 15.sp,
                    overflow = TextOverflow.Ellipsis
                )

                if (!compactThreeGrid) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = StatusSuccessSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = Color(0xFF15803D),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = etaLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF15803D)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (compactThreeGrid) 5.dp else 7.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = "₹${String.format("%,.0f", sellingPrice)}",
                            fontSize = if (compactThreeGrid) 11.5.sp else 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        if (mrp != null && mrp > sellingPrice) {
                            Text(
                                text = "₹${String.format("%,.0f", mrp)}",
                                fontSize = if (compactThreeGrid) 8.5.sp else 10.sp,
                                color = TextSecondary,
                                textDecoration = TextDecoration.LineThrough,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    if (quantityInCart <= 0) {
                        Surface(
                            modifier = Modifier.clickable(onClick = onAddClick),
                            shape = RoundedCornerShape(if (compactThreeGrid) 6.dp else 8.dp),
                            color = Color.White,
                            border = BorderStroke(1.2.dp, BazaarOrange)
                        ) {
                            Text(
                                text = if (compactThreeGrid) "+" else if (isMarathi) "+ जोडा" else "+ Add",
                                color = BazaarOrange,
                                fontSize = if (compactThreeGrid) 12.sp else 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(
                                    horizontal = if (compactThreeGrid) 7.dp else 9.dp,
                                    vertical = if (compactThreeGrid) 2.dp else 5.dp
                                )
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(if (compactThreeGrid) 6.dp else 8.dp),
                            color = BazaarOrange
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = if (compactThreeGrid) 2.dp else 3.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Decrease",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(if (compactThreeGrid) 13.dp else 16.dp)
                                        .clickable(onClick = onDecrementClick)
                                )
                                Text(
                                    text = "$quantityInCart",
                                    color = Color.White,
                                    fontSize = if (compactThreeGrid) 10.sp else 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = if (compactThreeGrid) 3.dp else 5.dp)
                                )
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Increase",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(if (compactThreeGrid) 13.dp else 16.dp)
                                        .clickable(onClick = onIncrementClick)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

