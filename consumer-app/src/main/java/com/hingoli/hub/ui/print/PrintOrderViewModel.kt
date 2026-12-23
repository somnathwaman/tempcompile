package com.hingoli.hub.ui.print

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.api.TokenManager
import com.hingoli.hub.data.model.MyPrintOrderItem
import com.hingoli.hub.data.model.PrintOrderRequest
import com.hingoli.hub.data.model.PrintOrderResponse
import com.hingoli.hub.data.model.PrintRateRule
import com.hingoli.hub.data.repository.SharedDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import javax.inject.Inject

data class PrintOrderUiState(
    val rates: List<PrintRateRule> = defaultPrintRates(),
    val selectedType: String = "xerox",
    val colorMode: String = "bw",         // bw | color
    val sides: String = "single",         // single | double
    val paperType: String = "normal",
    val sizeLabel: String = "A4",
    val pages: Int = 1,
    val copies: Int = 1,
    val widthFt: String = "4",
    val heightFt: String = "3",
    val binding: String = "none",         // none | spiral | softcover | hardcover
    val selectedFileUri: Uri? = null,
    val selectedFileName: String? = null,
    val selectedFileMime: String? = null,
    val selectedFileSizeKb: Int? = null,
    val customerName: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val isLoadingRates: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val submittedOrder: PrintOrderResponse? = null,
    val myOrders: List<MyPrintOrderItem> = emptyList(),
    val isLoadingMyOrders: Boolean = false
) {
    val activeRule: PrintRateRule
        get() = rates.firstOrNull { it.printType == selectedType }
            ?: rates.firstOrNull()
            ?: defaultPrintRates().first()

    val estimatedSubtotal: Double
        get() {
            val r = activeRule
            val paperFactor = r.paperMultipliers[paperType] ?: 1.0
            val opts = r.extraOptions
            val raw = when (r.printType) {
                "banner" -> {
                    val w = widthFt.toDoubleOrNull()?.coerceAtLeast(0.5) ?: 4.0
                    val h = heightFt.toDoubleOrNull()?.coerceAtLeast(0.5) ?: 3.0
                    w * h * r.colorRate * paperFactor * copies.coerceAtLeast(1)
                }
                "visiting_card" -> {
                    val dbPacks = opts?.packMultipliers.orEmpty()
                    val packMult = dbPacks.entries.firstOrNull { sizeLabel.contains(it.key) }?.value
                        ?: when {
                            sizeLabel.contains("250") -> 2.2
                            sizeLabel.contains("500") -> 3.8
                            sizeLabel.contains("1000") -> 6.5
                            else -> 1.0
                        }
                    var base = (if (colorMode == "color") r.colorRate else r.bwRate) * packMult * paperFactor
                    if (sides == "double") base *= r.doubleSideFactor
                    base * copies.coerceAtLeast(1)
                }
                "photo" -> {
                    val dbSizes = opts?.sizeMultipliers.orEmpty()
                    val sizeMult = dbSizes.entries.firstOrNull { sizeLabel.contains(it.key, ignoreCase = true) }?.value
                        ?: when {
                            sizeLabel.contains("5x7") -> 1.6
                            sizeLabel.contains("A4") -> 3.2
                            sizeLabel.lowercase().contains("passport") -> 3.5
                            else -> 1.0
                        }
                    r.colorRate * sizeMult * paperFactor * pages.coerceAtLeast(1) * copies.coerceAtLeast(1)
                }
                else -> {
                    val dbSizes = opts?.sizeMultipliers.orEmpty()
                    val sizeMult = dbSizes.entries.firstOrNull { sizeLabel.contains(it.key, ignoreCase = true) }?.value
                        ?: when {
                            sizeLabel.contains("Legal") -> 1.25
                            sizeLabel.contains("A3") -> 2.0
                            sizeLabel.contains("A5") -> 0.75
                            sizeLabel.contains("B5") -> 0.9
                            else -> 1.0
                        }
                    var perPage = (if (colorMode == "color") r.colorRate else r.bwRate) * sizeMult * paperFactor
                    if (sides == "double") perPage *= r.doubleSideFactor
                    var total = perPage * pages.coerceAtLeast(1) * copies.coerceAtLeast(1)
                    if (r.printType == "book") {
                        val dbBind = opts?.bindingFees.orEmpty()
                        val bindFee = dbBind[binding] ?: when (binding) {
                            "spiral" -> 30.0
                            "softcover" -> 50.0
                            "hardcover" -> 120.0
                            else -> 0.0
                        }
                        total += bindFee * copies
                    }
                    total
                }
            }
            return maxOf(r.minOrderAmount, kotlin.math.round(raw * 100.0) / 100.0)
        }

    val deliveryFee: Double
        get() = if (estimatedSubtotal >= activeRule.freeDeliveryAbove) 0.0 else activeRule.deliveryFee

    val totalPrice: Double
        get() = kotlin.math.round((estimatedSubtotal + deliveryFee) * 100.0) / 100.0
}

