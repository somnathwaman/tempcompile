package com.hingoli.hub.ui.category

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.data.model.Category
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.*
import com.hingoli.hub.ui.city.CitySelectionBottomSheet
import com.hingoli.hub.ui.city.CitySelectionViewModel
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.TrendingUp
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import com.hingoli.hub.ui.theme.*

/**
 * Unified Category Screen for all listing types
 * Replaces: ServicesScreen, SellingScreen, JobsScreen, BusinessesScreen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(
    listingType: String,
    onCategoryClick: (categoryId: Int, categoryName: String) -> Unit,
    onMenuClick: () -> Unit = {},
    onPostClick: () -> Unit = {},
    onSuperAppNavigate: (String) -> Unit = {},
    viewModel: CategoryViewModel = hiltViewModel(),
    cityViewModel: CitySelectionViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val cityUiState by cityViewModel.uiState.collectAsState()
    val superState by superAppViewModel.uiState.collectAsState()
    var showCityPicker by remember { mutableStateOf(false) }
    var showQuickBookSheet by remember { mutableStateOf(false) }
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI) ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI
    
    // Load categories for this specific listingType
    LaunchedEffect(listingType) {
        viewModel.loadCategories(listingType)
    }
    
    // City selection bottom sheet
    if (showCityPicker) {
        CitySelectionBottomSheet(
            onDismiss = { showCityPicker = false },
            onCitySelected = { /* Handled by ViewModel */ },
            isMarathi = isMarathi,
            viewModel = cityViewModel
        )
    }

    if (showQuickBookSheet) {
        var selectedService by remember { mutableStateOf("Electrician Visit (Fan / Wiring) — ₹149") }
        var selectedSlot by remember { mutableStateOf("12:00 PM - 02:00 PM") }
        var address by remember { mutableStateOf("Gandhi Chowk, Hingoli") }
        ModalBottomSheet(onDismissRequest = { showQuickBookSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = if (isMarathi) "१-क्लिक सेवा बुकिंग" else "Book Hingoli Service in 1 Click",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryDark
                )
                Text(
                    text = "Pay After Service • Verified Local Technician",
                    style = MaterialTheme.typography.bodySmall,
                    color = SuccessGreen
                )
                Spacer(modifier = Modifier.height(12.dp))
                listOf(
                    "Electrician Visit (Fan / Wiring) — ₹149",
                    "Plumber Tap & Pipe Repair — ₹199",
                    "AC Gas / Cooling Checkup — ₹299"
                ).forEach { item ->
                    val selected = selectedService == item
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { selectedService = item },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) SurfaceVariantLight else Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) Primary else BorderLight)
                    ) {
                        Text(
                            text = item,
                            modifier = Modifier.padding(12.dp),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Locality / Address in Hingoli") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("09:00 AM - 11:00 AM", "12:00 PM - 02:00 PM").forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot, fontSize = 11.sp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        superAppViewModel.createBooking(
                            listingTitle = "Verified Hingoli Expert",
                            bookingType = "service",
                            selectedItems = selectedService,
                            scheduledDate = "Today",
                            timeSlot = selectedSlot,
                            pickupLocation = address,
                            estimatedAmount = 199.0
                        )
                        showQuickBookSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                ) {
                    Text("Confirm Booking (Pay After Service)", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
    
    Scaffold(
        topBar = {
            // Dynamic title based on listing type
            val cityDisplayName = cityUiState.selectedCity?.getLocalizedName(isMarathi) ?: if (isMarathi) "हिंगोली" else "Hingoli"
            val screenTitle = when (listingType) {
                "services" -> if (isMarathi) "सेवा बुक करा - $cityDisplayName" else "Book Services in $cityDisplayName"
                "business" -> if (isMarathi) "स्थानिक व्यवसाय - $cityDisplayName" else "Local Businesses in $cityDisplayName"
                "selling" -> if (isMarathi) "जुन्या वस्तू खरेदी विक्री" else "Buy Sell Old Things"
                "jobs" -> if (isMarathi) "नोकरी - $cityDisplayName" else "Jobs in $cityDisplayName"
                else -> if (isMarathi) "हिंगोली कनेक्ट" else "HINGOLI CONNECT"
            }
            
            // Using shared TopAppBar component
            HingoliConnectTopAppBar(
                title = screenTitle,
                onMenuClick = onMenuClick,
                onCityClick = { showCityPicker = true },
                cityName = cityDisplayName,
                isMarathi = isMarathi
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when {
                uiState.isLoading -> ShimmerListScreen()
                uiState.error != null -> ErrorView(
                    message = uiState.error!!,
                    onRetry = { viewModel.loadCategories(listingType) }
                )
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        superState.statusMessage?.let { msg ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFECFDF5)
                            ) {
                                Text(
                                    text = msg,
                                    modifier = Modifier.padding(10.dp),
                                    color = Color(0xFF065F46),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        if (listingType == "services") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .clickable { showQuickBookSheet = true },
                                shape = RoundedCornerShape(12.dp),
                                color = PrimaryDark
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Build, contentDescription = null, tint = WarningOrange, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = if (isMarathi) "१-क्लिक सेवा बुक करा" else "Book Service in 1 Click",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                text = "Pay After Service • Verified Local Experts",
                                                color = Color.White.copy(alpha = 0.85f),
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        } else if (listingType == "business") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AssistChip(
                                    onClick = { onSuperAppNavigate(Screen.B2bWholesale.route) },
                                    label = { Text("Wholesale & B2B") }
                                )
                                AssistChip(
                                    onClick = { onSuperAppNavigate(Screen.FoodDelivery.route) },
                                    label = { Text("Food & Dining") }
                                )
                                AssistChip(
                                    onClick = { onSuperAppNavigate(Screen.HealthEmergency.route) },
                                    label = { Text("Doctors & Health") }
                                )
                                AssistChip(
                                    onClick = { onSuperAppNavigate(Screen.PartnerDashboard.route) },
                                    leadingIcon = { Icon(Icons.Default.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp), tint = Primary) },
                                    label = { Text("Grow ₹199/mo") }
                                )
                            }
                        }
                        CategoryContent(
                            sections = uiState.categorySections,
                            isMarathi = isMarathi,
                            topBanners = uiState.topBanners,
                            bottomBanners = uiState.bottomBanners,
                            onSubcategoryClick = { subcategory ->
                                onCategoryClick(subcategory.categoryId, subcategory.getLocalizedName(isMarathi))
                            },
                            onBannerClick = { _ -> }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryContent(
    sections: List<CategorySection>,
    isMarathi: Boolean,
    topBanners: List<Banner>,
    bottomBanners: List<Banner>,
    onSubcategoryClick: (Category) -> Unit,
    onBannerClick: (Banner) -> Unit
) {
    if (sections.isEmpty()) {
        EmptyView(message = "No categories found")
        return
    }
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        // Top banners - full width at the top
        if (topBanners.isNotEmpty()) {
            item(key = "top_banners") {
                BannerCarousel(
                    banners = topBanners,
                    onBannerClick = onBannerClick
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        
        // Category sections with subcategories in cards
        items(sections, key = { it.category.categoryId }) { section ->
            CategorySectionCard(
                section = section,
                isMarathi = isMarathi,
                onSubcategoryClick = onSubcategoryClick
            )
        }
        
        // Bottom banners - full width at the bottom
        if (bottomBanners.isNotEmpty()) {
            item(key = "bottom_banners") {
                Spacer(modifier = Modifier.height(8.dp))
                BannerCarousel(
                    banners = bottomBanners,
                    onBannerClick = onBannerClick
                )
            }
        }
        
        // Bottom spacing
        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
private fun CategorySectionCard(
    section: CategorySection,
    isMarathi: Boolean,
    onSubcategoryClick: (Category) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Category header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Main category name
                Text(
                    text = section.category.getLocalizedName(isMarathi),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Spacer(modifier = Modifier.weight(1f))
                
                // Listing count badge
                if (section.category.listingCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Primary.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = "${section.category.listingCount}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Primary
                        )
                    }
                }
            }
            
            // Subcategories grid (4 per row)
            if (section.subcategories.isNotEmpty()) {
                SubcategoryGrid(
                    subcategories = section.subcategories,
                    isMarathi = isMarathi,
                    onSubcategoryClick = onSubcategoryClick
                )
            }
        }
    }
}

@Composable
private fun SubcategoryGrid(
    subcategories: List<Category>,
    isMarathi: Boolean,
    onSubcategoryClick: (Category) -> Unit
) {
    val chunkedSubcategories = subcategories.chunked(4)
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
    ) {
        chunkedSubcategories.forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth()) {
                rowItems.forEach { subcategory ->
                    SubcategoryCard(
                        category = subcategory,
                        isMarathi = isMarathi,
                        onClick = { onSubcategoryClick(subcategory) },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Fill empty slots
                repeat(4 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SubcategoryCard(
    category: Category,
    isMarathi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(4.dp)  // Reduced from 8dp
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Image card - smaller
        Card(
            modifier = Modifier
                .size(64.dp),  // Fixed smaller size instead of aspectRatio
            shape = RoundedCornerShape(10.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (category.imageUrl != null || category.iconUrl != null) {
                    AsyncImage(
                        model = category.imageUrl ?: category.iconUrl,
                        contentDescription = category.getLocalizedName(isMarathi),
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = category.getLocalizedName(isMarathi).take(2).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = Primary.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(4.dp))
        
        // Category name - smaller text
        Text(
            text = category.getLocalizedName(isMarathi),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            lineHeight = 12.sp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
