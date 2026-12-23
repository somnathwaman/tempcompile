package com.hingoli.delivery.ui.partner

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.saveable.rememberSaveable
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest
import com.google.android.gms.auth.api.identity.Identity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hingoli.delivery.R
import com.hingoli.delivery.data.model.PartnerCategoryDto
import com.hingoli.delivery.data.model.PartnerRegisterRequest
import com.hingoli.delivery.data.model.PartnerRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Unified Hingoli Connect Partner brand mark:
 * Interlocking saffron-orange + cyan-blue Connect rings + verified green Pro dot.
 */
@Composable
fun HingoliPartnerLogoMark(modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val stroke = w * 0.135f
            drawCircle(
                color = Color(0xFFF97316),
                radius = w * 0.25f,
                center = Offset(w * 0.35f, h * 0.56f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawCircle(
                color = Color(0xFF38BDF8),
                radius = w * 0.25f,
                center = Offset(w * 0.63f, h * 0.42f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        // Subtle green Verified Pro partner badge at top-right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(size * 0.34f)
                .clip(CircleShape)
                .background(Color(0xFF22C55E)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.22f)
            )
        }
    }
}

fun roleIcon(role: PartnerRole): ImageVector = when (role) {
    PartnerRole.BIKE_RIDER -> Icons.Default.TwoWheeler
    PartnerRole.AUTO_RIDER -> Icons.Default.ElectricRickshaw
    PartnerRole.CAB_RIDER -> Icons.Default.LocalTaxi
    PartnerRole.TEMPO_DRIVER -> Icons.Default.LocalShipping
    PartnerRole.DELIVERY_BOY -> Icons.Default.DeliveryDining
    PartnerRole.TRAVEL_AGENCY -> Icons.Default.DirectionsBus
    PartnerRole.SERVICE_PROVIDER -> Icons.Default.Build
    PartnerRole.SHOP_SELLER -> Icons.Default.Storefront
    PartnerRole.BUSINESS_DIRECTORY -> Icons.Default.Business
    PartnerRole.REAL_ESTATE -> Icons.Default.HomeWork
    PartnerRole.SELL_OLD -> Icons.Default.Sell
}

fun roleColor(role: PartnerRole): Color = when (role) {
    PartnerRole.BIKE_RIDER -> PartnerBlue
    PartnerRole.AUTO_RIDER -> PartnerGreen
    PartnerRole.CAB_RIDER -> PartnerBlue
    PartnerRole.TEMPO_DRIVER -> PartnerAmber
    PartnerRole.DELIVERY_BOY -> PartnerOrange
    PartnerRole.TRAVEL_AGENCY -> PartnerNavy
    PartnerRole.SERVICE_PROVIDER -> PartnerTeal
    PartnerRole.SHOP_SELLER -> PartnerOrange
    PartnerRole.BUSINESS_DIRECTORY -> PartnerNavy
    PartnerRole.REAL_ESTATE -> Color(0xFF065F46)
    PartnerRole.SELL_OLD -> Color(0xFFD97706)
}

/**
 * Clean default Material-style Top Bar sitting directly beneath a transparent status bar.
 * No heavy gradient or oversized bottom curve — crisp white surface + subtle hairline divider.
 */
@Composable
fun PartnerDynamicTopBar(
    title: String,
    subtitle: String,
    accent: Color,
    isOnline: Boolean = true,
    onRefresh: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    Surface(
        color = Color.White,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.12f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            HingoliPartnerLogoMark(size = 24.dp)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = title,
                                color = PartnerTextPrimary,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isOnline) PartnerGreen else PartnerRed)
                            )
                        }
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                color = PartnerTextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (trailing != null) {
                        CompositionLocalProvider(LocalContentColor provides accent) {
                            trailing()
                        }
                    }
                    if (onRefresh != null) {
                        IconButton(onClick = onRefresh, modifier = Modifier.size(38.dp)) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = PartnerTextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            if (bottomContent != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                ) {
                    bottomContent()
                }
            }
            HorizontalDivider(thickness = 1.dp, color = PartnerBorder)
        }
    }
}

/**
 * Press-and-hold (5s) wrapper around HingoliPartnerLogoMark for Play Store reviewer demo login (selected role).
 */
