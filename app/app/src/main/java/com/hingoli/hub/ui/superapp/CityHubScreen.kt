package com.hingoli.hub.ui.superapp

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.IllustratedIconBadge
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.theme.*

/**
 * Unified Hingoli City Notice Board & My Hingoli Account Hub (Mockup Sheet 3 Phones 3 & 4)
 */
@Composable
fun CityHubScreen(
    onMenuClick: () -> Unit = {},
    onPostClick: () -> Unit = {},
    onSuperAppNavigate: (String) -> Unit = {},
    viewModel: SuperAppViewModel = hiltViewModel(),
    settingsManager: SettingsManager? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    var selectedHubTab by remember { mutableStateOf(0) } // 0 = Notice Board, 1 = My Hingoli
    var showComplaintDialog by remember { mutableStateOf(false) }
    var complaintCategoryPrefill by remember { mutableStateOf("Pothole / Road Repair") }

    LaunchedEffect(Unit) {
        viewModel.loadSuperAppHub()
    }

    if (showComplaintDialog) {
        var cat by remember(complaintCategoryPrefill) { mutableStateOf(complaintCategoryPrefill) }
        var title by remember { mutableStateOf("") }
        var locality by remember { mutableStateOf("Gandhi Chowk, Hingoli") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showComplaintDialog = false },
            title = { Text("Register Municipal Grievance", fontWeight = FontWeight.Bold, color = PrimaryDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Roads", "Streetlight", "Water/Waste").forEach { tag ->
                            FilterChip(
                                selected = cat.contains(tag, ignoreCase = true),
                                onClick = { cat = tag },
                                label = { Text(tag, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Issue Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = locality, onValueChange = { locality = it }, label = { Text("Ward / Locality") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Details (Optional)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.submitComplaint(cat, title, locality, desc)
                            showComplaintDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showComplaintDialog = false }) { Text("Cancel") } }
        )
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onMenuClick, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedHubTab == 0) {
                                if (isMarathi) "हिंगोली कनेक्ट | शहर सूचना फलक" else "Hingoli Connect | City Notice Board"
                            } else {
                                if (isMarathi) "माझे हिंगोली आणि बिझनेस खाते" else "My Hingoli Connect"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = if (selectedHubTab == 0) "Municipal Services, Local News & Utilities" else "Akola Road, Hingoli • Citizen & Partner Hub",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubTabButton(
                        title = if (isMarathi) "शहर सूचना व तक्रार" else "City Notice Board",
                        selected = selectedHubTab == 0,
                        onClick = { selectedHubTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    HubTabButton(
                        title = if (isMarathi) "माझे हिंगोली व बिझनेस" else "My Hingoli & Account",
                        selected = selectedHubTab == 1,
                        onClick = { selectedHubTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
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
                        Text(msg, modifier = Modifier.padding(12.dp), color = Color(0xFF065F46), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }

            if (selectedHubTab == 0) {
                item {
                    Text(
                        text = if (isMarathi) "नागरी सुविधा व बिले" else "Quick Municipal & Utility Desk",
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDark,
                        fontSize = 15.sp
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UtilityCard("MSEDCL Electricity Bill", "Helpdesk 1912", Icons.Default.ElectricBolt, WarningOrange, Modifier.weight(1f)) {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1912")))
                            }
                            UtilityCard("Water Tax Desk", "Nagarpalika", Icons.Default.WaterDrop, Color(0xFF0284C7), Modifier.weight(1f)) {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:02456221144")))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UtilityCard("Property Tax", "Hingoli Council", Icons.Default.HomeWork, Primary, Modifier.weight(1f)) {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:02456221144")))
                            }
                            UtilityCard("Municipal Complaints", "Register Issue", Icons.Default.Gavel, ErrorRed, Modifier.weight(1f)) {
                                complaintCategoryPrefill = "Municipal Grievance"
                                showComplaintDialog = true
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = if (isMarathi) "आजचे बाजार भाव आणि सूचना" else "Today's City Updates & Mandi Rates",
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDark,
                        fontSize = 15.sp
                    )
                }

                items(uiState.notices, key = { it.noticeId }) { notice ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = when (notice.category) {
                                        "mandi" -> Color(0xFFDCFCE7)
                                        "emergency" -> Color(0xFFFEE2E2)
                                        "traffic" -> Color(0xFFFEF3C7)
                                        else -> SurfaceVariantLight
                                    }
                                ) {
                                    Text(
                                        text = notice.badgeText ?: notice.category.uppercase(),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryDark
                                    )
                                }
                                notice.contactNumber?.let { phone ->
                                    TextButton(onClick = {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                    }) {
                                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(phone, fontSize = 12.sp)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isMarathi && !notice.titleMr.isNullOrBlank()) notice.titleMr else notice.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TextPrimary
                            )
                            notice.subtitle?.let {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(text = it, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Primary)
                            }
                            notice.body?.let {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(text = it, fontSize = 12.sp, color = TextSecondary)
                            }
                        }
                    }
                }

                // Mockup Sheet 3 Phone 3: 3-column Municipal Grievance Quick Buttons
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Municipal Grievance / Register Complaint", fontWeight = FontWeight.Bold, color = PrimaryDark, fontSize = 15.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple("Pothole / Road Repair", Icons.Default.EditRoad, Color(0xFF475569)),
                                Triple("Streetlight Outage", Icons.Default.Lightbulb, WarningOrange),
                                Triple("Waste Collection", Icons.Default.DeleteSweep, SuccessGreen)
                            ).forEach { (catTitle, icon, tint) ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            complaintCategoryPrefill = catTitle
                                            showComplaintDialog = true
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, BorderLight)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        IllustratedIconBadge(icon, tint, containerSize = 40.dp, iconSize = 20.dp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(catTitle, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, textAlign = TextAlign.Center, maxLines = 2)
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = {
                                complaintCategoryPrefill = "General Civic Issue"
                                showComplaintDialog = true
                            },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                        ) {
                            Text("File New Civic Complaint", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                items(uiState.complaints, key = { it.complaintId }) { c ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AssignmentLate, contentDescription = null, tint = WarningOrange)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                Text("${c.category} • ${c.locality ?: "Hingoli"}", fontSize = 11.sp, color = TextSecondary)
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = SurfaceVariantLight) {
                                Text(c.status.uppercase(), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PrimaryDark)
                            }
                        }
                    }
                }
            } else {
                // Tab 1: My Hingoli Activity Hub matching Mockup 3 Phone 4
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(Primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = Color.White)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Hingoli Connect Citizen", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                                    Text("Akola Road, Hingoli (MH)", fontSize = 12.sp, color = TextSecondary)
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onSuperAppNavigate(Screen.PartnerDashboard.route) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                            ) {
                                Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Switch to Business / Partner Mode ⇄", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                        }
                    }
                }

                item {
                    Text("Activity / Booking Hub shortcuts", fontWeight = FontWeight.Bold, color = PrimaryDark, fontSize = 15.sp)
                }

                val shortcuts = listOf(
                    Triple("My Bookings (Services, Doctors, Rides)", "${uiState.bookings.size} active bookings", Triple(Screen.MyBookings.route, Icons.Default.EventAvailable, WarningOrange)),
                    Triple("My Listings & Used Ads (₹99 / ₹199)", "Manage business, service & OLX ads", Triple(Screen.MyListings.route, Icons.Default.Inventory2, Primary)),
                    Triple("Messages & Offers", "Buying, selling & service chats", Triple(Screen.ChatList.route, Icons.Default.Chat, Color(0xFF0284C7))),
                    Triple("Wholesale Inquiries (B2B)", "${uiState.b2bRequirements.size} open quotes", Triple(Screen.B2bWholesale.route, Icons.Default.LocalShipping, PrimaryDark)),
                    Triple("Saved Businesses & Favorites", "${uiState.favoritesCount} saved listings", Triple(Screen.SavedFavorites.route, Icons.Default.Favorite, ErrorRed)),
                    Triple("Near Me Local Radar", "Live distance & directions", Triple(Screen.NearMe.route, Icons.Default.NearMe, Color(0xFFEA580C))),
                    Triple("City Transport & Autos", "Auto, E-Rickshaw & Tempo", Triple(Screen.Transport.route, Icons.Default.DirectionsCar, SuccessGreen)),
                    Triple("Jobs & City Helpline", "Jobs, Nagarpalika, MSEDCL, 108", Triple(Screen.Jobs.route, Icons.Default.Work, Secondary)),
                    Triple("Hingoli Reels", "Local short business videos", Triple(Screen.Reels.route, Icons.Default.Slideshow, Color(0xFF7C3AED)))
                )

                items(shortcuts) { (title, subtitle, meta) ->
                    val (route, icon, tint) = meta
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSuperAppNavigate(route) },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            IllustratedIconBadge(icon, tint, containerSize = 40.dp, iconSize = 20.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                Text(subtitle, fontSize = 11.sp, color = TextSecondary)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Primary)
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onPostClick,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Primary)
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = Primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Post Business, Service or Used Ad (₹99 / ₹199)", color = PrimaryDark, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(70.dp)) }
        }
    }
}

@Composable
private fun HubTabButton(title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Color.White else Color.White.copy(alpha = 0.16f)
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) PrimaryDark else Color.White,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun UtilityCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IllustratedIconBadge(icon, tint, containerSize = 38.dp, iconSize = 19.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = TextPrimary, maxLines = 1)
                Text(subtitle, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
            }
        }
    }
}
