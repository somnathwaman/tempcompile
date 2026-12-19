package com.hingoli.delivery.ui.partner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hingoli.delivery.data.model.PartnerRole

fun roleIcon(role: PartnerRole): ImageVector = when (role) {
    PartnerRole.CAPTAIN_AUTO -> Icons.Default.ElectricRickshaw
    PartnerRole.CAPTAIN_CAB -> Icons.Default.LocalTaxi
    PartnerRole.CAPTAIN_TEMPO -> Icons.Default.LocalShipping
    PartnerRole.SERVICE -> Icons.Default.Build
    PartnerRole.SHOP -> Icons.Default.Storefront
    PartnerRole.BUSINESS -> Icons.Default.Business
}

fun roleColor(role: PartnerRole): Color = when (role) {
    PartnerRole.CAPTAIN_AUTO -> PartnerGreen
    PartnerRole.CAPTAIN_CAB -> PartnerBlue
    PartnerRole.CAPTAIN_TEMPO -> PartnerAmber
    PartnerRole.SERVICE -> PartnerTeal
    PartnerRole.SHOP -> PartnerOrange
    PartnerRole.BUSINESS -> PartnerNavy
}

@Composable
fun PartnerLoginScreen(
    state: PartnerUiState,
    onPhoneChange: (String) -> Unit,
    onOtpChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onBusinessChange: (String) -> Unit,
    onSelectRole: (PartnerRole) -> Unit,
    onSendOtp: () -> Unit,
    onVerifyOtp: () -> Unit,
    onResetOtp: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val isMr = state.isMarathi
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PartnerCanvas)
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
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (isMr) "हिंगोली कनेक्ट पार्टनर" else "Hingoli Connect Partner",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isMr) "चालक, सेवा तज्ञ, दुकानदार व ट्रॅव्हल एजन्सीसाठी एकच अ‍ॅप"
                        else "One unified app for Captains, Service Pros, Sellers & Agencies",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.5.sp
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isMr) "तुमची भूमिका निवडा" else "Choose Your Partner Role",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PartnerTextPrimary
                )

                PartnerRole.entries.chunked(2).forEach { rowRoles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowRoles.forEach { role ->
                            val selected = state.selectedRole == role
                            val accent = roleColor(role)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectRole(role) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accent.copy(alpha = 0.1f) else Color.White,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else PartnerBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(roleIcon(role), contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isMr) role.titleMr else role.titleEn,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PartnerTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isMr) role.subtitleMr else role.subtitleEn,
                                            fontSize = 10.sp,
                                            color = PartnerTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, PartnerBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (state.isOtpSent) {
                                if (isMr) "OTP पडताळणी" else "Verify OTP"
                            } else {
                                if (isMr) "मोबाईल नंबरने लॉगिन करा" else "Login with Mobile Number"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PartnerTextPrimary
                        )

                        OutlinedTextField(
                            value = state.phone,
                            onValueChange = onPhoneChange,
                            enabled = !state.isOtpSent,
                            label = { Text(if (isMr) "मोबाईल नंबर (+91)" else "Mobile Number (+91)") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (state.isOtpSent) {
                            OutlinedTextField(
                                value = state.otp,
                                onValueChange = onOtpChange,
                                label = { Text(if (isMr) "6 अंकी OTP" else "6-digit OTP") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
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
                            onClick = { if (state.isOtpSent) onVerifyOtp() else onSendOtp() },
                            enabled = !state.isLoading,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PartnerBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Text(
                                    text = if (state.isOtpSent) {
                                        if (isMr) "OTP पडताळा व पुढे जा" else "Verify & Continue"
                                    } else {
                                        if (isMr) "OTP पाठवा" else "Send OTP"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (state.isOtpSent) {
                            TextButton(onClick = onResetOtp, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                Text(if (isMr) "मोबाईल नंबर बदला" else "Change Mobile Number")
                            }
                        }
                    }
                }
            }
        }
    }
}
