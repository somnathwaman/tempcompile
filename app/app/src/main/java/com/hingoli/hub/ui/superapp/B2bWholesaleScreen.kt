package com.hingoli.hub.ui.superapp

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun B2bWholesaleScreen(
    onBackClick: () -> Unit,
    onListingClick: (Long) -> Unit,
    viewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    var selectedCat by remember { mutableStateOf("All") }
    var showPostDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadB2bHub()
    }

    if (showPostDialog) {
        var cat by remember { mutableStateOf("Grain & Spice Wholesale") }
        var title by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("") }
        var budget by remember { mutableStateOf("") }
        var locality by remember { mutableStateOf("Gandhi Chowk, Hingoli") }
        var phone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPostDialog = false },
            title = { Text("Post B2B Buy Requirement", fontWeight = FontWeight.Bold, color = PrimaryDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Wholesale Category") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Item Needed (e.g. TMT Steel / Soyabean)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantity (e.g. 50 Bags / 5 Tons)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = budget, onValueChange = { budget = it }, label = { Text("Estimated Budget (₹)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = locality, onValueChange = { locality = it }, label = { Text("Delivery Location") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact Phone") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.postB2bRequirement(cat, title, qty, budget, locality, phone)
                            showPostDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                ) { Text("Post Inquiry") }
            },
            dismissButton = { TextButton(onClick = { showPostDialog = false }) { Text("Cancel") } }
        )
    }

    val filteredSuppliers = remember(uiState.b2bSuppliers, selectedCat) {
        if (selectedCat == "All") uiState.b2bSuppliers
        else uiState.b2bSuppliers.filter {
            (it.categoryName ?: "").contains(selectedCat, ignoreCase = true) ||
                it.title.contains(selectedCat, ignoreCase = true) ||
                (it.description ?: "").contains(selectedCat, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isMarathi) "हिंगोली B2B आणि होलसेल" else "Hingoli B2B & Wholesale",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Bulk Trading, Traders & Local Manufacturers",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryDark)
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            uiState.statusMessage?.let { msg ->
                item {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFECFDF5), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(12.dp), color = Color(0xFF065F46), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPostDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceVariantLight,
                    border = BorderStroke(1.dp, Primary.copy(alpha = 0.3f))
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PostAdd, contentDescription = null, tint = PrimaryDark, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Post Your Bulk Buy Requirement", fontWeight = FontWeight.Bold, color = PrimaryDark, fontSize = 14.sp)
                            Text("Get instant quotes from verified Hingoli wholesalers", color = TextSecondary, fontSize = 11.sp)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = PrimaryDark)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Grain", "Agro", "Steel", "Packaging", "Electrical").forEach { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat, fontSize = 12.sp) }
                        )
                    }
                }
            }

            item {
                Text("Verified Wholesale Suppliers (${filteredSuppliers.size})", fontWeight = FontWeight.Bold, color = PrimaryDark, fontSize = 15.sp)
            }

            items(filteredSuppliers, key = { it.listingId }) { supplier ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onListingClick(supplier.listingId) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = supplier.mainImageUrl ?: "https://via.placeholder.com/120",
                            contentDescription = supplier.title,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(supplier.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (supplier.isVerified) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(supplier.location ?: "Hingoli MIDC / Market", fontSize = 11.sp, color = TextSecondary)
                            Text(supplier.description ?: "", fontSize = 11.sp, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        viewModel.createBooking(
                                            listingId = supplier.listingId,
                                            listingTitle = supplier.title,
                                            bookingType = "quote",
                                            selectedItems = "Bulk Wholesale Quote Inquiry",
                                            scheduledDate = "Today",
                                            timeSlot = "Business Hours"
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                                ) {
                                    Text("Request Quote", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Open Buyer Requirements (${uiState.b2bRequirements.size})", fontWeight = FontWeight.Bold, color = PrimaryDark, fontSize = 15.sp)
            }

            items(uiState.b2bRequirements, key = { it.requirementId }) { req ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(req.categoryName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Primary)
                            Text("${req.quotesCount} quotes", fontSize = 11.sp, color = SuccessGreen, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(req.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                        val meta = listOfNotNull(req.quantityText, req.budgetText, req.locality).joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(meta, fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
