package com.hingoli.delivery.ui.partner

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.LocationManager
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.hingoli.delivery.data.model.PartnerOldCategoryDto
import com.hingoli.delivery.data.model.PartnerRealEstateItem
import com.hingoli.delivery.data.model.PartnerSellOldItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

private val ReForest = Color(0xFF065F46)
private val ReSaleTag = Color(0xFFEA580C)
private val ReRentTag = Color(0xFF1D4ED8)
private val OldAmber = Color(0xFFD97706)
private val OldAmberDark = Color(0xFF92400E)

@SuppressLint("MissingPermission")
private fun getSilentCachedGps(context: Context): Pair<Double, Double>? {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!fine && !coarse) return null
    return runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        val best = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (best != null && best.latitude != 0.0 && best.longitude != 0.0) {
            best.latitude to best.longitude
        } else null
    }.getOrNull()
}

internal suspend fun reOldUriToBase64(context: Context, uri: Uri): Pair<Bitmap, String>? =
    withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
            val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return@withContext null
            val maxDim = 900
            val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(decoded, (decoded.width * ratio).toInt(), (decoded.height * ratio).toInt(), true)
            } else decoded
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 80, baos)
            scaled to Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

internal suspend fun reOldBitmapToBase64(bmp: Bitmap): Pair<Bitmap, String> =
    withContext(Dispatchers.IO) {
        val maxDim = 900
        val ratio = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height, 1f)
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * ratio).toInt(), (bmp.height * ratio).toInt(), true)
        } else bmp
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 80, baos)
        scaled to Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

