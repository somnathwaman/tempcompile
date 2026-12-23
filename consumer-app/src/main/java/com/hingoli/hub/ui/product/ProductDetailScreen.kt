package com.hingoli.hub.ui.product

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.hingoli.hub.data.model.Review
import com.hingoli.hub.data.model.ShopProduct
import com.hingoli.hub.ui.components.ShimmerDetailScreen
import com.hingoli.hub.ui.detail.AddProductReviewDialog
import com.hingoli.hub.ui.detail.components.ReviewsTab
import com.hingoli.hub.ui.old.BazaarCartBadgeButton
import com.hingoli.hub.ui.old.BazaarCartBottomSheet
import com.hingoli.hub.ui.old.BazaarCartViewModel
import com.hingoli.hub.ui.old.BazaarDealGreen
import com.hingoli.hub.ui.old.BazaarOrange
import com.hingoli.hub.ui.old.BazaarOrangeDark
import com.hingoli.hub.ui.old.BazaarOrangeSoft
import com.hingoli.hub.ui.old.bazaarDiscountPercent
import com.hingoli.hub.ui.old.bazaarPrices
import com.hingoli.hub.ui.theme.Primary
import com.hingoli.hub.ui.theme.*
import com.hingoli.hub.ui.theme.PrimaryDark
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    onBack: () -> Unit,
    onChatClick: ((conversationId: String, sellerName: String) -> Unit)? = null,
    onOpenCart: () -> Unit = {},
    viewModel: ProductDetailViewModel = hiltViewModel(),
    cartViewModel: BazaarCartViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val cartItems by cartViewModel.items.collectAsState()
    val totalCartItems = cartItems.sumOf { it.quantity }
    val context = LocalContext.current
    var showAddReviewDialog by remember { mutableStateOf(false) }
    
    // Show cart message toast
    LaunchedEffect(uiState.cartMessage) {
        uiState.cartMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearCartMessage()
        }
    }

    LaunchedEffect(uiState.orderConfirmationMessage) {
        uiState.orderConfirmationMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            viewModel.clearOrderMessage()
        }
    }
    
    // Show review submit message toast
    LaunchedEffect(uiState.reviewSubmitMessage) {
        uiState.reviewSubmitMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearReviewSubmitMessage()
            if (message.contains("successfully")) {
                showAddReviewDialog = false
            }
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.product?.productName ?: "हिंगोली बाजार",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        val deliveryCfg by com.hingoli.hub.ui.old.BazaarDeliveryConfigStore.config.collectAsState()
                        val headerEta = uiState.product?.let { p ->
                            p.deliveryLabelMr?.takeIf { it.isNotBlank() }
                                ?: com.hingoli.hub.ui.old.formatCutoffOrFallback(
                                    p.deliveryCutoffTime ?: deliveryCfg.cutoffTime,
                                    p.deliveryEtaEn ?: deliveryCfg.etaEn,
                                    p.deliveryEtaMr ?: deliveryCfg.etaMr,
                                    true
                                )
                        } ?: deliveryCfg.displayLabel(true)
                        Text(
                            text = "⚡ $headerEta • हिंगोली बाजार",
                            color = Color.White.copy(alpha = 0.90f),
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    // Share button
                    uiState.product?.let { product ->
                        val (sellPrice, mrpPrice) = product.bazaarPrices()
                        val pctOff = product.bazaarDiscountPercent()
                        IconButton(
                            onClick = {
                                val shareText = buildString {
                                    append("Check out \"${product.productName}\" on HINGOLI CONNECT!\n\n")
                                    append("💰 Price: ₹${String.format("%,.0f", sellPrice)}\n")
                                    if (mrpPrice != null && pctOff > 0) {
                                        append("🏷️ $pctOff% OFF (MRP ₹${String.format("%,.0f", mrpPrice)})\n")
                                    }
                                    product.city?.let { append("📍 $it\n") }
                                    val storeUrl = com.hingoli.core.config.HingoliRemoteConfigStore.current.support.playStoreUrl
                                    if (storeUrl.isNotBlank()) {
                                        append("\n🔗 Download HINGOLI CONNECT:\n")
                                        append(storeUrl)
                                    }
                                }
                                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                                    putExtra(android.content.Intent.EXTRA_SUBJECT, product.productName)
                                }
                                context.startActivity(android.content.Intent.createChooser(shareIntent, "Share via"))
                            }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                        }
                    }
                    BazaarCartBadgeButton(
                        itemCount = totalCartItems,
                        onClick = onOpenCart,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BazaarOrange
                )
            )
        },
        bottomBar = {
            uiState.product?.let { product ->
                val activeUnitPrice = product.bazaarPrices().first
                val itemQtyInCart = cartItems.firstOrNull { it.product.productId == product.productId }?.quantity ?: 0
                BuyNowBottomBar(
                    totalPrice = activeUnitPrice * uiState.quantity,
                    cartQuantity = itemQtyInCart,
                    isPlacingOrder = uiState.isPlacingOrder,
                    onAddToCartClick = {
                        cartViewModel.addProduct(product, uiState.quantity)
                        Toast.makeText(context, "कार्टमध्ये जोडले गेले!", Toast.LENGTH_SHORT).show()
                    },
                    onOpenCartClick = onOpenCart,
                    onBuyNowClick = {
                        if (itemQtyInCart == 0) {
                            cartViewModel.addProduct(product, uiState.quantity)
                        }
                        onOpenCart()
                    }
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                uiState.isLoading -> ShimmerDetailScreen()
                uiState.error != null -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(uiState.error.orEmpty(), color = Color.Red)
                    }
                }
                uiState.product != null -> {
                    val product = uiState.product ?: return@Box
                    ProductContent(
                        product = product,
                        quantity = uiState.quantity,
                        onIncrement = viewModel::incrementQuantity,
                        onDecrement = viewModel::decrementQuantity,
                        isOldProduct = product.isOldProduct,
                        reviews = uiState.reviews,
                        isLoadingReviews = uiState.isLoadingReviews,
                        reviewCount = uiState.reviewCount,
                        avgRating = uiState.avgRating,
                        canWriteReview = uiState.canWriteReview,
                        onWriteReviewClick = { showAddReviewDialog = true }
                    )
                }
            }
        }
    }
    
    // Add Review Dialog
    if (showAddReviewDialog) {
        AddProductReviewDialog(
            onDismiss = { showAddReviewDialog = false },
            onConfirm = { rating, title, content, imageUris ->
                viewModel.submitReview(
                    context = context,
                    rating = rating,
                    title = title,
                    content = content,
                    imageUris = imageUris
                )
            },
            isSubmitting = uiState.isSubmittingReview
        )
    }
}

