package com.hingoli.core.state

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Process-death-safe draft persistence helper shared by Hingoli Connect & Partner apps.
 *
 * Keeps non-sensitive form inputs and compressed draft photos intact if Android kills the
 * app process while the user switches to Camera, Gallery, or another app during KYC / posting.
 * NEVER pass plaintext passwords or raw Aadhaar numbers into saveFields().
 */
object FormDraftStore {
    private const val PREF_PREFIX = "hc_form_draft_"
    private const val DIR_NAME = "form_drafts"

    private fun prefs(context: Context, draftKey: String) =
        context.applicationContext.getSharedPreferences(PREF_PREFIX + draftKey, Context.MODE_PRIVATE)

    private fun draftFile(context: Context, draftKey: String, slot: String): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        val safeKey = draftKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val safeSlot = slot.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(dir, "${safeKey}_${safeSlot}.jpg")
    }

    fun saveFields(context: Context, draftKey: String, fields: Map<String, String>) {
        runCatching {
            val editor = prefs(context, draftKey).edit()
            fields.forEach { (k, v) -> editor.putString(k, v) }
            editor.apply()
        }
    }

    fun loadField(context: Context, draftKey: String, key: String, default: String = ""): String =
        runCatching { prefs(context, draftKey).getString(key, default) ?: default }.getOrDefault(default)

    fun saveBoolean(context: Context, draftKey: String, key: String, value: Boolean) {
        runCatching { prefs(context, draftKey).edit().putBoolean(key, value).apply() }
    }

    fun loadBoolean(context: Context, draftKey: String, key: String, default: Boolean = false): Boolean =
        runCatching { prefs(context, draftKey).getBoolean(key, default) }.getOrDefault(default)

    suspend fun saveBitmap(
        context: Context,
        draftKey: String,
        slot: String,
        bitmap: Bitmap,
        quality: Int = 80
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val f = draftFile(context, draftKey, slot)
            f.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
        }
    }

    suspend fun loadBitmapAndBase64(
        context: Context,
        draftKey: String,
        slot: String
    ): Pair<Bitmap, String>? = withContext(Dispatchers.IO) {
        runCatching {
            val f = draftFile(context, draftKey, slot)
            if (!f.exists() || f.length() < 100L) return@withContext null
            val bytes = f.readBytes()
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            bmp to Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
    }

    suspend fun loadBitmap(
        context: Context,
        draftKey: String,
        slot: String
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val f = draftFile(context, draftKey, slot)
            if (!f.exists() || f.length() < 100L) return@withContext null
            BitmapFactory.decodeFile(f.absolutePath)
        }.getOrNull()
    }

    fun clearAll(context: Context, draftKey: String, photoSlots: List<String> = listOf("selfie", "id", "vehicle", "main")) {
        runCatching {
            prefs(context, draftKey).edit().clear().apply()
            photoSlots.forEach { slot ->
                val f = draftFile(context, draftKey, slot)
                if (f.exists()) f.delete()
            }
        }
    }
}
