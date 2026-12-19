package com.hingoli.hub

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.hingoli.hub.data.repository.SharedDataRepository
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

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .crossfade(false)
            .allowHardware(true)
            .respectCacheHeaders(false)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        Log.d("HingoliConnectApp", "App started, prefetching API data on IO dispatcher")
        applicationScope.launch {
            sharedDataRepository.prefetchAllData()
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        applicationScope.launch {
            sharedDataRepository.clearCache()
        }
    }
}
