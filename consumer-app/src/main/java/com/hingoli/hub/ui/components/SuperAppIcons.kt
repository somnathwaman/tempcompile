package com.hingoli.hub.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.hingoli.hub.R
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
 * Full-color Blinkit / UrbanCompany style soft pastel container with SVG vector drawable or PNG artwork.
 */
@Composable
fun ColorfulSvgBadge(
    @DrawableRes iconRes: Int,
    contentDescription: String? = null,
    bgColor: Color = Color(0xFFF0F9FF),
    containerSize: Dp = 46.dp,
    iconSize: Dp = 30.dp,
    cornerRadius: Dp = 14.dp
) {
    Box(
        modifier = Modifier
            .size(containerSize)
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgColor)
            .border(1.dp, BorderLight.copy(alpha = 0.7f), RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            contentScale = ContentScale.Fit
        )
    }
}

fun serviceCategorySvgRes(
    name: String,
    id: Int = 0,
    fallbackParentName: String = ""
): Pair<Int, Color> {
    fun matchText(text: String): Pair<Int, Color>? {
        val n = text.lowercase()
        return when {
            n.contains("pest") || n.contains("spray") -> R.drawable.ic_svc_pest to Color(0xFFDCFCE7)
            n.contains("clean") || n.contains("safai") || n.contains("maid") || n.contains("tank") || n.contains("swachh") || n.contains("सफाई") || n.contains("स्वच्छता") -> R.drawable.ic_svc_cleaning to Color(0xFFFEF9C3)
            n.contains("electr") || n.contains("wiring") || n.contains("इलेक्ट्रि") -> R.drawable.ic_svc_electrician to Color(0xFFFEF9C3)
            n.contains("plumb") || n.contains("purifier") || n.contains("ro/") || n.contains("प्लंबर") || n.contains("पाणी") -> R.drawable.ic_svc_plumber to Color(0xFFE0F2FE)
            n.contains("ac") || n.contains("fridge") || n.contains("refrigerator") || n.contains("tv") || n.contains("wash") || n.contains("appli") || n.contains("फ्रिज") || n.contains("इलेक्ट्रॉनिक") -> R.drawable.ic_svc_appliances to Color(0xFFDBEAFE)
            n.contains("carpenter") || n.contains("wood") || n.contains("furni") || n.contains("सुतार") -> R.drawable.ic_svc_carpenter to Color(0xFFFEF3C7)
            n.contains("paint") || n.contains("पेंटर") -> R.drawable.ic_svc_painter to Color(0xFFFCE7F3)
            n.contains("salon") || n.contains("beauty") || n.contains("parl") || n.contains("bridal") || n.contains("mehendi") || n.contains("spa") || n.contains("hair") || n.contains("सलून") || n.contains("ब्युटी") -> R.drawable.ic_svc_salon to Color(0xFFFCE7F3)
            n.contains("lab") || n.contains("diagnostic") || n.contains("blood") || n.contains("scan") || n.contains("test") || n.contains("लॅब") -> R.drawable.ic_svc_lab to Color(0xFFCFFAFE)
            n.contains("doctor") || n.contains("clinic") || n.contains("health") || n.contains("nurse") || n.contains("physio") || n.contains("ambulance") || n.contains("medical") || n.contains("डॉक्टर") || n.contains("आरोग्य") || id == 150089 || id == 120004 -> R.drawable.ic_svc_stethoscope to Color(0xFFE0E7FF)
            n.contains("tractor") || n.contains("harvester") || n.contains("farm") || n.contains("agricult") || n.contains("borewell") || n.contains("शेती") -> R.drawable.ic_svc_tractor to Color(0xFFDCFCE7)
            n.contains("bike") || n.contains("puncture") || n.contains("towing") || n.contains("auto electric") -> R.drawable.ic_svc_bike_repair to Color(0xFFE0F2FE)
            n.contains("driver") || n.contains("taxi") || n.contains("cab") || n.contains("courier") || n.contains("delivery") -> R.drawable.ic_svc_driver to Color(0xFFDBEAFE)
            n.contains("auto") || n.contains("packers") || n.contains("tempo") || n.contains("truck") || n.contains("transport") || n.contains("car ") || n.contains("vehicle") -> R.drawable.ic_bz_vehicle to Color(0xFFFFEDD5)
            n.contains("computer") || n.contains("mobile") || n.contains("cctv") || n.contains("wifi") || n.contains("internet") || n.contains("website") || n.contains("online form") || n.contains("digital") -> R.drawable.ic_svc_computer to Color(0xFFE0F2FE)
            n.contains("tutor") || n.contains("teacher") || n.contains("coaching") || n.contains("training") || n.contains("english") || n.contains("music") || n.contains("dance") || n.contains("yoga") || n.contains("educat") -> R.drawable.ic_svc_tutor to Color(0xFFE0E7FF)
            n.contains("cook") || n.contains("chef") || n.contains("tiffin") || n.contains("catering") || n.contains("food") || n.contains("hotel") || n.contains("bakery") -> R.drawable.ic_svc_chef to Color(0xFFFFEDD5)
            n.contains("milk") || n.contains("newspaper") || n.contains("daily") -> R.drawable.ic_svc_milk to Color(0xFFE0F2FE)
            n.contains("guard") || n.contains("security") -> R.drawable.ic_svc_security to Color(0xFFDBEAFE)
            n.contains("photo") || n.contains("video") || n.contains("wedding") || n.contains("tent") || n.contains("dj") || n.contains("event") || n.contains("flower") || n.contains("pandit") -> R.drawable.ic_svc_camera to Color(0xFFFCE7F3)
            n.contains("mason") || n.contains("contractor") || n.contains("tile") || n.contains("fabricat") || n.contains("weld") || n.contains("interior") || n.contains("ceiling") || n.contains("alumin") || n.contains("construct") -> R.drawable.ic_svc_mason to Color(0xFFFEE2E2)
            n.contains("account") || n.contains("ca/") || n.contains("tax") || n.contains("advocate") || n.contains("lawyer") || n.contains("insurance") || n.contains("loan") || n.contains("real estate") || n.contains("passport") || n.contains("photocopy") -> R.drawable.ic_svc_accountant to Color(0xFFCCFBF1)
            n.contains("mechan") || n.contains("garage") || n.contains("repair") || n.contains("मेकॅनिक") || n.contains("दुरुस्ती") -> R.drawable.ic_color_mechanic to Color(0xFFCCFBF1)
            else -> null
        }
    }
    return matchText(name) ?: fallbackParentName.takeIf { it.isNotBlank() }?.let { matchText(it) }
        ?: (R.drawable.ic_svc_pro to Color(0xFFE0E7FF))
}

