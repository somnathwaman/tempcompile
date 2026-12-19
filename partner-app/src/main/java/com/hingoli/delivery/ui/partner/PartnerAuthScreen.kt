package com.hingoli.delivery.ui.partner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hingoli.delivery.data.model.PartnerRole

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
    PartnerRole.AUTO_RIDER -> Icons.Default.ElectricRickshaw
    PartnerRole.CAB_RIDER -> Icons.Default.LocalTaxi
    PartnerRole.TEMPO_DRIVER -> Icons.Default.LocalShipping
    PartnerRole.DELIVERY_BOY -> Icons.Default.DeliveryDining
    PartnerRole.TRAVEL_AGENCY -> Icons.Default.DirectionsBus
    PartnerRole.SERVICE_PROVIDER -> Icons.Default.Build
    PartnerRole.SHOP_SELLER -> Icons.Default.Storefront
    PartnerRole.BUSINESS_DIRECTORY -> Icons.Default.Business
}

fun roleColor(role: PartnerRole): Color = when (role) {
    PartnerRole.AUTO_RIDER -> PartnerGreen
    PartnerRole.CAB_RIDER -> PartnerBlue
    PartnerRole.TEMPO_DRIVER -> PartnerAmber
    PartnerRole.DELIVERY_BOY -> PartnerOrange
    PartnerRole.TRAVEL_AGENCY -> PartnerNavy
    PartnerRole.SERVICE_PROVIDER -> PartnerTeal
    PartnerRole.SHOP_SELLER -> PartnerOrange
    PartnerRole.BUSINESS_DIRECTORY -> PartnerNavy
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

@Composable
fun PartnerLoginScreen(
    state: PartnerUiState,
    onPhoneChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val isMr = state.isMarathi
    var showPassword by remember { mutableStateOf(false) }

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
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier.clickable(onClick = onToggleLanguage)
                        ) {
                            Text(
                                text = if (isMr) "EN" else "मराठी",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                HingoliPartnerLogoMark(size = 42.dp)
                            }
                        }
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
                                text = if (isMr) "तुमचा युझर आयडी (मोबाईल नंबर) व पासवर्ड टाका"
                                else "Sign in with your User ID (mobile number) & password",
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
                            onValueChange = onPasswordChange,
                            label = { Text(if (isMr) "पासवर्ड" else "Password") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { onLogin() }),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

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
                                "नवीन पार्टनर खात्यासाठी किंवा पासवर्ड मदतीसाठी संपर्क: ${com.hingoli.core.config.HingoliConfig.SUPPORT_EMAIL}"
                            } else {
                                "Need a partner account or password help? Contact ${com.hingoli.core.config.HingoliConfig.SUPPORT_EMAIL}"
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
