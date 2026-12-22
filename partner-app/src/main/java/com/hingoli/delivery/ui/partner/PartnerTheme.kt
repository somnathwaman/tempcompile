package com.hingoli.delivery.ui.partner

import android.app.Activity
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Unified Hingoli Connect Brand Palette (exact match to :consumer-app Color.kt)
val PartnerBlue = Color(0xFF116DB6)
val PartnerBlueDark = Color(0xFF0D5A96)
val PartnerNavy = Color(0xFF0A3A6E)
val PartnerIndigo = Color(0xFF4F46E5)
val PartnerTeal = Color(0xFF0D9488)
val PartnerOrange = Color(0xFFEA580C)
val PartnerGreen = Color(0xFF22C55E)
val PartnerAmber = Color(0xFFF59E0B)
val PartnerRed = Color(0xFFEF4444)
val PartnerCanvas = Color(0xFFF0F7FC)
val PartnerSurface = Color(0xFFFFFFFF)
val PartnerBorder = Color(0xFFE2E8F0)
val PartnerTextPrimary = Color(0xFF0F172A)
val PartnerTextSecondary = Color(0xFF64748B)

private val PartnerColorScheme = lightColorScheme(
    primary = PartnerBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = PartnerBlueDark,
    secondary = PartnerTeal,
    onSecondary = Color.White,
    tertiary = PartnerOrange,
    onTertiary = Color.White,
    background = PartnerCanvas,
    surface = PartnerSurface,
    surfaceVariant = Color(0xFFEFF4F9),
    onBackground = PartnerTextPrimary,
    onSurface = PartnerTextPrimary,
    onSurfaceVariant = PartnerTextSecondary,
    outline = PartnerBorder
)

@Composable
fun HingoliPartnerTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
                window.isStatusBarContrastEnforced = false
            }
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
        }
    }
    MaterialTheme(
        colorScheme = PartnerColorScheme,
        typography = Typography(),
        content = content
    )
}
