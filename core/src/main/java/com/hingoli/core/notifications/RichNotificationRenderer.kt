package com.hingoli.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.core.app.NotificationCompat
import androidx.core.text.HtmlCompat
import com.hingoli.core.R
import java.net.HttpURLConnection
import java.net.URL

/**
 * Shared 9-template Rich Custom Notification renderer for Hingoli Connect & Hingoli Connect Partner.
 *
 * Supports:
 *   STANDARD (BigText/BigPicture), COUNTDOWN_CARD, PROMO_HERO, ALERT_HIGHLIGHT,
 *   INBOX_LIST (up to 7 HTML lines), FLASH_DEAL, COUPON_DROP, PROGRESS_TRACKER, PHOTO_STRIP.
 *
 * Auto Light/Dark mode via res/values + res/values-night + DecoratedCustomViewStyle on Android 12+.
 */
object RichNotificationRenderer {
    private const val TAG = "RichNotifRenderer"

    fun ensureChannel(
        context: Context,
        channelId: String = RichNotificationPayload.DEFAULT_CHANNEL_ID,
        channelName: String = RichNotificationPayload.DEFAULT_CHANNEL_NAME
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(channelId) == null) {
                val ch = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Rich offers, deals, live timers & updates from Hingoli Connect"
                    enableVibration(true)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    /**
     * Call from FirebaseMessagingService (background IO thread) to download bitmaps & display immediately.
     */
    fun show(
        context: Context,
        payload: RichNotificationPayload,
        targetActivityClass: Class<*>,
        @DrawableRes smallIconRes: Int
    ) {
        ensureChannel(context, payload.channelId)

        val bannerBmp = payload.bannerUrl?.let { downloadBitmap(it, maxDim = 900) }
        val stripBmps = if (payload.template == RichNotificationTemplate.PHOTO_STRIP) {
            payload.imageUrls.take(3).mapNotNull { downloadBitmap(it, maxDim = 400) }
        } else emptyList()

        val titleSpan = HtmlCompat.fromHtml(payload.titleHtml, HtmlCompat.FROM_HTML_MODE_COMPACT)
        val bodySpan = HtmlCompat.fromHtml(payload.bodyHtml, HtmlCompat.FROM_HTML_MODE_COMPACT)

        val contentIntent = buildTapPendingIntent(
            context = context,
            requestCode = payload.notificationId * 10,
            targetActivityClass = targetActivityClass,
            deepLink = payload.deepLink,
            notifId = payload.notificationId
        )

        val builder = NotificationCompat.Builder(context, payload.channelId)
            .setSmallIcon(smallIconRes)
            .setColor(payload.accentColor)
            .setContentTitle(titleSpan)
            .setContentText(bodySpan)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        if (payload.template == RichNotificationTemplate.STANDARD) {
            if (bannerBmp != null) {
                builder.setLargeIcon(bannerBmp)
                builder.setStyle(
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(bannerBmp)
                        .bigLargeIcon(null as Bitmap?)
                        .setBigContentTitle(titleSpan)
                        .setSummaryText(bodySpan)
                )
            } else {
                builder.setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(bodySpan)
                        .setBigContentTitle(titleSpan)
                )
            }
            payload.action1?.let { a1 ->
                builder.addAction(0, a1.label, buildActionPendingIntent(context, payload.notificationId * 10 + 1, targetActivityClass, payload.notificationId, a1))
            }
            payload.action2?.let { a2 ->
                builder.addAction(0, a2.label, buildActionPendingIntent(context, payload.notificationId * 10 + 2, targetActivityClass, payload.notificationId, a2))
            }
        } else {
            val collapsed = buildCollapsedView(context, payload, titleSpan, bodySpan, bannerBmp ?: stripBmps.firstOrNull())
            val expanded = buildExpandedView(context, payload, titleSpan, bodySpan, bannerBmp, stripBmps, targetActivityClass)

            builder.setCustomContentView(collapsed)
            builder.setCustomBigContentView(expanded)
            // DecoratedCustomViewStyle wraps cleanly with native rounded frame & expand chevron (Android 12+)
            builder.setStyle(NotificationCompat.DecoratedCustomViewStyle())
        }

        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(payload.notificationId, builder.build())
        }.onFailure { err ->
            Log.e(TAG, "Custom RemoteViews notify failed, falling back to plain BigText: ${err.message}")
            val fallback = NotificationCompat.Builder(context, payload.channelId)
                .setSmallIcon(smallIconRes)
                .setColor(payload.accentColor)
                .setContentTitle(titleSpan)
                .setContentText(bodySpan)
                .setStyle(NotificationCompat.BigTextStyle().bigText(bodySpan))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(payload.notificationId, fallback)
        }
    }

    private fun buildCollapsedView(
        context: Context,
        p: RichNotificationPayload,
        titleSpan: CharSequence,
        bodySpan: CharSequence,
        thumb: Bitmap?
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.hc_notif_collapsed)
        rv.setInt(R.id.hc_col_stripe, "setColorFilter", p.accentColor)
        rv.setTextViewText(R.id.hc_col_title, titleSpan)
        rv.setTextViewText(R.id.hc_col_body, bodySpan)

        if (!p.badgeText.isNullOrBlank()) {
            rv.setViewVisibility(R.id.hc_col_badge_wrap, View.VISIBLE)
            rv.setInt(R.id.hc_col_badge_bg, "setColorFilter", p.badgeColor)
            rv.setTextViewText(R.id.hc_col_badge_text, p.badgeText)
        } else {
            rv.setViewVisibility(R.id.hc_col_badge_wrap, View.GONE)
        }

        if (thumb != null) {
            rv.setViewVisibility(R.id.hc_col_thumb, View.VISIBLE)
            rv.setImageViewBitmap(R.id.hc_col_thumb, thumb)
        } else {
            rv.setViewVisibility(R.id.hc_col_thumb, View.GONE)
        }
        return rv
    }

    private fun buildExpandedView(
        context: Context,
        p: RichNotificationPayload,
        titleSpan: CharSequence,
        bodySpan: CharSequence,
        bannerBmp: Bitmap?,
        stripBmps: List<Bitmap>,
        targetActivityClass: Class<*>
    ): RemoteViews {
        val layoutRes = when (p.template) {
            RichNotificationTemplate.COUNTDOWN_CARD -> R.layout.hc_notif_countdown
            RichNotificationTemplate.PROMO_HERO -> R.layout.hc_notif_promo_hero
            RichNotificationTemplate.ALERT_HIGHLIGHT -> R.layout.hc_notif_alert_highlight
            RichNotificationTemplate.INBOX_LIST -> R.layout.hc_notif_inbox_list
            RichNotificationTemplate.FLASH_DEAL -> R.layout.hc_notif_flash_deal
            RichNotificationTemplate.COUPON_DROP -> R.layout.hc_notif_coupon_drop
            RichNotificationTemplate.PROGRESS_TRACKER -> R.layout.hc_notif_progress_tracker
            RichNotificationTemplate.PHOTO_STRIP -> R.layout.hc_notif_photo_strip
            RichNotificationTemplate.STANDARD -> R.layout.hc_notif_countdown
        }
        val rv = RemoteViews(context.packageName, layoutRes)

        rv.setTextViewText(R.id.hc_title, titleSpan)
        if (p.template != RichNotificationTemplate.INBOX_LIST) {
            rv.setTextViewText(R.id.hc_body, bodySpan)
        }

        // Badge pill
        if (!p.badgeText.isNullOrBlank()) {
            rv.setViewVisibility(R.id.hc_badge_wrap, View.VISIBLE)
            rv.setInt(R.id.hc_badge_bg, "setColorFilter", p.badgeColor)
            rv.setTextViewText(R.id.hc_badge_text, p.badgeText)
        } else {
            rv.setViewVisibility(R.id.hc_badge_wrap, View.GONE)
        }

        // Template-specific bindings
        when (p.template) {
            RichNotificationTemplate.COUNTDOWN_CARD -> {
                if (bannerBmp != null) {
                    rv.setViewVisibility(R.id.hc_banner, View.VISIBLE)
                    rv.setImageViewBitmap(R.id.hc_banner, bannerBmp)
                }
                bindChronometer(rv, R.id.hc_timer_wrap, R.id.hc_timer_label, R.id.hc_chronometer, p.countdownEndMs, p.timerLabel)
            }
            RichNotificationTemplate.PROMO_HERO -> {
                if (bannerBmp != null) {
                    rv.setViewVisibility(R.id.hc_hero_wrap, View.VISIBLE)
                    rv.setImageViewBitmap(R.id.hc_banner, bannerBmp)
                    rv.setViewVisibility(R.id.hc_hero_fallback_badge_row, View.GONE)
                } else {
                    rv.setViewVisibility(R.id.hc_hero_wrap, View.GONE)
                    if (!p.badgeText.isNullOrBlank()) {
                        rv.setViewVisibility(R.id.hc_hero_fallback_badge_row, View.VISIBLE)
                        rv.setTextViewText(R.id.hc_hero_fallback_badge, p.badgeText)
                        rv.setTextColor(R.id.hc_hero_fallback_badge, p.badgeColor)
                    }
                }
                bindChronometer(rv, R.id.hc_timer_wrap, R.id.hc_timer_label, R.id.hc_chronometer, p.countdownEndMs, p.timerLabel)
            }
            RichNotificationTemplate.ALERT_HIGHLIGHT -> {
                rv.setInt(R.id.hc_alert_stripe, "setColorFilter", p.accentColor)
                if (bannerBmp != null) {
                    rv.setViewVisibility(R.id.hc_banner, View.VISIBLE)
                    rv.setImageViewBitmap(R.id.hc_banner, bannerBmp)
                }
                val remMs = p.countdownEndMs - System.currentTimeMillis()
                if (remMs > 1_000L) {
                    rv.setViewVisibility(R.id.hc_chronometer, View.VISIBLE)
                    rv.setChronometer(R.id.hc_chronometer, SystemClock.elapsedRealtime() + remMs, null, true)
                    rv.setChronometerCountDown(R.id.hc_chronometer, true)
                }
            }
            RichNotificationTemplate.INBOX_LIST -> {
                val ids = intArrayOf(
                    R.id.hc_inbox_line1, R.id.hc_inbox_line2, R.id.hc_inbox_line3,
                    R.id.hc_inbox_line4, R.id.hc_inbox_line5, R.id.hc_inbox_line6,
                    R.id.hc_inbox_line7
                )
                val lines = p.inboxLinesHtml.ifEmpty {
                    p.bodyHtml.split("\n").map { it.trim() }.filter { it.isNotBlank() }.take(7)
                }
                ids.forEachIndexed { idx, viewId ->
                    val rawLine = lines.getOrNull(idx)
                    if (!rawLine.isNullOrBlank()) {
                        rv.setViewVisibility(viewId, View.VISIBLE)
                        rv.setTextViewText(viewId, HtmlCompat.fromHtml(rawLine, HtmlCompat.FROM_HTML_MODE_COMPACT))
                    } else {
                        rv.setViewVisibility(viewId, View.GONE)
                    }
                }
                if (!p.inboxSummary.isNullOrBlank()) {
                    rv.setViewVisibility(R.id.hc_inbox_summary, View.VISIBLE)
                    rv.setTextViewText(R.id.hc_inbox_summary, p.inboxSummary)
                }
            }
            RichNotificationTemplate.FLASH_DEAL -> {
                if (bannerBmp != null) {
                    rv.setViewVisibility(R.id.hc_deal_img_wrap, View.VISIBLE)
                    rv.setImageViewBitmap(R.id.hc_banner, bannerBmp)
                } else {
                    rv.setViewVisibility(R.id.hc_deal_img_wrap, View.GONE)
                }
                rv.setTextViewText(R.id.hc_deal_new_price, p.newPrice.orEmpty())
                if (!p.oldPrice.isNullOrBlank()) {
                    rv.setViewVisibility(R.id.hc_deal_old_price, View.VISIBLE)
                    val strike = android.text.SpannableString(p.oldPrice).apply {
                        setSpan(
                            android.text.style.StrikethroughSpan(),
                            0,
                            length,
                            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                    }
                    rv.setTextViewText(R.id.hc_deal_old_price, strike)
                }
                bindChronometer(rv, R.id.hc_timer_wrap, R.id.hc_timer_label, R.id.hc_chronometer, p.countdownEndMs, p.timerLabel)
            }
            RichNotificationTemplate.COUPON_DROP -> {
                rv.setTextViewText(R.id.hc_coupon_code, p.couponCode ?: "HINGOLI")
                bindChronometer(rv, R.id.hc_timer_wrap, R.id.hc_timer_label, R.id.hc_chronometer, p.countdownEndMs, p.timerLabel)
            }
            RichNotificationTemplate.PROGRESS_TRACKER -> {
                rv.setProgressBar(R.id.hc_progress_bar, 100, p.progressPercent, false)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    rv.setColorStateList(R.id.hc_progress_bar, "setProgressTintList", ColorStateList.valueOf(p.accentColor))
                }
                rv.setTextViewText(R.id.hc_progress_stage, p.progressStage ?: "${p.progressPercent}%")
                bindChronometer(rv, R.id.hc_timer_wrap, R.id.hc_timer_label, R.id.hc_chronometer, p.countdownEndMs, p.timerLabel)
            }
            RichNotificationTemplate.PHOTO_STRIP -> {
                if (stripBmps.isNotEmpty()) {
                    rv.setViewVisibility(R.id.hc_strip_row, View.VISIBLE)
                    val sIds = intArrayOf(R.id.hc_strip_img1, R.id.hc_strip_img2, R.id.hc_strip_img3)
                    sIds.forEachIndexed { idx, imgId ->
                        val bmp = stripBmps.getOrNull(idx)
                        if (bmp != null) {
                            rv.setViewVisibility(imgId, View.VISIBLE)
                            rv.setImageViewBitmap(imgId, bmp)
                        } else {
                            rv.setViewVisibility(imgId, View.GONE)
                        }
                    }
                }
            }
            RichNotificationTemplate.STANDARD -> Unit
        }

        // Bind 1-2 CTA buttons identically across all custom templates
        val secondaryBgColor = context.getColor(R.color.hc_notif_btn_secondary_bg)
        if (p.action1 != null || p.action2 != null) {
            rv.setViewVisibility(R.id.hc_cta_row, View.VISIBLE)
            p.action1?.let { a1 ->
                rv.setViewVisibility(R.id.hc_cta1_wrap, View.VISIBLE)
                rv.setInt(R.id.hc_cta1_bg, "setColorFilter", p.accentColor)
                rv.setTextViewText(R.id.hc_cta1_text, a1.label)
                rv.setOnClickPendingIntent(
                    R.id.hc_cta1_wrap,
                    buildActionPendingIntent(context, p.notificationId * 10 + 1, targetActivityClass, p.notificationId, a1)
                )
            }
            p.action2?.let { a2 ->
                rv.setViewVisibility(R.id.hc_cta2_wrap, View.VISIBLE)
                rv.setInt(R.id.hc_cta2_bg, "setColorFilter", secondaryBgColor)
                rv.setTextViewText(R.id.hc_cta2_text, a2.label)
                rv.setOnClickPendingIntent(
                    R.id.hc_cta2_wrap,
                    buildActionPendingIntent(context, p.notificationId * 10 + 2, targetActivityClass, p.notificationId, a2)
                )
            }
        } else {
            rv.setViewVisibility(R.id.hc_cta_row, View.GONE)
        }

        return rv
    }

    private fun bindChronometer(
        rv: RemoteViews,
        wrapId: Int,
        labelId: Int,
        chronoId: Int,
        endTimeMs: Long,
        label: String
    ) {
        val remainingMs = endTimeMs - System.currentTimeMillis()
        if (remainingMs > 1_000L) {
            rv.setViewVisibility(wrapId, View.VISIBLE)
            rv.setTextViewText(labelId, label)
            rv.setChronometer(chronoId, SystemClock.elapsedRealtime() + remainingMs, null, true)
            rv.setChronometerCountDown(chronoId, true)
        } else {
            rv.setViewVisibility(wrapId, View.GONE)
        }
    }

    private fun buildTapPendingIntent(
        context: Context,
        requestCode: Int,
        targetActivityClass: Class<*>,
        deepLink: String?,
        notifId: Int
    ): PendingIntent {
        val intent = Intent(context, targetActivityClass).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!deepLink.isNullOrBlank()) {
                putExtra("deepLink", deepLink)
                runCatching { data = Uri.parse(deepLink) }
            }
            putExtra("notification_id", notifId)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildActionPendingIntent(
        context: Context,
        requestCode: Int,
        targetActivityClass: Class<*>,
        notifId: Int,
        action: RichNotificationAction
    ): PendingIntent {
        return when (action.type) {
            RichCtaActionType.COPY_CODE -> {
                val i = Intent(context, RichNotificationActionReceiver::class.java).apply {
                    this.action = RichNotificationActionReceiver.ACTION_COPY_CODE
                    putExtra(RichNotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
                    putExtra(RichNotificationActionReceiver.EXTRA_COUPON_CODE, action.value)
                    putExtra(RichNotificationActionReceiver.EXTRA_DISMISS, action.dismissOnTap)
                }
                PendingIntent.getBroadcast(context, requestCode, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            RichCtaActionType.DISMISS -> {
                val i = Intent(context, RichNotificationActionReceiver::class.java).apply {
                    this.action = RichNotificationActionReceiver.ACTION_DISMISS
                    putExtra(RichNotificationActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
                }
                PendingIntent.getBroadcast(context, requestCode, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            RichCtaActionType.URL -> {
                val safeUri = runCatching { Uri.parse(action.value) }.getOrNull()
                if (safeUri != null && (safeUri.scheme == "https" || safeUri.scheme == "http")) {
                    val i = Intent(Intent.ACTION_VIEW, safeUri).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    PendingIntent.getActivity(context, requestCode, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                } else {
                    buildTapPendingIntent(context, requestCode, targetActivityClass, action.value, notifId)
                }
            }
            RichCtaActionType.CALL -> {
                val digits = action.value.filter { it.isDigit() || it == '+' }
                val i = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                PendingIntent.getActivity(context, requestCode, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            RichCtaActionType.DEEP_LINK -> buildTapPendingIntent(
                context = context,
                requestCode = requestCode,
                targetActivityClass = targetActivityClass,
                deepLink = action.value,
                notifId = notifId
            )
        }
    }

    private fun downloadBitmap(urlStr: String, maxDim: Int = 900): Bitmap? {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                instanceFollowRedirects = true
                doInput = true
            }
            conn.connect()
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val bytes = conn.inputStream.use { it.readBytes() }
            conn.disconnect()
            if (bytes.isEmpty()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }.onFailure {
            Log.w(TAG, "Banner download failed ($urlStr): ${it.message}")
        }.getOrNull()
    }
}