@Composable
private fun ExtraPhotosPickerRow(
    extraPhotos: List<Pair<Bitmap, String>>,
    accent: Color,
    onAddClick: () -> Unit,
    onRemoveAt: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "अतिरिक्त फोटो (ऐच्छिक, कमाल 3)",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = PartnerTextSecondary
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            extraPhotos.forEachIndexed { idx, (bmp, _) ->
                Box(modifier = Modifier.size(62.dp)) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PartnerRed,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(18.dp)
                            .clickable { onRemoveAt(idx) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
            if (extraPhotos.size < 3) {
                OutlinedButton(
                    onClick = onAddClick,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.height(62.dp)
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("जोडा", fontSize = 11.sp, color = accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ListingStatusBadge(status: String) {
    val (bg, fg, label) = when (status.lowercase()) {
        "active" -> Triple(Color(0xFFDCFCE7), Color(0xFF166534), "सक्रिय (Live)")
        "sold" -> Triple(Color(0xFFFEE2E2), Color(0xFF991B1B), "विकली (Sold)")
        "paused" -> Triple(Color(0xFFF1F5F9), Color(0xFF475569), "थांबवले")
        "rejected" -> Triple(Color(0xFFFEE2E2), Color(0xFF991B1B), "नाकारले")
        else -> Triple(Color(0xFFFEF3C7), Color(0xFF92400E), "पडताळणीत (Pending)")
    }
    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
        Text(
            text = label,
            color = fg,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
        )
    }
}

@Composable
private fun PhotoPickerRow(
    title: String,
    bitmap: Bitmap?,
    accent: Color,
    onCamera: () -> Unit,
    onGallery: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (bitmap != null) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, if (bitmap != null) PartnerGreen else PartnerBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(58.dp).clip(RoundedCornerShape(10.dp))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.12f),
                    modifier = Modifier.size(58.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = accent)
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PartnerTextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCamera,
                        border = BorderStroke(1.dp, accent),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(32.dp).weight(1f)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp), tint = accent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("कॅमेरा", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onGallery,
                        border = BorderStroke(1.dp, accent),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(32.dp).weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp), tint = accent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("गॅलरी", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

// ============================================================
// 1. REAL ESTATE PARTNER MULTI-LISTING MANAGEMENT SCREEN
// ============================================================

@Composable
fun PartnerRealEstateManageScreen(
    state: PartnerUiState,
    onRefresh: () -> Unit,
    onCreate: (Map<String, Any?>, () -> Unit) -> Unit,
    onUpdateStatus: (Long, String) -> Unit
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    val items = state.realEstateListings
    val activeCount = items.count { it.status == "active" }
    val pendingCount = items.count { it.status == "pending" }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = ReForest,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("नवीन प्रॉपर्टी जोडा", fontWeight = FontWeight.ExtraBold) }
            )
        },
        containerColor = PartnerCanvas
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            PartnerDynamicTopBar(
                title = "माझ्या प्रॉपर्टी",
                subtitle = "प्लॉट, घर, शेत व दुकान • विक्री / किराया",
                accent = ReForest,
                isOnline = state.profile?.isOnline == true,
                onRefresh = onRefresh
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStatCard("एकूण", "${items.size}", ReForest, Modifier.weight(1f))
                        MiniStatCard("सक्रिय", "$activeCount", PartnerGreen, Modifier.weight(1f))
                        MiniStatCard("पडताळणीत", "$pendingCount", OldAmber, Modifier.weight(1f))
                    }
                }

                if (items.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, PartnerBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.HomeWork, contentDescription = null, tint = ReForest, modifier = Modifier.size(44.dp))
                                Text("अजून कोणतीही प्रॉपर्टी जोडलेली नाही", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = PartnerTextPrimary)
                                Text(
                                    "खालील '+ नवीन प्रॉपर्टी जोडा' बटणावर टॅप करून तुमचे प्लॉट, घर, शेत किंवा दुकान जोडा. अ‍ॅडमिन मंजुरीनंतर ते Hingoli Connect मध्ये दिसेल.",
                                    fontSize = 12.sp,
                                    color = PartnerTextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(items, key = { "re_${it.propertyId}" }) { prop ->
                        PartnerRealEstateCard(prop = prop, onUpdateStatus = onUpdateStatus)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        val reCtx = LocalContext.current
        AddRealEstateDialog(
            isSubmitting = state.isLoading,
            onDismiss = { showAddDialog = false },
            onSubmit = { payload ->
                onCreate(payload) {
                    com.hingoli.core.state.FormDraftStore.clearAll(reCtx, "re_add", listOf("main"))
                    showAddDialog = false
                }
            }
        )
    }
}

@Composable
private fun MiniStatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PartnerBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, fontSize = 11.sp, color = PartnerTextSecondary, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun PartnerRealEstateCard(
    prop: PartnerRealEstateItem,
    onUpdateStatus: (Long, String) -> Unit
) {
    val isRent = prop.dealType == "rent"
    val typeMr = when (prop.propertyType) {
        "house" -> "घर / बंगला"
        "farm" -> "शेत जमीन"
        "shop" -> "दुकान / गाला"
        else -> "प्लॉट"
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PartnerBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFECFDF5))
                ) {
                    if (!prop.mainImageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = prop.mainImageUrl,
                            contentDescription = prop.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.HomeWork, contentDescription = null, tint = ReForest, modifier = Modifier.size(30.dp))
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(5.dp), color = if (isRent) ReRentTag else ReSaleTag) {
                            Text(
                                text = if (isRent) "किरायाने" else "विक्रीसाठी",
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(typeMr, fontSize = 10.5.sp, color = ReForest, fontWeight = FontWeight.Bold)
                    }
                    Text(prop.title, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = PartnerTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = buildString {
                            append(prop.priceLabel.ifBlank { "₹${String.format(Locale.US, "%,.0f", prop.price)}" })
                            if (prop.areaText.isNotBlank()) append(" • ${prop.areaText}")
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ReForest
                    )
                    Text(prop.location.ifBlank { prop.city }, fontSize = 11.sp, color = PartnerTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ListingStatusBadge(prop.status)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (prop.status != "sold") {
                        OutlinedButton(
                            onClick = { onUpdateStatus(prop.propertyId, "sold") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp),
                            border = BorderStroke(1.dp, PartnerRed)
                        ) {
                            Text("विकली", fontSize = 11.sp, color = PartnerRed, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (prop.status == "active") {
                        OutlinedButton(
                            onClick = { onUpdateStatus(prop.propertyId, "paused") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp),
                            border = BorderStroke(1.dp, PartnerBorder)
                        ) {
                            Text("थांबवा", fontSize = 11.sp, color = PartnerTextSecondary, fontWeight = FontWeight.Bold)
                        }
                    } else if (prop.status == "paused") {
                        OutlinedButton(
                            onClick = { onUpdateStatus(prop.propertyId, "pending") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp),
                            border = BorderStroke(1.dp, ReForest)
                        ) {
                            Text("पुन्हा सुरू", fontSize = 11.sp, color = ReForest, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddRealEstateDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Map<String, Any?>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var propType by rememberSaveable { mutableStateOf("plot") }
    var dealType by rememberSaveable { mutableStateOf("sale") }
    var title by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("Hingoli") }
    var description by rememberSaveable { mutableStateOf("") }
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoBase64 by remember { mutableStateOf("") }
    var extraPhotos by remember { mutableStateOf<List<Pair<Bitmap, String>>>(emptyList()) }
    var draftHydrated by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    val draftKey = "re_add"

    LaunchedEffect(draftKey) {
        if (!draftHydrated) {
            val fs = com.hingoli.core.state.FormDraftStore
            if (title.isBlank()) title = fs.loadField(context, draftKey, "title")
            if (price.isBlank()) price = fs.loadField(context, draftKey, "price")
            if (area.isBlank()) area = fs.loadField(context, draftKey, "area")
            if (location.isBlank()) location = fs.loadField(context, draftKey, "location")
            val ct = fs.loadField(context, draftKey, "city")
            if (ct.isNotBlank()) city = ct
            if (description.isBlank()) description = fs.loadField(context, draftKey, "description")
            val pt = fs.loadField(context, draftKey, "prop_type")
            if (pt.isNotBlank()) propType = pt
            val dt = fs.loadField(context, draftKey, "deal_type")
            if (dt.isNotBlank()) dealType = dt
            if (photoBitmap == null) {
                fs.loadBitmapAndBase64(context, draftKey, "main")?.let {
                    photoBitmap = it.first; photoBase64 = it.second
                }
            }
            draftHydrated = true
        }
    }

    LaunchedEffect(draftHydrated, propType, dealType, title, price, area, location, city, description) {
        if (!draftHydrated) return@LaunchedEffect
        com.hingoli.core.state.FormDraftStore.saveFields(
            context, draftKey,
            mapOf("prop_type" to propType, "deal_type" to dealType, "title" to title, "price" to price,
                "area" to area, "location" to location, "city" to city, "description" to description)
        )
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = reOldUriToBase64(context, uri)
                if (res != null) {
                    photoBitmap = res.first; photoBase64 = res.second; localError = null
                    com.hingoli.core.state.FormDraftStore.saveBitmap(context, draftKey, "main", res.first)
                } else localError = "फोटो लोड झाला नाही."
            }
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            scope.launch {
                val res = reOldBitmapToBase64(bmp)
                photoBitmap = res.first; photoBase64 = res.second; localError = null
                com.hingoli.core.state.FormDraftStore.saveBitmap(context, draftKey, "main", res.first)
            }
        }
    }
    val camPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) cameraLauncher.launch(null)
        else localError = "कॅमेरा परवानगी आवश्यक आहे."
    }
    val extraRePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && extraPhotos.size < 3) {
            scope.launch {
                val res = reOldUriToBase64(context, uri)
                if (res != null) extraPhotos = extraPhotos + res
                else localError = "अतिरिक्त फोटो लोड झाला नाही."
            }
        }
    }

    PartnerFullScreenFormScaffold(
        title = "नवीन प्रॉपर्टी जोडा",
        subtitle = "प्लॉट, घर, शेत जमीन किंवा दुकान — हिंगोली",
        accent = ReForest,
        submitLabel = "पडताळणीसाठी पाठवा",
        isSubmitting = isSubmitting,
        errorText = localError,
        onDismiss = onDismiss,
        onSubmit = {
            val priceVal = price.toDoubleOrNull() ?: 0.0
            when {
                title.trim().length < 3 -> localError = "कृपया प्रॉपर्टीचे शीर्षक टाका."
                priceVal <= 0.0 -> localError = "कृपया योग्य किंमत टाका."
                location.trim().length < 2 -> localError = "कृपया परिसर / पत्ता टाका."
                photoBase64.isBlank() -> localError = "कृपया प्रॉपर्टीचा मुख्य फोटो जोडा."
                else -> {
                    val coords = getSilentCachedGps(context)
                    val payload = mutableMapOf<String, Any?>(
                        "property_type" to propType,
                        "deal_type" to dealType,
                        "title" to title.trim(),
                        "price" to priceVal,
                        "area_text" to area.trim(),
                        "location" to location.trim(),
                        "city" to city.trim().ifBlank { "Hingoli" },
                        "description" to description.trim(),
                        "main_image_base64" to photoBase64,
                        "extra_images_base64" to extraPhotos.map { it.second }
                    )
                    if (coords != null) {
                        payload["latitude"] = coords.first
                        payload["longitude"] = coords.second
                    }
                    onSubmit(payload)
                }
            }
        }
    ) {
        PartnerFormSectionCard(title = "1. प्रॉपर्टी व व्यवहार प्रकार", accent = ReForest) {
            Text("प्रॉपर्टी प्रकार", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PartnerTextSecondary)
            PartnerFormPillRow(
                items = listOf("plot" to "प्लॉट", "house" to "घर", "farm" to "शेत", "shop" to "दुकान"),
                selectedKey = propType,
                accent = ReForest,
                onSelect = { propType = it }
            )
            Text("व्यवहार प्रकार", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PartnerTextSecondary)
            PartnerFormPillRow(
                items = listOf("sale" to "विक्रीसाठी", "rent" to "किरायाने देणे आहे"),
                selectedKey = dealType,
                accent = ReSaleTag,
                onSelect = { dealType = it },
                colorForKey = { if (it == "rent") ReRentTag else ReSaleTag }
            )
        }

        PartnerFormSectionCard(title = "2. मुख्य माहिती व किंमत", accent = ReForest) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; localError = null },
                label = { Text("शीर्षक (उदा. 1200 sq.ft NA प्लॉट) *") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter { ch -> ch.isDigit() || ch == '.' }; localError = null },
                    label = { Text(if (dealType == "rent") "मासिक भाडे (₹) *" else "किंमत (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("क्षेत्रफळ") },
                    placeholder = { Text("1200 sq.ft") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }
        }

        PartnerFormSectionCard(title = "3. परिसर व अधिक माहिती", accent = ReForest) {
            OutlinedTextField(
                value = location,
                onValueChange = { location = it; localError = null },
                label = { Text("परिसर / पत्ता *") },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("शहर / गाव") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("अधिक माहिती (रोड, पाणी, दिशा इ.)") },
                shape = RoundedCornerShape(12.dp),
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
        }

        PartnerFormSectionCard(title = "4. प्रॉपर्टीचे फोटो", accent = ReForest) {
            PhotoPickerRow(
                title = "प्रॉपर्टीचा मुख्य फोटो *",
                bitmap = photoBitmap,
                accent = ReForest,
                onCamera = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) cameraLauncher.launch(null)
                    else camPerm.launch(Manifest.permission.CAMERA)
                },
                onGallery = { galleryLauncher.launch("image/*") }
            )
            ExtraPhotosPickerRow(
                extraPhotos = extraPhotos,
                accent = ReForest,
                onAddClick = { extraRePicker.launch("image/*") },
                onRemoveAt = { idx -> extraPhotos = extraPhotos.filterIndexed { i, _ -> i != idx } }
            )
        }
    }
}