@Composable
fun PartnerReviewerHoldLogo(
    size: Dp = 44.dp,
    enabled: Boolean = true,
    onReviewerLogin: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var holding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size + 16.dp)
            .pointerInput(enabled) {
                detectTapGestures(
                    onPress = {
                        if (!enabled) return@detectTapGestures
                        holding = true
                        progress = 0f
                        val job = scope.launch {
                            val totalMs = 5_000L
                            val stepMs = 100L
                            var elapsed = 0L
                            while (elapsed < totalMs) {
                                delay(stepMs)
                                elapsed += stepMs
                                progress = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                            }
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            holding = false
                            progress = 0f
                            onReviewerLogin()
                        }
                        tryAwaitRelease()
                        job.cancel()
                        holding = false
                        progress = 0f
                    }
                )
            }
    ) {
        if (holding && progress >= 0.12f) {
            CircularProgressIndicator(
                progress = { progress },
                color = PartnerBlue,
                trackColor = Color(0xFFE0F2FE),
                strokeWidth = 3.dp,
                modifier = Modifier.size(size + 14.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PartnerBlue.copy(alpha = 0.10f),
            modifier = Modifier.size(size + 6.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                HingoliPartnerLogoMark(size = size)
            }
        }
    }
}

private data class JoinRoleCardSpec(
    val role: PartnerRole,
    val titleEn: String,
    val titleMr: String,
    val subtitleEn: String,
    val subtitleMr: String,
    val drawableRes: Int? = null,
    val fallbackIcon: ImageVector? = null,
    val accent: Color,
    val bgTint: Color
)

/**
 * FIRST SCREEN of Hingoli Connect Partner:
 * Punchy "Join As" role cards (Auto Driver, Cab Driver, Business, Service, Shop, Delivery Partner)
 * with Register & Login buttons + 5-second logo/card-icon hold reviewer auto-login (verified demo per role).
 */
@Composable
fun PartnerJoinAsLandingScreen(
    state: PartnerUiState,
    onSelectRole: (PartnerRole) -> Unit,
    onRegisterClick: () -> Unit,
    onLoginClick: () -> Unit,
    onReviewerLogin: (String?) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val isMr = state.isMarathi
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var holdingRole by remember { mutableStateOf<PartnerRole?>(null) }
    var holdingRoleProgress by remember { mutableFloatStateOf(0f) }
    val cards = remember {
        listOf(
            JoinRoleCardSpec(
                role = PartnerRole.BIKE_RIDER,
                titleEn = "Bike Driver",
                titleMr = "बाईक चालक",
                subtitleEn = "Fast city bike rides",
                subtitleMr = "शहरातील बाईक राईड्स",
                drawableRes = R.drawable.ic_hc_bike,
                accent = PartnerBlue,
                bgTint = Color(0xFFEFF6FF)
            ),
            JoinRoleCardSpec(
                role = PartnerRole.AUTO_RIDER,
                titleEn = "Auto Driver",
                titleMr = "ऑटो चालक",
                subtitleEn = "Accept city rides",
                subtitleMr = "शहरातील राईड्स स्वीकारा",
                drawableRes = R.drawable.ic_hc_auto,
                accent = PartnerGreen,
                bgTint = Color(0xFFECFDF5)
            ),
            JoinRoleCardSpec(
                role = PartnerRole.CAB_RIDER,
                titleEn = "Cab Driver",
                titleMr = "कॅब चालक",
                subtitleEn = "Local & tour trips",
                subtitleMr = "लोकल व टूर राईड्स",
                drawableRes = R.drawable.ic_hc_cab,
                accent = PartnerBlue,
                bgTint = Color(0xFFEFF6FF)
            ),
            JoinRoleCardSpec(
                role = PartnerRole.BUSINESS_DIRECTORY,
                titleEn = "Business",
                titleMr = "व्यवसाय",
                subtitleEn = "Leads & job posts",
                subtitleMr = "ग्राहक चौकशी व नोकऱ्या",
                drawableRes = R.drawable.ic_partner_shop,
                accent = PartnerIndigo,
                bgTint = Color(0xFFEEF2FF)
            ),
            JoinRoleCardSpec(
                role = PartnerRole.SERVICE_PROVIDER,
                titleEn = "Service",
                titleMr = "सेवा तज्ञ",
                subtitleEn = "Plumber, AC, Electrician",
                subtitleMr = "प्लंबर, AC, इलेक्ट्रिशियन",
                drawableRes = R.drawable.ic_partner_electrician,
                accent = PartnerTeal,
                bgTint = Color(0xFFF0FDFA)
            ),
            JoinRoleCardSpec(
                role = PartnerRole.SHOP_SELLER,
                titleEn = "Shop",
                titleMr = "दुकान / बाजार",
                subtitleEn = "Sell products online",
                subtitleMr = "उत्पादने व ऑर्डर्स",
                drawableRes = R.drawable.ic_color_bag,
                accent = PartnerOrange,
                bgTint = Color(0xFFFFF7ED)
            ),
            JoinRoleCardSpec(
                role = PartnerRole.DELIVERY_BOY,
                titleEn = "Delivery",
                titleMr = "डिलिव्हरी पार्टनर",
                subtitleEn = "Deliver bazaar orders",
                subtitleMr = "बाजार ऑर्डर्स पोहोचवा",
                drawableRes = R.drawable.ic_partner_delivery_boy,
                accent = Color(0xFFD97706),
                bgTint = Color(0xFFFFFBEB)
            ),
            JoinRoleCardSpec(
                role = PartnerRole.TEMPO_DRIVER,
                titleEn = "Tempo Driver",
                titleMr = "टेम्पो चालक",
                subtitleEn = "Shifting & cargo rides",
                subtitleMr = "शिफ्टिंग व टेम्पो राईड",
                fallbackIcon = Icons.Default.LocalShipping,
                accent = Color(0xFF7C3AED),
                bgTint = Color(0xFFF5F3FF)
            ),
            JoinRoleCardSpec(
                role = PartnerRole.TRAVEL_AGENCY,
                titleEn = "Travel Agency",
                titleMr = "ट्रॅव्हल्स एजन्सी",
                subtitleEn = "Fleet, rates & tours",
                subtitleMr = "गाड्या, दर व टूर बुकिंग",
                fallbackIcon = Icons.Default.Commute,
                accent = Color(0xFF0284C7),
                bgTint = Color(0xFFF0F9FF)
            ),
            JoinRoleCardSpec(
                role = PartnerRole.REAL_ESTATE,
                titleEn = "Real Estate",
                titleMr = "रिअल इस्टेट",
                subtitleEn = "Plots, homes, farms & shops",
                subtitleMr = "प्लॉट, घर, शेत व दुकान",
                fallbackIcon = Icons.Default.HomeWork,
                accent = Color(0xFF065F46),
                bgTint = Color(0xFFECFDF5)
            ),
            JoinRoleCardSpec(
                role = PartnerRole.SELL_OLD,
                titleEn = "Sell Old",
                titleMr = "जुन्या वस्तू विका",
                subtitleEn = "Post multiple used items",
                subtitleMr = "अनेक जुन्या वस्तू विका",
                fallbackIcon = Icons.Default.Sell,
                accent = Color(0xFFD97706),
                bgTint = Color(0xFFFFFBEB)
            )
        )
    }

    val selectedSpec = cards.firstOrNull { it.role == state.joinRole } ?: cards.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        // Clean default white top bar beneath transparent status bar
        Surface(color = Color.White, shadowElevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PartnerReviewerHoldLogo(
                            size = 32.dp,
                            enabled = !state.isLoading,
                            onReviewerLogin = { onReviewerLogin(null) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "हिंगोली कनेक्ट पार्टनर",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PartnerTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "कमाई सुरू करा — तुमची भूमिका निवडा",
                                fontSize = 11.sp,
                                color = PartnerTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = PartnerBorder)
            }
        }

        // Compact Join As Heading + 2x3 Punchy Icon Cards (fits on one screen without scrolling)
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(horizontal = 2.dp)) {
                    Text(
                        text = if (isMr) "जॉईन करा" else "Join",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PartnerTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isMr) "खालीलपैकी एक कार्ड निवडा आणि नोंदणी करा" else "Pick your partner category below to get started",
                        fontSize = 11.5.sp,
                        color = PartnerTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cards.chunked(3).forEach { rowCards ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowCards.forEach { card ->
                                val selected = state.joinRole == card.role
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) card.bgTint else Color.White,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) card.accent else PartnerBorder
                                    ),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectRole(card.role) }
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp)) {
                                        if (selected) {
                                            Surface(
                                                shape = CircleShape,
                                                color = card.accent,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(18.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            val isHoldingThis = holdingRole == card.role
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(60.dp)
                                                    .pointerInput(card.role, state.isLoading, state.isLoggedIn) {
                                                        detectTapGestures(
                                                            onTap = { onSelectRole(card.role) },
                                                            onPress = {
                                                                if (state.isLoading || state.isLoggedIn) return@detectTapGestures
                                                                holdingRole = card.role
                                                                holdingRoleProgress = 0f
                                                                val job = scope.launch {
                                                                    val totalMs = 5_000L
                                                                    val stepMs = 100L
                                                                    var elapsed = 0L
                                                                    while (elapsed < totalMs) {
                                                                        delay(stepMs)
                                                                        elapsed += stepMs
                                                                        holdingRoleProgress = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                                                                    }
                                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    holdingRole = null
                                                                    holdingRoleProgress = 0f
                                                                    onReviewerLogin(card.role.code)
                                                                }
                                                                tryAwaitRelease()
                                                                job.cancel()
                                                                if (holdingRole == card.role) {
                                                                    holdingRole = null
                                                                    holdingRoleProgress = 0f
                                                                }
                                                            }
                                                        )
                                                    }
                                            ) {
                                                if (isHoldingThis && holdingRoleProgress >= 0.10f) {
                                                    CircularProgressIndicator(
                                                        progress = { holdingRoleProgress },
                                                        color = card.accent,
                                                        trackColor = card.accent.copy(alpha = 0.2f),
                                                        strokeWidth = 3.dp,
                                                        modifier = Modifier.size(60.dp)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = card.bgTint,
                                                    modifier = Modifier.size(54.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        if (card.drawableRes != null) {
                                                            val remoteAssets = com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState().value.assets
                                                            val remoteIconUrl = when (card.drawableRes) {
                                                                R.drawable.ic_hc_bike -> remoteAssets.bikeIconUrl
                                                                R.drawable.ic_hc_auto -> remoteAssets.autoIconUrl
                                                                R.drawable.ic_hc_cab -> remoteAssets.cabIconUrl
                                                                R.drawable.ic_hc_parcel -> remoteAssets.parcelIconUrl
                                                                R.drawable.ic_partner_delivery_boy -> remoteAssets.partnerDeliveryIconUrl
                                                                R.drawable.ic_partner_electrician -> remoteAssets.partnerServiceIconUrl
                                                                R.drawable.ic_partner_shop -> remoteAssets.partnerShopIconUrl
                                                                else -> null
                                                            }
                                                            val fallbackPainter = painterResource(id = card.drawableRes)
                                                            if (!remoteIconUrl.isNullOrBlank()) {
                                                                coil.compose.AsyncImage(
                                                                    model = remoteIconUrl,
                                                                    placeholder = fallbackPainter,
                                                                    error = fallbackPainter,
                                                                    fallback = fallbackPainter,
                                                                    contentDescription = card.titleEn,
                                                                    contentScale = ContentScale.Fit,
                                                                    modifier = Modifier.size(46.dp)
                                                                )
                                                            } else {
                                                                Image(
                                                                    painter = fallbackPainter,
                                                                    contentDescription = card.titleEn,
                                                                    contentScale = ContentScale.Fit,
                                                                    modifier = Modifier.size(46.dp)
                                                                )
                                                            }
                                                        } else if (card.fallbackIcon != null) {
                                                            Icon(
                                                                imageVector = card.fallbackIcon,
                                                                contentDescription = card.titleEn,
                                                                tint = card.accent,
                                                                modifier = Modifier.size(36.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Text(
                                                text = if (isMr) card.titleMr else card.titleEn,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (selected) card.accent else PartnerTextPrimary,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                lineHeight = 14.sp,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            repeat((3 - rowCards.size).coerceAtLeast(0)) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Server-driven promotional ad banners (100% controlled via app_config.partner_auth_banners_json)
            item {
                val authBanners = com.hingoli.core.config.HingoliRemoteConfigStore.state.collectAsState().value.partnerAuthBanners
                    .filter { it.imageUrl.isNotBlank() }
                if (authBanners.isNotEmpty()) {
                    val bannerCtx = LocalContext.current
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(authBanners, key = { "${it.id}_${it.imageUrl}" }) { banner ->
                            val bannerTitle = if (isMr) banner.titleMr.ifBlank { banner.titleEn } else banner.titleEn.ifBlank { banner.titleMr }
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, PartnerBorder),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier
                                    .width(if (authBanners.size == 1) 330.dp else 285.dp)
                                    .height(132.dp)
                                    .clickable(enabled = banner.linkUrl.isNotBlank()) {
                                        runCatching {
                                            bannerCtx.startActivity(
                                                android.content.Intent(
                                                    android.content.Intent.ACTION_VIEW,
                                                    android.net.Uri.parse(banner.linkUrl)
                                                )
                                            )
                                        }
                                    }
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    coil.compose.AsyncImage(
                                        model = banner.imageUrl,
                                        contentDescription = bannerTitle,
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (bannerTitle.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color(0xCC0F172A))
                                                    )
                                                )
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = bannerTitle,
                                                color = Color.White,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.isLoading) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = PartnerBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isMr) "लॉगिन होत आहे..." else "Signing in...", fontSize = 12.5.sp, color = PartnerTextSecondary)
                    }
                }
            }
            state.error?.let { err ->
                item {
                    Text(err, color = PartnerRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Bottom Floating Register + Login Actions (pinned above native nav bar while banners scroll behind)
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            shadowElevation = 8.dp,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.navigationBars.union(
                            WindowInsets.tappableElement.only(WindowInsetsSides.Bottom)
                        )
                    )
            ) {
                HorizontalDivider(thickness = 1.dp, color = PartnerBorder)
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRegisterClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = selectedSpec.accent),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text(
                            text = if (isMr) "${selectedSpec.titleMr} म्हणून नोंदणी करा" else "Register as ${selectedSpec.titleEn}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                    }
                    OutlinedButton(
                        onClick = onLoginClick,
                        border = BorderStroke(1.3.dp, PartnerBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Text(
                            text = if (isMr) "आधीच नोंदणी झाली आहे? लॉगिन करा" else "Already Registered? Login",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = PartnerBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private suspend fun uriToCompressedBase64(context: Context, uri: Uri): Pair<Bitmap, String>? =
    withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
            val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return@withContext null
            val maxDim = 720
            val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(decoded, (decoded.width * ratio).toInt(), (decoded.height * ratio).toInt(), true)
            } else decoded
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 76, baos)
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            scaled to b64
        }.getOrNull()
    }

/**
 * Reusable live category / subcategory dropdown picker backed by GET /api/v1/categories.
 */
@Composable
fun PartnerCategoryPickerField(
    label: String,
    placeholder: String,
    items: List<PartnerCategoryDto>,
    selected: PartnerCategoryDto?,
    isMr: Boolean,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    accent: Color = PartnerTeal,
    onSelect: (PartnerCategoryDto) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selected?.displayName(isMr) ?: "",
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            placeholder = { Text(if (isLoading) (if (isMr) "लोड होत आहे..." else "Loading...") else placeholder) },
            leadingIcon = { Icon(Icons.Default.Category, contentDescription = null, tint = if (selected != null) accent else PartnerTextSecondary) },
            trailingIcon = {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accent)
                } else {
                    Icon(
                        if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                        contentDescription = null
                    )
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(enabled = enabled && !isLoading && items.isNotEmpty()) { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 300.dp)
        ) {
            items.forEach { cat ->
                val enSuffix = if (isMr && !cat.nameMr.isNullOrBlank() && cat.name != cat.nameMr) " (${cat.name})" else ""
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "${cat.displayName(isMr)}$enSuffix",
                            fontSize = 13.5.sp,
                            fontWeight = if (selected?.categoryId == cat.categoryId) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected?.categoryId == cat.categoryId) accent else PartnerTextPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(cat)
                    }
                )
            }
        }
    }
}

private suspend fun bitmapToCompressedBase64(bmp: Bitmap): Pair<Bitmap, String> =
    withContext(Dispatchers.IO) {
        val maxDim = 720
        val ratio = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height, 1f)
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * ratio).toInt(), (bmp.height * ratio).toInt(), true)
        } else bmp
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, baos)
        scaled to Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

