package com.hingoli.hub.ui.print

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.hingoli.hub.data.settings.AppLanguage
import com.hingoli.hub.data.settings.SettingsManager
import com.hingoli.hub.ui.theme.*
import java.util.Locale

private val PrintPrimary = Color(0xFF0B63B8)
private val PrintDeep = Color(0xFF0A3A8A)
private val PrintTeal = Color(0xFF0D9488)
private val PrintSoftBg = Color(0xFFEFF6FF)

@Composable
fun PrintOrderScreen(
    onBackClick: () -> Unit,
    settingsManager: SettingsManager? = null,
    viewModel: PrintOrderViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lang by (settingsManager?.languageFlow?.collectAsState(initial = AppLanguage.MARATHI)
        ?: remember { mutableStateOf(AppLanguage.MARATHI) })
    val isMr = lang == AppLanguage.MARATHI

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.onFileSelected(context, uri)
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        viewModel.onFileSelected(context, uri)
    }

    val rule = state.activeRule
    val showColorChoice = rule.printType != "photo" && rule.printType != "banner"
    val showSidesChoice = rule.printType != "photo" && rule.printType != "banner"
    val isBanner = rule.printType == "banner"
    val isVisitingCard = rule.printType == "visiting_card"
    val isBook = rule.printType == "book"

    val submittedOrder = state.submittedOrder
    if (submittedOrder != null) {
        val ord = submittedOrder
        AlertDialog(
            onDismissRequest = { viewModel.clearSuccess() },
            containerColor = Color.White,
            icon = {
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFDCFCE7)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(34.dp))
                }
            },
            title = {
                Text(
                    text = if (isMr) "प्रिंट ऑर्डर यशस्वी!" else "Print Order Placed!",
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isMr) "ऑर्डर क्रमांक: #${ord.orderId}" else "Order ID: #${ord.orderId}",
                        fontWeight = FontWeight.Bold,
                        color = PrintPrimary,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (isMr) "एकूण रक्कम: ₹${formatRupees(ord.totalPrice)} (डिलिव्हरीवर रोख/UPI)" else "Total: ₹${formatRupees(ord.totalPrice)} (Pay on delivery)",
                        fontSize = 13.5.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isMr) "सर्व प्रिंट तुमच्या घरपोच पोहोचवल्या जातील. आमची टीम लवकरच कॉल करून पुष्टी करेल." else "Your prints will be delivered home. Our team will confirm shortly.",
                        fontSize = 12.5.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.clearSuccess() },
                    colors = ButtonDefaults.buttonColors(containerColor = PrintPrimary)
                ) {
                    Text(if (isMr) "ठीक आहे" else "Done", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        containerColor = CanvasLight,
        bottomBar = {
            // Sticky bottom bar: Upload file + Live Total + Order button
            Surface(
                color = Color.White,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Dual File Upload Row: Photo (Gallery) + PDF/DOC/All Files (up to 50 MB)
                    if (state.selectedFileName != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFECFDF5),
                            border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { filePicker.launch(arrayOf("*/*")) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF15803D),
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = state.selectedFileName.orEmpty(),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF14532D),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = (state.selectedFileSizeKb?.let { "${it} KB • " } ?: "") +
                                            (if (isMr) "बदलण्यासाठी टॅप करा" else "Tap to change"),
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF166534)
                                    )
                                }
                                IconButton(onClick = { viewModel.clearFile() }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove file", tint = Color(0xFF166534), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFDF2F8),
                                border = BorderStroke(1.dp, Color(0xFFFBCFE8)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { imagePicker.launch("image/*") }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color(0xFFDB2777), modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isMr) "फोटो निवडा" else "Pick Photo",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF9D174D),
                                        maxLines = 1
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PrintSoftBg,
                                border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .clickable {
                                        filePicker.launch(
                                            arrayOf(
                                                "application/pdf",
                                                "image/*",
                                                "application/msword",
                                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                                "application/vnd.ms-excel",
                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                "application/vnd.ms-powerpoint",
                                                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                                                "text/plain",
                                                "*/*"
                                            )
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, tint = PrintPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isMr) "PDF / DOC / फाइल" else "PDF / DOC / File",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PrintPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(
                                text = if (isMr) "एकूण अंदाज" else "Estimated Total",
                                fontSize = 10.5.sp,
                                color = TextSecondary
                            )
                            Text(
                                text = "₹${formatRupees(state.totalPrice)}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PrintDeep
                            )
                        }
                        Button(
                            onClick = { viewModel.submitOrder(context, isMr) },
                            enabled = !state.isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrintPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            if (state.isSubmitting) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Default.LocalPrintshop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (state.isSubmitting) {
                                    if (isMr) "ऑर्डर पाठवत आहे..." else "Placing Order..."
                                } else {
                                    if (isMr) "प्रिंट ऑर्डर करा" else "Place Print Order"
                                },
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Brand Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                    .background(Brush.linearGradient(listOf(PrintDeep, PrintPrimary, PrintTeal)))
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMr) "सर्व प्रिंट घरी आणून दिल्या जातील" else "All Prints Delivered to Your Doorstep",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 21.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isMr) "झेरॉक्स, फोटो, बुक, व्हिजिटिंग कार्ड व बॅनर प्रिंट" else "Xerox, Photos, Books, Visiting Cards & Banners",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            // Error banner
            AnimatedVisibility(visible = state.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFEF2F2),
                    border = BorderStroke(1.dp, Color(0xFFFECACA)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                        Text(state.errorMessage.orEmpty(), color = Color(0xFF991B1B), fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.clearError() }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFF991B1B), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // 0. My Print Orders live tracker (visible when user has orders)
            if (state.myOrders.isNotEmpty()) {
                PrintSectionCard(title = if (isMr) "माझ्या प्रिंट ऑर्डर्स (${state.myOrders.size})" else "My Print Orders (${state.myOrders.size})") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.myOrders.take(5).forEach { ord ->
                            val (statusLabel, statusBg, statusFg) = when (ord.status) {
                                "confirmed" -> Triple(if (isMr) "स्वीकारली" else "Accepted", Color(0xFFDBEAFE), Color(0xFF1D4ED8))
                                "printing" -> Triple(if (isMr) "प्रिंटिंग सुरू" else "Printing", Color(0xFFFEF3C7), Color(0xFFB45309))
                                "out_for_delivery" -> Triple(if (isMr) "डिलिव्हरीसाठी निघाली" else "Out for Delivery", Color(0xFFEDE9FE), Color(0xFF6D28D9))
                                "delivered" -> Triple(if (isMr) "डिलिव्हर झाली" else "Delivered", Color(0xFFDCFCE7), Color(0xFF15803D))
                                "cancelled" -> Triple(if (isMr) "रद्द" else "Cancelled", Color(0xFFFEE2E2), Color(0xFFB91C1C))
                                else -> Triple(if (isMr) "प्रतीक्षेत" else "Pending", Color(0xFFF1F5F9), Color(0xFF475569))
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = "#${ord.orderId} • ${if (isMr) ord.titleMr.ifBlank { ord.printType } else ord.titleEn.ifBlank { ord.printType }}",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${if (ord.colorMode == "color") "Color" else "B&W"} • ${ord.pages}p × ${ord.copies} • ₹${formatRupees(ord.totalPrice)}",
                                            fontSize = 11.sp,
                                            color = TextSecondary
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(999.dp), color = statusBg) {
                                        Text(
                                            text = statusLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = statusFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1. Print Type 3x2 Grid
            PrintSectionCard(title = if (isMr) "प्रिंट प्रकार निवडा" else "Select Print Type") {
                state.rates.chunked(3).forEachIndexed { rowIdx, rowItems ->
                    if (rowIdx > 0) Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { item ->
                            val selected = item.printType == state.selectedType
                            val (gradStart, gradEnd, softBg) = printTypePalette(item.printType)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) softBg else Color(0xFFF8FAFC),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) gradStart else BorderLight
                                ),
                                shadowElevation = if (selected) 4.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(98.dp)
                                    .clickable { viewModel.selectPrintType(item.printType) }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Brush.linearGradient(listOf(gradStart, gradEnd))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = printTypeIcon(item.printType),
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (isMr) item.titleMr else item.titleEn,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = if (selected) gradStart else TextPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }

            // 2. Options Card (dynamic per print type)
            PrintSectionCard(title = if (isMr) "प्रिंट सेटिंग्ज निवडा" else "Print Options") {
                // Size selector
                if (rule.sizes.isNotEmpty()) {
                    OptionLabel(if (isVisitingCard) { if (isMr) "कार्ड संख्या" else "Quantity Pack" } else { if (isMr) "आकार (Size)" else "Size" })
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(rule.sizes) { sz ->
                            PrintOptionPill(label = sz, selected = state.sizeLabel == sz, onClick = { viewModel.selectSize(sz) })
                        }
                    }
                }

                // Banner Width x Height inputs
                if (isBanner) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = state.widthFt,
                            onValueChange = viewModel::setWidthFt,
                            label = { Text(if (isMr) "रुंदी (फूट)" else "Width (ft)", fontSize = 12.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.heightFt,
                            onValueChange = viewModel::setHeightFt,
                            label = { Text(if (isMr) "उंची (फूट)" else "Height (ft)", fontSize = 12.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Color choice
                if (showColorChoice) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OptionLabel(if (isMr) "रंग (Color)" else "Color")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PrintOptionPill(
                            label = if (isMr) "काळा-पांढरा (B&W)" else "Black & White",
                            selected = state.colorMode == "bw",
                            onClick = { viewModel.selectColor("bw") },
                            modifier = Modifier.weight(1f)
                        )
                        PrintOptionPill(
                            label = if (isMr) "रंगीत (Color)" else "Color",
                            selected = state.colorMode == "color",
                            onClick = { viewModel.selectColor("color") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Single vs Back-to-Back
                if (showSidesChoice) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OptionLabel(if (isMr) "बाजू (Sides)" else "Print Sides")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PrintOptionPill(
                            label = if (isMr) "एका बाजूने (Single)" else "Single Side",
                            selected = state.sides == "single",
                            onClick = { viewModel.selectSides("single") },
                            modifier = Modifier.weight(1f)
                        )
                        PrintOptionPill(
                            label = if (isMr) "दोन्ही बाजूने (Back-to-Back)" else "Back-to-Back",
                            selected = state.sides == "double",
                            onClick = { viewModel.selectSides("double") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Paper / Material type
                Spacer(modifier = Modifier.height(8.dp))
                OptionLabel(if (isBanner) { if (isMr) "मटेरियल" else "Material" } else { if (isMr) "कागदाचा प्रकार (Paper)" else "Paper Type" })
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(rule.paperMultipliers.keys.toList()) { key ->
                        PrintOptionPill(
                            label = paperDisplayLabel(key, isMr),
                            selected = state.paperType == key,
                            onClick = { viewModel.selectPaper(key) }
                        )
                    }
                }

                // Binding for Book Print (prices driven from backend extra_options_json)
                if (isBook) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OptionLabel(if (isMr) "बायंडिंग (Binding)" else "Binding")
                    val bindingFees = rule.extraOptions?.bindingFees.orEmpty()
                    val bindKeys = if (bindingFees.isNotEmpty()) bindingFees.keys.toList() else listOf("none", "spiral", "softcover", "hardcover")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(bindKeys) { b ->
                            PrintOptionPill(
                                label = bindingDisplayLabel(b, isMr, bindingFees[b]),
                                selected = state.binding == b,
                                onClick = { viewModel.selectBinding(b) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!isBanner && !isVisitingCard) {
                        StepperBox(
                            label = if (rule.printType == "photo") {
                                if (isMr) "फोटो संख्या" else "Photos"
                            } else {
                                if (isMr) "पानांची संख्या" else "Pages"
                            },
                            value = state.pages,
                            onChange = viewModel::setPages,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    StepperBox(
                        label = if (isVisitingCard) {
                            if (isMr) "सेट (Sets)" else "Sets"
                        } else {
                            if (isMr) "प्रती (Copies)" else "Copies"
                        },
                        value = state.copies,
                        onChange = viewModel::setCopies,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Live Price Breakdown Card
            PrintSectionCard(title = if (isMr) "किंमत तपशील" else "Price Summary") {
                PriceLine(
                    label = (if (isMr) rule.titleMr else rule.titleEn) + " (${if (state.colorMode == "color") "Color" else "B&W"}, ${paperDisplayLabel(state.paperType, isMr)})",
                    value = "₹${formatRupees(state.estimatedSubtotal)}"
                )
                Spacer(modifier = Modifier.height(4.dp))
                PriceLine(
                    label = if (isMr) "घरपोच डिलिव्हरी" else "Home Delivery",
                    value = if (state.deliveryFee == 0.0) { if (isMr) "मोफत!" else "FREE" } else "₹${formatRupees(state.deliveryFee)}",
                    valueColor = if (state.deliveryFee == 0.0) Color(0xFF15803D) else TextPrimary
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = BorderLight)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isMr) "एकूण देय रक्कम" else "Total Payable", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = TextPrimary)
                    Text("₹${formatRupees(state.totalPrice)}", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = PrintPrimary)
                }
                if (state.deliveryFee > 0.0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isMr) "₹${formatRupees(rule.freeDeliveryAbove)} वरील ऑर्डरवर मोफत होम डिलिव्हरी" else "Free home delivery on orders above ₹${formatRupees(rule.freeDeliveryAbove)}",
                        fontSize = 11.sp,
                        color = Color(0xFF0D9488),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // 4. Delivery Details Card
            PrintSectionCard(title = if (isMr) "डिलिव्हरी माहिती" else "Delivery Details") {
                OutlinedTextField(
                    value = state.customerName,
                    onValueChange = viewModel::setCustomerName,
                    label = { Text(if (isMr) "नाव (ऐच्छिक)" else "Your Name (Optional)", fontSize = 12.5.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.phone,
                    onValueChange = viewModel::setPhone,
                    label = { Text(if (isMr) "मोबाईल नंबर *" else "Mobile Number *", fontSize = 12.5.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.address,
                    onValueChange = viewModel::setAddress,
                    label = { Text(if (isMr) "हिंगोली डिलिव्हरी पत्ता *" else "Hingoli Delivery Address *", fontSize = 12.5.sp) },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = viewModel::setNotes,
                    label = { Text(if (isMr) "अतिरिक्त सूचना (ऐच्छिक)" else "Special Instructions (Optional)", fontSize = 12.5.sp) },
                    minLines = 1,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PrintSectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun OptionLabel(text: String) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary, modifier = Modifier.padding(bottom = 5.dp))
}

@Composable
private fun PrintOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) PrintPrimary else Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, if (selected) PrintPrimary else BorderLight),
        modifier = modifier.height(34.dp).clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) Color.White else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StepperBox(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        OptionLabel(label)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth().height(42.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                IconButton(onClick = { onChange(value - 1) }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = PrintPrimary, modifier = Modifier.size(18.dp))
                }
                Text("$value", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                IconButton(onClick = { onChange(value + 1) }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Increase", tint = PrintPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun PriceLine(label: String, value: String, valueColor: Color = TextPrimary) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.5.sp, color = TextSecondary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(modifier = Modifier.width(8.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

private fun printTypeIcon(type: String): ImageVector = when (type) {
    "xerox" -> Icons.Default.FileCopy
    "document" -> Icons.Default.Description
    "photo" -> Icons.Default.PhotoLibrary
    "book" -> Icons.Default.MenuBook
    "visiting_card" -> Icons.Default.Badge
    "banner" -> Icons.Default.Campaign
    else -> Icons.Default.LocalPrintshop
}

private fun printTypePalette(type: String): Triple<Color, Color, Color> = when (type) {
    "xerox" -> Triple(Color(0xFF0B63B8), Color(0xFF2563EB), Color(0xFFEFF6FF))
    "document" -> Triple(Color(0xFF0D9488), Color(0xFF06B6D4), Color(0xFFF0FDFA))
    "photo" -> Triple(Color(0xFFDB2777), Color(0xFFF97316), Color(0xFFFDF2F8))
    "book" -> Triple(Color(0xFF059669), Color(0xFF10B981), Color(0xFFECFDF5))
    "visiting_card" -> Triple(Color(0xFFD97706), Color(0xFFF59E0B), Color(0xFFFFFBEB))
    "banner" -> Triple(Color(0xFF7C3AED), Color(0xFFC026D3), Color(0xFFF5F3FF))
    else -> Triple(Color(0xFF0B63B8), Color(0xFF0D9488), Color(0xFFEFF6FF))
}

private fun paperDisplayLabel(key: String, isMr: Boolean): String = when (key) {
    "normal" -> if (isMr) "साधा (Normal)" else "Normal"
    "bond" -> if (isMr) "बॉन्ड (Bond)" else "Bond"
    "thick" -> if (isMr) "जाड (Thick)" else "Thick"
    "glossy" -> if (isMr) "ग्लॉसी (Glossy)" else "Glossy"
    "matte" -> if (isMr) "मॅट (Matte)" else "Matte"
    "silk" -> if (isMr) "सिल्क (Silk)" else "Silk"
    "textured" -> if (isMr) "टेक्श्चर्ड" else "Textured"
    "normal_flex" -> if (isMr) "नॉर्मल फ्लेक्स" else "Normal Flex"
    "star_flex" -> if (isMr) "स्टार फ्लेक्स" else "Star Flex"
    "vinyl" -> if (isMr) "व्हायनिल" else "Vinyl"
    else -> key.replace("_", " ").replaceFirstChar { it.uppercase() }
}

private fun bindingDisplayLabel(key: String, isMr: Boolean, backendFee: Double? = null): String {
    val fee = backendFee ?: when (key) {
        "spiral" -> 30.0
        "softcover" -> 50.0
        "hardcover" -> 120.0
        else -> 0.0
    }
    val feeSuffix = if (fee > 0.0) " (+₹${formatRupees(fee)})" else ""
    return when (key) {
        "none" -> if (isMr) "नाही" else "None"
        "spiral" -> (if (isMr) "स्पायरल" else "Spiral") + feeSuffix
        "softcover" -> (if (isMr) "सॉफ्ट कव्हर" else "Soft") + feeSuffix
        "hardcover" -> (if (isMr) "हार्ड कव्हर" else "Hard") + feeSuffix
        else -> key + feeSuffix
    }
}

private fun formatRupees(value: Double): String =
    if (value % 1.0 == 0.0) String.format(Locale.US, "%,.0f", value)
    else String.format(Locale.US, "%,.2f", value)
