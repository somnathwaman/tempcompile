package com.hingoli.delivery

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DeliveryApp : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        com.hingoli.core.telemetry.HingoliTelemetry.install(
            com.hingoli.delivery.util.FirebaseTelemetrySink(this)
        )
        com.hingoli.core.telemetry.HingoliTelemetry.logEvent(
            com.hingoli.core.telemetry.HingoliTelemetry.Events.APP_START,
            mapOf("version_name" to BuildConfig.VERSION_NAME, "debug" to BuildConfig.DEBUG)
        )
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(150L * 1024L * 1024L) // 150 MB persistent disk cache
                    .build()
            }
            .crossfade(false)
            .allowHardware(true)
            .respectCacheHeaders(false)
            .build()
    }
}
