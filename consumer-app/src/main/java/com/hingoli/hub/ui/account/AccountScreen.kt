package com.hingoli.hub.ui.account

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.hingoli.hub.BuildConfig
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.components.HingoliConnectLogoMark
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.profile.EditProfileViewModel
import com.hingoli.hub.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun AccountScreen(
    userName: String?,
    userPhone: String?,
    settingsManager: SettingsManager?,
    onNavigate: (String) -> Unit,
    onLogoutClick: () -> Unit,
    profileViewModel: EditProfileViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profileState by profileViewModel.uiState.collectAsState()
    val selectedLanguage by settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) }
    val isMarathi = selectedLanguage == AppLanguage.MARATHI

    var localAvatarUri by remember { mutableStateOf<Uri?>(null) }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            localAvatarUri = uri
            scope.launch {
                val b64 = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                        val maxDim = 512
                        val scale = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height, 1f)
                        val resized = if (scale < 1f) {
                            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
                        } else bmp
                        val out = ByteArrayOutputStream()
                        resized.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    }.getOrNull()
                }
                if (!b64.isNullOrBlank()) {
                    profileViewModel.uploadAvatarOnly(b64)
                    Toast.makeText(
                        context,
                        if (isMarathi) "प्रोफाइल फोटो अपडेट झाला!" else "Profile picture updated!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        if (isMarathi) "फोटो लोड झाला नाही" else "Could not load photo",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val packageInfo = remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (_: Exception) {
            null
        }
    }
    val versionName = packageInfo?.versionName ?: BuildConfig.VERSION_NAME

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
                            text = if (isMarathi) "प्रोफाइल, बुकिंग आणि सेटिंग्ज" else "Profile, Bookings & Settings",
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
                        // Avatar with pencil edit icon directly on the picture
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clickable { avatarPicker.launch("image/*") }
                        ) {
                            val avatarModel: Any? = localAvatarUri ?: profileState.profile?.avatarUrl?.takeIf { it.isNotBlank() }
                            if (avatarModel != null) {
                                AsyncImage(
                                    model = avatarModel,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .align(Alignment.Center)
                                        .clip(CircleShape)
                                        .border(1.5.dp, PrimaryBlue.copy(alpha = 0.25f), CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .align(Alignment.Center)
                                        .clip(CircleShape)
                                        .background(PrimaryBlue.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(32.dp))
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = PrimaryBlue,
                                shadowElevation = 2.dp,
                                border = BorderStroke(1.5.dp, Color.White),
                                modifier = Modifier
                                    .size(22.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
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
                                Text(userPhone, fontSize = 12.sp, color = TextSecondary)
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

            // Fixed 4-Digit Ride Start PIN Card (reused across all Auto/Cab/Tempo rides)
            profileState.profile?.ridePin?.takeIf { it.length == 4 }?.let { fixedPin ->
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF0FDF4),
                        border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMarathi) "तुमचा कायमस्वरूपी राईड PIN" else "Your Fixed Ride PIN",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                    color = Color(0xFF14532D)
                                )
                                Text(
                                    text = if (isMarathi) "सर्व ऑटो / कॅब राईड सुरू करताना ड्रायव्हरला सांगा"
                                    else "Share this PIN with driver on every auto/cab ride",
                                    fontSize = 11.sp,
                                    color = Color(0xFF166534)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                fixedPin.toCharArray().forEach { digit ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.2.dp, StatusSuccess),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = digit.toString(),
                                                color = Color(0xFF14532D),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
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

            // Quick Hub Shortcuts (Customer-only — Partner tools live in Hingoli Connect Partner app)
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
                            icon = Icons.Default.Chat,
                            title = if (isMarathi) "माझी चॅट्स (Messages)" else "My Chats",
                            onClick = { onNavigate(Screen.ChatList.route) }
                        )
                    }
                }
            }

            // Rate, Share & Policies
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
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
                                    "Hingoli Connect - Super app!\nसेवा, बाजार व ऑटो एकाच ठिकाणी.\n\nhttps://play.google.com/store/apps/details?id=com.hingoli.hub"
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
                        HorizontalDivider(color = BorderLight)
                        AccountRow(
                            icon = Icons.Default.DeleteForever,
                            title = if (isMarathi) "खाते हटवा (Delete Account)" else "Delete Account",
                            onClick = {
                                onNavigate(
                                    Screen.WebPage.createRoute(
                                        if (isMarathi) "खाते हटवा" else "Delete Account",
                                        "${BuildConfig.API_BASE_URL}delete-account.html"
                                    )
                                )
                            }
                        )
                        HorizontalDivider(color = BorderLight)
                        val supportCfg = com.hingoli.core.config.HingoliRemoteConfigStore.current.support
                        AccountRow(
                            icon = Icons.Default.Call,
                            title = if (isMarathi) "संपर्क: ${supportCfg.phone}" else "Call: ${supportCfg.phone}",
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${supportCfg.phone}")))
                                }
                            }
                        )
                        HorizontalDivider(color = BorderLight)
                        AccountRow(
                            icon = Icons.Default.Chat,
                            title = "WhatsApp: ${supportCfg.whatsapp}",
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(supportCfg.whatsappUrl())))
                                }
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
                    Text("Hingoli Connect - Super app • v$versionName", fontSize = 11.sp, color = TextSecondary)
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
