package com.hingoli.hub.util

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.hingoli.core.telemetry.HingoliTelemetry
import com.hingoli.core.telemetry.TelemetrySink
import com.hingoli.hub.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Firebase Analytics + Crashlytics sink for Hingoli Connect (:consumer-app).
 * Both services are free unlimited on Spark & Blaze and add zero load on Oracle MySQL.
 */
class FirebaseTelemetrySink(context: Context) : TelemetrySink {

    private val analytics: FirebaseAnalytics? = runCatching {
        FirebaseAnalytics.getInstance(context.applicationContext)
    }.getOrNull()

    private val crashlytics: FirebaseCrashlytics? = runCatching {
        FirebaseCrashlytics.getInstance().apply {
            isCrashlyticsCollectionEnabled = true
            setCustomKey("app_variant", if (BuildConfig.DEBUG) "debug" else "release")
            setCustomKey("app_kind", "consumer")
        }
    }.getOrNull()

    override fun logScreen(screenName: String, params: Map<String, Any?>) {
        val clean = HingoliTelemetry.sanitizeKey(screenName.replace("/", "_").replace("{", "").replace("}", ""))
            .ifBlank { "screen" }
        val bundle = toBundle(params).apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, clean)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, "HingoliConnect")
        }
        analytics?.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
        crashlytics?.setCustomKey("last_screen", clean)
        crashlytics?.log("screen:$clean")
    }

    override fun logEvent(name: String, params: Map<String, Any?>) {
        analytics?.logEvent(name, toBundle(params))
        crashlytics?.log("evt:$name ${params.entries.take(4).joinToString(",") { "${it.key}=${it.value}" }}".take(160))
    }

    override fun recordError(tag: String, throwable: Throwable, attributes: Map<String, Any?>) {
        crashlytics?.let { c ->
            c.setCustomKey("error_tag", tag)
            attributes.entries.take(8).forEach { (k, v) ->
                if (v != null) c.setCustomKey(HingoliTelemetry.sanitizeKey(k), v.toString().take(100))
            }
            c.recordException(throwable)
        }
        val errBundle = Bundle().apply {
            putString("tag", tag)
            putString("error_class", throwable.javaClass.simpleName.take(40))
            putString("error_msg", (throwable.message ?: "unknown").take(95))
            attributes["http_code"]?.let { putString("http_code", it.toString().take(10)) }
            attributes["path"]?.let { putString("path", it.toString().take(80)) }
        }
        analytics?.logEvent(HingoliTelemetry.Events.APP_ERROR, errBundle)
    }

    override fun logBreadcrumb(message: String) {
        crashlytics?.log(message)
    }

    override fun setUser(hcType: String, opaqueId: Long, role: String?) {
        val uid = "${hcType}_${opaqueId}"
        crashlytics?.setUserId(uid)
        crashlytics?.setCustomKey("hc_type", hcType)
        analytics?.setUserProperty("hc_type", hcType)
        if (!role.isNullOrBlank()) {
            crashlytics?.setCustomKey("hc_role", role.take(40))
            analytics?.setUserProperty("hc_role", role.take(36))
        }
    }

    override fun clearUser() {
        crashlytics?.setUserId("")
        crashlytics?.setCustomKey("hc_role", "logged_out")
    }

    override fun setKey(key: String, value: String) {
        crashlytics?.setCustomKey(key, value)
    }

    private fun toBundle(params: Map<String, Any?>): Bundle = Bundle().apply {
        params.entries.take(20).forEach { (k, v) ->
            val key = HingoliTelemetry.sanitizeKey(k)
            if (key.isBlank() || v == null) return@forEach
            when (v) {
                is Long -> putLong(key, v)
                is Int -> putLong(key, v.toLong())
                is Double -> putDouble(key, v)
                is Float -> putDouble(key, v.toDouble())
                is Boolean -> putString(key, if (v) "true" else "false")
                else -> putString(key, v.toString().take(95))
            }
        }
    }
}

/**
 * Global OkHttp interceptor capturing every HTTP 4xx/5xx error (skipping first 401 refresh attempt)
 * and every network/timeout IOException across all Retrofit calls automatically.
 */
class ConsumerTelemetryOkHttpInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        val normPath = HingoliTelemetry.normalizePath(req.url.encodedPath)
        val startMs = System.currentTimeMillis()
        try {
            val res = chain.proceed(req)
            val code = res.code
            val durMs = System.currentTimeMillis() - startMs
            val isFirst401 = code == 401 && req.header("Authorization-Retry") == null
            if (code >= 400 && !isFirst401) {
                val attrs = mapOf(
                    "method" to req.method,
                    "path" to normPath,
                    "http_code" to code,
                    "duration_ms" to durMs
                )
                HingoliTelemetry.logEvent(HingoliTelemetry.Events.API_ERROR, attrs)
                if (code >= 500 || code == 429 || code == 408) {
                    HingoliTelemetry.recordMessageError(
                        tag = "api_http_$code",
                        message = "${req.method} $normPath -> HTTP $code (${durMs}ms)",
                        attributes = attrs
                    )
                }
            }
            return res
        } catch (io: IOException) {
            val durMs = System.currentTimeMillis() - startMs
            val attrs = mapOf(
                "method" to req.method,
                "path" to normPath,
                "error_class" to io.javaClass.simpleName,
                "duration_ms" to durMs
            )
            HingoliTelemetry.logEvent(HingoliTelemetry.Events.NETWORK_ERROR, attrs)
            HingoliTelemetry.logBreadcrumb("net_err:${req.method} $normPath ${io.javaClass.simpleName} (${durMs}ms)")
            throw io
        }
    }
}
