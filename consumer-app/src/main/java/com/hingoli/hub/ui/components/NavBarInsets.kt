package com.hingoli.hub.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
 * Samsung/MIUI/Oppo ROMs, edge-to-edge Scaffolds, and full-screen Dialog overlays.
 * Guarantees floating Call/Chat bottom bars never hide beneath native mobile buttons.
 */
@Composable
fun rememberSafeNavBarBottomPadding(minExtra: Dp = 10.dp): Dp {
    val context = LocalContext.current
    val density = LocalDensity.current
    val composeNavBottom = WindowInsets.navigationBars
        .union(WindowInsets.tappableElement.only(WindowInsetsSides.Bottom))
        .asPaddingValues()
        .calculateBottomPadding()

    val rootNavBottom = remember(context, density) {
        val px = context.findActivity()?.window?.decorView?.let { dv ->
            ViewCompat.getRootWindowInsets(dv)
                ?.getInsetsIgnoringVisibility(
                    WindowInsetsCompat.Type.navigationBars() or
                        WindowInsetsCompat.Type.tappableElement()
                )
                ?.bottom ?: 0
        } ?: 0
        with(density) { px.toDp() }
    }

    return maxOf(composeNavBottom, rootNavBottom) + minExtra
}
