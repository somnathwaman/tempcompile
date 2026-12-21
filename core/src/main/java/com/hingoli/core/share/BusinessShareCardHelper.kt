package com.hingoli.core.share

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.hingoli.core.deeplink.HingoliDeepLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class BusinessShareData(
    val listingId: Long,
    val title: String,
    val categoryName: String = "Local Business",
    val location: String = "Hingoli",
    val phone: String? = null,
    val rating: Double = 0.0,
    val reviewCount: Int = 0,
    val isVerified: Boolean = false,
    val imageUrl: String? = null,
    val description: String? = null,
    val highlights: List<String> = emptyList(),
    val isMarathi: Boolean = true,
    val customShareUrl: String? = null,
    val priceText: String? = null
)

/**
 * Shared high-CTR visual Business Card generator (1080x1350 PNG, 4:5 portrait for WhatsApp Status & Chats).
 * Uses StaticLayout so Marathi (Devanagari) ligatures render cleanly.
 */
object BusinessShareCardHelper {
    private const val CARD_W = 1080
    private const val CARD_H = 1350
    private const val HERO_H = 660f
    private const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.hingoli.hub"

    suspend fun shareBusinessCard(context: Context, data: BusinessShareData) {
        val listingUrl = data.customShareUrl?.takeIf { it.isNotBlank() } ?: HingoliDeepLink.listingUrl(data.listingId)
        val shareCaption = buildCaption(data, listingUrl)

        val imageUri: Uri? = withContext(Dispatchers.IO) {
            runCatching {
                val banner = fetchBitmap(data.imageUrl)
                val bmp = renderCardBitmap(data, banner, listingUrl)
                banner?.recycle()

                val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
                // Clean old cached share cards (> 12 files) so cache stays tiny
                dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(12)?.forEach { it.delete() }
                val outFile = File(dir, "business_${data.listingId.coerceAtLeast(1L)}.png")
                FileOutputStream(outFile).use { fos ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 92, fos)
                }
                bmp.recycle()
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            }.getOrNull()
        }

