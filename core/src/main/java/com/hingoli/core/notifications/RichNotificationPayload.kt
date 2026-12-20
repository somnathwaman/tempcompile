package com.hingoli.core.notifications

import android.graphics.Color
import org.json.JSONArray

enum class RichNotificationTemplate {
    STANDARD,
    COUNTDOWN_CARD,
    PROMO_HERO,
    ALERT_HIGHLIGHT,
    INBOX_LIST,
    FLASH_DEAL,
    COUPON_DROP,
    PROGRESS_TRACKER,
    PHOTO_STRIP;

    companion object {
        fun parse(raw: String?): RichNotificationTemplate =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: STANDARD
    }
}

enum class RichCtaActionType {
    DEEP_LINK,
    URL,
    COPY_CODE,
    CALL,
    DISMISS;

    companion object {
        fun parse(raw: String?): RichCtaActionType = when (raw?.trim()?.lowercase()) {
            "url", "web", "browser" -> URL
            "copy_code", "copy", "coupon" -> COPY_CODE
            "call", "dial", "phone" -> CALL
            "dismiss", "close", "cancel" -> DISMISS
            else -> DEEP_LINK
        }
    }
}

data class RichNotificationAction(
    val label: String,
    val type: RichCtaActionType,
    val value: String,
    val dismissOnTap: Boolean = true
)