/**
 * Punchy rounded photo capture/upload slot with BOTH Camera and Gallery buttons.
 */
@Composable
private fun KycPhotoSlotCard(
    title: String,
    subtitle: String,
    bitmap: Bitmap?,
    icon: ImageVector,
    accent: Color,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (bitmap != null) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
        border = BorderStroke(
            width = if (bitmap != null) 1.5.dp else 1.dp,
            color = if (bitmap != null) PartnerGreen else PartnerBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.size(62.dp)) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                    )
                    Surface(
                        shape = CircleShape,
                        color = PartnerGreen,
                        modifier = Modifier.align(Alignment.TopEnd).size(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = PartnerTextPrimary)
                Text(subtitle, fontSize = 10.5.sp, color = PartnerTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCameraClick,
                        border = BorderStroke(1.dp, if (bitmap != null) PartnerGreen else accent),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp).weight(1f)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (bitmap != null) PartnerGreen else accent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "कॅमेरा",
                            color = if (bitmap != null) PartnerGreen else accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onGalleryClick,
                        border = BorderStroke(1.dp, if (bitmap != null) PartnerGreen else accent),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp).weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (bitmap != null) PartnerGreen else accent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "गॅलरी",
                            color = if (bitmap != null) PartnerGreen else accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Role-tailored Partner Onboarding & KYC Registration Form.
 */
