package com.hingoli.hub.ui.jobs

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.model.Listing
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.city.CitySelectionBottomSheet
import com.hingoli.hub.ui.city.CitySelectionViewModel
import com.hingoli.hub.ui.components.*
import com.hingoli.hub.ui.theme.*

/**
 * Jobs & City Helpline Screen matching Mockup Sheet 2 Phone 4
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobsScreen(
    onListingClick: (listingId: Long) -> Unit,
    onMenuClick: () -> Unit = {},
    onBackClick: (() -> Unit)? = null,
    onPostClick: () -> Unit = {},
    viewModel: JobsViewModel = hiltViewModel(),
    cityViewModel: CitySelectionViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val cityUiState by cityViewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val context = LocalContext.current

    var showCityPicker by remember { mutableStateOf(false) }
    var selectedTypeTab by remember { mutableStateOf("All") }

    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    LaunchedEffect(Unit) {
        viewModel.loadJobsData(cityUiState.selectedCity?.name)
    }

    LaunchedEffect(cityUiState.selectedCity?.cityId) {
        viewModel.onCityChanged(cityUiState.selectedCity?.name)
    }

    if (showCityPicker) {
        CitySelectionBottomSheet(
            onDismiss = { showCityPicker = false },
            onCitySelected = { city -> viewModel.onCityChanged(city.name) },
            isMarathi = isMarathi,
            viewModel = cityViewModel
        )
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            lastVisible >= total - 3
        }.collect { loadMore ->
            if (loadMore && !uiState.isLoading && !uiState.isLoadingMore) {
                viewModel.loadMoreJobs()
            }
        }
    }

    val displayedJobs = remember(uiState.listings, selectedTypeTab) {
        when (selectedTypeTab) {
            "Full-Time" -> uiState.listings.filter { (it.employmentType ?: "full_time").contains("full", true) }
            "Part-Time" -> uiState.listings.filter { (it.employmentType ?: "").contains("part", true) }
            "Shop Staff" -> uiState.listings.filter { it.title.contains("Shop", true) || it.title.contains("Sales", true) || it.title.contains("Account", true) || it.title.contains("Computer", true) }
            "Driver" -> uiState.listings.filter { it.title.contains("Driver", true) || it.title.contains("Delivery", true) }
            else -> uiState.listings
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(PrimaryDark, Primary)))
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onBackClick != null) {
                            IconButton(onClick = onBackClick, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                        }
                        HingoliConnectLogoMark(size = 28.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMarathi) "नोकरी आणि शहर माहिती" else "Hingoli Connect | Jobs & Info",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Surface(
                        modifier = Modifier.clickable { onPostClick() },
                        shape = RoundedCornerShape(10.dp),
                        color = WarningOrange
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Post Job", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = Color.White) {
                    TextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.onSearchQueryChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(if (isMarathi) "नोकरी व अपडेट्स शोधा..." else "Search jobs & updates in Hingoli...", fontSize = 13.sp, color = TextSecondary) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Primary) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        singleLine = true
                    )
                }
            }
        },
        containerColor = Color(0xFFF8FAFC)
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "job_tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    listOf("All", "Full-Time", "Part-Time", "Shop Staff", "Driver").forEach { tab ->
                        val active = selectedTypeTab == tab
                        Column(
                            modifier = Modifier
                                .clickable { selectedTypeTab = tab }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(tab, fontSize = 12.5.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = if (active) PrimaryDark else TextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(modifier = Modifier.width(34.dp).height(2.5.dp).background(if (active) Primary else Color.Transparent))
                        }
                    }
                }
            }

            item(key = "jobs_feed_header") {
                Text(
                    text = if (isMarathi) "नवीन नोकरीच्या संधी (${displayedJobs.size})" else "Featured Jobs Feed (${displayedJobs.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = PrimaryDark,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            when {
                uiState.isLoading && uiState.listings.isEmpty() -> {
                    item(key = "jobs_loading") { ShimmerListScreen() }
                }
                uiState.error != null && uiState.listings.isEmpty() -> {
                    item(key = "jobs_error") {
                        ErrorView(message = uiState.error!!, onRetry = { viewModel.loadJobsData(cityUiState.selectedCity?.name) })
                    }
                }
                displayedJobs.isEmpty() -> {
                    item(key = "jobs_empty") {
                        EmptyView(message = "No jobs matched. Tap 'All' to view all Hingoli openings.")
                    }
                }
                else -> {
                    items(displayedJobs, key = { it.listingId }) { job ->
                        MockupJobCard(job = job, onClick = { onListingClick(job.listingId) })
                    }
                }
            }

            // Mockup 2 Phone 4: Hingoli City Helpline & Emergency 2x2 Grid
            item(key = "city_helpline_header") {
                Text(
                    text = if (isMarathi) "हिंगोली आपत्कालीन व शहर हेल्पलाईन" else "Hingoli City Helpline & Emergency",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = PrimaryDark,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            item(key = "city_helpline_grid") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HelplineBoxCard("Municipal Council", "Nagarpalika • 02456-221144", Icons.Default.AccountBalance, PrimaryDark, Modifier.weight(1f)) {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:02456221144")))
                        }
                        HelplineBoxCard("MSEDCL Electricity", "Power Outage • 1912", Icons.Default.ElectricBolt, WarningOrange, Modifier.weight(1f)) {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1912")))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HelplineBoxCard("City Police", "Emergency • 112", Icons.Default.LocalPolice, Primary, Modifier.weight(1f)) {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
                        }
                        HelplineBoxCard("Blood Bank / Ambulance", "24x7 Care • 108", Icons.Default.LocalHospital, ErrorRed, Modifier.weight(1f)) {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:108")))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MockupJobCard(job: Listing, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val (jobSvgRes, jobBgColor) = jobCategorySvgRes(job.title, job.categoryName ?: "")
            ColorfulSvgBadge(
                iconRes = jobSvgRes,
                contentDescription = job.title,
                bgColor = jobBgColor,
                containerSize = 50.dp,
                iconSize = 32.dp,
                cornerRadius = 14.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(job.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(job.location ?: job.city ?: "Station Road, Hingoli", fontSize = 11.5.sp, color = TextSecondary, maxLines = 1)
                val salaryStr = when {
                    job.salaryMin != null && job.salaryMax != null -> "₹${job.salaryMin.toInt()} - ₹${job.salaryMax.toInt()}/mo"
                    job.salaryMin != null -> "₹${job.salaryMin.toInt()}+/mo"
                    else -> "Competitive Salary"
                }
                Text(salaryStr, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryDark)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C))
            ) {
                Text("Apply Now", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun HelplineBoxCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IllustratedIconBadge(mainIcon = icon, tint = tint, containerSize = 42.dp, iconSize = 21.dp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextPrimary, maxLines = 1)
            Text(subtitle, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
        }
    }
}