@Composable
private fun ProductContent(
    product: ShopProduct,
    quantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    isOldProduct: Boolean = false,
    reviews: List<Review> = emptyList(),
    isLoadingReviews: Boolean = false,
    reviewCount: Int = 0,
    avgRating: Double = 0.0,
    canWriteReview: Boolean = false,
    onWriteReviewClick: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        // Product Image - relative height (40% of screen)
        val configuration = LocalConfiguration.current
        val screenHeight = configuration.screenHeightDp.dp
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(screenHeight * 0.3f)
                .background(LightGrayBackground)
        ) {
            AsyncImage(
                model = product.imageUrl,
                contentDescription = product.productName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
            
            // Stock badge
            product.stockQty?.let { stock ->
                if (stock > 0 && stock <= 5) {
                    Surface(
                        modifier = Modifier
                            .padding(16.dp)
                            .align(Alignment.TopStart),
                        color = Color(0xFFFF9800),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "Only $stock left",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (stock == 0) {
                    Surface(
                        modifier = Modifier
                            .padding(16.dp)
                            .align(Alignment.TopStart),
                        color = Color.Red,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "Out of Stock",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Title
            Text(
                text = product.productName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Price Section (Bazaar Quick-Commerce normalized)
            val (sellingPrice, mrpPrice) = product.bazaarPrices()
            val discountPct = product.bazaarDiscountPercent()
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "₹${String.format("%,.0f", sellingPrice)}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = BazaarOrangeDark
                )

                if (mrpPrice != null && mrpPrice > sellingPrice) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "₹${String.format("%,.0f", mrpPrice)}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Gray,
                        textDecoration = TextDecoration.LineThrough
                    )

                    if (discountPct > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = BazaarDealGreen,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "$discountPct% सूट",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 12-Minute Hingoli Delivery Highlight Badge
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BazaarOrangeSoft,
                border = BorderStroke(1.dp, BazaarOrange.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = BazaarOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val deliveryCfg by com.hingoli.hub.ui.old.BazaarDeliveryConfigStore.config.collectAsState()
                    val prodEta = product.deliveryLabelMr?.takeIf { it.isNotBlank() }
                        ?: com.hingoli.hub.ui.old.formatCutoffOrFallback(
                            product.deliveryCutoffTime ?: deliveryCfg.cutoffTime,
                            product.deliveryEtaEn ?: deliveryCfg.etaEn,
                            product.deliveryEtaMr ?: deliveryCfg.etaMr,
                            true
                        )
                    Text(
                        text = "$prodEta • ${deliveryCfg.feeLabel(true)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BazaarOrangeDark
                    )
                }
            }
            
            // Delivery Date - "Get it by" section
            Spacer(modifier = Modifier.height(12.dp))
            val deliveryDate = remember(product.deliveryBy) {
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.DAY_OF_YEAR, product.deliveryBy)
                calendar.time
            }
            val dayFormat = SimpleDateFormat("EEEE", Locale.getDefault())
            val dateFormat = SimpleDateFormat("d MMMM", Locale.getDefault())
            
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LocalShipping,
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Get it by ${dayFormat.format(deliveryDate)}, ${dateFormat.format(deliveryDate)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF10B981)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Stock Status
            product.stockQty?.let { stock ->
                Text(
                    text = if (stock > 0) "In Stock ($stock available)" else "Out of Stock",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (stock > 0) Color(0xFF4CAF50) else Color.Red,
                    fontWeight = FontWeight.Medium
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Rating
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                val displayRating = avgRating.toFloat()
                repeat(5) { index ->
                    Icon(
                        imageVector = if (index < displayRating) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = null,
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (reviewCount > 0) "${String.format("%.1f", avgRating)} ($reviewCount reviews)" else "No reviews yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
            }
            
            Spacer(modifier = Modifier.height(14.dp))

            var selectedProductTab by remember { mutableIntStateOf(0) }
            TabRow(
                selectedTabIndex = selectedProductTab,
                containerColor = Color.White,
                contentColor = BazaarOrangeDark
            ) {
                listOf("माहिती", "फोटो", "रिव्ह्यूज ($reviewCount)").forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedProductTab == idx,
                        onClick = { selectedProductTab = idx },
                        text = {
                            Text(
                                text = label,
                                fontWeight = if (selectedProductTab == idx) FontWeight.ExtraBold else FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = if (selectedProductTab == idx) BazaarOrangeDark else SlateGray
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (selectedProductTab) {
                0 -> {
                    // Tab 0: माहिती (Info, Quantity, Description & Seller)
                    if (!isOldProduct) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "नग संख्या:",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color.LightGray)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = onDecrement, enabled = quantity > 1) {
                                        Icon(Icons.Default.Remove, contentDescription = "Decrease")
                                    }
                                    Text(
                                        text = quantity.toString(),
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = onIncrement, enabled = quantity < 10) {
                                        Icon(Icons.Default.Add, contentDescription = "Increase")
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    Text(
                        text = "उत्पादनाची माहिती",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = product.description ?: "उत्तम दर्जाचे नवीन उत्पादन हिंगोली बाजार मधून त्वरित डिलिव्हरीसह.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.DarkGray,
                        lineHeight = 22.sp
                    )

                    product.categoryName?.let { category ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Row {
                            Text(
                                text = "श्रेणी: ",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = category,
                                style = MaterialTheme.typography.bodyMedium,
                                color = BazaarOrangeDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "विक्रेता (Seller)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LightGrayBackground,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val sellerName = product.businessName?.takeIf { it.isNotBlank() } ?: "Hingoli Bazaar"
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(BazaarOrange.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = sellerName.firstOrNull()?.uppercase() ?: "S",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = BazaarOrangeDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = sellerName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = "Verified",
                                        tint = BazaarDealGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                product.city?.let { city ->
                                    Text(
                                        text = "📍 $city",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Tab 1: फोटो (Photos)
                    Text(
                        text = "${product.productName} • फोटो गॅलरी",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = TextHeading
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CanvasLight,
                        border = BorderStroke(1.dp, InputBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                    ) {
                        AsyncImage(
                            model = product.imageUrl,
                            contentDescription = product.productName,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
                else -> {
                    // Tab 2: रिव्ह्यूज (Reviews)
                    ReviewsTab(
                        reviews = reviews,
                        isLoading = isLoadingReviews,
                        canWriteReview = canWriteReview,
                        onWriteReviewClick = onWriteReviewClick
                    )
                }
            }

            // Bottom padding for action bar
            Spacer(modifier = Modifier.height(84.dp))
        }
    }
}

@Composable
private fun BottomActionBar(
    price: Double,
    discountedPrice: Double?,
    isAddingToCart: Boolean,
    onAddToCart: () -> Unit,
    onBuyNow: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shadowElevation = 6.dp,
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = com.hingoli.hub.ui.components.rememberSafeNavBarBottomPadding(minExtra = 12.dp)),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(0.75f)) {
                Text("₹${String.format("%,.0f", price)}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Primary)
                Text("Direct Local Deal", fontSize = 11.sp, color = TextSecondary)
            }
            Button(
                onClick = onBuyNow,
                modifier = Modifier
                    .weight(1.25f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Primary)
            ) {
                Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Chat / Make Offer", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * "Not For Sale" bar - shown when sellOnline is false
 * Indicates product is display only, contact seller directly
 */
@Composable
private fun NotForSaleBar() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shadowElevation = 8.dp,
        color = StatusWarningBg  // Light amber/warning color
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = com.hingoli.hub.ui.components.rememberSafeNavBarBottomPadding(minExtra = 12.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = Color(0xFFB45309),  // Amber color
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Display Only - Contact Seller for Purchase",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFB45309)
            )
        }
    }
}

/**
 * Contact Seller Bar for old products - shows Call and Chat buttons
 * Buttons are disabled and greyed out if the current user is the owner
 */
@Composable
private fun BuyNowBottomBar(
    totalPrice: Double,
    cartQuantity: Int = 0,
    isPlacingOrder: Boolean = false,
    onAddToCartClick: () -> Unit,
    onOpenCartClick: () -> Unit,
    onBuyNowClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shadowElevation = 8.dp,
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = com.hingoli.hub.ui.components.rememberSafeNavBarBottomPadding(minExtra = 10.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = if (cartQuantity > 0) onOpenCartClick else onAddToCartClick,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, BazaarOrange),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (cartQuantity > 0) BazaarOrangeSoft else Color.White,
                    contentColor = BazaarOrangeDark
                ),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ShoppingCart,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (cartQuantity > 0) "कार्ट ($cartQuantity)" else "+ कार्टमध्ये टाका",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }

            Button(
                onClick = onBuyNowClick,
                modifier = Modifier
                    .weight(1.15f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BazaarOrange),
                enabled = !isPlacingOrder,
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                if (isPlacingOrder) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "ऑनलाइन खरेदी करा • ₹${String.format("%,.0f", totalPrice)}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