@Composable
fun PartnerRegisterKycScreen(
    state: PartnerUiState,
    onBack: () -> Unit,
    onLoadCategories: suspend (String, Int?) -> List<PartnerCategoryDto> = { _, _ -> emptyList() },
    onSubmit: (PartnerRegisterRequest) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isMr = state.isMarathi
    val role = state.joinRole
    val accent = roleColor(role)
    val isTier1 = role == PartnerRole.REAL_ESTATE || role == PartnerRole.SELL_OLD
    val isTier3 = role.isRider || role.isDeliveryBoy
    val isTier2 = !isTier1 && !isTier3
    val needsVehicle = isTier3
    val needsBusinessName = isTier2

    var name by rememberSaveable(role.code) { mutableStateOf("") }
    var phone by rememberSaveable(role.code) { mutableStateOf("") }
    var isSimLocked by rememberSaveable(role.code) { mutableStateOf(false) }
    var autoLaunchedSimHint by rememberSaveable(role.code) { mutableStateOf(false) }
    var simHintError by rememberSaveable(role.code) { mutableStateOf<String?>(null) }
    var address by rememberSaveable(role.code) { mutableStateOf("") }
    var businessName by rememberSaveable(role.code) { mutableStateOf("") }
    var vehicleType by rememberSaveable(role.code) {
        mutableStateOf(
            when (role) {
                PartnerRole.BIKE_RIDER -> "Bike / Two-Wheeler"
                PartnerRole.AUTO_RIDER -> "Auto Rickshaw"
                PartnerRole.CAB_RIDER -> "Cab / Sedan"
                PartnerRole.TEMPO_DRIVER -> "Cargo Tempo"
                PartnerRole.DELIVERY_BOY -> "Bike / Scooter"
                else -> ""
            }
        )
    }
    var vehicleNumber by rememberSaveable(role.code) { mutableStateOf("") }
    var identityType by rememberSaveable(role.code) { mutableStateOf(if (isTier3) "driving_license" else "none") }
    // Sensitive values stay ONLY in rememberSaveable (OS instance state across camera/process kill), NEVER on plaintext disk!
    var identityNumber by rememberSaveable(role.code) { mutableStateOf("") }
    var password by rememberSaveable(role.code) { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var photoBitmap by remember(role.code) { mutableStateOf<Bitmap?>(null) }
    var photoBase64 by remember(role.code) { mutableStateOf("") }
    var selfieBitmap by remember(role.code) { mutableStateOf<Bitmap?>(null) }
    var selfieBase64 by remember(role.code) { mutableStateOf("") }
    var vehicleBitmap by remember(role.code) { mutableStateOf<Bitmap?>(null) }
    var vehicleBase64 by remember(role.code) { mutableStateOf("") }
    var pendingCameraSlot by rememberSaveable(role.code) { mutableStateOf("selfie") }
    var savedCatId by rememberSaveable(role.code) { mutableStateOf(0) }
    var savedSubCatId by rememberSaveable(role.code) { mutableStateOf(0) }
    var draftHydrated by remember(role.code) { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val draftKey = "kyc_${role.code}"

    val needsCategoryPicker = role == PartnerRole.SERVICE_PROVIDER || role == PartnerRole.BUSINESS_DIRECTORY
    val categoryListingType = if (role == PartnerRole.SERVICE_PROVIDER) "services" else "business"
    var parentCategories by remember(role) { mutableStateOf<List<PartnerCategoryDto>>(emptyList()) }
    var subCategories by remember(role) { mutableStateOf<List<PartnerCategoryDto>>(emptyList()) }
    var selectedCategory by remember(role) { mutableStateOf<PartnerCategoryDto?>(null) }
    var selectedSubcategory by remember(role) { mutableStateOf<PartnerCategoryDto?>(null) }
    var loadingCategories by remember(role) { mutableStateOf(false) }
    var loadingSubcategories by remember(role) { mutableStateOf(false) }

    // Restore saved KYC draft fields + all 3 compressed photos after Android process kill / camera switch
    LaunchedEffect(draftKey) {
        if (!draftHydrated) {
            val fs = com.hingoli.core.state.FormDraftStore
            if (name.isBlank()) name = fs.loadField(context, draftKey, "name")
            if (phone.isBlank()) {
                val p = fs.loadField(context, draftKey, "phone")
                if (p.length == 10) {
                    phone = p
                    isSimLocked = fs.loadBoolean(context, draftKey, "sim_locked", false)
                }
            }
            if (address.isBlank()) address = fs.loadField(context, draftKey, "address")
            if (businessName.isBlank()) businessName = fs.loadField(context, draftKey, "business_name")
            val vt = fs.loadField(context, draftKey, "vehicle_type")
            if (vt.isNotBlank()) vehicleType = vt
            if (vehicleNumber.isBlank()) vehicleNumber = fs.loadField(context, draftKey, "vehicle_number")
            val itype = fs.loadField(context, draftKey, "identity_type")
            if (itype.isNotBlank()) identityType = itype
            if (savedCatId == 0) savedCatId = fs.loadField(context, draftKey, "cat_id").toIntOrNull() ?: 0
            if (savedSubCatId == 0) savedSubCatId = fs.loadField(context, draftKey, "sub_id").toIntOrNull() ?: 0

            if (selfieBitmap == null) {
                fs.loadBitmapAndBase64(context, draftKey, "selfie")?.let {
                    selfieBitmap = it.first; selfieBase64 = it.second
                }
            }
            if (photoBitmap == null) {
                fs.loadBitmapAndBase64(context, draftKey, "id")?.let {
                    photoBitmap = it.first; photoBase64 = it.second
                }
            }
            if (vehicleBitmap == null) {
                fs.loadBitmapAndBase64(context, draftKey, "vehicle")?.let {
                    vehicleBitmap = it.first; vehicleBase64 = it.second
                }
            }
            draftHydrated = true
        }
    }

    // Continuously persist non-sensitive KYC fields as user types/selects
    LaunchedEffect(
        draftHydrated, name, phone, isSimLocked, address, businessName,
        vehicleType, vehicleNumber, identityType, selectedCategory?.categoryId, selectedSubcategory?.categoryId
    ) {
        if (!draftHydrated) return@LaunchedEffect
        val fs = com.hingoli.core.state.FormDraftStore
        fs.saveFields(
            context,
            draftKey,
            mapOf(
                "name" to name,
                "phone" to phone,
                "address" to address,
                "business_name" to businessName,
                "vehicle_type" to vehicleType,
                "vehicle_number" to vehicleNumber,
                "identity_type" to identityType,
                "cat_id" to (selectedCategory?.categoryId?.toString() ?: savedCatId.takeIf { it > 0 }?.toString().orEmpty()),
                "sub_id" to (selectedSubcategory?.categoryId?.toString() ?: savedSubCatId.takeIf { it > 0 }?.toString().orEmpty())
            )
        )
        fs.saveBoolean(context, draftKey, "sim_locked", isSimLocked)
    }

    LaunchedEffect(needsCategoryPicker, categoryListingType) {
        if (!needsCategoryPicker) return@LaunchedEffect
        loadingCategories = true
        parentCategories = onLoadCategories(categoryListingType, null)
        loadingCategories = false
    }

    // Auto-reselect saved parent category once list finishes loading
    LaunchedEffect(parentCategories, savedCatId, draftHydrated) {
        if (draftHydrated && selectedCategory == null && savedCatId > 0 && parentCategories.isNotEmpty()) {
            selectedCategory = parentCategories.firstOrNull { it.categoryId == savedCatId }
        }
    }

    LaunchedEffect(selectedCategory?.categoryId, categoryListingType) {
        val parent = selectedCategory
        if (parent == null || !needsCategoryPicker) {
            selectedSubcategory = null
            subCategories = emptyList()
            return@LaunchedEffect
        }
        if (parent.categoryId != savedCatId) {
            selectedSubcategory = null
            savedCatId = parent.categoryId
            savedSubCatId = 0
        }
        loadingSubcategories = true
        val loaded = onLoadCategories(categoryListingType, parent.categoryId)
        subCategories = loaded
        if (savedSubCatId > 0 && selectedSubcategory == null) {
            selectedSubcategory = loaded.firstOrNull { it.categoryId == savedSubCatId }
        }
        loadingSubcategories = false
    }

    val docTypes = remember(role) {
        if (isTier3) {
            listOf("driving_license" to "Driving License", "aadhaar" to "आधार कार्ड", "pan" to "PAN कार्ड")
        } else {
            emptyList()
        }
    }

    val selfieGalleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = uriToCompressedBase64(context, uri)
                if (res != null) {
                    selfieBitmap = res.first
                    selfieBase64 = res.second
                    com.hingoli.core.state.FormDraftStore.saveBitmap(context, draftKey, "selfie", res.first)
                    localError = null
                } else {
                    localError = "फोटो वाचताना अडचण आली."
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = uriToCompressedBase64(context, uri)
                if (res != null) {
                    photoBitmap = res.first
                    photoBase64 = res.second
                    com.hingoli.core.state.FormDraftStore.saveBitmap(context, draftKey, "id", res.first)
                    localError = null
                } else {
                    localError = "फोटो वाचताना अडचण आली."
                }
            }
        }
    }

    val vehiclePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = uriToCompressedBase64(context, uri)
                if (res != null) {
                    vehicleBitmap = res.first
                    vehicleBase64 = res.second
                    com.hingoli.core.state.FormDraftStore.saveBitmap(context, draftKey, "vehicle", res.first)
                    localError = null
                } else {
                    localError = "वाहन फोटो वाचताना अडचण आली."
                }
            }
        }
    }

    val cameraCaptureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            scope.launch {
                val res = bitmapToCompressedBase64(bmp)
                when (pendingCameraSlot) {
                    "id" -> {
                        photoBitmap = res.first
                        photoBase64 = res.second
                        com.hingoli.core.state.FormDraftStore.saveBitmap(context, draftKey, "id", res.first)
                    }
                    "vehicle" -> {
                        vehicleBitmap = res.first
                        vehicleBase64 = res.second
                        com.hingoli.core.state.FormDraftStore.saveBitmap(context, draftKey, "vehicle", res.first)
                    }
                    else -> {
                        selfieBitmap = res.first
                        selfieBase64 = res.second
                        com.hingoli.core.state.FormDraftStore.saveBitmap(context, draftKey, "selfie", res.first)
                    }
                }
                localError = null
            }
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) cameraCaptureLauncher.launch(null)
        else localError = "फोटो घेण्यासाठी Camera परवानगी आवश्यक आहे."
    }

    val launchCameraFor: (String) -> Unit = { slot ->
        pendingCameraSlot = slot
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) cameraCaptureLauncher.launch(null)
        else cameraPermLauncher.launch(android.Manifest.permission.CAMERA)
    }

    val simHintLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            runCatching {
                val rawPhone = Identity.getSignInClient(context).getPhoneNumberFromIntent(result.data)
                val digits = rawPhone.filter { it.isDigit() }.takeLast(10)
                if (digits.length == 10) {
                    phone = digits
                    isSimLocked = true
                    simHintError = null
                    localError = null
                } else {
                    simHintError = "वैध सिम नंबर सापडला नाही. कृपया पुन्हा टॅप करा."
                }
            }.onFailure {
                simHintError = "सिम नंबर निवडताना अडचण आली. कृपया पुन्हा टॅप करा."
            }
        } else if (!isSimLocked) {
            simHintError = "नोंदणीसाठी कृपया तुमचा सिम नंबर निवडा."
        }
    }

    val launchPartnerSimHint: () -> Unit = {
        if (!isSimLocked) {
            val activity = context.findPartnerActivity()
            if (activity == null) {
                simHintError = "सिम निवडक उपलब्ध नाही."
            } else {
                val req = GetPhoneNumberHintIntentRequest.builder().build()
                Identity.getSignInClient(activity)
                    .getPhoneNumberHintIntent(req)
                    .addOnSuccessListener { pi ->
                        runCatching {
                            simHintLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                        }.onFailure {
                            simHintError = "सिम निवडक सुरू होऊ शकला नाही. कृपया पुन्हा टॅप करा."
                        }
                    }
                    .addOnFailureListener {
                        simHintError = "या डिव्हाइसवर सिम नंबर उपलब्ध नाही. सिम तपासा व पुन्हा टॅप करा."
                    }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!autoLaunchedSimHint && !isSimLocked && phone.length != 10) {
            autoLaunchedSimHint = true
            delay(250)
            launchPartnerSimHint()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .navigationBarsPadding()
            .imePadding()
    ) {
        Surface(color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PartnerTextPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isTier1 -> "${role.titleMr} झटपट नोंदणी"
                                isTier2 -> "${role.titleMr} नोंदणी"
                                else -> "${role.titleMr} नोंदणी व KYC"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = PartnerTextPrimary
                        )
                        Text(
                            text = when {
                                isTier1 -> "आधार/PAN नको • 20 सेकंदात लगेच सुरू करा!"
                                isTier2 -> "आधार/PAN नको • फक्त दुकानाचा 1 फोटो जोडा"
                                else -> "फक्त ड्रायव्हिंग लायसन्स व वाहन माहिती पुरेशी आहे"
                            },
                            fontSize = 11.sp,
                            color = PartnerTextSecondary
                        )
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = PartnerBorder)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, PartnerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (isMr) "मूलभूत माहिती" else "Basic Details", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = accent)
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; localError = null },
                            label = { Text(if (isMr) "पूर्ण नाव *" else "Full Name *") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        // Strictly read-only SIM selector field — NO manual typing allowed!
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(if (isMr) "सिम मोबाईल नंबर *" else "SIM Mobile Number *") },
                                placeholder = { Text(if (isMr) "सिम निवडण्यासाठी टॅप करा" else "Tap to select SIM number") },
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = if (isSimLocked) Icons.Default.CheckCircle else Icons.Default.SimCard,
                                        contentDescription = null,
                                        tint = if (isSimLocked) PartnerGreen else accent
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = if (isSimLocked) PartnerGreen else accent,
                                    unfocusedBorderColor = if (isSimLocked) PartnerGreen else PartnerBorder,
                                    focusedContainerColor = if (isSimLocked) Color(0xFFECFDF5) else Color.Transparent,
                                    unfocusedContainerColor = if (isSimLocked) Color(0xFFECFDF5) else Color.Transparent
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable(enabled = !isSimLocked) { launchPartnerSimHint() }
                            )
                        }
                        if (isSimLocked) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PartnerGreen, modifier = Modifier.size(15.dp))
                                Text(
                                    text = if (isMr) "सिम नंबर निवडले • SIM Verified (बदलता येणार नाही)" else "SIM Verified (locked)",
                                    color = Color(0xFF065F46),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else if (!simHintError.isNullOrBlank()) {
                            Text(simHintError.orEmpty(), color = PartnerRed, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text(if (isMr) "पत्ता / हिंगोली परिसर *" else "Address / Hingoli Area *") },
                            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text(if (isMr) "4-अंकी लॉगिन PIN तयार करा *" else "Create 4-Digit Login PIN *") },
                            supportingText = {
                                Text(
                                    if (isMr) "लॉगिन करताना लक्षात ठेवण्यास सोपा 4 अंकी PIN (उदा. 4821)"
                                    else "Easy 4-digit numeric PIN for future logins",
                                    fontSize = 11.sp
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showPass = !showPass }) {
                                    Icon(if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null)
                                }
                            },
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (needsVehicle || needsBusinessName || needsCategoryPicker) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, PartnerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (needsVehicle) {
                                if (isMr) "वाहन माहिती" else "Vehicle Details"
                            } else {
                                if (isMr) "व्यवसाय / दुकान माहिती" else "Business / Shop Details"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = accent
                        )
                        if (needsVehicle) {
                            OutlinedTextField(
                                value = vehicleNumber,
                                onValueChange = { vehicleNumber = it.uppercase(); localError = null },
                                label = { Text(if (role.isRider) (if (isMr) "वाहन नंबर (उदा. MH-38-AB-1234) *" else "Vehicle Number (e.g. MH-38-AB-1234) *") else (if (isMr) "बाईक नंबर (उदा. MH-38-AB-1234)" else "Bike Number (e.g. MH-38-AB-1234)")) },
                                leadingIcon = { Icon(Icons.Default.DirectionsCar, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = vehicleType,
                                onValueChange = { vehicleType = it },
                                label = { Text(if (isMr) "वाहन मॉडेल / प्रकार" else "Vehicle Type / Model") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (needsBusinessName) {
                            OutlinedTextField(
                                value = businessName,
                                onValueChange = { businessName = it; localError = null },
                                label = { Text(if (isMr) "दुकान / व्यवसायाचे नाव *" else "Business / Shop Name *") },
                                leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (needsCategoryPicker) {
                            PartnerCategoryPickerField(
                                label = if (role == PartnerRole.SERVICE_PROVIDER) {
                                    if (isMr) "सेवा श्रेणी (Service Category) *" else "Service Category *"
                                } else {
                                    if (isMr) "व्यवसाय श्रेणी (Business Category) *" else "Business Category *"
                                },
                                placeholder = if (isMr) "मुख्य श्रेणी निवडा" else "Select main category",
                                items = parentCategories,
                                selected = selectedCategory,
                                isMr = isMr,
                                isLoading = loadingCategories,
                                accent = accent,
                                onSelect = {
                                    selectedCategory = it
                                    localError = null
                                }
                            )
                            if (selectedCategory != null) {
                                PartnerCategoryPickerField(
                                    label = if (isMr) "उप-श्रेणी (Sub-category) *" else "Sub-category *",
                                    placeholder = if (subCategories.isEmpty() && !loadingSubcategories) {
                                        if (isMr) "उप-श्रेणी उपलब्ध नाही" else "No sub-categories"
                                    } else {
                                        if (isMr) "उप-श्रेणी निवडा" else "Select sub-category"
                                    },
                                    items = subCategories,
                                    selected = selectedSubcategory,
                                    isMr = isMr,
                                    isLoading = loadingSubcategories,
                                    enabled = subCategories.isNotEmpty() || loadingSubcategories,
                                    accent = accent,
                                    onSelect = {
                                        selectedSubcategory = it
                                        localError = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
            }

            // Tier 1: Zero-document reassurance banner (NO Aadhaar/PAN/selfie/ID photo!)
            if (isTier1) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, PartnerGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = PartnerGreen, modifier = Modifier.size(22.dp))
                            Text(
                                text = "आधार कार्ड, PAN किंवा कोणतेही कागदपत्र आवश्यक नाही! तुमचे खाते लगेच सुरू होईल. प्रत्येक नवीन पोस्ट अ‍ॅडमिन मंजुरीनंतर दिसेल. (ऐच्छिक पडताळणीसाठी खाते टॅबवर Verified ✓ बॅज उपलब्ध आहे.)",
                                fontSize = 11.5.sp,
                                color = Color(0xFF065F46),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Tier 2: Shop / Work Photo ONLY (NO Aadhaar/PAN required!)
            if (isTier2) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, PartnerBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("दुकान / कामाचा फोटो *", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = accent)
                            KycPhotoSlotCard(
                                title = "दुकान किंवा कामाचा 1 फोटो *",
                                subtitle = "आधार/PAN नको — फक्त तुमचे दुकान किंवा कामाचा फोटो जोडा",
                                bitmap = photoBitmap,
                                icon = Icons.Default.Storefront,
                                accent = accent,
                                onCameraClick = { launchCameraFor("id") },
                                onGalleryClick = { photoPicker.launch("image/*") }
                            )
                            Text(
                                text = "टीप: नंतर हवे असल्यास खाते टॅबवरून ऐच्छिक कागदपत्र पडताळणी करून 'Verified ✓' बॅज मिळवू शकता.",
                                fontSize = 11.sp,
                                color = PartnerTextSecondary
                            )
                        }
                    }
                }
            }

            // Tier 3: Safety-critical Transport (Driving License first + Selfie + Vehicle Photo)
            if (isTier3) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, PartnerBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("ओळखपत्र व वाहन फोटो (सुरक्षा KYC)", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = accent)
                            Text(
                                text = "आधार कार्ड आवश्यक नाही — फक्त ड्रायव्हिंग लायसन्स पुरेसे आहे.",
                                fontSize = 11.5.sp,
                                color = Color(0xFF065F46),
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                docTypes.forEach { (code, label) ->
                                    FilterChip(
                                        selected = identityType == code,
                                        onClick = { identityType = code },
                                        label = { Text(label, fontSize = 11.5.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = identityNumber,
                                onValueChange = { raw ->
                                    identityNumber = if (identityType == "aadhaar") {
                                        raw.filter { it.isDigit() }.take(12)
                                    } else {
                                        raw.uppercase().filter { it.isLetterOrDigit() }.take(20)
                                    }
                                    localError = null
                                },
                                label = {
                                    Text(
                                        when (identityType) {
                                            "aadhaar" -> "आधार नंबर (12 अंक) *"
                                            "pan" -> "PAN नंबर *"
                                            else -> "ड्रायव्हिंग लायसन्स नंबर *"
                                        }
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (identityType == "aadhaar") KeyboardType.Number else KeyboardType.Ascii
                                ),
                                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            KycPhotoSlotCard(
                                title = "स्वतःचा / सेल्फी फोटो *",
                                subtitle = "कॅमेऱ्याने फोटो घ्या किंवा गॅलरीतून निवडा",
                                bitmap = selfieBitmap,
                                icon = Icons.Default.CameraAlt,
                                accent = accent,
                                onCameraClick = { launchCameraFor("selfie") },
                                onGalleryClick = { selfieGalleryPicker.launch("image/*") }
                            )

                            KycPhotoSlotCard(
                                title = "ड्रायव्हिंग लायसन्स / ओळखपत्र फोटो *",
                                subtitle = "लायसन्स किंवा ओळखपत्राचा स्पष्ट फोटो जोडा",
                                bitmap = photoBitmap,
                                icon = Icons.Default.Upload,
                                accent = accent,
                                onCameraClick = { launchCameraFor("id") },
                                onGalleryClick = { photoPicker.launch("image/*") }
                            )

                            KycPhotoSlotCard(
                                title = "ऑटो / वाहन फोटो *",
                                subtitle = "नंबर प्लेट स्पष्ट दिसेल असा वाहनाचा फोटो जोडा",
                                bitmap = vehicleBitmap,
                                icon = Icons.Default.DirectionsCar,
                                accent = accent,
                                onCameraClick = { launchCameraFor("vehicle") },
                                onGalleryClick = { vehiclePhotoPicker.launch("image/*") }
                            )
                        }
                    }
                }
            }

            (localError ?: state.error)?.let { err ->
                item {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFFEF2F2), modifier = Modifier.fillMaxWidth()) {
                        Text(err, color = Color(0xFF991B1B), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }

        Surface(color = Color.White, shadowElevation = 0.dp, tonalElevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 1.dp, color = PartnerBorder)
                Box(modifier = Modifier.padding(14.dp)) {
                Button(
                    onClick = {
                        val cleanName = name.replace(Regex("[^\\p{L}\\p{M}\\s.]"), "").replace(Regex("\\s+"), " ").trim()
                        val cleanVeh = vehicleNumber.uppercase().replace(Regex("[^A-Z0-9-]"), "").trim()
                        val cleanId = identityNumber.uppercase().replace(Regex("[^A-Z0-9]"), "").trim()
                        when {
                            cleanName.length < 3 -> localError = "कृपया किमान 3 अक्षरांचे पूर्ण नाव टाका."
                            !isSimLocked || phone.length != 10 -> {
                                localError = "कृपया सिम निवडकमधून तुमचा 10-अंकी मोबाईल नंबर निवडा."
                                launchPartnerSimHint()
                            }
                            password.length != 4 -> localError = if (isMr) "कृपया 4 अंकी PIN टाका (फक्त अंक)." else "Please enter a 4-digit numeric PIN."
                            address.trim().length < 2 -> localError = "कृपया पत्ता / हिंगोली परिसर टाका."
                            role.isRider && cleanVeh.length < 6 -> localError = "कृपया वैध वाहन नंबर टाका (उदा. MH-38-AB-1234)."
                            needsBusinessName && businessName.trim().length < 2 -> localError = "कृपया दुकान / व्यवसायाचे नाव टाका."
                            needsCategoryPicker && selectedCategory == null -> localError = "कृपया मुख्य श्रेणी निवडा."
                            needsCategoryPicker && subCategories.isNotEmpty() && selectedSubcategory == null -> localError = "कृपया उप-श्रेणी निवडा."
                            isTier2 && photoBase64.isBlank() -> localError = "कृपया दुकान किंवा कामाचा 1 फोटो जोडा."
                            isTier3 && identityType == "aadhaar" && !Regex("^\\d{12}$").matches(cleanId) -> localError = "आधार नंबर अचूक 12 अंकी असावा."
                            isTier3 && cleanId.length < 6 -> localError = "कृपया वैध ड्रायव्हिंग लायसन्स / ओळखपत्र नंबर टाका."
                            isTier3 && selfieBase64.isBlank() -> localError = "कृपया स्वतःचा / सेल्फी फोटो (कॅमेरा किंवा गॅलरीतून) जोडा."
                            isTier3 && photoBase64.isBlank() -> localError = "कृपया ड्रायव्हिंग लायसन्स / ओळखपत्र फोटो जोडा."
                            isTier3 && vehicleBase64.isBlank() -> localError = "कृपया तुमच्या ऑटो / वाहनाचा फोटो जोडा."
                            else -> {
                                localError = null
                                onSubmit(
                                    PartnerRegisterRequest(
                                        phone = phone.trim(),
                                        name = cleanName,
                                        role = role.code,
                                        businessName = businessName.trim(),
                                        address = address.trim(),
                                        categoryId = selectedCategory?.categoryId,
                                        subcategoryId = selectedSubcategory?.categoryId,
                                        categoryName = selectedCategory?.name ?: "",
                                        subcategoryName = selectedSubcategory?.name ?: "",
                                        vehicleType = vehicleType.trim(),
                                        vehicleNumber = cleanVeh,
                                        identityType = if (isTier3) identityType else "none",
                                        identityNumber = if (isTier3) cleanId else "",
                                        password = password,
                                        kycPhotoBase64 = if (isTier1) "" else photoBase64,
                                        selfiePhotoBase64 = if (isTier3) selfieBase64 else "",
                                        vehiclePhotoBase64 = if (isTier3) vehicleBase64 else ""
                                    )
                                )
                            }
                        }
                    },
                    enabled = !state.isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    } else {
                        Text(
                            text = when {
                                isTier1 || isTier2 -> "खाते तयार करा व लगेच सुरू करा"
                                else -> "पडताळणीसाठी पाठवा (Submit KYC)"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }
                }
                }
            }
        }
    }
}

/**
 * Post-registration screen: "We are verifying your details. You will get a call shortly!"
 */
@Composable
fun PartnerKycPendingScreen(
    state: PartnerUiState,
    onBackToLogin: () -> Unit,
    onBackToHome: () -> Unit
) {
    val isMr = state.isMarathi
    val info = state.regSubmittedInfo
    val scale = remember { Animatable(0.5f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFDCFCE7),
                modifier = Modifier.size(104.dp).scale(scale.value)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = PartnerGreen,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }
            Text(
                text = if (isMr) "आम्ही तुमच्या माहितीची पडताळणी करत आहोत!" else "We are verifying your details!",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PartnerTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isMr) {
                    "आमची हिंगोली कनेक्ट टीम तुमच्या कागदपत्रांची पडताळणी करून तुम्हाला लवकरच कॉल करेल."
                } else {
                    "Our Hingoli Connect team is reviewing your documents. You will get a call shortly!"
                },
                fontSize = 14.sp,
                color = PartnerTextSecondary,
                textAlign = TextAlign.Center
            )

            info?.let {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, PartnerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${if (isMr) "नाव" else "Name"}: ${it.name}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${if (isMr) "मोबाईल" else "Phone"}: +91 ${it.phone}", fontSize = 13.sp, color = PartnerTextSecondary)
                        Text("${if (isMr) "भूमिका" else "Role"}: ${PartnerRole.fromCode(it.role).let { r -> if (isMr) r.titleMr else r.titleEn }}", fontSize = 13.sp, color = PartnerTextSecondary)
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFEF3C7)) {
                            Text(
                                text = if (isMr) "स्थिती: पडताळणी सुरू (Pending)" else "Status: Verification Pending",
                                color = Color(0xFF92400E),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onBackToLogin,
                colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (isMr) "लॉगिन स्क्रीनवर जा" else "Go to Login", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            TextButton(onClick = onBackToHome) {
                Text(if (isMr) "मागे जा (Join As)" else "Back to Join As", color = PartnerTextSecondary)
            }
        }
    }
}

@Composable
fun PartnerLoginScreen(
    state: PartnerUiState,
    onPhoneChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit,
    onToggleLanguage: () -> Unit,
    onBack: (() -> Unit)? = null,
    onReviewerLogin: () -> Unit = {}
) {
    val isMr = state.isMarathi
    var showPassword by remember { mutableStateOf(false) }
    var useLegacyPassword by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PartnerCanvas)
            .imePadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(Brush.verticalGradient(listOf(PartnerNavy, PartnerBlue)))
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 28.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (onBack != null) {
                                IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "HINGOLI CONNECT",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PartnerReviewerHoldLogo(
                            size = 42.dp,
                            enabled = !state.isLoading,
                            onReviewerLogin = onReviewerLogin
                        )
                        Column {
                            Text(
                                text = if (isMr) "हिंगोली कनेक्ट पार्टनर" else "Hingoli Connect Partner",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isMr) "चालक • सेवा • बाजार • ट्रॅव्हल्स"
                                else "Riders • Services • Bazaar • Travels",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, PartnerBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isMr) "पार्टनर लॉगिन" else "Partner Login",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PartnerTextPrimary
                            )
                            Text(
                                text = if (isMr) "तुमचा मोबाईल नंबर व 4-अंकी PIN टाका"
                                else "Sign in with your mobile number & 4-digit PIN",
                                fontSize = 12.5.sp,
                                color = PartnerTextSecondary
                            )
                        }

                        OutlinedTextField(
                            value = state.phone,
                            onValueChange = onPhoneChange,
                            label = {
                                Text(if (isMr) "युझर आयडी / मोबाईल नंबर" else "User ID (Mobile Number)")
                            },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = state.password,
                            onValueChange = { raw ->
                                onPasswordChange(if (useLegacyPassword) raw else raw.filter { ch -> ch.isDigit() }.take(4))
                            },
                            label = {
                                Text(
                                    if (useLegacyPassword) {
                                        if (isMr) "जुना पासवर्ड" else "Legacy Password"
                                    } else {
                                        if (isMr) "4-अंकी PIN" else "4-Digit PIN"
                                    }
                                )
                            },
                            leadingIcon = { Icon(if (useLegacyPassword) Icons.Default.Lock else Icons.Default.Pin, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPassword) "Hide PIN" else "Show PIN"
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (useLegacyPassword) KeyboardType.Password else KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { onLogin() }),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    useLegacyPassword = !useLegacyPassword
                                    onPasswordChange("")
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = if (useLegacyPassword) {
                                        if (isMr) "4-अंकी PIN वापरा" else "Use 4-digit PIN"
                                    } else {
                                        if (isMr) "जुना पासवर्ड वापरायचा आहे?" else "Use old password?"
                                    },
                                    fontSize = 11.5.sp,
                                    color = PartnerBlue
                                )
                            }
                        }

                        if (state.showUnregisteredWarning) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFEF2F2),
                                border = BorderStroke(1.dp, PartnerRed.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = PartnerRed,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (isMr) {
                                                "तुमची नोंदणी झालेली नाही. कृपया हिंगोली कनेक्ट टीमशी संपर्क साधा."
                                            } else {
                                                "You are not registered. Please contact Hingoli Connect team."
                                            },
                                            color = Color(0xFF991B1B),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = com.hingoli.core.config.HingoliConfig.SUPPORT_EMAIL,
                                            color = PartnerTextSecondary,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            state.error?.let {
                                Text(it, color = PartnerRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Button(
                            onClick = onLogin,
                            enabled = !state.isLoading,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = if (isMr) "लॉगिन करा" else "Sign In",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PartnerBlue.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, PartnerBlue.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = PartnerBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isMr) {
                                "नवीन पार्टनर खात्यासाठी किंवा PIN मदतीसाठी संपर्क: ${com.hingoli.core.config.HingoliConfig.SUPPORT_EMAIL}"
                            } else {
                                "Need a partner account or PIN help? Contact ${com.hingoli.core.config.HingoliConfig.SUPPORT_EMAIL}"
                            },
                            fontSize = 12.sp,
                            color = PartnerTextSecondary
                        )
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findPartnerActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findPartnerActivity()
    else -> null
}