fun defaultPrintRates(): List<PrintRateRule> = listOf(
    PrintRateRule(
        printType = "xerox", titleMr = "झेरॉक्स कॉपी", titleEn = "Xerox Copy",
        bwRate = 2.0, colorRate = 8.0, doubleSideFactor = 0.85,
        paperMultipliers = linkedMapOf("normal" to 1.0, "bond" to 1.5, "thick" to 1.8),
        sizes = listOf("A4", "Legal", "A3"),
        minOrderAmount = 10.0, deliveryFee = 20.0, freeDeliveryAbove = 199.0,
        unitLabelMr = "प्रति पान", unitLabelEn = "per page", sortOrder = 1
    ),
    PrintRateRule(
        printType = "document", titleMr = "डॉक्युमेंट प्रिंट", titleEn = "Document Print",
        bwRate = 3.0, colorRate = 12.0, doubleSideFactor = 0.85,
        paperMultipliers = linkedMapOf("normal" to 1.0, "bond" to 1.4, "glossy" to 2.0, "matte" to 1.8),
        sizes = listOf("A4", "Legal", "A3"),
        minOrderAmount = 15.0, deliveryFee = 20.0, freeDeliveryAbove = 199.0,
        unitLabelMr = "प्रति पान", unitLabelEn = "per page", sortOrder = 2
    ),
    PrintRateRule(
        printType = "photo", titleMr = "फोटो प्रिंट", titleEn = "Photo Print",
        bwRate = 15.0, colorRate = 15.0, doubleSideFactor = 1.0,
        paperMultipliers = linkedMapOf("glossy" to 1.0, "matte" to 1.15, "silk" to 1.35),
        sizes = listOf("4x6", "5x7", "A4", "Passport (8 pcs)"),
        minOrderAmount = 20.0, deliveryFee = 20.0, freeDeliveryAbove = 249.0,
        unitLabelMr = "प्रति फोटो", unitLabelEn = "per photo", sortOrder = 3
    ),
    PrintRateRule(
        printType = "book", titleMr = "बुक प्रिंट", titleEn = "Book Print",
        bwRate = 1.5, colorRate = 6.0, doubleSideFactor = 0.80,
        paperMultipliers = linkedMapOf("normal" to 1.0, "bond" to 1.4, "matte" to 1.6),
        sizes = listOf("A4", "A5", "B5"),
        minOrderAmount = 40.0, deliveryFee = 25.0, freeDeliveryAbove = 299.0,
        unitLabelMr = "प्रति पान", unitLabelEn = "per page", sortOrder = 4
    ),
    PrintRateRule(
        printType = "visiting_card", titleMr = "व्हिजिटिंग कार्ड", titleEn = "Visiting Card",
        bwRate = 199.0, colorRate = 249.0, doubleSideFactor = 1.35,
        paperMultipliers = linkedMapOf("matte" to 1.0, "glossy" to 1.15, "textured" to 1.5),
        sizes = listOf("100 Cards", "250 Cards", "500 Cards", "1000 Cards"),
        minOrderAmount = 199.0, deliveryFee = 20.0, freeDeliveryAbove = 399.0,
        unitLabelMr = "प्रति 100 कार्ड", unitLabelEn = "per 100 cards", sortOrder = 5
    ),
    PrintRateRule(
        printType = "banner", titleMr = "बॅनर / फ्लेक्स", titleEn = "Banner / Flex",
        bwRate = 18.0, colorRate = 18.0, doubleSideFactor = 1.0,
        paperMultipliers = linkedMapOf("normal_flex" to 1.0, "star_flex" to 1.65, "vinyl" to 2.5),
        sizes = listOf("3x2 ft", "4x3 ft", "6x3 ft", "8x4 ft", "Custom"),
        minOrderAmount = 90.0, deliveryFee = 30.0, freeDeliveryAbove = 499.0,
        unitLabelMr = "प्रति चौ. फूट", unitLabelEn = "per sq.ft", sortOrder = 6
    )
)