// ============================================================
// 2. SELL OLD PARTNER MULTI-LISTING MANAGEMENT SCREEN
// ============================================================

@Composable
fun PartnerSellOldManageScreen(
    state: PartnerUiState,
    onRefresh: () -> Unit,
    onCreate: (Map<String, Any?>, () -> Unit) -> Unit,
    onUpdateStatus: (Long, String) -> Unit
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    val items = state.oldProducts
    val activeCount = items.count { it.status == "active" }
    val pendingCount = items.count { it.status == "pending" }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = OldAmber,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("जुनी वस्तू विका", fontWeight = FontWeight.ExtraBold) }
            )
        },
        containerColor = PartnerCanvas
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            PartnerDynamicTopBar(
                title = "माझ्या जुन्या वस्तू",
                subtitle = "एकच खात्यातून अनेक जुन्या वस्तू विका",
                accent = OldAmber,
                isOnline = state.profile?.isOnline == true,
                onRefresh = onRefresh
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStatCard("एकूण", "${items.size}", OldAmberDark, Modifier.weight(1f))
                        MiniStatCard("सक्रिय", "$activeCount", PartnerGreen, Modifier.weight(1f))
                        MiniStatCard("पडताळणीत", "$pendingCount", OldAmber, Modifier.weight(1f))
                    }
                }

                if (items.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, PartnerBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Sell, contentDescription = null, tint = OldAmber, modifier = Modifier.size(44.dp))
                                Text("अजून कोणतीही जुनी वस्तू जोडलेली नाही", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = PartnerTextPrimary)
                                Text(
                                    "खालील '+ जुनी वस्तू विका' बटणावर टॅप करून मोबाईल, बाईक, फर्निचर किंवा इतर जुन्या वस्तू फोटोसह जोडा.",
                                    fontSize = 12.sp,
                                    color = PartnerTextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(items, key = { "old_${it.productId}" }) { item ->
                        PartnerSellOldCard(item = item, onUpdateStatus = onUpdateStatus)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        val oldCtx = LocalContext.current
        AddSellOldDialog(
            categories = state.oldCategories,
            isSubmitting = state.isLoading,
            onDismiss = { showAddDialog = false },
            onSubmit = { payload ->
                onCreate(payload) {
                    com.hingoli.core.state.FormDraftStore.clearAll(oldCtx, "old_add", listOf("main"))
                    showAddDialog = false
                }
            }
        )
    }
}

