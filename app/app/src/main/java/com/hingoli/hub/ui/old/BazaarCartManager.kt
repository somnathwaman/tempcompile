package com.hingoli.hub.ui.old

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
import com.hingoli.hub.data.model.CreateBookingRequest
import com.hingoli.hub.data.model.ShopProduct
import com.hingoli.hub.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

val BazaarOrange = Color(0xFFEA580C)
val BazaarOrangeBright = Color(0xFFF97316)
val BazaarOrangeDark = Color(0xFFC2410C)
val BazaarOrangeSoft = Color(0xFFFFF7ED)
val BazaarDealGreen = Color(0xFF16A34A)
val BazaarCanvas = Color(0xFFF8FAFC)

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
    val keywords: List<String>
)

val BAZAAR_SHOPPING_CATEGORIES = listOf(
    BazaarShoppingCategory(
        id = -2,
        titleMr = "किराणा व भाजी",
        titleEn = "Grocery",
        iconRes = R.drawable.img_bz_cat_grocery,
        gradientTop = Color(0xFFDDF6CC),
        gradientBottom = Color(0xFFBCE8A2),
        keywords = listOf("grocery", "kirana", "veg", "fruit", "dal", "rice", "oil", "tea", "milk", "sugar", "food", "bakery", "sweet", "किराणा", "भाजी")
    ),
    BazaarShoppingCategory(
        id = -3,
        titleMr = "मोबाईल",
        titleEn = "Mobiles",
        iconRes = R.drawable.img_bz_cat_mobile,
        gradientTop = Color(0xFFE0F2FE),
        gradientBottom = Color(0xFFBAE6FD),
        keywords = listOf("mobile", "phone", "5g", "iphone", "samsung", "redmi", "realme", "vivo", "oppo", "charger", "मोबाईल")
    ),
    BazaarShoppingCategory(
        id = -4,
        titleMr = "इलेक्ट्रॉनिक्स",
        titleEn = "Electronics",
        iconRes = R.drawable.img_bz_cat_electronics,
        gradientTop = Color(0xFFEDE9FE),
        gradientBottom = Color(0xFFDDD6FE),
        keywords = listOf("electronic", "headphone", "earbud", "tv", "laptop", "speaker", "watch", "fridge", "cooler", "fan", "appliance", "इलेक्ट्रॉनिक्स")
    ),
    BazaarShoppingCategory(
        id = -5,
        titleMr = "फॅशन",
        titleEn = "Fashion",
        iconRes = R.drawable.img_bz_cat_fashion,
        gradientTop = Color(0xFFFFE4E6),
        gradientBottom = Color(0xFFFECDD3),
        keywords = listOf("fashion", "cloth", "shirt", "saree", "kurta", "shoe", "sneaker", "dress", "jeans", "apparel", "फॅशन")
    ),
    BazaarShoppingCategory(
        id = -6,
        titleMr = "फर्निचर",
        titleEn = "Furniture",
        iconRes = R.drawable.img_bz_cat_furniture,
        gradientTop = Color(0xFFFEF3C7),
        gradientBottom = Color(0xFFFDE68A),
        keywords = listOf("furniture", "chair", "sofa", "table", "bed", "wardrobe", "cupboard", "lamp", "decor", "फर्निचर")
    ),
    BazaarShoppingCategory(
        id = -7,
        titleMr = "औषधे",
        titleEn = "Medicines",
        iconRes = R.drawable.img_bz_cat_medicine,
        gradientTop = Color(0xFFCCFBF1),
        gradientBottom = Color(0xFF99F6E4),
        keywords = listOf("medicine", "medical", "pharma", "health", "tablet", "syrup", "vitamin", "first aid", "supplement", "औषध")
    ),
    BazaarShoppingCategory(
        id = -8,
        titleMr = "सौंदर्य व केअर",
        titleEn = "Beauty",
        iconRes = R.drawable.img_bz_cat_beauty,
        gradientTop = Color(0xFFFCE7F3),
        gradientBottom = Color(0xFFFBCFE8),
        keywords = listOf("beauty", "cosmetic", "skin", "serum", "cream", "shampoo", "soap", "perfume", "grooming", "सौंदर्य")
    ),
    BazaarShoppingCategory(
        id = -9,
        titleMr = "घर व किचन",
        titleEn = "Kitchen",
        iconRes = R.drawable.img_bz_cat_kitchen,
        gradientTop = Color(0xFFFFEDD5),
        gradientBottom = Color(0xFFFED7AA),
        keywords = listOf("kitchen", "home", "mixer", "cooker", "utensil", "pan", "bottle", "steel", "किचन", "घर")
    ),
    BazaarShoppingCategory(
        id = -10,
        titleMr = "क्रीडा व खेळणी",
        titleEn = "Sports & Toys",
        iconRes = R.drawable.img_bz_cat_sports,
        gradientTop = Color(0xFFDBEAFE),
        gradientBottom = Color(0xFFBFDBFE),
        keywords = listOf("sport", "toy", "cricket", "bat", "ball", "football", "gym", "fitness", "game", "क्रीडा", "खेळ")
    ),
    BazaarShoppingCategory(
        id = -11,
        titleMr = "पुस्तके व स्टेशनरी",
        titleEn = "Books",
        iconRes = R.drawable.img_bz_cat_books,
        gradientTop = Color(0xFFDCFCE7),
        gradientBottom = Color(0xFFBBF7D0),
        keywords = listOf("book", "stationery", "notebook", "pen", "study", "exam", "school", "पुस्तक")
    )
)

