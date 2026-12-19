package com.hingoli.hub.ui.old

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.HingoliLiveLocationStore
import com.hingoli.hub.ui.components.rememberHingoliLocationTracker
import com.hingoli.hub.ui.theme.*

/**
 * Dedicated Bazaar Cart & Razorpay Online Checkout Screen (Online payment only, no COD)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BazaarCartScreen(
    onBackClick: () -> Unit,
    onViewOrdersClick: () -> Unit = {},
    viewModel: BazaarCartViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val cartItems by viewModel.items.collectAsState()
    val isSubmitting by viewModel.isSubmitting.collectAsState()
    val defaults by viewModel.customerDefaults.collectAsState()
    val paymentStatus by viewModel.paymentStatusText.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity

    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    val sharedGps by HingoliLiveLocationStore.currentLocation.collectAsState()
    var buyerName by remember(defaults.first) { mutableStateOf(defaults.first) }
    var buyerPhone by remember(defaults.second) { mutableStateOf(defaults.second) }
    var addressEditedManually by remember { mutableStateOf(false) }
    var addressLine by remember {
        mutableStateOf(
            sharedGps?.let { if (isMarathi) it.labelMr else it.label } ?: ""
        )
    }
    var pincode by remember { mutableStateOf("431513") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var confirmedOrderReceipt by remember { mutableStateOf<String?>(null) }

    val locationTracker = rememberHingoliLocationTracker(
        autoStartIfGranted = true,
        isMarathi = isMarathi
    ) { fresh ->
        if (!addressEditedManually) {
            addressLine = if (isMarathi) fresh.labelMr else fresh.label
        }
    }

    LaunchedEffect(sharedGps) {
        if (!addressEditedManually && sharedGps != null && addressLine.isBlank()) {
            addressLine = if (isMarathi) sharedGps!!.labelMr else sharedGps!!.label
        }
    }

    val totalItems = cartItems.sumOf { it.quantity }
    val totalSelling = cartItems.sumOf { (p, qty) -> p.bazaarPrices().first * qty }
    val totalSavings = cartItems.sumOf { (p, qty) ->
        val (selling, mrp) = p.bazaarPrices()
        if (mrp != null && mrp > selling) (mrp - selling) * qty else 0.0
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(BazaarOrangeDark, BazaarOrange)))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMarathi) "हिंगोली बाजार कार्ट ($totalItems)" else "Bazaar Cart ($totalItems)",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        val deliveryCfg by BazaarDeliveryConfigStore.config.collectAsState()
                        Text(
                            text = "⚡ ${deliveryCfg.displayLabel(isMarathi)}",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 11.sp
                        )
                    }
                    if (cartItems.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearCart) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = if (isMarathi) "कार्ट रिकामी करा" else "Clear Cart",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (cartItems.isNotEmpty()) {
                Surface(shadowElevation = 10.dp, color = Color.White) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        paymentStatus?.let { stepMsg ->
                            Text(
                                text = stepMsg,
                                fontSize = 11.5.sp,
                                color = BazaarOrangeDark,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        Button(
                            onClick = {
                                errorMessage = null
                                if (activity == null) {
                                    errorMessage = "Unable to access Activity for Razorpay Checkout"
                                    return@Button
                                }
                                if (buyerPhone.filter { it.isDigit() }.length < 10) {
                                    errorMessage = if (isMarathi) "कृपया १० अंकी मोबाईल नंबर टाका" else "Please enter valid 10-digit mobile number"
                                    return@Button
                                }
                                viewModel.placeOnlineOrderWithRazorpay(
                                    activity = activity,
                                    buyerName = buyerName.ifBlank { "Hingoli Customer" },
                                    buyerPhone = buyerPhone,
                                    addressLine = addressLine.ifBlank { "Gandhi Chowk, Hingoli" },
                                    pincode = pincode.ifBlank { "431513" }
                                ) { res ->
                                    res.onSuccess { receipt ->
                                        confirmedOrderReceipt = receipt
                                    }.onFailure { err ->
                                        errorMessage = err.message ?: "ऑनलाइन पेमेंट अयशस्वी"
                                        Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BazaarOrange)
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isMarathi) "पेमेंट सुरू आहे..." else "Processing...", color = Color.White, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isMarathi) {
                                        "ऑर्डर करा • ₹${String.format("%,.0f", totalSelling)}"
                                    } else {
                                        "Pay Now • ₹${String.format("%,.0f", totalSelling)}"
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        containerColor = BazaarCanvas
    ) { paddingValues ->
        if (cartItems.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(BazaarOrangeSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ShoppingCartCheckout, contentDescription = null, tint = BazaarOrange, modifier = Modifier.size(44.dp))
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (isMarathi) "तुमची कार्ट रिकामी आहे" else "Your Bazaar Cart is Empty",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isMarathi) "बाजारातून आवडत्या वस्तू निवडा आणि ऑर्डर करा." else "Add products from Hingoli Bazaar to place your order.",
                    fontSize = 12.5.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onBackClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BazaarOrange)
                ) {
                    Text(if (isMarathi) "खरेदी सुरू करा" else "Continue Shopping", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(cartItems, key = { it.product.productId }) { item ->
                    val (selling, mrp) = item.product.bazaarPrices()
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = item.product.imageUrl,
                                contentDescription = item.product.productName,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF8FAFC)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.product.productName,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "₹${String.format("%,.0f", selling * item.quantity)}",
                                        fontSize = 14.5.sp,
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
                                    IconButton(onClick = { viewModel.decrement(item.product.productId) }, modifier = Modifier.size(26.dp)) {
                                        Icon(Icons.Default.Remove, contentDescription = "Less", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = "${item.quantity}",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    IconButton(onClick = { viewModel.increment(item.product.productId) }, modifier = Modifier.size(26.dp)) {
                                        Icon(Icons.Default.Add, contentDescription = "More", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Delivery Address Input Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isMarathi) "डिलिव्हरी पत्ता" else "Delivery Details",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            addressEditedManually = false
                                            locationTracker.detectNow { fresh ->
                                                fresh?.let {
                                                    addressLine = if (isMarathi) it.labelMr else it.label
                                                }
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = "Use Exact GPS",
                                        tint = BazaarOrange,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (isMarathi) "GPS पत्ता" else "Use GPS",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BazaarOrange
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = buyerName,
                                    onValueChange = { buyerName = it },
                                    label = { Text(if (isMarathi) "नाव" else "Name", fontSize = 12.sp) },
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = addressLine,
                                    onValueChange = {
                                        addressEditedManually = true
                                        addressLine = it
                                    },
                                    label = { Text(if (isMarathi) "हिंगोलीतील पत्ता" else "Street / Area", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.5f)
                                )
                                OutlinedTextField(
                                    value = pincode,
                                    onValueChange = { pincode = it },
                                    label = { Text(if (isMarathi) "पिनकोड" else "Pincode", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                        }
                    }
                }

                // Online-Only Payment & Bill Breakdown Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = BazaarOrangeSoft,
                        border = BorderStroke(1.dp, BazaarOrange.copy(alpha = 0.25f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (isMarathi) "वस्तूंची किंमत" else "Item Total", fontSize = 12.5.sp, color = TextSecondary)
                                Text("₹${String.format("%,.0f", totalSelling)}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                            if (totalSavings > 0) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (isMarathi) "एकूण बचत" else "Total Savings", fontSize = 12.5.sp, color = BazaarDealGreen)
                                    Text("- ₹${String.format("%,.0f", totalSavings)}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = BazaarDealGreen)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (isMarathi) "डिलिव्हरी शुल्क" else "Delivery Fee", fontSize = 12.5.sp, color = TextSecondary)
                                Text(if (isMarathi) "मोफत (FREE)" else "FREE", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = BazaarDealGreen)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (isMarathi) "पेमेंट पद्धत" else "Payment Mode", fontSize = 12.5.sp, color = TextSecondary)
                                Text(if (isMarathi) "ऑनलाइन पेमेंट (UPI / Card)" else "Online Payment (UPI / Card)", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = BazaarOrangeDark)
                            }
                            HorizontalDivider(color = BazaarOrange.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 3.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (isMarathi) "एकूण ऑनलाइन देय रक्कम" else "Total Payable Online", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                                Text("₹${String.format("%,.0f", totalSelling)}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = BazaarOrangeDark)
                            }
                        }
                    }
                }

                errorMessage?.let { err ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err,
                                color = ErrorRed,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    confirmedOrderReceipt?.let { receipt ->
        AlertDialog(
            onDismissRequest = { confirmedOrderReceipt = null },
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BazaarDealGreen, modifier = Modifier.size(44.dp)) },
            title = { Text(if (isMarathi) "ऑर्डर कन्फर्म झाली!" else "Order Confirmed!", fontWeight = FontWeight.ExtraBold, color = TextPrimary) },
            text = { Text(receipt, fontSize = 13.5.sp, color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmedOrderReceipt = null
                        onViewOrdersClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BazaarOrange)
                ) {
                    Text(if (isMarathi) "माझे ऑर्डर्स पहा" else "View Orders", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        confirmedOrderReceipt = null
                        onBackClick()
                    }
                ) {
                    Text(if (isMarathi) "ठीक आहे" else "Done")
                }
            }
        )
    }
}