fun jobCategorySvgRes(title: String, categoryName: String = ""): Pair<Int, Color> {
    fun matchJob(text: String): Pair<Int, Color>? {
        val n = text.lowercase()
        return when {
            n.contains("safai") || n.contains("clean") || n.contains("swachh") || n.contains("maid") || n.contains("sweep") || n.contains("housekeep") || n.contains("सफाई") -> R.drawable.ic_svc_cleaning to Color(0xFFFEF9C3)
            n.contains("account") || n.contains("ca ") || n.contains("tax") || n.contains("billing") || n.contains("finance") -> R.drawable.ic_svc_accountant to Color(0xFFCCFBF1)
            n.contains("sales") || n.contains("marketing") || n.contains("fmcg") || n.contains("executive") || n.contains("business dev") -> R.drawable.ic_svc_sales to Color(0xFFDCFCE7)
            n.contains("driver") || n.contains("delivery") || n.contains("courier") || n.contains("rider") -> R.drawable.ic_svc_driver to Color(0xFFDBEAFE)
            n.contains("security") || n.contains("guard") || n.contains("watchman") -> R.drawable.ic_svc_security to Color(0xFFDBEAFE)
            n.contains("computer") || n.contains("operator") || n.contains("data") || n.contains("it ") || n.contains("software") || n.contains("digital") || n.contains("mobile") -> R.drawable.ic_svc_computer to Color(0xFFE0F2FE)
            n.contains("teacher") || n.contains("tutor") || n.contains("school") || n.contains("english") || n.contains("tuition") || n.contains("educat") -> R.drawable.ic_svc_tutor to Color(0xFFE0E7FF)
            n.contains("cook") || n.contains("chef") || n.contains("hotel") || n.contains("bakery") || n.contains("food") || n.contains("kitchen") || n.contains("tadka") -> R.drawable.ic_svc_chef to Color(0xFFFFEDD5)
            n.contains("doctor") || n.contains("clinic") || n.contains("nurse") || n.contains("health") || n.contains("medical") || n.contains("diagnostic") || n.contains("pharma") || n.contains("lab") -> R.drawable.ic_svc_doctor to Color(0xFFFEE2E2)
            n.contains("electr") -> R.drawable.ic_svc_electrician to Color(0xFFFEF9C3)
            n.contains("plumb") -> R.drawable.ic_svc_plumber to Color(0xFFE0F2FE)
            n.contains("ac") || n.contains("fridge") || n.contains("tv") || n.contains("appli") || n.contains("electronics") -> R.drawable.ic_svc_appliances to Color(0xFFDBEAFE)
            n.contains("furniture") || n.contains("carpenter") -> R.drawable.ic_svc_carpenter to Color(0xFFFEF3C7)
            n.contains("paint") -> R.drawable.ic_svc_painter to Color(0xFFFCE7F3)
            n.contains("bridal") || n.contains("salon") || n.contains("beauty") -> R.drawable.ic_svc_salon to Color(0xFFFCE7F3)
            n.contains("photo") || n.contains("camera") || n.contains("wedding") || n.contains("event") -> R.drawable.ic_svc_camera to Color(0xFFFCE7F3)
            n.contains("agro") || n.contains("farm") || n.contains("tractor") -> R.drawable.ic_svc_tractor to Color(0xFFDCFCE7)
            n.contains("hardware") || n.contains("steel") || n.contains("cement") || n.contains("mason") || n.contains("depot") -> R.drawable.ic_svc_mason to Color(0xFFFEE2E2)
            n.contains("auto") || n.contains("rickshaw") -> R.drawable.ic_rapido_auto to Color(0xFFFEF9C3)
            n.contains("wholesale") || n.contains("grain") || n.contains("spice") || n.contains("b2b") -> R.drawable.ic_bz_wholesale to Color(0xFFFEF3C7)
            n.contains("kirana") || n.contains("general store") || n.contains("shop") || n.contains("retail") -> R.drawable.ic_color_bag to Color(0xFFFFEDD5)
            n.contains("mechan") || n.contains("repair") -> R.drawable.ic_color_mechanic to Color(0xFFCCFBF1)
            else -> null
        }
    }
    return matchJob(title) ?: categoryName.takeIf { it.isNotBlank() }?.let { matchJob(it) }
        ?: (R.drawable.ic_color_jobs to Color(0xFFE0E7FF))
}