fun findBazaarCategoryByIdOrName(categoryId: Int, categoryName: String): BazaarShoppingCategory? {
    return BAZAAR_SHOPPING_CATEGORIES.firstOrNull { it.id == categoryId }
        ?: BAZAAR_SHOPPING_CATEGORIES.firstOrNull {
            it.titleMr.equals(categoryName, ignoreCase = true) ||
                it.titleEn.equals(categoryName, ignoreCase = true)
        }
}

fun ShopProduct.matchesBazaarCategory(category: BazaarShoppingCategory): Boolean {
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
    private val tokenManager: TokenManager
) {
    private val _items = MutableStateFlow<List<BazaarCartItem>>(emptyList())
    val items: StateFlow<List<BazaarCartItem>> = _items.asStateFlow()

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

    suspend fun submitCartOrder(
        buyerName: String,
        buyerPhone: String,
        deliveryAddress: String
    ): Result<String> {
        val snapshot = _items.value
        if (snapshot.isEmpty()) return Result.failure(IllegalStateException("Cart is empty"))

        val totalAmount = snapshot.sumOf { (item, qty) -> item.bazaarPrices().first * qty }
        val totalQty = snapshot.sumOf { it.quantity }
        val firstListingId = snapshot.firstOrNull()?.product?.listingId?.takeIf { it > 0L }
        val title = if (snapshot.size == 1) {
            snapshot.first().product.productName
        } else {
            "${snapshot.first().product.productName} + ${snapshot.size - 1} more"
        }
        val selectedSummary = snapshot.joinToString(", ") {
            "${it.product.productName} × ${it.quantity} (₹${String.format("%,.0f", it.product.bazaarPrices().first)})"
        }

        return try {
            val response = apiService.createBooking(
                CreateBookingRequest(
                    listingId = firstListingId,
                    listingTitle = title,
                    bookingType = "bazaar_order",
                    selectedItems = selectedSummary,
                    scheduledDate = "Express 12 Mins",
                    timeSlot = "Instant Delivery",
                    pickupLocation = "Hingoli Connect Mart",
                    dropLocation = deliveryAddress,
                    vehicleType = "Delivery Partner",
                    estimatedAmount = totalAmount,
                    notes = "Buyer: $buyerName ($buyerPhone) | Items: $totalQty | Address: $deliveryAddress"
                )
            )
            if (response.isSuccessful && response.body()?.success == true) {
                clearCart()
                Result.success(
                    response.body()?.message
                        ?: "ऑर्डर यशस्वीरित्या नोंदवली गेली! ₹${String.format("%,.0f", totalAmount)} (COD)"
                )
            } else {
                Result.failure(IllegalStateException(response.body()?.message ?: "ऑर्डर पूर्ण होऊ शकली नाही"))
            }
        } catch (e: Exception) {
            Result.failure(e)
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

    fun placeOrder(
        buyerName: String,
        buyerPhone: String,
        deliveryAddress: String,
        onResult: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = cartManager.submitCartOrder(
                buyerName = buyerName.ifBlank { "Hingoli Customer" },
                buyerPhone = buyerPhone.ifBlank { "N/A" },
                deliveryAddress = deliveryAddress.ifBlank { "Hingoli" }
            )
            _isSubmitting.value = false
            onResult(res)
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
                    Text(
                        text = if (isMarathi) "१२ मिनिटांत डिलिव्हरी • मोफत" else "12 Mins Delivery • Free",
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
    onOrderPlaced: (String) -> Unit = {}
) {
    val cartItems by viewModel.items.collectAsState()
    val isSubmitting by viewModel.isSubmitting.collectAsState()
    val defaults by viewModel.customerDefaults.collectAsState()

    var buyerName by remember(defaults.first) { mutableStateOf(defaults.first) }
    var buyerPhone by remember(defaults.second) { mutableStateOf(defaults.second) }
    var deliveryAddress by remember { mutableStateOf("Gandhi Chowk, Hingoli") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val totalItems = cartItems.sumOf { it.quantity }
    val totalSelling = cartItems.sumOf { (p, qty) -> p.bazaarPrices().first * qty }
    val totalSavings = cartItems.sumOf { (p, qty) ->
        val (selling, mrp) = p.bazaarPrices()
        if (mrp != null && mrp > selling) (mrp - selling) * qty else 0.0
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isMarathi) "हिंगोली बाजार कार्ट ($totalItems)" else "Bazaar Cart ($totalItems)",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = BazaarOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isMarathi) "१२ मिनिटांत घरपोच डिलिव्हरी" else "12 Mins Express Delivery",
                            fontSize = 12.sp,
                            color = BazaarDealGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (cartItems.isNotEmpty()) {
                    TextButton(onClick = viewModel::clearCart) {
                        Text(
                            text = if (isMarathi) "रिकामी करा" else "Clear",
                            color = ErrorRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (cartItems.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCartCheckout,
                        contentDescription = null,
                        tint = BazaarOrange.copy(alpha = 0.45f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isMarathi) "तुमची कार्ट रिकामी आहे" else "Your cart is empty",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = if (isMarathi) "बाजारातून आवडत्या वस्तू '+ जोडा' वर क्लिक करून निवडा" else "Tap + Add on products to start shopping",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(cartItems, key = { it.product.productId }) { item ->
                        val (selling, mrp) = item.product.bazaarPrices()
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = item.product.imageUrl,
                                    contentDescription = item.product.productName,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.product.productName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "₹${String.format("%,.0f", selling * item.quantity)}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = BazaarOrangeDark
                                        )
                                        if (mrp != null && mrp > selling) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "₹${String.format("%,.0f", mrp * item.quantity)}",
                                                fontSize = 11.sp,
                                                color = TextSecondary,
                                                textDecoration = TextDecoration.LineThrough
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BazaarOrange,
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    ) {
                                        IconButton(
                                            onClick = { viewModel.decrement(item.product.productId) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Less", tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                        Text(
                                            text = "${item.quantity}",
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                        IconButton(
                                            onClick = { viewModel.increment(item.product.productId) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "More", tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = BazaarOrangeSoft,
                    border = BorderStroke(1.dp, BazaarOrange.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isMarathi) "वस्तूंची किंमत" else "Item Total", fontSize = 12.sp, color = TextSecondary)
                            Text("₹${String.format("%,.0f", totalSelling)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                        if (totalSavings > 0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (isMarathi) "तुमची बचत" else "Total Savings", fontSize = 12.sp, color = BazaarDealGreen)
                                Text("- ₹${String.format("%,.0f", totalSavings)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BazaarDealGreen)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isMarathi) "डिलिव्हरी शुल्क" else "Delivery Fee", fontSize = 12.sp, color = TextSecondary)
                            Text(if (isMarathi) "मोफत (FREE)" else "FREE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BazaarDealGreen)
                        }
                        HorizontalDivider(color = BazaarOrange.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 3.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isMarathi) "एकूण देय रक्कम (COD)" else "Grand Total (COD)", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                            Text("₹${String.format("%,.0f", totalSelling)}", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = BazaarOrangeDark)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = buyerName,
                        onValueChange = { buyerName = it },
                        label = { Text(if (isMarathi) "तुमचे नाव" else "Your Name", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = buyerPhone,
                        onValueChange = { buyerPhone = it },
                        label = { Text(if (isMarathi) "मोबाईल" else "Mobile", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = deliveryAddress,
                    onValueChange = { deliveryAddress = it },
                    label = { Text(if (isMarathi) "हिंगोलीतील पत्ता" else "Delivery Address in Hingoli", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(err, color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        errorMessage = null
                        viewModel.placeOrder(buyerName, buyerPhone, deliveryAddress) { result ->
                            result.onSuccess { msg ->
                                onOrderPlaced(msg)
                                onDismiss()
                            }.onFailure { e ->
                                errorMessage = e.message ?: "ऑर्डर पूर्ण होऊ शकली नाही"
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BazaarOrange)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = if (isMarathi) "ऑर्डर कन्फर्म करा • ₹${String.format("%,.0f", totalSelling)}" else "Confirm Order • ₹${String.format("%,.0f", totalSelling)}",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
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
    val etaLabel = when {
        product.deliveryBy <= 1 -> if (isMarathi) "१२ मि." else "12 mins"
        product.deliveryBy == 2 -> if (isMarathi) "आजच" else "Today"
        else -> if (isMarathi) "१५ मि." else "15 mins"
    }
    val badgeColor = if (discountPercent >= 40) BazaarDealGreen else BazaarOrange

    Surface(
        modifier = modifier.clickable(onClick = onCardClick),
        shape = RoundedCornerShape(if (compactThreeGrid) 11.dp else 14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactThreeGrid) 82.dp else 106.dp)
                    .background(Color(0xFFF8FAFC))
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
                        color = Color(0xFFDCFCE7)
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

