package com.hingoli.hub

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.hingoli.hub.data.repository.SharedDataRepository
import com.hingoli.hub.util.ImagePreloader
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class HingoliHubApp : Application(), ImageLoaderFactory {

    @Inject
    lateinit var sharedDataRepository: SharedDataRepository

    @Inject
    lateinit var imagePreloader: ImagePreloader

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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

    override fun onCreate() {
        super.onCreate()
        com.hingoli.core.telemetry.HingoliTelemetry.install(
            com.hingoli.hub.util.FirebaseTelemetrySink(this)
        )
        com.hingoli.core.telemetry.HingoliTelemetry.logEvent(
            com.hingoli.core.telemetry.HingoliTelemetry.Events.APP_START,
            mapOf("version_name" to BuildConfig.VERSION_NAME, "debug" to BuildConfig.DEBUG)
        )
        Log.d("HingoliConnectApp", "App started: hydrating disk cache, preloading images & refreshing API")
        applicationScope.launch {
            sharedDataRepository.hydrateCacheFromDisk()
            imagePreloader.startPreloading(applicationScope)
            sharedDataRepository.prefetchAllData()
            imagePreloader.startPreloading(applicationScope)
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        // Keep persistent cache intact across sessions (do NOT wipe disk cache on terminate)
    }
}