@HiltViewModel
class PrintOrderViewModel @Inject constructor(
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
    private val sharedDataRepository: SharedDataRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrintOrderUiState())
    val uiState: StateFlow<PrintOrderUiState> = _uiState.asStateFlow()

    init {
        val cached = sharedDataRepository.loadPrintRatesCache()
        if (cached.isNotEmpty()) {
            val curRule = cached.first()
            _uiState.update {
                it.copy(
                    rates = cached,
                    selectedType = curRule.printType,
                    paperType = curRule.paperMultipliers.keys.firstOrNull() ?: "normal",
                    sizeLabel = curRule.sizes.firstOrNull() ?: "A4"
                )
            }
        }
        loadRates()
        loadMyOrders()
        prefillUser()
    }

    fun loadMyOrders() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMyOrders = true) }
            runCatching {
                val res = apiService.getMyPrintOrders()
                if (res.isSuccessful && res.body()?.success == true) {
                    _uiState.update { it.copy(myOrders = res.body()?.data.orEmpty()) }
                }
            }
            _uiState.update { it.copy(isLoadingMyOrders = false) }
        }
    }

    private fun loadRates() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRates = true) }
            runCatching {
                val res = apiService.getPrintOrderRates()
                if (res.isSuccessful && res.body()?.success == true) {
                    val list = res.body()?.data.orEmpty()
                    if (list.isNotEmpty()) {
                        sharedDataRepository.savePrintRatesCache(list)
                        _uiState.update { st ->
                            val curRule = list.firstOrNull { it.printType == st.selectedType } ?: list.first()
                            st.copy(
                                rates = list,
                                selectedType = curRule.printType,
                                paperType = if (curRule.paperMultipliers.containsKey(st.paperType)) st.paperType else (curRule.paperMultipliers.keys.firstOrNull() ?: "normal"),
                                sizeLabel = if (curRule.sizes.contains(st.sizeLabel)) st.sizeLabel else (curRule.sizes.firstOrNull() ?: "A4")
                            )
                        }
                    }
                }
            }
            _uiState.update { it.copy(isLoadingRates = false) }
        }
    }

    private fun prefillUser() {
        viewModelScope.launch {
            val name = tokenManager.getUserName().orEmpty()
            val phone = tokenManager.getUserPhone().orEmpty()
            _uiState.update {
                it.copy(
                    customerName = it.customerName.ifBlank { if (name.startsWith("User") && name.contains("_")) "" else name },
                    phone = it.phone.ifBlank { phone.filter { c -> c.isDigit() }.takeLast(10) }
                )
            }
        }
    }

    fun selectPrintType(type: String) {
        val rule = _uiState.value.rates.firstOrNull { it.printType == type } ?: return
        _uiState.update {
            val defaultColor = if (type == "photo" || type == "banner") "color" else "bw"
            val defaultSides = if (type == "book") "double" else "single"
            it.copy(
                selectedType = type,
                colorMode = defaultColor,
                sides = defaultSides,
                paperType = rule.paperMultipliers.keys.firstOrNull() ?: "normal",
                sizeLabel = rule.sizes.firstOrNull() ?: "A4",
                pages = if (type == "book") maxOf(it.pages, 20) else 1,
                copies = 1,
                binding = if (type == "book") "spiral" else "none",
                errorMessage = null
            )
        }
    }

    fun selectColor(mode: String) = _uiState.update { it.copy(colorMode = mode) }
    fun selectSides(sides: String) = _uiState.update { it.copy(sides = sides) }
    fun selectPaper(paper: String) = _uiState.update { it.copy(paperType = paper) }
    fun selectBinding(binding: String) = _uiState.update { it.copy(binding = binding) }

    fun selectSize(size: String) {
        _uiState.update { st ->
            var w = st.widthFt
            var h = st.heightFt
            if (st.selectedType == "banner" && size.contains("x")) {
                val clean = size.lowercase().replace("ft", "").trim()
                val parts = clean.split("x").map { p -> p.trim() }
                if (parts.size == 2 && parts[0].toDoubleOrNull() != null && parts[1].toDoubleOrNull() != null) {
                    w = parts[0]
                    h = parts[1]
                }
            }
            st.copy(sizeLabel = size, widthFt = w, heightFt = h)
        }
    }

    fun setPages(value: Int) = _uiState.update { it.copy(pages = value.coerceIn(1, 5000)) }
    fun setCopies(value: Int) = _uiState.update { it.copy(copies = value.coerceIn(1, 500)) }
    fun setWidthFt(value: String) = _uiState.update { it.copy(widthFt = value.filter { c -> c.isDigit() || c == '.' }.take(6)) }
    fun setHeightFt(value: String) = _uiState.update { it.copy(heightFt = value.filter { c -> c.isDigit() || c == '.' }.take(6)) }
    fun setCustomerName(value: String) = _uiState.update { it.copy(customerName = value) }
    fun setPhone(value: String) = _uiState.update { it.copy(phone = value.filter { c -> c.isDigit() }.take(10)) }
    fun setAddress(value: String) = _uiState.update { it.copy(address = value) }
    fun setNotes(value: String) = _uiState.update { it.copy(notes = value) }
    fun clearError() = _uiState.update { it.copy(errorMessage = null) }
    fun clearSuccess() = _uiState.update { it.copy(submittedOrder = null) }

    fun onFileSelected(context: Context, uri: Uri?) {
        if (uri == null) return
        val cr = context.contentResolver
        val mime = runCatching { cr.getType(uri) }.getOrNull() ?: "application/octet-stream"
        var name = "print_file"
        var sizeKb = 0
        runCatching {
            cr.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) name = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: name
                    if (sizeIdx >= 0 && cursor.getLong(sizeIdx) > 0) {
                        sizeKb = maxOf(1, (cursor.getLong(sizeIdx) / 1024L).toInt())
                    }
                }
            }
        }
        // Guarantee file extension from MIME type when Android picker drops extension
        if (!name.contains(".")) {
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                ?: when {
                    mime.contains("pdf") -> "pdf"
                    mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                    mime.contains("png") -> "png"
                    mime.contains("webp") -> "webp"
                    mime.contains("wordprocessingml") -> "docx"
                    mime.contains("msword") -> "doc"
                    mime.contains("spreadsheetml") -> "xlsx"
                    mime.contains("ms-excel") -> "xls"
                    mime.contains("presentationml") -> "pptx"
                    mime.contains("ms-powerpoint") -> "ppt"
                    else -> ""
                }
            if (ext.isNotEmpty()) name = "$name.$ext"
        }

        _uiState.update {
            it.copy(
                selectedFileUri = uri,
                selectedFileName = name,
                selectedFileMime = mime,
                selectedFileSizeKb = sizeKb,
                errorMessage = null
            )
        }
    }

    fun clearFile() = _uiState.update {
        it.copy(selectedFileUri = null, selectedFileName = null, selectedFileMime = null, selectedFileSizeKb = null)
    }

    private fun parseApiError(errorBody: String?, fallback: String): String {
        if (errorBody.isNullOrBlank()) return fallback
        return runCatching {
            val obj = JSONObject(errorBody)
            obj.optString("message").takeIf { it.isNotBlank() }
                ?: obj.optString("error").takeIf { it.isNotBlank() }
                ?: fallback
        }.getOrDefault(fallback)
    }

    private fun compressImageToWebpIfNeeded(rawBytes: ByteArray, mime: String, fileName: String): Triple<ByteArray, String, String> {
        val isCompressibleImage = mime.startsWith("image/") &&
            !mime.contains("gif") &&
            rawBytes.size > 1_200_000 // > 1.2 MB
        if (!isCompressibleImage) {
            return Triple(rawBytes, mime, fileName)
        }
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            var sample = 1
            val maxDim = 2200
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
                ?: return Triple(rawBytes, mime, fileName)
            val out = ByteArrayOutputStream()
            val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            bmp.compress(fmt, 84, out)
            bmp.recycle()
            val compressed = out.toByteArray()
            if (compressed.size < rawBytes.size) {
                val base = fileName.substringBeforeLast(".")
                Triple(compressed, "image/webp", "$base.webp")
            } else {
                Triple(rawBytes, mime, fileName)
            }
        }.getOrDefault(Triple(rawBytes, mime, fileName))
    }

    fun submitOrder(context: Context, isMarathi: Boolean) {
        val st = _uiState.value
        if (st.phone.length < 10) {
            _uiState.update { it.copy(errorMessage = if (isMarathi) "कृपया १० अंकी मोबाईल नंबर टाका." else "Please enter a valid 10-digit mobile number.") }
            return
        }
        if (st.address.trim().isEmpty()) {
            _uiState.update { it.copy(errorMessage = if (isMarathi) "कृपया डिलिव्हरी पत्ता टाका." else "Please enter your delivery address.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                var uploadedUrl: String? = null
                var uploadedName: String? = st.selectedFileName
                var uploadedKb: Int? = st.selectedFileSizeKb

                if (st.selectedFileUri != null) {
                    val filePart = withContext(Dispatchers.IO) {
                        val cr = context.contentResolver
                        val mime = st.selectedFileMime ?: cr.getType(st.selectedFileUri) ?: "application/octet-stream"
                        val rawBytes = cr.openInputStream(st.selectedFileUri)?.use { it.readBytes() }
                            ?: throw IllegalStateException(if (isMarathi) "फाइल वाचता आली नाही. कृपया पुन्हा निवडा." else "Could not read file. Please pick again.")
                        val origName = st.selectedFileName ?: "print_file.pdf"
                        val (finalBytes, finalMime, finalName) = compressImageToWebpIfNeeded(rawBytes, mime, origName)
                        val maxMb = com.hingoli.core.config.HingoliRemoteConfigStore.current.printSettings.maxUploadMb.coerceAtLeast(1)
                        if (finalBytes.size > maxMb * 1024 * 1024) {
                            throw IllegalStateException(if (isMarathi) "फाइल $maxMb MB पेक्षा मोठी आहे. कृपया छोटी फाइल निवडा." else "File exceeds $maxMb MB limit.")
                        }
                        uploadedName = finalName
                        uploadedKb = maxOf(1, finalBytes.size / 1024)
                        val body = finalBytes.toRequestBody(finalMime.toMediaTypeOrNull())
                        MultipartBody.Part.createFormData("file", finalName, body)
                    }
                    val upRes = apiService.uploadPrintFile(filePart)
                    if (upRes.isSuccessful && upRes.body()?.success == true) {
                        val up = upRes.body()?.data
                        uploadedUrl = up?.fileUrl
                        uploadedName = up?.fileName ?: uploadedName
                        uploadedKb = up?.fileSizeKb ?: uploadedKb
                    } else {
                        val rawErr = runCatching { upRes.errorBody()?.string() }.getOrNull()
                        val defaultMsg = when (upRes.code()) {
                            413 -> if (isMarathi) "फाइल खूप मोठी आहे (कमाल 50 MB). कृपया छोटी फाइल किंवा कंप्रेस PDF वापरा." else "File too large (max 50 MB)."
                            else -> if (isMarathi) "फाइल अपलोड करता आली नाही. PDF, JPG, PNG, DOC, DOCX फाइल वापरा." else "File upload failed."
                        }
                        val msg = upRes.body()?.message ?: parseApiError(rawErr, defaultMsg)
                        _uiState.update { it.copy(isSubmitting = false, errorMessage = msg) }
                        return@launch
                    }
                }

                val req = PrintOrderRequest(
                    printType = st.selectedType,
                    colorMode = st.colorMode,
                    sides = st.sides,
                    paperType = st.paperType,
                    sizeLabel = st.sizeLabel,
                    pages = st.pages,
                    copies = st.copies,
                    widthFt = if (st.selectedType == "banner") st.widthFt.toDoubleOrNull() else null,
                    heightFt = if (st.selectedType == "banner") st.heightFt.toDoubleOrNull() else null,
                    binding = if (st.selectedType == "book") st.binding else "none",
                    fileUrl = uploadedUrl,
                    fileName = uploadedName,
                    fileSizeKb = uploadedKb,
                    customerName = st.customerName.trim().ifBlank { null },
                    phone = st.phone,
                    address = st.address.trim(),
                    notes = st.notes.trim().ifBlank { null }
                )

                val res = apiService.createPrintOrder(req)
                val orderData = res.body()?.data
                if (res.isSuccessful && res.body()?.success == true && orderData != null) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submittedOrder = orderData,
                            selectedFileUri = null,
                            selectedFileName = null,
                            selectedFileMime = null,
                            selectedFileSizeKb = null,
                            notes = ""
                        )
                    }
                    loadMyOrders()
                } else {
                    val rawErr = runCatching { res.errorBody()?.string() }.getOrNull()
                    val msg = res.body()?.message ?: parseApiError(
                        rawErr,
                        if (isMarathi) "ऑर्डर सबमिट करता आली नाही. पुन्हा प्रयत्न करा." else "Could not submit order. Please try again."
                    )
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = e.message?.takeIf { m -> m.isNotBlank() }
                            ?: if (isMarathi) "नेटवर्क त्रुटी: कृपया पुन्हा प्रयत्न करा." else "Network error"
                    )
                }
            }
        }
    }
}
