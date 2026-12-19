package com.hingoli.delivery.ui.partner

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val PartnerBlue = Color(0xFF0B63B8)
val PartnerBlueDark = Color(0xFF084B8C)
val PartnerNavy = Color(0xFF0F294D)
val PartnerTeal = Color(0xFF0D9488)
val PartnerOrange = Color(0xFFEA580C)
val PartnerGreen = Color(0xFF16A34A)
val PartnerAmber = Color(0xFFD97706)
val PartnerRed = Color(0xFFDC2626)
val PartnerCanvas = Color(0xFFF4F7FB)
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
            val window = (view.context as Activity).window
            window.statusBarColor = PartnerNavy.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }
    MaterialTheme(
        colorScheme = PartnerColorScheme,
        typography = Typography(),
        content = content
    )
}
