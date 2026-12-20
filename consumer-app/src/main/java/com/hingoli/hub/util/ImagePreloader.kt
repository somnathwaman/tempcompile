package com.hingoli.hub.util

import android.content.Context
import android.util.Log
import coil.ImageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.hingoli.hub.data.repository.SharedDataRepository
import com.hingoli.hub.ui.category.SERVICE_POPULAR_TILES
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Preloads images for ALL primary app tabs (Home, Services, Market, Business, Jobs, Real Estate, Sell Old)
 * into the SINGLE shared Coil ImageLoader (25% RAM + 150 MB persistent disk cache).
 *
 * Uses identical diskCacheKey(url) and memoryCacheKey("${url}_${w}x${h}") keys as SmoothThumbImage
 * so cards display instantaneously with zero reload flicker.
 */
@Singleton
class ImagePreloader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sharedDataRepository: SharedDataRepository,
    private val imageLoader: ImageLoader
) {
    private val TAG = "ImagePreloader"
    private var preloadJob: Job? = null
    private val enqueuedKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun startPreloading(scope: CoroutineScope) {
        if (preloadJob?.isActive == true) {
            return
        }

        preloadJob = scope.launch(Dispatchers.IO) {
            try {
                // 1. Immediately warm all static R2 Service screen tile images (zero wait for API!)
                SERVICE_POPULAR_TILES.forEach { tile ->
                    tile.imageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                        preloadImage(url, targetWidthPx = 240, targetHeightPx = 240)
                    }
                }

                // 2. Warm cached/prefetched dynamic data images across all tabs
                preloadBanners()
                preloadCategoryImages("services")
                preloadCategoryImages("business")
                preloadCategoryImages("jobs")
                preloadOldCategoryImages()
                preloadListingsImages("services")
                preloadListingsImages("business")
                preloadListingsImages("jobs")
                preloadShopAndOldProducts()

                // 3. Warm Home extra sections cached on disk
                val extras = sharedDataRepository.loadHomeExtrasCache()
                extras?.popularBusinesses?.forEach { it.mainImageUrl?.let { u -> preloadImage(u, 200, 200) } }
                extras?.featuredPlots?.forEach { it.mainImageUrl?.let { u -> preloadImage(u, 360, 240) } }
                extras?.sellOldItems?.forEach { it.imageUrl?.let { u -> preloadImage(u, 320, 240) } }

                Log.d(TAG, "Background image preload dispatched (${enqueuedKeys.size} unique image targets)")
            } catch (_: CancellationException) {
                // Cancelled cleanly
            } catch (e: Exception) {
                Log.w(TAG, "Preload error: ${e.message}")
            }
        }
    }

    fun stopPreloading() {
        preloadJob?.cancel()
        preloadJob = null
    }

    private suspend fun preloadBanners() {
        runCatching {
            sharedDataRepository.getBanners().forEach { b ->
                b.imageUrl?.takeIf { it.isNotBlank() }?.let { preloadImage(it, 720, 360) }
            }
        }
    }

    private suspend fun preloadListingsImages(type: String) {
        runCatching {
            sharedDataRepository.getListings(type).take(24).forEach { l ->
                l.mainImageUrl?.takeIf { it.isNotBlank() }?.let { preloadImage(it, 360, 360) }
            }
        }
    }

    private suspend fun preloadCategoryImages(type: String) {
        runCatching {
            sharedDataRepository.getCategories(type).forEach { c ->
                c.iconUrl?.takeIf { it.isNotBlank() }?.let { preloadImage(it, 240, 240) }
                c.imageUrl?.takeIf { it.isNotBlank() }?.let { preloadImage(it, 240, 240) }
            }
        }
    }

    private suspend fun preloadOldCategoryImages() {
        runCatching {
            sharedDataRepository.getOldCategories().forEach { c ->
                c.iconUrl?.takeIf { it.isNotBlank() }?.let { preloadImage(it, 200, 200) }
                c.imageUrl?.takeIf { it.isNotBlank() }?.let { preloadImage(it, 240, 240) }
            }
        }
    }

    private suspend fun preloadShopAndOldProducts() {
        runCatching {
            sharedDataRepository.getShopProducts().take(24).forEach { p ->
                p.imageUrl?.takeIf { it.isNotBlank() }?.let { preloadImage(it, 320, 240) }
            }
            sharedDataRepository.getOldProducts().take(24).forEach { p ->
                p.imageUrl?.takeIf { it.isNotBlank() }?.let { preloadImage(it, 320, 240) }
            }
        }
    }

    private fun preloadImage(url: String, targetWidthPx: Int = 360, targetHeightPx: Int = 360) {
        val memKey = "${url}_${targetWidthPx}x${targetHeightPx}"
        if (!enqueuedKeys.add(memKey)) return
        val request = ImageRequest.Builder(context)
            .data(url)
            .diskCacheKey(url)
            .memoryCacheKey(memKey)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .size(targetWidthPx, targetHeightPx)
            .precision(Precision.INEXACT)
            .crossfade(false)
            .allowHardware(true)
            .build()
        imageLoader.enqueue(request)
    }
}
