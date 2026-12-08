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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.theme.*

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

    LaunchedEffect(Unit) {
        viewModel.loadSuperAppHub()
    }

    if (showComplaintDialog) {
        var cat by remember { mutableStateOf("Pothole / Road Repair") }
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
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onMenuClick) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMarathi) "हिंगोली शहर केंद्र आणि माझे खाते" else "Hingoli City Hub & Account",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = "Mandi Rates • Municipal Utilities • My Bookings & Partner Mode",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HubTabButton(
                        title = if (isMarathi) "शहर सूचना व तक्रार" else "Notice Board & Civic",
                        selected = selectedHubTab == 0,
                        onClick = { selectedHubTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    HubTabButton(
                        title = if (isMarathi) "माझे हिंगोली व बिझनेस" else "My Hingoli & Partner",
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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFECFDF5),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            modifier = Modifier.padding(12.dp),
                            color = Color(0xFF065F46),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            if (selectedHubTab == 0) {
                item {
                    Text(
                        text = if (isMarathi) "महत्त्वाच्या शहर सेवा" else "Municipal & Utility Quick Desk",
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDark,
                        fontSize = 15.sp
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UtilityCard("MSEDCL Power", "Call 1912", Icons.Default.ElectricBolt, WarningOrange, Modifier.weight(1f)) {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1912")))
                            }
                            UtilityCard("Nagarpalika Tax", "Desk 02456-221144", Icons.Default.AccountBalance, Primary, Modifier.weight(1f)) {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:02456221144")))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UtilityCard("Ambulance / Health", "Emergency 108", Icons.Default.LocalHospital, ErrorRed, Modifier.weight(1f)) {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:108")))
                            }
                            UtilityCard("Civic Grievance", "File New Issue", Icons.Default.ReportProblem, SuccessGreen, Modifier.weight(1f)) {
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
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, BorderLight)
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
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isMarathi && !notice.titleMr.isNullOrBlank()) notice.titleMr else notice.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TextPrimary
                            )
                            notice.subtitle?.let {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = it, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Primary)
                            }
                            notice.body?.let {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = it, fontSize = 12.sp, color = TextSecondary)
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Civic Grievances", fontWeight = FontWeight.Bold, color = PrimaryDark, fontSize = 15.sp)
                        TextButton(onClick = { showComplaintDialog = true }) { Text("+ File Complaint") }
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
                // Tab 1: My Hingoli & Partner Activity Hub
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
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = Color.White)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Hingoli Citizen & Partner", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                                    Text("Akola Road / Gandhi Chowk, Hingoli (MH)", fontSize = 12.sp, color = TextSecondary)
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onSuperAppNavigate(Screen.PartnerDashboard.route) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark)
                            ) {
                                Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Switch to Business Partner Dashboard (₹199/mo)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                item {
                    Text("Activity & Booking Hub", fontWeight = FontWeight.Bold, color = PrimaryDark, fontSize = 15.sp)
                }

                val shortcuts = listOf(
                    Triple("My Bookings (Services, Doctors, Rides)", "${uiState.bookings.size} bookings", Screen.MyBookings.route),
                    Triple("Saved Businesses & Favorites", "${uiState.favoritesCount} saved", Screen.SavedFavorites.route),
                    Triple("Wholesale Inquiries (IndiaMART B2B)", "${uiState.b2bRequirements.size} active", Screen.B2bWholesale.route),
                    Triple("Near Me Local Discovery Map", "Live km distance", Screen.NearMe.route),
                    Triple("City Transport & Auto Booking", "Auto, E-Rickshaw, Mini-Truck", Screen.Transport.route),
                    Triple("Jobs & Career Bulletin", "Full-time, Part-time, Driver", Screen.Jobs.route),
                    Triple("Hingoli Reels & Business Videos", "Short local videos", Screen.Reels.route)
                )

                items(shortcuts) { (title, subtitle, route) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSuperAppNavigate(route) },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
                        modifier = Modifier.fillMaxWidth()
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
            color = if (selected) PrimaryDark else Color.White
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
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextPrimary)
                Text(subtitle, fontSize = 10.sp, color = TextSecondary)
            }
        }
    }
}
