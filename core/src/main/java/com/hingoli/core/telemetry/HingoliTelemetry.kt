package com.hingoli.core.telemetry

/**
 * Dependency-free shared telemetry contract for Hingoli Connect & Partner apps.
 * Apps install a FirebaseAnalytics + FirebaseCrashlytics sink inside Application.onCreate().
 *
 * Privacy guard: NEVER pass phone numbers, passwords, tokens, Aadhaar/PAN, or full addresses
 * into userId, event params, or custom keys. Use opaque IDs (e.g. "customer_12", "partner_17").
 */
interface TelemetrySink {
    fun logScreen(screenName: String, params: Map<String, Any?> = emptyMap())
    fun logEvent(name: String, params: Map<String, Any?> = emptyMap())
    fun recordError(tag: String, throwable: Throwable, attributes: Map<String, Any?> = emptyMap())
    fun logBreadcrumb(message: String)
    fun setUser(hcType: String, opaqueId: Long, role: String? = null)
    fun clearUser()
    fun setKey(key: String, value: String)
}

object HingoliTelemetry {

    @Volatile
    private var sink: TelemetrySink? = null

    fun install(impl: TelemetrySink) {
        sink = impl
    }

    fun logScreen(screenName: String, params: Map<String, Any?> = emptyMap()) {
        val clean = screenName.trim().ifBlank { return }
        runCatching { sink?.logScreen(clean, params) }
    }

    fun logEvent(name: String, params: Map<String, Any?> = emptyMap()) {
        val clean = sanitizeKey(name)
        if (clean.isBlank()) return
        runCatching { sink?.logEvent(clean, params) }
    }

    fun recordError(tag: String, throwable: Throwable, attributes: Map<String, Any?> = emptyMap()) {
        runCatching { sink?.recordError(sanitizeKey(tag).ifBlank { "app_error" }, throwable, attributes) }
    }

    fun recordMessageError(tag: String, message: String, attributes: Map<String, Any?> = emptyMap()) {
        recordError(tag, TelemetryIssueException("[$tag] ${message.take(180)}"), attributes)
    }

    fun logBreadcrumb(message: String) {
        runCatching { sink?.logBreadcrumb(message.take(180)) }
    }

    fun setUser(hcType: String, opaqueId: Long, role: String? = null) {
        if (opaqueId <= 0L) return
        runCatching { sink?.setUser(hcType, opaqueId, role) }
    }

    fun clearUser() {
        runCatching { sink?.clearUser() }
    }

    fun setKey(key: String, value: String) {
        runCatching { sink?.setKey(sanitizeKey(key), value.take(100)) }
    }

    /**
     * Normalizes dynamic REST path segments so errors group cleanly in Crashlytics/Analytics:
     * e.g. "/api/v1/calls/56/answer" -> "/calls/{id}/answer".
     */
    fun normalizePath(rawPath: String): String {
        val withoutPrefix = rawPath.removePrefix("/api/v1").removePrefix("/hingoliconnect/api/v1")
        return withoutPrefix
            .split('/')
            .joinToString("/") { seg ->
                when {
                    seg.isBlank() -> seg
                    seg.all { it.isDigit() } -> "{id}"
                    seg.startsWith("HC") && seg.length >= 6 && seg.drop(2).any { it.isDigit() } -> "{order}"
                    seg.length > 24 -> "{token}"
                    else -> seg
                }
            }
            .ifBlank { "/" }
            .take(80)
    }

    fun sanitizeKey(raw: String): String {
        return raw.lowercase()
            .replace(Regex("[^a-z0-9_]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(40)
    }

    object Events {
        const val APP_START = "app_start"
        const val APP_ERROR = "app_error"
        const val API_ERROR = "api_error"
        const val NETWORK_ERROR = "network_error"

        const val LOGIN_SUCCESS = "login_success"
        const val LOGIN_FAILED = "login_failed"
        const val LOGOUT = "logout"

        const val CALL_INITIATE = "call_initiate"
        const val CALL_INCOMING = "call_incoming"
        const val CALL_ANSWERED = "call_answered"
        const val CALL_CONNECTED = "call_connected"
        const val CALL_FAILED = "call_failed"
        const val CALL_ENDED = "call_ended"

        const val RIDE_BOOKED = "ride_booked"
        const val RIDE_ACCEPTED = "ride_accepted"
        const val RIDE_ACCEPT_CONFLICT = "ride_accept_conflict"
        const val RIDE_CANCELLED = "ride_cancelled"
        const val DUTY_TOGGLED = "duty_toggled"

        const val ORDER_PLACED = "order_placed"
        const val LISTING_CREATED = "listing_created"
        const val CHAT_OPENED = "chat_opened"
        const val CHAT_SENT = "chat_sent"

        const val FCM_RECEIVED = "fcm_received"
        const val FCM_TOKEN_REGISTERED = "fcm_token_registered"
        const val PERMISSION_RESULT = "permission_result"
        const val NOTIFICATION_BLOCKED = "notification_blocked"
    }
}

class TelemetryIssueException(message: String) : RuntimeException(message)
