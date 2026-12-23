package com.hingoli.hub.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.provider.Settings
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

private fun Context.findActivity(): Activity? {
    var cur: Context? = this
    while (cur is ContextWrapper) {
        if (cur is Activity) return cur
        cur = cur.baseContext
    }
    return null
}

/**
 * Returns the true bottom system navigation bar height across 3-button, gesture,
 * Samsung/MIUI/Oppo/Vivo ROMs, edge-to-edge Scaffolds, and overlay screens.
 *
 * Uses live Compose WindowInsets + live root WindowInsets (never stale one-shot cached)
 * and falls back to Android's system navigation_bar_height dimen only if both report 0.dp.
 * Guarantees sticky Call/Chat bottom bars never hide beneath native mobile buttons.
 */
@Composable
fun rememberSafeNavBarBottomPadding(minExtra: Dp = 10.dp): Dp {
    val context = LocalContext.current
    val density = LocalDensity.current
    val localView = LocalView.current
    @Suppress("UNUSED_VARIABLE")
    val config = LocalConfiguration.current

    val composeNavBottom = WindowInsets.navigationBars
        .union(WindowInsets.tappableElement.only(WindowInsetsSides.Bottom))
        .union(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
        .asPaddingValues()
        .calculateBottomPadding()

    val insetTypes = WindowInsetsCompat.Type.navigationBars() or
        WindowInsetsCompat.Type.tappableElement() or
        WindowInsetsCompat.Type.systemBars()

    val localPx = ViewCompat.getRootWindowInsets(localView)
        ?.getInsetsIgnoringVisibility(insetTypes)
        ?.bottom ?: 0
    val activityPx = context.findActivity()?.window?.decorView?.let { dv ->
        ViewCompat.getRootWindowInsets(dv)
            ?.getInsetsIgnoringVisibility(insetTypes)
            ?.bottom ?: 0
    } ?: 0
    val rootNavBottom = with(density) { maxOf(localPx, activityPx).toDp() }

    val fallbackNavBottom = if (composeNavBottom <= 0.dp && rootNavBottom <= 0.dp) {
        val navMode = runCatching {
            val resId = context.resources.getIdentifier("config_navBarInteractionMode", "integer", "android")
            if (resId > 0) context.resources.getInteger(resId)
            else Settings.Secure.getInt(context.contentResolver, "navigation_mode", 0)
        }.getOrDefault(0)
        if (navMode == 2) {
            16.dp
        } else {
            val hPx = runCatching {
                val resId = context.resources.getIdentifier("navigation_bar_height", "dimen", "android")
                if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
            }.getOrDefault(0)
            val hDp = with(density) { hPx.toDp() }
            if (hDp > 0.dp) hDp else 48.dp
        }
    } else {
        0.dp
    }

    return maxOf(composeNavBottom, rootNavBottom, fallbackNavBottom) + minExtra
}