@Composable
private fun PartnerSellOldCard(
    item: PartnerSellOldItem,
    onUpdateStatus: (Long, String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PartnerBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFEF3C7))
                ) {
                    if (!item.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.imageUrl,
                            contentDescription = item.productName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Inventory2, contentDescription = null, tint = OldAmber, modifier = Modifier.size(30.dp))
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(item.categoryNameMr.ifBlank { item.categoryName.ifBlank { "जुनी वस्तू" } }, fontSize = 10.5.sp, color = OldAmberDark, fontWeight = FontWeight.Bold)
                    Text(item.productName, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = PartnerTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("₹${String.format(Locale.US, "%,.0f", item.price)}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = OldAmberDark)
                    val meta = listOfNotNull(
                        item.brand.takeIf { it.isNotBlank() },
                        item.ageMonths?.let { "$it महिने जुने" },
                        if (item.hasBill) "बिल आहे" else null
                    ).joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(meta, fontSize = 11.sp, color = PartnerTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ListingStatusBadge(item.status)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (item.status != "sold") {
                        OutlinedButton(
                            onClick = { onUpdateStatus(item.productId, "sold") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp),
                            border = BorderStroke(1.dp, PartnerGreen)
                        ) {
                            Text("विकली", fontSize = 11.sp, color = PartnerGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = { onUpdateStatus(item.productId, "deleted") },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp),
                        border = BorderStroke(1.dp, PartnerRed)
                    ) {
                        Text("काढा", fontSize = 11.sp, color = PartnerRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSellOldDialog(
    categories: List<PartnerOldCategoryDto>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Map<String, Any?>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCat by remember(categories) { mutableStateOf(categories.firstOrNull()) }
    var savedCatId by rememberSaveable { mutableStateOf(0) }
    var catMenuExpanded by remember { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var condition by rememberSaveable { mutableStateOf("good") }
    var ageMonths by rememberSaveable { mutableStateOf("") }
    var brand by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("Hingoli") }
    var hasBill by rememberSaveable { mutableStateOf(false) }
    var description by rememberSaveable { mutableStateOf("") }
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoBase64 by remember { mutableStateOf("") }
    var extraPhotos by remember { mutableStateOf<List<Pair<Bitmap, String>>>(emptyList()) }
    var draftHydrated by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    val draftKey = "old_add"

    LaunchedEffect(draftKey) {
        if (!draftHydrated) {
            val fs = com.hingoli.core.state.FormDraftStore
            if (name.isBlank()) name = fs.loadField(context, draftKey, "name")
            if (price.isBlank()) price = fs.loadField(context, draftKey, "price")
            val cond = fs.loadField(context, draftKey, "condition")
            if (cond.isNotBlank()) condition = cond
            if (ageMonths.isBlank()) ageMonths = fs.loadField(context, draftKey, "age_months")
            if (brand.isBlank()) brand = fs.loadField(context, draftKey, "brand")
            val ct = fs.loadField(context, draftKey, "city")
            if (ct.isNotBlank()) city = ct
            if (!hasBill) hasBill = fs.loadBoolean(context, draftKey, "has_bill", false)
            if (description.isBlank()) description = fs.loadField(context, draftKey, "description")
            if (savedCatId == 0) savedCatId = fs.loadField(context, draftKey, "cat_id").toIntOrNull() ?: 0
            if (photoBitmap == null) {
                fs.loadBitmapAndBase64(context, draftKey, "main")?.let {
                    photoBitmap = it.first; photoBase64 = it.second
                }
            }
            draftHydrated = true
        }
    }

    LaunchedEffect(categories, savedCatId, draftHydrated) {
        if (draftHydrated && savedCatId > 0 && categories.isNotEmpty()) {
            categories.firstOrNull { it.categoryId == savedCatId }?.let { selectedCat = it }
        }
    }

    LaunchedEffect(draftHydrated, name, price, condition, ageMonths, brand, city, hasBill, description, selectedCat?.categoryId) {
        if (!draftHydrated) return@LaunchedEffect
        val fs = com.hingoli.core.state.FormDraftStore
        fs.saveFields(
            context, draftKey,
            mapOf("name" to name, "price" to price, "condition" to condition, "age_months" to ageMonths,
                "brand" to brand, "city" to city, "description" to description,
                "cat_id" to (selectedCat?.categoryId?.toString().orEmpty()))
        )
        fs.saveBoolean(context, draftKey, "has_bill", hasBill)
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = reOldUriToBase64(context, uri)
                if (res != null) {
                    photoBitmap = res.first; photoBase64 = res.second; localError = null
                    com.hingoli.core.state.FormDraftStore.saveBitmap(context, draftKey, "main", res.first)
                } else localError = "फोटो लोड झाला नाही."
            }
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            scope.launch {
                val res = reOldBitmapToBase64(bmp)
                photoBitmap = res.first; photoBase64 = res.second; localError = null
                com.hingoli.core.state.FormDraftStore.saveBitmap(context, draftKey, "main", res.first)
            }
        }
    }
    val camPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) cameraLauncher.launch(null)
        else localError = "कॅमेरा परवानगी आवश्यक आहे."
    }
    val extraOldPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && extraPhotos.size < 3) {
            scope.launch {
                val res = reOldUriToBase64(context, uri)
                if (res != null) extraPhotos = extraPhotos + res
                else localError = "अतिरिक्त फोटो लोड झाला नाही."
            }
        }
    }

    PartnerFullScreenFormScaffold(
        title = "जुनी वस्तू विका",
        subtitle = "फोटोसह जोडा — अ‍ॅडमिन मंजुरीनंतर थेट ग्राहकांना दिसेल",
        accent = OldAmber,
        submitLabel = "पडताळणीसाठी पाठवा",
        isSubmitting = isSubmitting,
        errorText = localError,
        onDismiss = onDismiss,
        onSubmit = {
            val priceVal = price.toDoubleOrNull() ?: 0.0
            when {
                name.trim().length < 2 -> localError = "कृपया वस्तूचे नाव टाका."
                priceVal <= 0.0 -> localError = "कृपया योग्य किंमत टाका."
                photoBase64.isBlank() -> localError = "कृपया वस्तूचा किमान 1 फोटो जोडा."
                else -> {
                    val coords = getSilentCachedGps(context)
                    val payload = mutableMapOf<String, Any?>(
                        "category_id" to (selectedCat?.categoryId ?: 3),
                        "product_name" to name.trim(),
                        "price" to priceVal,
                        "condition" to condition,
                        "age_months" to ageMonths.toIntOrNull(),
                        "brand" to brand.trim(),
                        "city" to city.trim().ifBlank { "Hingoli" },
                        "has_bill" to hasBill,
                        "description" to description.trim(),
                        "main_image_base64" to photoBase64,
                        "extra_images_base64" to extraPhotos.map { it.second }
                    )
                    if (coords != null) {
                        payload["latitude"] = coords.first
                        payload["longitude"] = coords.second
                    }
                    onSubmit(payload)
                }
            }
        }
    ) {
        PartnerFormSectionCard(title = "1. श्रेणी व वस्तू माहिती", accent = OldAmber) {
            if (categories.isNotEmpty()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedCat?.displayName(true) ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("श्रेणी (Category) *") },
                        trailingIcon = { Icon(if (catMenuExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown, contentDescription = null) },
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { catMenuExpanded = true })
                    DropdownMenu(
                        expanded = catMenuExpanded,
                        onDismissRequest = { catMenuExpanded = false },
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.displayName(true), fontSize = 13.sp) },
                                onClick = { selectedCat = cat; catMenuExpanded = false }
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; localError = null },
                label = { Text("वस्तूचे नाव *") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = price,
                onValueChange = { price = it.filter { ch -> ch.isDigit() || ch == '.' }; localError = null },
                label = { Text("विक्री किंमत (₹) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        PartnerFormSectionCard(title = "2. स्थिती व ब्रँड", accent = OldAmber) {
            Text("स्थिती (Condition)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PartnerTextSecondary)
            PartnerFormPillRow(
                items = listOf("like_new" to "नवीनसारखी", "good" to "उत्तम", "fair" to "चांगली", "poor" to "सामान्य"),
                selectedKey = condition,
                accent = OldAmber,
                onSelect = { condition = it }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = ageMonths,
                    onValueChange = { ageMonths = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("किती महिने जुनी?") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("ब्रँड") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("शहर / परिसर") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        PartnerFormSectionCard(title = "3. बिल व अधिक माहिती", accent = OldAmber) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.clickable { hasBill = !hasBill }
            ) {
                Checkbox(
                    checked = hasBill,
                    onCheckedChange = { hasBill = it },
                    colors = CheckboxDefaults.colors(checkedColor = OldAmber)
                )
                Text("मूळ बिल उपलब्ध आहे (Bill Available)", fontSize = 13.sp, color = PartnerTextPrimary, fontWeight = FontWeight.Medium)
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("अधिक माहिती") },
                shape = RoundedCornerShape(12.dp),
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
        }

        PartnerFormSectionCard(title = "4. वस्तूचे फोटो", accent = OldAmber) {
            PhotoPickerRow(
                title = "वस्तूचा स्पष्ट फोटो *",
                bitmap = photoBitmap,
                accent = OldAmber,
                onCamera = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) cameraLauncher.launch(null)
                    else camPerm.launch(Manifest.permission.CAMERA)
                },
                onGallery = { galleryLauncher.launch("image/*") }
            )
            ExtraPhotosPickerRow(
                extraPhotos = extraPhotos,
                accent = OldAmber,
                onAddClick = { extraOldPicker.launch("image/*") },
                onRemoveAt = { idx -> extraPhotos = extraPhotos.filterIndexed { i, _ -> i != idx } }
            )
        }
    }
}