fun bazaarCategorySvgRes(name: String, id: Int = 0): Pair<Int, Color> {
    val n = name.lowercase()
    return when {
        n == "all" || n == "सर्व" -> R.drawable.ic_color_bag to Color(0xFFFFEDD5)
        n.contains("mobil") || n.contains("phone") || n.contains("मोबाईल") -> R.drawable.ic_bz_mobile to Color(0xFFE0F2FE)
        n.contains("electr") || n.contains("appli") || n.contains("इलेक्ट्रॉनिक") -> R.drawable.ic_svc_appliances to Color(0xFFDBEAFE)
        n.contains("groc") || n.contains("kirana") || n.contains("fruit") || n.contains("veg") || n.contains("dairy") || n.contains("किराणा") || n.contains("भाजी") -> R.drawable.ic_bz_grocery to Color(0xFFDCFCE7)
        n.contains("food") || n.contains("hotel") || n.contains("sweet") || n.contains("restaur") || n.contains("खाद्य") || n.contains("हॉटेल") -> R.drawable.ic_color_food to Color(0xFFFFEDD5)
        n.contains("whole") || n.contains("b2b") || n.contains("business") || n.contains("industrial") || n.contains("agro") || n.contains("grain") || n.contains("होलसेल") || n.contains("व्यवसाय") -> R.drawable.ic_bz_wholesale to Color(0xFFFEF3C7)
        n.contains("vehic") || n.contains("bike") || n.contains("car") || n.contains("scooter") || n.contains("auto") || n.contains("वाहन") -> R.drawable.ic_bz_vehicle to Color(0xFFFFEDD5)
        n.contains("furn") || n.contains("bed") || n.contains("table") || n.contains("sofa") || n.contains("home") || n.contains("kitchen") || n.contains("फर्निचर") || n.contains("घर") -> R.drawable.ic_bz_furniture to Color(0xFFFEF3C7)
        n.contains("book") || n.contains("station") || n.contains("sport") || n.contains("पुस्तक") || n.contains("स्टेशनरी") -> R.drawable.ic_svc_tutor to Color(0xFFEDE9FE)
        n.contains("fash") || n.contains("cloth") || n.contains("apparel") || n.contains("real") || n.contains("plot") || n.contains("फॅशन") -> R.drawable.ic_bz_deals to Color(0xFFFCE7F3)
        else -> R.drawable.ic_color_bag to Color(0xFFFFFBEB)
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
    val resolvedUrl = url?.takeIf { it.isNotBlank() }
        ?: com.hingoli.core.config.HingoliRemoteConfigStore.current.assets.fallbackBazaarHeroUrl
    val request = remember(resolvedUrl, targetWidthPx, targetHeightPx) {
        ImageRequest.Builder(context)
            .data(resolvedUrl)
            .diskCacheKey(resolvedUrl)
            .memoryCacheKey("${resolvedUrl}_${targetWidthPx}x${targetHeightPx}")
            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
            .diskCachePolicy(coil.request.CachePolicy.ENABLED)
            .networkCachePolicy(coil.request.CachePolicy.ENABLED)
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
        "old_product" -> banner.linkId?.let { navController.navigate(Screen.OldProductDetail.createRoute(it, "old")) }
        "product" -> banner.linkId?.let { navController.navigate(Screen.OldProductDetail.createRoute(it, "new")) }
        "category" -> banner.linkId?.let {
            navController.navigate(Screen.Listings.createRoute("business", it.toInt(), banner.title ?: "Category"))
        }
        "screen" -> {
            val route = banner.linkUrl?.trim()?.lowercase()
            when (route) {
                "b2b", "b2b_wholesale" -> navController.navigate(Screen.B2bWholesale.route)
                "near_me", "nearby" -> navController.navigate(Screen.Services.route) { launchSingleTop = true }
                "food", "food_delivery" -> navController.navigate(Screen.Old.route) { launchSingleTop = true }
                "health", "doctors" -> navController.navigate(Screen.HealthEmergency.route)
                "transport", "autos" -> navController.navigate(Screen.Transport.route)
                "partner", "partner_dashboard" -> {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.hellohingoli.info")))
                    }.onFailure {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.hellohingoli.info")))
                        }
                    }
                }
                "city_hub", "notices" -> navController.navigate(Screen.Home.route) { launchSingleTop = true }
                "services" -> navController.navigate(Screen.Services.route)
                "market", "old" -> navController.navigate(Screen.Old.route)
                "print_order", "xerox", "print" -> navController.navigate(Screen.PrintOrder.route)
                "city_pulse", "mandi", "rates" -> navController.navigate(Screen.CityPulse.route)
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
                navController.navigate(Screen.Home.route) { launchSingleTop = true }
            }
        }
    }
}
