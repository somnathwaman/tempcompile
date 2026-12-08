package com.hingoli.hub.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.ui.navigation.Screen
import com.hingoli.hub.ui.theme.*

/**
 * Chain-link Hingoli Connect logo matching the header mockup icon (blue + orange interlocking links)
 */
@Composable
fun HingoliConnectLogoMark(modifier: Modifier = Modifier, size: Dp = 36.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.14f

        // Orange link
        drawCircle(
            color = Color(0xFFF97316),
            radius = w * 0.24f,
            center = Offset(w * 0.36f, h * 0.56f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Bright Cyan/Blue interlocking link
        drawCircle(
            color = Color(0xFF38BDF8),
            radius = w * 0.24f,
            center = Offset(w * 0.64f, h * 0.42f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

/**
 * Illustrated two-tone Super App tile icon badge matching mockup style (crisp soft gradient plate + badge dot)
 */
@Composable
fun IllustratedIconBadge(
    mainIcon: ImageVector,
    tint: Color,
    badgeIcon: ImageVector? = null,
    badgeTint: Color = WarningOrange,
    containerSize: Dp = 46.dp,
    iconSize: Dp = 24.dp
) {
    Box(
        modifier = Modifier.size(containerSize),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            tint.copy(alpha = 0.16f),
                            tint.copy(alpha = 0.06f)
                        )
                    )
                )
                .border(1.dp, tint.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = mainIcon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
        if (badgeIcon != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(badgeTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

/**
 * Fast hardware-cached & downsampled Coil AsyncImage for smooth scrolling lists & grids
 */
@Composable
fun SmoothThumbImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    targetWidthPx: Int = 360,
    targetHeightPx: Int = 360,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val request = remember(url, targetWidthPx, targetHeightPx) {
        ImageRequest.Builder(context)
            .data(url ?: "https://via.placeholder.com/300")
            .size(targetWidthPx, targetHeightPx)
            .precision(Precision.INEXACT)
            .crossfade(false)
            .allowHardware(true)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale
    )
}

/**
 * Shared Banner click navigation across Home, Directory, Services, Market, and Detail screens
 */
fun handleBannerNavigation(
    banner: Banner,
    navController: NavController,
    context: Context
) {
    when (banner.linkType?.lowercase()) {
        "listing" -> banner.linkId?.let { navController.navigate(Screen.ListingDetail.createRoute(it)) }
        "old_product", "product" -> banner.linkId?.let { navController.navigate(Screen.OldProductDetail.createRoute(it)) }
        "category" -> banner.linkId?.let {
            navController.navigate(Screen.Listings.createRoute("business", it.toInt(), banner.title ?: "Category"))
        }
        "screen" -> {
            val route = banner.linkUrl?.trim()?.lowercase()
            when (route) {
                "b2b", "b2b_wholesale" -> navController.navigate(Screen.B2bWholesale.route)
                "near_me", "nearby" -> navController.navigate(Screen.NearMe.route)
                "food", "food_delivery" -> navController.navigate(Screen.FoodDelivery.route)
                "health", "doctors" -> navController.navigate(Screen.HealthEmergency.route)
                "transport", "autos" -> navController.navigate(Screen.Transport.route)
                "partner", "partner_dashboard" -> navController.navigate(Screen.PartnerDashboard.route)
                "city_hub", "notices" -> navController.navigate(Screen.CityHub.route)
                "services" -> navController.navigate(Screen.Services.route)
                "market", "old" -> navController.navigate(Screen.Old.route)
                else -> banner.linkId?.let { navController.navigate(Screen.ListingDetail.createRoute(it)) }
            }
        }
        "external", "url" -> {
            banner.linkUrl?.takeIf { it.startsWith("http") }?.let { url ->
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        }
        else -> {
            if (banner.linkId != null) {
                navController.navigate(Screen.ListingDetail.createRoute(banner.linkId))
            } else if (!banner.linkUrl.isNullOrBlank() && banner.linkUrl.startsWith("http")) {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(banner.linkUrl)))
            } else {
                navController.navigate(Screen.PartnerDashboard.route)
            }
        }
    }
}
