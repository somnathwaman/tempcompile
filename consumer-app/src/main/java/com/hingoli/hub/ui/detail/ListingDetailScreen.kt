package com.hingoli.hub.ui.detail

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.hingoli.hub.data.model.*
import com.hingoli.hub.ui.category.QuickServiceBookingSheet
import com.hingoli.hub.ui.category.SevaEmerald
import com.hingoli.hub.ui.category.SevaEmeraldDark
import com.hingoli.hub.ui.category.SevaEmeraldSoft
import com.hingoli.hub.ui.components.*
import com.hingoli.hub.ui.detail.components.*
import com.hingoli.hub.ui.superapp.SuperAppViewModel
import com.hingoli.hub.ui.theme.*
import android.util.Log
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ListingDetailScreen(
    listingId: Long,
    onBackClick: () -> Unit,
    onChatClick: (conversationId: String, listingTitle: String) -> Unit = { _, _ -> },
    onBookChatClick: (conversationId: String, listingTitle: String, prefill: String) -> Unit = { id, t, _ -> onChatClick(id, t) },
    onProfileIncomplete: (actionType: String) -> Unit = {},
    onProductClick: (productId: Long) -> Unit = {},
    onBannerClick: (Banner) -> Unit = {},
    viewModel: ListingDetailViewModel = hiltViewModel(),
    superAppViewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val superState by superAppViewModel.uiState.collectAsState()
    var showBookDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI) 
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isAdminMode by settingsManager?.isAdminModeFlow?.collectAsState(initial = false)
        ?: remember { mutableStateOf(false) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI
    
    // Image picker for adding gallery photos
    val imagePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.addGalleryImage(context, it) }
    }
    
    // Load listing when screen opens
    LaunchedEffect(listingId) {
        viewModel.loadListing(listingId)
    }
    
    // Refresh profile status when returning to this screen
    LaunchedEffect(Unit) {
        viewModel.refreshProfileStatus()
    }
    
    when {
        uiState.isLoading -> {
            ShimmerDetailScreen()
        }
        uiState.error != null && uiState.listing == null -> {
            ErrorView(
                message = uiState.error!!,
                onRetry = { viewModel.retry() }
            )
        }
        uiState.listing != null -> {
            val listing = uiState.listing!!
            
    val scope = rememberCoroutineScope()
    var inAppCallTarget by remember { mutableStateOf<com.hingoli.hub.data.model.CallModeResponse?>(null) }

    inAppCallTarget?.let { target ->
        com.hingoli.hub.ui.call.WebRtcOutgoingCallDialog(
            calleeName = target.ownerName,
            listingId = listing.listingId,
            listingTitle = listing.title,
            partnerId = target.partnerId,
            superAppViewModel = superAppViewModel,
            onDismiss = { inAppCallTarget = null }
        )
    }

    fun triggerSmartCall(fallbackPhone: String) {
        viewModel.logEnquiry("call")
        scope.launch {
            val mode = superAppViewModel.resolveCallMode(listing.listingId, listing.user?.userId ?: 0L)
            if (mode.callMode == "inapp") {
                inAppCallTarget = mode
            } else {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$fallbackPhone")))
            }
        }
    }

    Scaffold(
                bottomBar = {
                    // Bottom Call + Chat Bar — available on ALL non-job listings (Services & Business)
                    val phone = listing.user?.phone
                    if (listing.listingType != "jobs") {
                        BottomActionBar(
                            listing = listing,
                            isOwnListing = uiState.isOwnListing,
                            isCreatingChat = false,
                            isMarathi = isMarathi,
                            onChatClick = {
                                val dial = phone?.filter { it.isDigit() }?.takeLast(10)
                                val tel = if (!dial.isNullOrBlank()) dial else "02456221144"
                                triggerSmartCall(tel)
                            },
                            onBookClick = {
                                val isSvc = listing.listingType == "services"
                                val prefill = if (isSvc) "I want your service" else "Hi, I have an enquiry"
                                superAppViewModel.startProviderChat(
                                    ownerUserId = listing.user?.userId ?: 0L,
                                    listingId = listing.listingId,
                                    providerTitle = listing.title,
                                    listingImage = listing.mainImageUrl,
                                    initialMessage = if (isSvc) "Book Now: I want your service (${listing.title})" else "Hi, I have an enquiry about ${listing.title}"
                                ) { convId, chatTitle ->
                                    onBookChatClick(convId, chatTitle, prefill)
                                }
                            }
                        )
                    }
                }
            ) { paddingValues ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(scrollState)
                        .background(MaterialTheme.colorScheme.background) // Theme background
                ) {
                    // Main Image with Back Button
                    // Always show main image first, then gallery images
                    val allImages = mutableListOf<ListingImage>()
                    if (!listing.mainImageUrl.isNullOrBlank()) {
                        allImages.add(ListingImage(0, listing.mainImageUrl, null, 0))
                    }
                    listing.images?.let { galleryImages ->
                        galleryImages.forEach { img ->
                            // Avoid duplicating if main image is already in gallery
                            if (img.imageUrl != listing.mainImageUrl) {
                                allImages.add(img)
                            }
                        }
                    }
                    MainImageSection(
                        images = if (allImages.isNotEmpty()) allImages else emptyList(),
                        onBackClick = onBackClick,
                        listing = listing,
                        priceList = uiState.priceList,
                        isMarathi = isMarathi
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Title Section with verified badge and favorite
                    TitleSection(listing = listing)
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Stats Section
                    StatsSection(listing = listing)
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Address Section
                    AddressSection(listing = listing)

                    Spacer(modifier = Modifier.height(10.dp))

                    // Storefront Super App Circular Quick Actions (Call / WhatsApp / Directions / Save / Book)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                val dialPhone = listing.user?.phone?.filter { it.isDigit() }?.takeLast(10)
                                StorefrontCircleAction(
                                    icon = Icons.Default.Call,
                                    label = "Call",
                                    tint = Primary,
                                    onClick = {
                                        val tel = if (!dialPhone.isNullOrBlank()) dialPhone else "02456221144"
                                        triggerSmartCall(tel)
                                    }
                                )
                                StorefrontCircleAction(
                                    icon = Icons.Default.Share,
                                    label = "WhatsApp",
                                    tint = SuccessGreen,
                                    onClick = {
                                        val msg = Uri.encode("Hi ${listing.title}, found your listing on Hingoli Connect!")
                                        val url = if (!dialPhone.isNullOrBlank()) "https://wa.me/91$dialPhone?text=$msg" else "https://wa.me/?text=$msg"
                                        viewModel.logEnquiry("whatsapp")
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                )
                                StorefrontCircleAction(
                                    icon = Icons.Default.Directions,
                                    label = "Directions",
                                    tint = BazaarThemeColor,
                                    onClick = {
                                        val query = Uri.encode("${listing.title}, ${listing.location ?: listing.city ?: "Hingoli"}")
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query")))
                                    }
                                )
                                StorefrontCircleAction(
                                    icon = Icons.Default.FavoriteBorder,
                                    label = "Save",
                                    tint = ErrorRed,
                                    onClick = { superAppViewModel.toggleFavorite(listing.listingId) }
                                )
                                if (listing.listingType != "jobs") {
                                    StorefrontCircleAction(
                                        icon = Icons.Default.EventAvailable,
                                        label = "Book",
                                        tint = PrimaryDark,
                                        onClick = {
                                            superAppViewModel.startProviderChat(
                                                ownerUserId = listing.user?.userId ?: 0L,
                                                listingId = listing.listingId,
                                                providerTitle = listing.title,
                                                listingImage = listing.mainImageUrl
                                            ) { convId, chatTitle ->
                                                onBookChatClick(convId, chatTitle, "I want your service")
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    superState.statusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = StatusSuccessBg
                        ) {
                            Text(
                                text = msg,
                                modifier = Modifier.padding(8.dp),
                                fontSize = 12.sp,
                                color = Color(0xFF065F46),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (showBookDialog) {
                        QuickServiceBookingSheet(
                            listing = listing,
                            isMarathi = isMarathi,
                            onDismiss = { showBookDialog = false },
                            onConfirm = { selectedItems, dateStr, slotStr, total, notes ->
                                val isHealth = listing.categoryName?.contains("Health", ignoreCase = true) == true
                                superAppViewModel.createBooking(
                                    listingId = listing.listingId,
                                    listingTitle = listing.title,
                                    bookingType = if (isHealth) "doctor" else "service",
                                    selectedItems = selectedItems,
                                    scheduledDate = dateStr,
                                    timeSlot = slotStr,
                                    estimatedAmount = total,
                                    notes = notes
                                )
                                showBookDialog = false
                            }
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Experience Section (for services)
                    ExperienceSection(listing = listing)

                    // Boost Position (₹99/step) & ₹199/mo Plan Banner - ONLY in Admin Mode
                    if (isAdminMode && (listing.listingType == "business" || listing.listingType == "services")) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { viewModel.openBoostSheet() },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFFBEB),
                            border = BorderStroke(1.dp, Color(0xFFFDE68A))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.TrendingUp,
                                        contentDescription = null,
                                        tint = StatusWarning,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        val monCfg = com.hingoli.core.config.HingoliRemoteConfigStore.current.monetization
                                        Text(
                                            text = if (isMarathi) "रँक बूस्ट • ₹${monCfg.planMonthlyInr}/महिना प्लॅन" else "Boost Rank • ₹${monCfg.planMonthlyInr}/mo Plan",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF92400E)
                                        )
                                        Text(
                                            text = if (isMarathi) "स्पर्धकांच्या वर जाण्यासाठी ₹${monCfg.bidStepInr}/स्थान बिड करा" else "Slide up competitors at ₹${monCfg.bidStepInr} per position",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF78350F)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = StatusWarning
                                ) {
                                    Text(
                                        text = if (isMarathi) "बूस्ट" else "Boost",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Content Section
                    if (listing.listingType == "jobs") {
                        // For jobs, show job details section followed by about content
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            // Job Details Section
                            JobDetailsSection(listing = listing)
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // About/Description Section
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    AboutTab(listing = listing)
                                }
                            }
                        }
                    } else {
                        // For other types, show tabs
                        TabSection(
                            selectedTab = uiState.selectedTab,
                            onTabChange = viewModel::selectTab,
                            listing = listing,
                            priceList = uiState.priceList,
                            reviews = uiState.reviews,
                            shopProducts = uiState.shopProducts,
                            isLoadingPriceList = uiState.isLoadingPriceList,
                            isLoadingReviews = uiState.isLoadingReviews,
                            isLoadingShopProducts = uiState.isLoadingShopProducts,
                            isOwnListing = uiState.isOwnListing,
                            isLoggedIn = uiState.isLoggedIn,
                            isMarathi = isMarathi,
                            onAddPriceItem = { name, price, desc -> viewModel.addPriceListItem(name, price, desc) },
                            onDeletePriceItem = { viewModel.deletePriceListItem(it) },
                            onDeleteImage = { viewModel.deleteGalleryImage(it) },
                            onAddImage = {
                                imagePickerLauncher.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            onAddReview = { rating, title, content -> viewModel.addReview(rating, title, content) },
                            onUpdateDescription = { viewModel.updateDescription(it) },
                            onBuyNowClick = { product ->
                                // Navigate to product detail screen
                                onProductClick(product.productId)
                            },
                            onAddProduct = { name, description, price, imageUri, condition, sellOnline, categoryId, subcategoryId ->
                                viewModel.addBusinessProduct(context, name, description, price, imageUri, condition, sellOnline, categoryId, subcategoryId)
                            },
                            productCategories = uiState.productCategories,
                            productSubcategories = uiState.productSubcategories,
                            onCategorySelected = { viewModel.loadProductSubcategories(it) },
                            onConditionChange = { condition -> viewModel.loadProductCategoriesForCondition(condition) },
                            onDeleteProduct = { viewModel.deleteBusinessProduct(it) }
                        )
                    }
                    
                    // Bottom Banners (listing_detail_bottom placement)
                    if (uiState.bottomBanners.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        BannerCarousel(
                            banners = uiState.bottomBanners,
                            onBannerClick = onBannerClick
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (uiState.showBoostSheet) {
        CompetitorBidBottomSheet(
            competitorsData = uiState.competitorsData,
            isLoading = uiState.isLoadingCompetitors,
            isSubmitting = uiState.isSubmittingBoost,
            actionMessage = uiState.boostMessage,
            onDismiss = { viewModel.dismissBoostSheet() },
            onSubscribeClick = { id -> viewModel.subscribeListing(id) },
            onBidClick = { id, positionsUp -> viewModel.bidListingPosition(id, positionsUp) }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MainImageSection(
    images: List<ListingImage>,
    onBackClick: () -> Unit,
    listing: Listing? = null,
    priceList: List<PriceListItem> = emptyList(),
    isMarathi: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSharingCard by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val pagerState = rememberPagerState(pageCount = { images.size })
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(screenHeight * 0.30f) // 30% of screen height
    ) {
        if (images.isNotEmpty()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                AsyncImage(
                    model = images[page].imageUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Gray.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Image,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(64.dp)
                )
            }
        }
        
        // Top action buttons overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp)
                .align(Alignment.TopStart),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Back button
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(40.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            // High-CTR Visual Business Card Share button (banner image + deep link)
            if (listing != null) {
                IconButton(
                    enabled = !isSharingCard,
                    onClick = {
                        isSharingCard = true
                        scope.launch {
                            try {
                                val cat = listing.subcategoryName?.takeIf { it.isNotBlank() }
                                    ?: listing.categoryName?.takeIf { it.isNotBlank() }
                                    ?: listing.listingType.replaceFirstChar { it.uppercase() }
                                val highlights = priceList.take(3).map { item ->
                                    val p = item.discountedPrice ?: item.price
                                    "${item.itemName} • ₹${String.format("%,.0f", p)}"
                                }
                                com.hingoli.core.share.BusinessShareCardHelper.shareBusinessCard(
                                    context = context,
                                    data = com.hingoli.core.share.BusinessShareData(
                                        listingId = listing.listingId,
                                        title = listing.title,
                                        categoryName = cat,
                                        location = listing.location?.ifBlank { listing.city ?: "Hingoli" } ?: (listing.city ?: "Hingoli"),
                                        phone = listing.user?.phone,
                                        rating = listing.avgRating,
                                        reviewCount = listing.reviewCount,
                                        isVerified = listing.isVerified,
                                        imageUrl = listing.mainImageUrl ?: images.firstOrNull()?.imageUrl,
                                        description = listing.description,
                                        highlights = highlights,
                                        isMarathi = isMarathi
                                    )
                                )
                            } finally {
                                isSharingCard = false
                            }
                        }
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    if (isSharingCard) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Business Card",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
        
        // Page indicators
        if (images.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(images.size) { index ->
                    Box(
                        modifier = Modifier
                            .size(if (pagerState.currentPage == index) 10.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (pagerState.currentPage == index) Color.White
                                else Color.White.copy(alpha = 0.5f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun TitleSection(listing: Listing) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Title
        Text(
            text = listing.title,
            style = MaterialTheme.typography.headlineSmall,
            color = PrimaryDark,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        
        // Verified badge
        if (listing.isVerified) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = "Verified",
                tint = VerifiedGreen,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun StatsSection(listing: Listing) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rating
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = Color(0xFFFFB400), // Amber/Gold
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "${String.format("%.1f", listing.avgRating)} (${listing.reviewCount} reviews)",
            style = MaterialTheme.typography.bodyMedium,
            color = OnSurface,
            fontWeight = FontWeight.Medium
        )
        
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = OnSurfaceVariant
        )
        Spacer(modifier = Modifier.width(4.dp))
        
        // Views
        Icon(
            imageVector = Icons.Outlined.Visibility,
            contentDescription = null,
            tint = OnSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "${listing.viewCount} views",
            style = MaterialTheme.typography.bodyMedium,
            color = OnSurfaceVariant
        )
    }
}

@Composable
private fun DescriptionSection(listing: Listing) {
    if (!listing.description.isNullOrBlank()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = "Description",
                style = MaterialTheme.typography.titleSmall,
                color = OnSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = listing.description,
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant,
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.5
            )
        }
    }
}

@Composable
private fun AddressSection(listing: Listing) {
    val context = LocalContext.current
    val address = listOfNotNull(
        listing.location,
        listing.city,
        listing.state
    ).joinToString(", ")
    
    if (address.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.LocationOn,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = address,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ExperienceSection(listing: Listing) {
    // Only show for services listings
    if (listing.listingType != "services") return
    
    val serviceDetails = listing.serviceDetails
    val priceMin = serviceDetails?.priceMin ?: listing.priceMin
    val priceMax = serviceDetails?.priceMax ?: listing.priceMax
    val experienceYears = serviceDetails?.experienceYears ?: listing.experienceYears
    
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        // Price Range
        if (priceMin != null || priceMax != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CurrencyRupee,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = when {
                        priceMin != null && priceMax != null -> 
                            "₹${String.format("%,.0f", priceMin)} - ₹${String.format("%,.0f", priceMax)}"
                        priceMin != null -> "From ₹${String.format("%,.0f", priceMin)}"
                        priceMax != null -> "Up to ₹${String.format("%,.0f", priceMax)}"
                        else -> ""
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF4CAF50),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
        
        // Experience Years
        experienceYears?.let { years ->
            Text(
                text = "$years Years Experience",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )
        }
    }
}

@Composable
private fun JobDetailsSection(listing: Listing) {
    val jobDetails = listing.jobDetails ?: return
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Job Details",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = OnSurface
            )
            
            // Salary
            val salaryMin = jobDetails.salaryMin
            val salaryMax = jobDetails.salaryMax
            val salaryPeriod = jobDetails.salaryPeriod?.replaceFirstChar { it.uppercase() } ?: ""
            
            if (salaryMin != null || salaryMax != null) {
                JobDetailRow(
                    icon = Icons.Outlined.CurrencyRupee,
                    label = "Salary",
                    value = when {
                        salaryMin != null && salaryMax != null -> 
                            "₹${String.format("%,.0f", salaryMin)} - ₹${String.format("%,.0f", salaryMax)} / $salaryPeriod"
                        salaryMin != null -> "₹${String.format("%,.0f", salaryMin)} / $salaryPeriod"
                        salaryMax != null -> "Up to ₹${String.format("%,.0f", salaryMax)} / $salaryPeriod"
                        else -> ""
                    }
                )
            }
            
            // Employment Type
            jobDetails.employmentType?.let { type ->
                val displayType = type
                    .replace("_", " ")
                    .split(" ")
                    .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                JobDetailRow(
                    icon = Icons.Outlined.Work,
                    label = "Employment Type",
                    value = displayType
                )
            }
            
            // Experience Required
            jobDetails.experienceRequiredYears?.let { years ->
                JobDetailRow(
                    icon = Icons.Outlined.History,
                    label = "Experience",
                    value = if (years == 0) "Fresher / No experience" else "$years+ years"
                )
            }
            
            // Education Required
            jobDetails.educationRequired?.let { education ->
                JobDetailRow(
                    icon = Icons.Outlined.School,
                    label = "Education",
                    value = education
                )
            }
            
            // Work Location Type (Remote/On-site/Hybrid)
            val locationType = jobDetails.workLocationType ?: if (jobDetails.isRemote == true) "remote" else null
            locationType?.let { type ->
                val displayType = type
                    .replace("_", " ")
                    .split(" ")
                    .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                JobDetailRow(
                    icon = if (type == "remote") Icons.Outlined.Home else Icons.Outlined.LocationOn,
                    label = "Work Location",
                    value = displayType
                )
            }
            
            // Vacancies
            jobDetails.vacancies?.let { count ->
                JobDetailRow(
                    icon = Icons.Outlined.People,
                    label = "Vacancies",
                    value = "$count position${if (count > 1) "s" else ""}"
                )
            }
            
            // Application Deadline
            jobDetails.applicationDeadline?.let { deadline ->
                JobDetailRow(
                    icon = Icons.Outlined.Event,
                    label = "Apply Before",
                    value = deadline.take(10) // Show only date part
                )
            }
            
            // Skills Required
            jobDetails.skillsRequired?.let { skills ->
                if (skills.isNotBlank()) {
                    JobDetailRow(
                        icon = Icons.Outlined.Star,
                        label = "Skills",
                        value = skills
                    )
                }
            }
        }
    }
}

@Composable
private fun JobDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PrimaryBlue,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurface,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun BottomActionBar(
    listing: Listing,
    isOwnListing: Boolean = false,
    isCreatingChat: Boolean = false,
    isMarathi: Boolean = false,
    onChatClick: () -> Unit,
    onBookClick: (() -> Unit)? = null
) {
    val disabledColor = Color.Gray.copy(alpha = 0.5f)
    val isService = listing.listingType == "services"
    val primaryColor = if (isOwnListing) disabledColor else if (isService) SevaEmerald else PrimaryBlue
    val navBottomPadding = WindowInsets.navigationBars
        .union(WindowInsets.tappableElement.only(WindowInsetsSides.Bottom))
        .asPaddingValues()
        .calculateBottomPadding()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = maxOf(12.dp, navBottomPadding + 10.dp)),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onChatClick,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isOwnListing && !isCreatingChat,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    disabledContainerColor = disabledColor
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isOwnListing) Strings.yourListing(isMarathi) else if (isMarathi) "कॉल करा" else "Call Now",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            if (onBookClick != null && !isOwnListing) {
                OutlinedButton(
                    onClick = onBookClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, if (isService) SevaEmerald else Color(0xFF0284C7)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isService) SevaEmeraldSoft else Color(0xFFE0F2FE),
                        contentColor = if (isService) SevaEmeraldDark else Color(0xFF0369A1)
                    )
                ) {
                    Icon(
                        imageVector = if (isService) Icons.Filled.EventAvailable else Icons.Filled.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isService) {
                            if (isMarathi) "बुक करा" else "Book Slot"
                        } else {
                            if (isMarathi) "चॅट करा" else "Chat"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}


@Composable
private fun TabSection(
    selectedTab: Int,
    onTabChange: (Int) -> Unit,
    listing: Listing,
    priceList: List<PriceListItem>,
    reviews: List<Review>,
    shopProducts: List<ShopProduct> = emptyList(),
    isLoadingPriceList: Boolean,
    isLoadingReviews: Boolean,
    isLoadingShopProducts: Boolean = false,
    isOwnListing: Boolean = false,
    isLoggedIn: Boolean = false,
    isMarathi: Boolean = false,
    onAddPriceItem: (name: String, price: Double, description: String?) -> Unit = { _, _, _ -> },
    onDeletePriceItem: (Long) -> Unit = {},
    onDeleteImage: (Long) -> Unit = {},
    onAddImage: () -> Unit = {},
    onAddReview: (rating: Int, title: String?, content: String?) -> Unit = { _, _, _ -> },
    onUpdateDescription: (String) -> Unit = {},
    onBuyNowClick: (ShopProduct) -> Unit = {},
    onAddProduct: (name: String, description: String?, price: Double, imageUri: android.net.Uri?, condition: String, sellOnline: Boolean, categoryId: Int?, subcategoryId: Int?) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteProduct: (Long) -> Unit = {},
    productCategories: List<com.hingoli.hub.data.model.Category> = emptyList(),
    productSubcategories: List<com.hingoli.hub.data.model.Category> = emptyList(),
    onCategorySelected: (Int) -> Unit = {},
    onConditionChange: (String) -> Unit = {} // Callback when condition changes in AddProductDialog
) {
    // Show Shop/Services tab for business and services listings
    val isBusiness = listing.listingType == "business"
    val isService = listing.listingType == "services"
    val hasProductsTab = isBusiness || isService
    val tabs = when {
        isBusiness -> listOf("Shop", "About", "Photos", "Reviews")
        isService -> listOf("Services", "About", "Photos", "Reviews")
        else -> listOf("About", "Photos", "Reviews")
    }
    var showAddPriceDialog by remember { mutableStateOf(false) }
    var showEditDescriptionDialog by remember { mutableStateOf(false) }
    var showAddReviewDialog by remember { mutableStateOf(false) }
    var showAddProductDialog by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Tab Row
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = PrimaryBlue,
            edgePadding = 16.dp,
            divider = { HorizontalDivider(color = Color.LightGray, thickness = 1.dp) }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { onTabChange(index) },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selectedTab == index) PrimaryBlue else Color.Gray
                        )
                    }
                )
            }
        }
        
        // Tab content — NO extra tinted card background on Shop / Services 3-column product catalog grid!
        if (hasProductsTab && selectedTab == 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                ShopTab(
                    products = shopProducts,
                    isLoading = isLoadingShopProducts,
                    isOwnListing = isOwnListing,
                    onBuyNowClick = onBuyNowClick,
                    onAddProductClick = { showAddProductDialog = true },
                    onDeleteProductClick = onDeleteProduct,
                    isServiceListing = isService
                )
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    when {
                        // About tab (index 1 for business/services, 0 for others)
                        selectedTab == (if (hasProductsTab) 1 else 0) -> AboutTab(
                            listing = listing,
                            isOwnListing = isOwnListing,
                            onEditClick = { showEditDescriptionDialog = true }
                        )
                        // Photos tab (index 2 for business/services, 1 for others)
                        selectedTab == (if (hasProductsTab) 2 else 1) -> PhotosTab(
                            listing = listing,
                            isOwnListing = isOwnListing,
                            onDeleteImage = onDeleteImage,
                            onAddImage = onAddImage
                        )
                        // Reviews tab (index 3 for business/services, 2 for others)
                        selectedTab == (if (hasProductsTab) 3 else 2) -> ReviewsTab(
                            reviews = reviews,
                            isLoading = isLoadingReviews,
                            canWriteReview = isLoggedIn && !isOwnListing,
                            onWriteReviewClick = { showAddReviewDialog = true }
                        )
                    }
                }
            }
        }
    }
    
    // Add Price Item Dialog
    if (showAddPriceDialog) {
        AddPriceItemDialog(
            onDismiss = { showAddPriceDialog = false },
            onConfirm = { name, price, desc ->
                onAddPriceItem(name, price, desc)
                showAddPriceDialog = false
            }
        )
    }
    
    // Edit Description Dialog
    if (showEditDescriptionDialog) {
        EditDescriptionDialog(
            currentDescription = listing.description ?: "",
            onDismiss = { showEditDescriptionDialog = false },
            onConfirm = { newDesc ->
                onUpdateDescription(newDesc)
                showEditDescriptionDialog = false
            }
        )
    }
    
    // Add Review Dialog
    if (showAddReviewDialog) {
        AddReviewDialog(
            onDismiss = { showAddReviewDialog = false },
            onConfirm = { rating, title, content ->
                onAddReview(rating, title, content)
                showAddReviewDialog = false
            }
        )
    }
    
    // Add Product/Service Dialog (for business/service owners)
    
if (showAddProductDialog) {
        AddProductDialog(
            onDismiss = { showAddProductDialog = false },
            onConfirm = { name, description, price, imageUri, condition, sellOnline, categoryId, subcategoryId ->
                onAddProduct(name, description, price, imageUri, condition, sellOnline, categoryId, subcategoryId)
                showAddProductDialog = false
            },
            categories = productCategories,
            subcategories = productSubcategories,
            onCategorySelected = onCategorySelected,
            onConditionChange = onConditionChange,
            isServiceListing = isService,
            isMarathi = isMarathi
        )
    }
}

@Composable
private fun ReviewsTab(
    reviews: List<Review>,
    isLoading: Boolean,
    canWriteReview: Boolean = false,
    onWriteReviewClick: () -> Unit = {}
) {
    Column {
        // Write Review button for logged-in non-owners
        if (canWriteReview) {
            Button(
                onClick = onWriteReviewClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Icon(Icons.Default.RateReview, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Write a Review")
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
        
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PrimaryBlue)
                }
            }
            reviews.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.RateReview,
                            contentDescription = null,
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (canWriteReview) "No reviews yet. Be the first to review!" else "No reviews yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant
                        )
                    }
                }
            }
            else -> {
                reviews.forEach { review ->
                    ReviewCard(review = review)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun ReviewCard(review: Review) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(PrimaryBlue),
                    contentAlignment = Alignment.Center
                ) {
                    if (review.reviewer?.avatarUrl != null) {
                        AsyncImage(
                            model = review.reviewer.avatarUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = review.reviewer?.username?.take(1)?.uppercase() ?: "U",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                    }
                }
                
                Spacer(modifier = Modifier.width(8.dp))
                
                Column {
                    Text(
                        text = review.reviewer?.username ?: "Anonymous",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurface,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${review.rating} ?",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentGreen
                    )
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                review.createdAt?.let {
                    Text(
                        text = it.take(10),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            review.title?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.titleSmall,
                    color = OnSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }
            
            review.content?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )
            }
            
            if (review.helpfulCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${review.helpfulCount} found helpful",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ShopTab(
    products: List<ShopProduct>,
    isLoading: Boolean,
    isOwnListing: Boolean = false,
    onBuyNowClick: (ShopProduct) -> Unit = {},
    onAddProductClick: () -> Unit = {},
    onDeleteProductClick: (Long) -> Unit = {},
    isServiceListing: Boolean = false
) {
    // Use service-appropriate labels
    val itemLabel = if (isServiceListing) "Service" else "Product"
    val itemLabelPlural = if (isServiceListing) "services" else "products"
    val emptyEmoji = if (isServiceListing) "🔧" else "🛒"
    
    // Snackbar for non-sellOnline products
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    
    Box(modifier = Modifier.fillMaxWidth()) {
        Column {
        // Add Product/Service button for owners
        if (isOwnListing) {
            OutlinedButton(
                onClick = onAddProductClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add $itemLabel")
            }
        }
        
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Primary)
            }
        } else if (products.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(emptyEmoji, fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isOwnListing) "Add your first $itemLabel!" else "No $itemLabelPlural available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            }
        } else {
            // Non-scrollable 3-column grid inside verticalScroll container prevents scroll jitter
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                products.chunked(3).forEach { rowProducts ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowProducts.forEach { product ->
                            Box(modifier = Modifier.weight(1f)) {
                                ShopProductGridCard(
                                    product = product,
                                    onClick = { onBuyNowClick(product) },
                                    isOwner = isOwnListing,
                                    onDeleteClick = { onDeleteProductClick(product.productId) }
                                )
                            }
                        }
                        repeat(3 - rowProducts.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        }
        // Snackbar at bottom of the box
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
@Composable
private fun ShopProductGridCard(
    product: ShopProduct,
    onClick: () -> Unit,
    isOwner: Boolean = false,
    onDeleteClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column {
            // Product Image with delete button overlay for owner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                    .background(Color(0xFFF8FAFC))
            ) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.productName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                // Condition Tag (OLD/NEW)
                val isOld = product.condition == "old" || product.isOldProduct
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .background(
                            color = if (isOld) Color(0xFFFF9800) else Color(0xFF4CAF50),
                            shape = RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isOld) "OLD" else "NEW",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 8.sp
                    )
                }
                
                // Delete button for owner
                if (isOwner) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(24.dp)
                            .background(Color.Red.copy(alpha = 0.8f), CircleShape)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Delete",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            
            // Product Info - compact for 3-column grid
            Column(modifier = Modifier.padding(6.dp)) {
                Text(
                    text = product.productName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.height(2.dp))
                
                Text(
                    text = "₹${String.format("%,.0f", product.price)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )
            }
        }
    }
}

@Composable
private fun PriceListTab(
    items: List<PriceListItem>,
    isLoading: Boolean,
    isOwnListing: Boolean = false,
    onAddItem: () -> Unit = {},
    onDeleteItem: (Long) -> Unit = {}
) {
    Column {
        // Add button for owner
        if (isOwnListing) {
            Button(
                onClick = onAddItem,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Price Item")
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
        
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PrimaryBlue)
                }
            }
            items.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Receipt,
                            contentDescription = null,
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isOwnListing) "Add your first price item" else "No price list available",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant
                        )
                    }
                }
            }
            else -> {
                items.forEach { item ->
                    PriceListItemCard(
                        item = item,
                        isOwnListing = isOwnListing,
                        onDelete = { onDeleteItem(item.itemId) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun PriceListItemCard(
    item: PriceListItem,
    isOwnListing: Boolean = false,
    onDelete: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.itemName,
                    style = MaterialTheme.typography.titleSmall,
                    color = OnSurface,
                    fontWeight = FontWeight.Medium
                )
                item.itemDescription?.let { desc ->
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            
            Column(horizontalAlignment = Alignment.End) {
                val activePrice = item.discountedPrice?.takeIf { it > 0 && it < item.price } ?: item.price
                Text(
                    text = "₹${String.format("%,.0f", activePrice)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.priceUnitDisplay(),
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant
                )
            }
            
            if (isOwnListing) {
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = Color.Red.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutTab(
    listing: Listing,
    isOwnListing: Boolean = false,
    onEditClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Edit button for owner
        if (isOwnListing) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = PrimaryBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit Description", color = PrimaryBlue)
                }
            }
        }
        
        // Business Description
        if (!listing.description.isNullOrBlank()) {
            Text(
                text = "About",
                style = MaterialTheme.typography.titleMedium,
                color = OnSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = listing.description,
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant,
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.5
            )
            HorizontalDivider(color = Color.LightGray, thickness = 0.5.dp)
        } else if (isOwnListing) {
            Text(
                text = "No description yet. Tap 'Edit Description' to add one.",
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant
            )
        }
        
        // Availability (for services)
        listing.serviceDetails?.availability?.let { availability ->
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Availability",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = availability,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
            }
        }
        
        // Experience (for services)
        listing.serviceDetails?.experienceYears?.let { years ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.WorkHistory,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Experience",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$years+ Years",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
            }
        }
        
        
        // ========== BUSINESS DETAILS SECTION ==========
        
        // Business Name - removed (already shown in header)
        // Established Year - removed (no longer collecting this data)
        
        // Website
        listing.businessDetails?.websiteUrl?.let { website ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Website",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = website,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryBlue,
                        textDecoration = TextDecoration.Underline
                    )
                }
            }
        }
        
        // Business Email
        listing.businessDetails?.businessEmail?.let { email ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Email,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Email",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
            }
        }
        
        // Business Phone
        listing.businessDetails?.businessPhone?.let { phone ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Phone,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Business Phone",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = phone,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
            }
        }
        
        // ========== COMMON CONTACT & LOCATION ==========
        
        // Contact Information (User's phone - only for non-business and non-services listings)
        // Services should use Chat/Call buttons instead of showing phone directly
        if (listing.businessDetails == null && listing.listingType != "services") {
            listing.user?.phone?.let { phone ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Phone,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Contact",
                            style = MaterialTheme.typography.titleSmall,
                            color = OnSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = phone,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant
                        )
                    }
                }
            }
        }
        
        // Address
        val address = listOfNotNull(
            listing.location,
            listing.city,
            listing.state
        ).joinToString(", ")
        
        if (address.isNotEmpty()) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Location",
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = address,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
            }
        }
        
        // If no data available
        if (listing.description.isNullOrBlank() && 
            listing.serviceDetails?.availability == null && 
            listing.serviceDetails?.experienceYears == null &&
            listing.businessDetails?.businessType == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = OnSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No details available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotosTab(
    listing: Listing,
    isOwnListing: Boolean = false,
    onDeleteImage: (Long) -> Unit = {},
    onAddImage: () -> Unit = {}
) {
    val images = listing.images ?: listOf(
        ListingImage(0, listing.mainImageUrl ?: "", null, 0)
    )
    
    Column {
        // Add Photo button for owner
        if (isOwnListing) {
            Button(
                onClick = onAddImage,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Photos")
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
        
        if (images.isEmpty() || (images.size == 1 && images.first().imageUrl.isEmpty())) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = OnSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isOwnListing) "No photos yet. Tap 'Add Photos' to upload." else "No photos available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
            }
        } else {
            Text(
                text = "${images.size} Photos",
                style = MaterialTheme.typography.titleMedium,
                color = OnSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            // Photo grid
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(images) { image ->
                    Box(modifier = Modifier.size(120.dp)) {
                        Card(
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            AsyncImage(
                                model = image.imageUrl,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        
                        // Delete button for owner (only for gallery images, not main)
                        if (isOwnListing && image.imageId > 0) {
                            IconButton(
                                onClick = { onDeleteImage(image.imageId) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(28.dp)
                                    .background(
                                        color = Color.Black.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideosTab(listing: Listing) {
    val videos = listing.videos ?: emptyList()
    val context = LocalContext.current
    
    if (videos.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Outlined.PlayCircle,
                    contentDescription = null,
                    tint = OnSurfaceVariant,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No videos available",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )
            }
        }
    } else {
        Column {
            Text(
                text = "${videos.size} Videos",
                style = MaterialTheme.typography.titleMedium,
                color = OnSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            videos.forEach { video ->
                VideoCard(
                    video = video,
                    onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(video.videoUrl))
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            // Handle error
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun VideoCard(
    video: ListingVideo,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail with play icon overlay
            Box(
                modifier = Modifier
                    .size(width = 120.dp, height = 80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (video.thumbnailUrl != null) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.7f),
                        contentScale = ContentScale.Crop
                    )
                }
                
                Icon(
                    imageVector = Icons.Filled.PlayCircle,
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title ?: "Watch Video",
                    style = MaterialTheme.typography.titleSmall,
                    color = OnSurface,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                
                if (video.durationSeconds != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatDuration(video.durationSeconds),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun formatDuration(seconds: Int): String {
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return String.format("%02d:%02d", minutes, remainingSeconds)
}

private fun String.capitalize(): String {
    return this.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}

// ==================== OWNER DIALOGS ====================

@Composable
private fun AddPriceItemDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, price: Double, description: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Price Item", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Price (?) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && price > 0) {
                        onConfirm(name.trim(), price, description.takeIf { it.isNotBlank() })
                    }
                },
                enabled = name.isNotBlank() && (priceText.toDoubleOrNull() ?: 0.0) > 0
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun EditDescriptionDialog(
    currentDescription: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var description by remember { mutableStateOf(currentDescription) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Description", fontWeight = FontWeight.SemiBold) },
        text = {
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(description.trim()) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AddReviewDialog(
    onDismiss: () -> Unit,
    onConfirm: (rating: Int, title: String?, content: String?) -> Unit
) {
    var rating by remember { mutableStateOf(5) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Write a Review", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Star Rating
                Text(
                    text = "Your Rating",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { rating = star },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.Star,
                                contentDescription = "$star stars",
                                tint = if (star <= rating) Color(0xFFFFC107) else OnSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
                
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Your Review") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        rating,
                        title.takeIf { it.isNotBlank() },
                        content.takeIf { it.isNotBlank() }
                    )
                },
                enabled = rating >= 1
            ) {
                Text("Submit Review")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddProductDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String?, price: Double, imageUri: android.net.Uri?, condition: String, sellOnline: Boolean, categoryId: Int?, subcategoryId: Int?) -> Unit,
    categories: List<com.hingoli.hub.data.model.Category> = emptyList(),
    subcategories: List<com.hingoli.hub.data.model.Category> = emptyList(),
    onCategorySelected: (Int) -> Unit = {},
    isServiceListing: Boolean = false
) {
    val itemLabel = if (isServiceListing) "Service" else "Product"
    
    var productName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var condition by remember { mutableStateOf("new") }
    var sellOnline by remember { mutableStateOf(false) }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var selectedSubcategoryId by remember { mutableStateOf<Int?>(null) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var subcategoryDropdownExpanded by remember { mutableStateOf(false) }
    
    val selectedCategoryName = categories.find { it.categoryId == selectedCategoryId }?.name ?: ""
    val selectedSubcategoryName = subcategories.find { it.categoryId == selectedSubcategoryId }?.name ?: ""
    
    val launcher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        selectedImageUri = uri
    }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.clip(RoundedCornerShape(4.dp)), // Rectangle shape
        containerColor = Color.White,
        title = { 
            Text(
                text = "Add $itemLabel",
                fontWeight = FontWeight.Bold,
                color = DarkSlate
            ) 
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(Color.White, CanvasLight)
                        )
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                androidx.compose.foundation.lazy.LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.heightIn(max = 400.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = productName,
                            onValueChange = { productName = it },
                            label = { Text("$itemLabel Name *") },
                            singleLine = true,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryBlue,
                                unfocusedBorderColor = InputBorder,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            )
                        )
                    }
                    
                    item {
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Description") },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryBlue,
                                unfocusedBorderColor = InputBorder,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            )
                        )
                    }
                    
                    item {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Price (?) *") },
                            singleLine = true,
                            shape = RoundedCornerShape(4.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryBlue,
                                unfocusedBorderColor = InputBorder,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            )
                        )
                    }
                    
                    // Category dropdown - using ExposedDropdownMenuBox for full field clickable
                    item {
                        ExposedDropdownMenuBox(
                            expanded = categoryDropdownExpanded,
                            onExpandedChange = { categoryDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedCategoryName.ifEmpty { "Select Category" },
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Category") },
                                shape = RoundedCornerShape(4.dp),
                                trailingIcon = { 
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PrimaryBlue,
                                    unfocusedBorderColor = InputBorder,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = categoryDropdownExpanded,
                                onDismissRequest = { categoryDropdownExpanded = false },
                                modifier = Modifier
                                    .background(Color.White)
                                    .heightIn(max = 250.dp)
                            ) {
                                categories.forEach { category ->
                                    DropdownMenuItem(
                                        text = { Text(category.name, color = Color.Black) },
                                        onClick = {
                                            selectedCategoryId = category.categoryId
                                            selectedSubcategoryId = null
                                            onCategorySelected(category.categoryId)
                                            categoryDropdownExpanded = false
                                        },
                                        modifier = Modifier.background(Color.White)
                                    )
                                }
                            }
                        }
                    }
                    
                    // Subcategory dropdown (only show if category selected and subcategories exist)
                    if (selectedCategoryId != null && subcategories.isNotEmpty()) {
                        item {
                            ExposedDropdownMenuBox(
                                expanded = subcategoryDropdownExpanded,
                                onExpandedChange = { subcategoryDropdownExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedSubcategoryName.ifEmpty { "Select Subcategory" },
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Subcategory") },
                                    shape = RoundedCornerShape(4.dp),
                                    trailingIcon = { 
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = subcategoryDropdownExpanded)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PrimaryBlue,
                                        unfocusedBorderColor = InputBorder,
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White
                                    )
                                )
                                ExposedDropdownMenu(
                                    expanded = subcategoryDropdownExpanded,
                                    onDismissRequest = { subcategoryDropdownExpanded = false },
                                    modifier = Modifier
                                        .background(Color.White)
                                        .heightIn(max = 250.dp)
                                ) {
                                    subcategories.forEach { subcategory ->
                                        DropdownMenuItem(
                                            text = { Text(subcategory.name, color = Color.Black) },
                                            onClick = {
                                                selectedSubcategoryId = subcategory.categoryId
                                                subcategoryDropdownExpanded = false
                                            },
                                            modifier = Modifier.background(Color.White)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    
                    // Sell Online toggle - ONLY show for products, not services
                    if (!isServiceListing) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(4.dp),
                                color = CanvasLight,
                                border = BorderStroke(1.dp, InputBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "Sell Online",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = if (sellOnline) "Available for online purchase" else "Showcase only",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.Gray
                                        )
                                    }
                                    Switch(
                                        checked = sellOnline,
                                        onCheckedChange = { sellOnline = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = PrimaryBlue
                                        )
                                    )
                                }
                            }
                        }
                    }
                    
                    // Image picker
                    item {
                        OutlinedButton(
                            onClick = { launcher.launch("image/*") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, if (selectedImageUri != null) AccentGreen else InputBorder)
                        ) {
                            Icon(
                                Icons.Default.PhotoCamera,
                                contentDescription = null,
                                tint = if (selectedImageUri != null) AccentGreen else Color.Gray
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedImageUri != null) "Image Selected ?" else "Add Image",
                                color = if (selectedImageUri != null) AccentGreen else Color.Gray
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    if (productName.isNotBlank() && price > 0) {
                        onConfirm(
                            productName,
                            description.takeIf { it.isNotBlank() },
                            price,
                            selectedImageUri,
                            condition,
                            sellOnline,
                            selectedCategoryId,
                            selectedSubcategoryId
                        )
                    }
                },
                enabled = productName.isNotBlank() && (priceText.toDoubleOrNull() ?: 0.0) > 0,
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlue,
                    disabledContainerColor = DisabledButton
                )
            ) {
                Text("Add $itemLabel", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text("Cancel", color = Color.Gray)
            }
        },
        shape = RoundedCornerShape(4.dp) // Rectangle dialog shape
    )
}

@Composable
private fun StorefrontCircleAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
    }
}