data class RichNotificationPayload(
    val notificationId: Int,
    val channelId: String,
    val template: RichNotificationTemplate,
    val titleHtml: String,
    val bodyHtml: String,
    val badgeText: String?,
    val badgeColor: Int,
    val accentColor: Int,
    val bannerUrl: String?,
    val imageUrls: List<String>,
    val deepLink: String?,
    val countdownEndMs: Long,
    val timerLabel: String,
    val inboxLinesHtml: List<String>,
    val inboxSummary: String?,
    val couponCode: String?,
    val oldPrice: String?,
    val newPrice: String?,
    val progressPercent: Int,
    val progressStage: String?,
    val action1: RichNotificationAction?,
    val action2: RichNotificationAction?
) {
    companion object {
        const val DEFAULT_CHANNEL_ID = "hc_rich_notifications"
        const val DEFAULT_CHANNEL_NAME = "Offers, Deals & Updates"

        fun parseColorSafe(raw: String?, fallbackHex: String): Int {
            val cleaned = raw?.trim().orEmpty()
            return try {
                if (cleaned.startsWith("#")) Color.parseColor(cleaned)
                else Color.parseColor(fallbackHex)
            } catch (_: Exception) {
                Color.parseColor(fallbackHex)
            }
        }

        fun isRichPayload(data: Map<String, String>): Boolean {
            val type = data["type"]?.lowercase().orEmpty()
            return type == "rich_notification" || !data["template"].isNullOrBlank()
        }

        fun fromFcmData(data: Map<String, String>): RichNotificationPayload {
            val notifId = data["notification_id"]?.toIntOrNull()
                ?: ((System.currentTimeMillis() and 0x7FFFFFFFL).toInt().takeIf { it > 0 } ?: 71001)
            val channelId = data["channel_id"]?.takeIf { it.isNotBlank() } ?: DEFAULT_CHANNEL_ID
            val template = RichNotificationTemplate.parse(data["template"])
            val titleHtml = data["title_html"]?.takeIf { it.isNotBlank() } ?: data["title"].orEmpty()
            val bodyHtml = data["body_html"]?.takeIf { it.isNotBlank() } ?: data["body"].orEmpty()
            val accentColor = parseColorSafe(data["accent_color"], "#2563EB")
            val badgeColor = parseColorSafe(data["badge_color"], data["accent_color"] ?: "#EA580C")
            val bannerUrl = data["banner_url"]?.takeIf { it.startsWith("http") }
                ?: data["image_url"]?.takeIf { it.startsWith("http") }

            val imageUrls = parseStringList(data["image_urls"]).filter { it.startsWith("http") }.take(3)
            val linesFromJson = parseStringList(data["inbox_lines"])
            val numberedLines = (1..7).mapNotNull { i ->
                data["line_$i"]?.takeIf { it.isNotBlank() }
            }
            val inboxLines = (if (linesFromJson.isNotEmpty()) linesFromJson else numberedLines).take(7)

            val countdownEndMs = when {
                !data["countdown_end_ms"].isNullOrBlank() -> data["countdown_end_ms"]?.toLongOrNull() ?: 0L
                !data["countdown_end_sec"].isNullOrBlank() -> (data["countdown_end_sec"]?.toLongOrNull() ?: 0L) * 1000L
                !data["countdown_seconds"].isNullOrBlank() -> {
                    val secs = data["countdown_seconds"]?.toLongOrNull() ?: 0L
                    if (secs > 0L) System.currentTimeMillis() + secs * 1000L else 0L
                }
                else -> 0L
            }

            val couponCode = data["coupon_code"]?.trim()?.takeIf { it.isNotBlank() }
            val a1 = parseAction(
                label = data["action_1_label"] ?: data["cta_1_label"],
                type = data["action_1_type"] ?: data["cta_1_type"],
                value = data["action_1_value"] ?: data["cta_1_url"] ?: data["deep_link"],
                dismiss = data["action_1_dismiss"]
            )
            val a2 = parseAction(
                label = data["action_2_label"] ?: data["cta_2_label"],
                type = data["action_2_type"] ?: data["cta_2_type"],
                value = data["action_2_value"] ?: data["cta_2_url"],
                dismiss = data["action_2_dismiss"]
            )

            return RichNotificationPayload(
                notificationId = notifId,
                channelId = channelId,
                template = template,
                titleHtml = titleHtml,
                bodyHtml = bodyHtml,
                badgeText = data["badge_text"]?.trim()?.takeIf { it.isNotBlank() },
                badgeColor = badgeColor,
                accentColor = accentColor,
                bannerUrl = bannerUrl,
                imageUrls = imageUrls,
                deepLink = data["deep_link"]?.trim()?.takeIf { it.isNotBlank() },
                countdownEndMs = countdownEndMs,
                timerLabel = data["timer_label"]?.takeIf { it.isNotBlank() } ?: when (template) {
                    RichNotificationTemplate.PROGRESS_TRACKER -> "ETA"
                    RichNotificationTemplate.COUPON_DROP -> "Expires"
                    RichNotificationTemplate.FLASH_DEAL -> "Deal ends"
                    else -> "Ends in"
                },
                inboxLinesHtml = inboxLines,
                inboxSummary = data["inbox_summary"]?.takeIf { it.isNotBlank() },
                couponCode = couponCode,
                oldPrice = data["old_price"]?.takeIf { it.isNotBlank() },
                newPrice = data["new_price"]?.takeIf { it.isNotBlank() },
                progressPercent = (data["progress_percent"]?.toIntOrNull() ?: 0).coerceIn(0, 100),
                progressStage = data["progress_stage"]?.takeIf { it.isNotBlank() },
                action1 = a1,
                action2 = a2
            )
        }

        private fun parseAction(label: String?, type: String?, value: String?, dismiss: String?): RichNotificationAction? {
            val cleanLabel = label?.trim().orEmpty()
            if (cleanLabel.isEmpty()) return null
            val actionType = RichCtaActionType.parse(type)
            val cleanVal = value?.trim().orEmpty()
            if (actionType != RichCtaActionType.DISMISS && cleanVal.isEmpty()) return null
            return RichNotificationAction(
                label = cleanLabel,
                type = actionType,
                value = cleanVal,
                dismissOnTap = dismiss?.equals("false", ignoreCase = true) != true
            )
        }

        private fun parseStringList(raw: String?): List<String> {
            val s = raw?.trim().orEmpty()
            if (s.isEmpty()) return emptyList()
            if (s.startsWith("[")) {
                return runCatching {
                    val arr = JSONArray(s)
                    (0 until arr.length()).mapNotNull { idx ->
                        arr.optString(idx)?.trim()?.takeIf { it.isNotBlank() }
                    }
                }.getOrDefault(emptyList())
            }
            return s.split(",").map { it.trim() }.filter { it.isNotBlank() }
        }
    }
}