        withContext(Dispatchers.Main) {
            val sendIntent = if (imageUri != null) {
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, imageUri)
                    putExtra(Intent.EXTRA_TEXT, shareCaption)
                    putExtra(Intent.EXTRA_SUBJECT, "${data.title} — Hingoli Connect")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = android.content.ClipData.newRawUri("Business Card", imageUri)
                }
            } else {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareCaption)
                    putExtra(Intent.EXTRA_SUBJECT, "${data.title} — Hingoli Connect")
                }
            }
            val chooserTitle = if (data.isMarathi) "बिझनेस कार्ड शेअर करा" else "Share Business Card"
            runCatching {
                context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
            }
        }
    }

    private fun buildCaption(data: BusinessShareData, listingUrl: String): String = buildString {
        val cleanTitle = data.title.trim().ifBlank { "Hingoli Business" }
        val verifiedTag = if (data.isVerified) " ✅" else ""
        append("*$cleanTitle*$verifiedTag\n")
        if (data.categoryName.isNotBlank()) {
            append("🏷️ ${data.categoryName}\n")
        }
        if (!data.priceText.isNullOrBlank()) {
            append("💰 ${data.priceText}\n")
        }
        if (data.rating > 0.0) {
            val revTxt = if (data.reviewCount > 0) " (${data.reviewCount})" else ""
            append("⭐ ${String.format(Locale.US, "%.1f", data.rating)}$revTxt\n")
        }
        if (data.location.isNotBlank()) {
            append("📍 ${data.location}\n")
        }
        val cleanPhone = data.phone?.filter { it.isDigit() }?.takeLast(10)
        if (!cleanPhone.isNullOrBlank() && cleanPhone.length == 10) {
            append("📞 +91 $cleanPhone\n")
        }
        if (data.highlights.isNotEmpty()) {
            append("\n📋 ${data.highlights.take(3).joinToString(" • ")}\n")
        }
        append("\n")
        if (data.isMarathi) {
            append("👉 रेट कार्ड, फोटो व थेट कॉलसाठी Hingoli Connect वर पहा:\n")
        } else {
            append("👉 View photos, rate card & call directly on Hingoli Connect:\n")
        }
        append(listingUrl)
        append("\n\n📲 Hingoli Connect App: ")
        append(PLAY_STORE_URL)
    }

    private fun fetchBitmap(rawUrl: String?): Bitmap? {
        val urlStr = rawUrl?.trim().orEmpty()
        if (urlStr.isEmpty() || (!urlStr.startsWith("https://") && !urlStr.startsWith("http://"))) return null
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                instanceFollowRedirects = true
                doInput = true
            }
            conn.inputStream.use { stream ->
                BitmapFactory.decodeStream(stream)
            }.also { conn.disconnect() }
        }.getOrNull()
    }

    private fun renderCardBitmap(
        data: BusinessShareData,
        bannerBitmap: Bitmap?,
        listingUrl: String
    ): Bitmap {
        val bmp = Bitmap.createBitmap(CARD_W, CARD_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Outer subtle slate background
        paint.shader = LinearGradient(
            0f, 0f, CARD_W.toFloat(), CARD_H.toFloat(),
            Color.parseColor("#0F172A"), Color.parseColor("#1E1B4B"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, CARD_W.toFloat(), CARD_H.toFloat(), paint)
        paint.shader = null

        // Inner elevated white business card
        val cardMargin = 32f
        val cardRect = RectF(cardMargin, cardMargin, CARD_W - cardMargin, CARD_H - cardMargin)
        val cardRadius = 44f
        paint.color = Color.WHITE
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, paint)

        // Clip to card shape for top hero banner
        canvas.save()
        val clipPath = Path().apply { addRoundRect(cardRect, cardRadius, cardRadius, Path.Direction.CW) }
        canvas.clipPath(clipPath)

        val heroBottom = cardMargin + HERO_H
        val heroRect = RectF(cardMargin, cardMargin, CARD_W - cardMargin, heroBottom)
        if (bannerBitmap != null && bannerBitmap.width > 0 && bannerBitmap.height > 0) {
            drawCenterCrop(canvas, bannerBitmap, heroRect, paint)
        } else {
            paint.shader = LinearGradient(
                heroRect.left, heroRect.top, heroRect.right, heroRect.bottom,
                Color.parseColor("#1E1B4B"), Color.parseColor("#116DB6"),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(heroRect, paint)
            paint.shader = null
            // Clean watermark monogram when banner image is unavailable
            val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(65, 255, 255, 255)
                textSize = 180f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val letter = data.title.trim().firstOrNull()?.uppercase() ?: "H"
            canvas.drawText(letter, heroRect.centerX(), heroRect.centerY() + 60f, monoPaint)
        }

        // Smooth dark scrim for crisp readability on hero overlay badges
        paint.shader = LinearGradient(
            0f, cardMargin, 0f, heroBottom,
            intArrayOf(Color.argb(120, 15, 23, 42), Color.TRANSPARENT, Color.argb(195, 15, 23, 42)),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(heroRect, paint)
        paint.shader = null

        // Top-left Brand + Verified pill
        val brandText = if (data.isVerified) "Hingoli Connect  ✓ VERIFIED" else "Hingoli Connect"
        drawPill(
            canvas = canvas,
            text = brandText,
            left = cardMargin + 30f,
            top = cardMargin + 30f,
            bgColor = Color.parseColor("#116DB6"),
            textColor = Color.WHITE,
            textSize = 27f,
            bold = true
        )

        // Top-right Rating pill
        if (data.rating > 0.0) {
            val ratingText = "★ ${String.format(Locale.US, "%.1f", data.rating)}" +
                if (data.reviewCount > 0) " (${data.reviewCount})" else ""
            val rtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val w = rtPaint.measureText(ratingText) + 46f
            drawPill(
                canvas = canvas,
                text = ratingText,
                left = CARD_W - cardMargin - 30f - w,
                top = cardMargin + 28f,
                bgColor = Color.WHITE,
                textColor = Color.parseColor("#065F46"),
                textSize = 28f,
                bold = true
            )
        }

        // Category + Price pill pinned near bottom-left of hero image
        if (data.categoryName.isNotBlank()) {
            drawPill(
                canvas = canvas,
                text = data.categoryName,
                left = cardMargin + 30f,
                top = heroBottom - 76f,
                bgColor = Color.parseColor("#EA580C"),
                textColor = Color.WHITE,
                textSize = 26f,
                bold = true
            )
        }
        if (!data.priceText.isNullOrBlank()) {
            val ptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val pw = ptPaint.measureText(data.priceText) + 48f
            drawPill(
                canvas = canvas,
                text = data.priceText,
                left = CARD_W - cardMargin - 30f - pw,
                top = heroBottom - 78f,
                bgColor = Color.parseColor("#065F46"),
                textColor = Color.WHITE,
                textSize = 30f,
                bold = true
            )
        }

        // Content area below hero
        val padX = cardMargin + 44f
        val contentWidth = (CARD_W - cardMargin - 44f - padX).toInt()
        var y = heroBottom + 36f

        // Business Name (StaticLayout handles Marathi Devanagari properly)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleLayout = buildStaticLayout(data.title.ifBlank { "Hingoli Business" }, titlePaint, contentWidth, maxLines = 2)
        canvas.save()
        canvas.translate(padX, y)
        titleLayout.draw(canvas)
        canvas.restore()
        y += titleLayout.height + 18f

        // Location line
        if (data.location.isNotBlank()) {
            val locPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 31f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val locLayout = buildStaticLayout("📍 ${data.location}", locPaint, contentWidth, maxLines = 1)
            canvas.save()
            canvas.translate(padX, y)
            locLayout.draw(canvas)
            canvas.restore()
            y += locLayout.height + 12f
        }

        // Phone line
        val cleanPhone = data.phone?.filter { it.isDigit() }?.takeLast(10)
        if (!cleanPhone.isNullOrBlank() && cleanPhone.length == 10) {
            val phPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F766E")
                textSize = 32f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val phLayout = buildStaticLayout("📞 +91 $cleanPhone", phPaint, contentWidth, maxLines = 1)
            canvas.save()
            canvas.translate(padX, y)
            phLayout.draw(canvas)
            canvas.restore()
            y += phLayout.height + 14f
        }

        // Highlights OR short description
        val footerH = 190f
        val footerTop = CARD_H - cardMargin - footerH
        val remainingSpace = footerTop - y - 16f
        val infoText = when {
            data.highlights.isNotEmpty() -> data.highlights.take(3).joinToString("  •  ")
            !data.description.isNullOrBlank() -> data.description.replace(Regex("\\s+"), " ").trim()
            else -> if (data.isMarathi) "थेट कॉल, चॅट आणि विश्वासू स्थानिक सेवा — हिंगोली कनेक्टवर" else "Direct call, chat & trusted local service on Hingoli Connect"
        }
        if (remainingSpace > 46f) {
            val descPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (data.highlights.isNotEmpty()) Color.parseColor("#312E81") else Color.parseColor("#64748B")
                textSize = 27f
                typeface = Typeface.create(Typeface.DEFAULT, if (data.highlights.isNotEmpty()) Typeface.BOLD else Typeface.NORMAL)
            }
            val maxLines = if (remainingSpace >= 96f) 2 else 1
            val descLayout = buildStaticLayout(infoText, descPaint, contentWidth, maxLines = maxLines)
            canvas.save()
            canvas.translate(padX, y)
            descLayout.draw(canvas)
            canvas.restore()
        }

        // High-CTR Bottom CTA Strip
        val ctaRect = RectF(cardMargin, footerTop, CARD_W - cardMargin, CARD_H - cardMargin)
        paint.shader = LinearGradient(
            ctaRect.left, ctaRect.top, ctaRect.right, ctaRect.bottom,
            Color.parseColor("#EA580C"), Color.parseColor("#F97316"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(ctaRect, paint)
        paint.shader = null

        val ctaMain = if (data.isMarathi) "कॉल • चॅट • रेट कार्ड पहा  →" else "Call • Chat • View Rates  →"
        val ctaMainPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val ctaMainLayout = buildStaticLayout(ctaMain, ctaMainPaint, contentWidth, maxLines = 1, align = Layout.Alignment.ALIGN_CENTER)
        canvas.save()
        canvas.translate(padX, footerTop + 34f)
        ctaMainLayout.draw(canvas)
        canvas.restore()

        val urlPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 255, 255, 255)
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val displayLink = listingUrl.removePrefix("https://")
        val subLine = if (data.isMarathi) "Hingoli Connect अ‍ॅपवर उघडा  |  $displayLink" else "Open on Hingoli Connect  |  $displayLink"
        val subLayout = buildStaticLayout(subLine, urlPaint, contentWidth, maxLines = 1, align = Layout.Alignment.ALIGN_CENTER)
        canvas.save()
        canvas.translate(padX, footerTop + 104f)
        subLayout.draw(canvas)
        canvas.restore()

        canvas.restore() // end card clip
        return bmp
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dst: RectF, paint: Paint) {
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val dstRatio = dst.width() / dst.height()
        val srcRect = if (srcRatio > dstRatio) {
            val newW = (src.height * dstRatio).toInt()
            val left = (src.width - newW) / 2
            Rect(left, 0, left + newW, src.height)
        } else {
            val newH = (src.width / dstRatio).toInt()
            val top = (src.height - newH) / 2
            Rect(0, top, src.width, top + newH)
        }
        canvas.drawBitmap(src, srcRect, dst, paint)
    }

    private fun drawPill(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        bgColor: Int,
        textColor: Int,
        textSize: Float,
        bold: Boolean
    ) {
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        val padH = 24f
        val padV = 12f
        val fm = tp.fontMetrics
        val textH = fm.descent - fm.ascent
        val w = tp.measureText(text) + padH * 2
        val h = textH + padV * 2
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(RectF(left, top, left + w, top + h), h / 2f, h / 2f, bgPaint)
        canvas.drawText(text, left + padH, top + padV - fm.ascent, tp)
    }

    @Suppress("DEPRECATION")
    private fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        maxLines: Int,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout {
        val safeWidth = width.coerceAtLeast(100)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
                .setAlignment(align)
                .setMaxLines(maxLines)
                .setEllipsize(TextUtils.TruncateAt.END)
                .setLineSpacing(4f, 1.08f)
                .build()
        } else {
            StaticLayout(text, paint, safeWidth, align, 1.08f, 4f, false)
        }
    }
}
