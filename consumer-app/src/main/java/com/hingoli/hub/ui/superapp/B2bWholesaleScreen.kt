package com.hingoli.hub.ui.superapp

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.IllustratedIconBadge
import com.hingoli.hub.ui.components.SmoothThumbImage
import com.hingoli.hub.ui.theme.*

private data class B2bCatTile(
    val filterKey: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color
)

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

    val b2bCatTiles = listOf(
        B2bCatTile("All", "All Wholesale", Icons.Default.Apps, PrimaryDark),
        B2bCatTile("Agro", "Agricultural Equipment", Icons.Default.Agriculture, SuccessGreen),
        B2bCatTile("Steel", "Building & Construction", Icons.Default.Foundation, Color(0xFF475569)),
        B2bCatTile("Grain", "Grain & Spice Wholesale", Icons.Default.Grass, WarningOrange),
        B2bCatTile("Packaging", "Packaging & Bags", Icons.Default.Inventory2, Primary),
        B2bCatTile("Electrical", "Electrical Goods", Icons.Default.ElectricBolt, Color(0xFF0284C7))
    )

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
                            text = if (isMarathi) "हिंगोली B2B आणि होलसेल" else "Hingoli Connect | B2B & Wholesale",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Bulk Trading & Local Suppliers",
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
        bottomBar = {
            Surface(color = Color.White, border = BorderStroke(1.dp, BorderLight)) {
                Button(
                    onClick = { showPostDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = com.hingoli.hub.ui.components.rememberSafeNavBarBottomPadding(minExtra = 10.dp))
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Post Bulk Requirement", fontWeight = FontWeight.Bold)
                }
            }
        },
        containerColor = CanvasLight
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
                    Surface(shape = RoundedCornerShape(10.dp), color = StatusSuccessBg, modifier = Modifier.fillMaxWidth()) {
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
                    color = Color.White,
                    border = BorderStroke(1.dp, Primary.copy(alpha = 0.35f))
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        IllustratedIconBadge(Icons.Default.PostAdd, PrimaryDark, containerSize = 44.dp, iconSize = 22.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Post Your Buy Requirement", fontWeight = FontWeight.Bold, color = PrimaryDark, fontSize = 14.sp)
                            Text("Get Instant Quotes from Hingoli Wholesalers", color = TextSecondary, fontSize = 11.sp)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = PrimaryDark)
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Categories", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                    b2bCatTiles.chunked(3).forEach { rowTiles ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowTiles.forEach { cat ->
                                val isSel = selectedCat == cat.filterKey
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedCat = cat.filterKey },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSel) SurfaceVariantLight else Color.White,
                                    border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) Primary else BorderLight)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        IllustratedIconBadge(cat.icon, cat.tint, containerSize = 38.dp, iconSize = 19.dp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(cat.label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 2, textAlign = TextAlign.Center, lineHeight = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Supplier Business Cards (${filteredSuppliers.size})", fontWeight = FontWeight.Bold, color = PrimaryDark, fontSize = 15.sp)
            }

            items(filteredSuppliers, key = { it.listingId }) { supplier ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onListingClick(supplier.listingId) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        SmoothThumbImage(
                            url = supplier.mainImageUrl,
                            contentDescription = supplier.title,
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            targetWidthPx = 200,
                            targetHeightPx = 200
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(supplier.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (supplier.isVerified) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(supplier.location ?: "Hingoli Market / MIDC", fontSize = 11.sp, color = TextSecondary)
                            Text(supplier.description ?: "", fontSize = 11.sp, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.createBooking(
                                            listingId = supplier.listingId,
                                            listingTitle = supplier.title,
                                            bookingType = "quote",
                                            selectedItems = "Bulk Wholesale Price Request",
                                            scheduledDate = "Today",
                                            timeSlot = "Business Hours"
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Request Quote", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrimaryDark)
                                }
                                Button(
                                    onClick = { onListingClick(supplier.listingId) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                                ) {
                                    Text("View Store", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
