package com.hingoli.hub.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hingoli.hub.ui.theme.PrimaryBlue
import com.hingoli.hub.ui.theme.TextPrimary
import com.hingoli.hub.ui.theme.TextSecondary

/**
 * Soft, genuine just-in-time permission explanation dialog shown right before Android's OS prompt.
 * Never blasts multiple permissions at once — used only at the exact moment a user taps Location or Call.
 */
@Composable
fun SoftPermissionRationaleDialog(
    icon: ImageVector,
    accent: Color = PrimaryBlue,
    titleMr: String,
    titleEn: String,
    messageMr: String,
    messageEn: String,
    allowText: String = "परवानगी द्या / Allow",
    dismissText: String = "आत्ता नको",
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = titleMr,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = messageMr,
                    fontSize = 13.5.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
                Text(
                    text = "$titleEn — $messageEn",
                    fontSize = 11.5.sp,
                    color = TextSecondary.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onAllow,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(allowText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(38.dp)
                ) {
                    Text(dismissText, color = TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun LocationRationaleDialog(
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    SoftPermissionRationaleDialog(
        icon = Icons.Default.LocationOn,
        accent = Color(0xFF059669),
        titleMr = "तुमचे स्थान हवे आहे",
        titleEn = "Location access",
        messageMr = "जवळचा ऑटो/कॅब आणि अचूक पिकअप पत्ता शोधण्यासाठी आम्ही फक्त तुम्ही स्थान निवडतानाच लोकेशन वापरतो.",
        messageEn = "Used only to find your pickup point & nearby rides.",
        onAllow = onAllow,
        onDismiss = onDismiss
    )
}

@Composable
fun MicrophoneRationaleDialog(
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    SoftPermissionRationaleDialog(
        icon = Icons.Default.Mic,
        accent = Color(0xFF2563EB),
        titleMr = "अ‍ॅप-मधून कॉलसाठी मायक्रोफोन",
        titleEn = "Microphone access",
        messageMr = "तुमचा मोबाईल नंबर शेअर न करता थेट बोलण्यासाठी फक्त कॉल सुरू असतानाच मायक्रोफोन वापरला जातो.",
        messageEn = "Used only during in-app voice calls.",
        onAllow = onAllow,
        onDismiss = onDismiss
    )
}
