package com.hingoli.hub.ui.print

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.api.TokenManager
import com.hingoli.hub.data.model.PrintOrderRequest
import com.hingoli.hub.data.model.PrintOrderResponse
import com.hingoli.hub.data.model.PrintRateRule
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
    val selectedFileSizeKb: Int? = null,
    val customerName: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val isLoadingRates: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val submittedOrder: PrintOrderResponse? = null
) {
    val activeRule: PrintRateRule
        get() = rates.firstOrNull { it.printType == selectedType } ?: rates.first()

    val estimatedSubtotal: Double
        get() {
            val r = activeRule
            val paperFactor = r.paperMultipliers[paperType] ?: 1.0
            val raw = when (r.printType) {
                "banner" -> {
                    val w = widthFt.toDoubleOrNull()?.coerceAtLeast(0.5) ?: 4.0
                    val h = heightFt.toDoubleOrNull()?.coerceAtLeast(0.5) ?: 3.0
                    w * h * r.colorRate * paperFactor * copies.coerceAtLeast(1)
                }
                "visiting_card" -> {
                    val packMult = when {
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
                    val sizeMult = when {
                        sizeLabel.contains("5x7") -> 1.6
                        sizeLabel.contains("A4") -> 3.2
                        sizeLabel.lowercase().contains("passport") -> 3.5
                        else -> 1.0
                    }
                    r.colorRate * sizeMult * paperFactor * pages.coerceAtLeast(1) * copies.coerceAtLeast(1)
                }
                else -> {
                    val sizeMult = when {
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
                        total += when (binding) {
                            "spiral" -> 30.0 * copies
                            "softcover" -> 50.0 * copies
                            "hardcover" -> 120.0 * copies
                            else -> 0.0
                        }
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
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrintOrderUiState())
    val uiState: StateFlow<PrintOrderUiState> = _uiState.asStateFlow()

    init {
        loadRates()
        prefillUser()
    }

    private fun loadRates() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRates = true) }
            runCatching {
                val res = apiService.getPrintOrderRates()
                if (res.isSuccessful && res.body()?.success == true) {
                    val list = res.body()?.data.orEmpty()
                    if (list.isNotEmpty()) {
                        _uiState.update { st ->
                            val curRule = list.firstOrNull { it.printType == st.selectedType } ?: list.first()
                            st.copy(
                                rates = list,
                                selectedType = curRule.printType,
                                paperType = curRule.paperMultipliers.keys.firstOrNull() ?: "normal",
                                sizeLabel = curRule.sizes.firstOrNull() ?: "A4"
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
        var name = "print_file"
        var sizeKb = 0
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                    if (sizeIdx >= 0) sizeKb = maxOf(1, (cursor.getLong(sizeIdx) / 1024L).toInt())
                }
            }
        }
        _uiState.update {
            it.copy(
                selectedFileUri = uri,
                selectedFileName = name,
                selectedFileSizeKb = sizeKb,
                errorMessage = null
            )
        }
    }

    fun clearFile() = _uiState.update {
        it.copy(selectedFileUri = null, selectedFileName = null, selectedFileSizeKb = null)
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
                        val mime = cr.getType(st.selectedFileUri) ?: "application/octet-stream"
                        val bytes = cr.openInputStream(st.selectedFileUri)?.use { it.readBytes() }
                            ?: throw IllegalStateException("File read failed")
                        val body = bytes.toRequestBody(mime.toMediaTypeOrNull())
                        MultipartBody.Part.createFormData("file", st.selectedFileName ?: "upload.bin", body)
                    }
                    val upRes = apiService.uploadPrintFile(filePart)
                    if (upRes.isSuccessful && upRes.body()?.success == true) {
                        val up = upRes.body()?.data
                        uploadedUrl = up?.fileUrl
                        uploadedName = up?.fileName ?: uploadedName
                        uploadedKb = up?.fileSizeKb ?: uploadedKb
                    } else {
                        val msg = upRes.body()?.message ?: if (isMarathi) "फाइल अपलोड करता आली नाही (PDF, JPG, PNG, DOC वापरा)." else "File upload failed."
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
                if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submittedOrder = res.body()!!.data,
                            selectedFileUri = null,
                            selectedFileName = null,
                            selectedFileSizeKb = null,
                            notes = ""
                        )
                    }
                } else {
                    val msg = res.body()?.message ?: if (isMarathi) "ऑर्डर सबमिट करता आली नाही. पुन्हा प्रयत्न करा." else "Could not submit order. Please try again."
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = msg) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = if (isMarathi) "नेटवर्क त्रुटी: कृपया पुन्हा प्रयत्न करा." else (e.message ?: "Network error")
                    )
                }
            }
        }
    }
}
