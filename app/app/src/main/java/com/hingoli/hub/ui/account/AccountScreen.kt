package com.hingoli.hub.ui.account

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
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
import com.hingoli.hub.BuildConfig
import com.hingoli.hub.data.settings.AdminProviderRole
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.HingoliConnectLogoMark
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AccountScreen(
    userName: String?,
    userPhone: String?,
    settingsManager: SettingsManager?,
    onNavigate: (String) -> Unit,
    onLogoutClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isAdminMode by settingsManager?.isAdminModeFlow?.collectAsState(initial = false)
        ?: remember { mutableStateOf(false) }
    val adminRole by settingsManager?.adminRoleFlow?.collectAsState(initial = AdminProviderRole.BUSINESS)
        ?: remember { mutableStateOf(AdminProviderRole.BUSINESS) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    val packageInfo = remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (_: Exception) {
            null
        }
    }
    val versionName = packageInfo?.versionName ?: "1.0.10"

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(PrimaryDark, Primary)))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HingoliConnectLogoMark(size = 30.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMarathi) "माझे खाते" else "My Account",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = if (isMarathi) "प्रोफाइल, बुकिंग, व्यवसाय आणि सेटिंग्ज" else "Profile, Bookings, Business & Settings",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        },
        containerColor = CanvasLight
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profile Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(Screen.EditProfile.route) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(PrimaryBlue.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(30.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userName?.takeIf { it.isNotBlank() } ?: if (isMarathi) "हिंगोली वापरकर्ता" else "Hingoli User",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = TextPrimary
                            )
                            if (!userPhone.isNullOrBlank()) {
                                Text(userPhone, fontSize = 12.5.sp, color = TextSecondary)
                            }
                            Text(
                                text = if (isMarathi) "प्रोफाइल संपादित करा" else "Edit Profile",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryBlue
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
                    }
                }
            }

            // Language Toggle Card
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LanguageTogglePill(
                        text = "मराठी",
                        selected = isMarathi,
                        onClick = { scope.launch { settingsManager?.setLanguage(AppLanguage.MARATHI) } },
                        modifier = Modifier.weight(1f)
                    )
                    LanguageTogglePill(
                        text = "ENGLISH",
                        selected = !isMarathi,
                        onClick = { scope.launch { settingsManager?.setLanguage(AppLanguage.ENGLISH) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // General vs Admin Mode Toggle Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, if (isAdminMode) PrimaryBlue.copy(alpha = 0.45f) else BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMarathi) "अ‍ॅप मोड (General vs Admin)" else "App Mode (General vs Admin)",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (isAdminMode) {
                                        if (isMarathi) "अ‍ॅडमिन / प्रदाता मोड सुरू (Admin Mode ON)" else "Admin / Provider Dashboard active"
                                    } else {
                                        if (isMarathi) "सामान्य ग्राहक मोड (General User)" else "General Customer App active"
                                    },
                                    fontSize = 11.5.sp,
                                    color = if (isAdminMode) PrimaryBlue else TextSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Switch(
                                checked = isAdminMode,
                                onCheckedChange = { checked ->
                                    scope.launch { settingsManager?.setAdminMode(checked) }
                                }
                            )
                        }

                        if (isAdminMode) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = BorderLight)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isMarathi) "नोंदणीकृत व्यवसाय प्रकार निवडा:" else "Registered Account Type:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = PrimaryDark
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            AdminProviderRole.entries.forEach { role ->
                                val selectedRole = adminRole == role
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clickable {
                                            scope.launch { settingsManager?.setAdminProviderRole(role) }
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selectedRole) PrimaryBlue.copy(alpha = 0.08f) else Color(0xFFF8FAFC),
                                    border = BorderStroke(
                                        width = if (selectedRole) 1.5.dp else 1.dp,
                                        color = if (selectedRole) PrimaryBlue else BorderLight
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isMarathi) role.titleMr else role.titleEn,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                                color = if (selectedRole) PrimaryDark else TextPrimary
                                            )
                                            Text(
                                                text = if (isMarathi) role.subtitleMr else role.subtitleEn,
                                                fontSize = 10.5.sp,
                                                color = TextSecondary
                                            )
                                        }
                                        if (selectedRole) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Hub Shortcuts
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                        AccountRow(
                            icon = Icons.Default.ReceiptLong,
                            title = if (isMarathi) "माझे बुकिंग व ऑर्डर्स" else "My Bookings & Orders",
                            onClick = { onNavigate(Screen.MyBookings.route) }
                        )
                        HorizontalDivider(color = BorderLight)
                        AccountRow(
                            icon = Icons.Default.Bookmark,
                            title = if (isMarathi) "जतन केलेले व्यवसाय" else "Saved Businesses",
                            onClick = { onNavigate(Screen.SavedFavorites.route) }
                        )
                        HorizontalDivider(color = BorderLight)
                        AccountRow(
                            icon = Icons.Default.Chat,
                            title = if (isMarathi) "माझी चॅट्स (Messages)" else "My Chats",
                            onClick = { onNavigate(Screen.ChatList.route) }
                        )
                        HorizontalDivider(color = BorderLight)
                        AccountRow(
                            icon = Icons.Default.BusinessCenter,
                            title = if (isMarathi) "नोकरी व भरती" else "Jobs & Notices",
                            onClick = { onNavigate(Screen.Jobs.route) }
                        )
                        if (isAdminMode) {
                            HorizontalDivider(color = BorderLight)
                            AccountRow(
                                icon = Icons.Default.Dashboard,
                                title = if (isMarathi) "अ‍ॅडमिन / प्रदाता डॅशबोर्ड" else "Admin / Provider Dashboard",
                                onClick = { onNavigate(Screen.PartnerDashboard.route) }
                            )
                            HorizontalDivider(color = BorderLight)
                            AccountRow(
                                icon = Icons.Default.Inventory2,
                                title = if (isMarathi) "माझ्या जाहिराती व्यवस्थापित करा" else "Manage My Listings",
                                onClick = { onNavigate(Screen.MyListings.route) }
                            )
                        }
                    }
                }
            }

            // Admin-only Registration Section (completely hidden in General mode)
            if (isAdminMode) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                            AccountRow(
                                icon = Icons.Default.Build,
                                title = if (isMarathi) "नवीन सेवा जोडा" else "Add New Service",
                                onClick = { onNavigate(Screen.PostListing.createRoute("services")) }
                            )
                            HorizontalDivider(color = BorderLight)
                            AccountRow(
                                icon = Icons.Default.Storefront,
                                title = if (isMarathi) "नवीन व्यवसाय / ट्रॅव्हल्स जोडा" else "Add New Business / Agency",
                                onClick = { onNavigate(Screen.PostListing.createRoute("business")) }
                            )
                            HorizontalDivider(color = BorderLight)
                            AccountRow(
                                icon = Icons.Default.ShoppingBag,
                                title = if (isMarathi) "नवीन शॉप उत्पादन जोडा" else "Add Shop Product",
                                onClick = { onNavigate(Screen.PostProduct.createRoute("selling", "new")) }
                            )
                        }
                    }
                }
            }

            // Help, Rate, Share & Policies
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                        AccountRow(
                            icon = Icons.AutoMirrored.Filled.Help,
                            title = if (isMarathi) "मदत आणि शहर माहिती" else "Help & City Hub",
                            onClick = { onNavigate(Screen.CityHub.route) }
                        )
                        HorizontalDivider(color = BorderLight)
                        AccountRow(
                            icon = Icons.Default.Star,
                            title = if (isMarathi) "आम्हाला रेट करा" else "Rate Us",
                            onClick = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.hingoli.hub")))
                                } catch (_: Exception) {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.hingoli.hub")))
                                }
                            }
                        )
                        HorizontalDivider(color = BorderLight)
                        AccountRow(
                            icon = Icons.Default.Share,
                            title = if (isMarathi) "अ‍ॅप शेअर करा" else "Share App",
                            onClick = {
                                val text = if (isMarathi) {
                                    "Hingoli Connect - Super app!\nसेवा, बाजार, ऑटो व शहर माहिती एकाच ठिकाणी.\n\nhttps://play.google.com/store/apps/details?id=com.hingoli.hub"
                                } else {
                                    "Check out Hingoli Connect - Super app!\n\nhttps://play.google.com/store/apps/details?id=com.hingoli.hub"
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share"))
                            }
                        )
                        HorizontalDivider(color = BorderLight)
                        AccountRow(
                            icon = Icons.Default.PrivacyTip,
                            title = if (isMarathi) "गोपनीयता धोरण" else "Privacy Policy",
                            onClick = {
                                onNavigate(
                                    Screen.WebPage.createRoute(
                                        if (isMarathi) "गोपनीयता धोरण" else "Privacy Policy",
                                        "${BuildConfig.API_BASE_URL}privacy-policy.html"
                                    )
                                )
                            }
                        )
                        HorizontalDivider(color = BorderLight)
                        AccountRow(
                            icon = Icons.Default.Description,
                            title = if (isMarathi) "सेवा अटी" else "Terms of Service",
                            onClick = {
                                onNavigate(
                                    Screen.WebPage.createRoute(
                                        if (isMarathi) "सेवा अटी" else "Terms of Service",
                                        "${BuildConfig.API_BASE_URL}terms-of-service.html"
                                    )
                                )
                            }
                        )
                        HorizontalDivider(color = BorderLight)
                        AccountRow(
                            icon = Icons.Default.Info,
                            title = if (isMarathi) "अ‍ॅप माहिती" else "About App",
                            onClick = {
                                onNavigate(
                                    Screen.WebPage.createRoute(
                                        if (isMarathi) "अ‍ॅप माहिती" else "About App",
                                        "${BuildConfig.API_BASE_URL}about-app.html"
                                    )
                                )
                            }
                        )
                        HorizontalDivider(color = BorderLight)
                        AccountRow(
                            icon = Icons.Default.CurrencyRupee,
                            title = if (isMarathi) "परतावा धोरण" else "Refund Policy",
                            onClick = {
                                onNavigate(
                                    Screen.WebPage.createRoute(
                                        if (isMarathi) "परतावा धोरण" else "Refund Policy",
                                        "${BuildConfig.API_BASE_URL}refund-policy.html"
                                    )
                                )
                            }
                        )
                    }
                }
            }

            // Logout
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, AccentRed.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLogoutClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout", tint = AccentRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMarathi) "लॉगआउट" else "Logout",
                            fontWeight = FontWeight.Bold,
                            color = AccentRed
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Hingoli Connect - Super app • v$versionName", fontSize = 11.5.sp, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun LanguageTogglePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) PrimaryBlue else Color.White)
            .border(1.dp, if (selected) PrimaryBlue else BorderLight, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = if (selected) Color.White else TextPrimary
        )
    }
}

@Composable
private fun AccountRow(
    icon: ImageVector,
    title: String,
    badge: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = title, tint = PrimaryBlue, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            if (badge != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(5.dp), color = AccentGreen) {
                    Text(
                        text = badge,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
    }
}
