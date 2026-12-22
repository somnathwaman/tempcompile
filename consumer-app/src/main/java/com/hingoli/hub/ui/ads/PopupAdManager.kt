package com.hingoli.hub.ui.ads

import android.content.Context
import android.net.Uri
import android.util.Log
import coil.ImageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.hingoli.core.ads.PopupAdEventRequest
import com.hingoli.core.ads.PopupAdItem
import com.hingoli.core.ads.PopupAdPreferenceStore
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.api.TokenManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PopupAdManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
    private val imageLoader: ImageLoader
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = PopupAdPreferenceStore(context, "hc_popup_ads_connect")
    private val cacheDir = File(context.cacheDir, "popup_ads").apply { mkdirs() }
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val localVideoFiles = ConcurrentHashMap<String, File>()
    private val readyMediaUrls = ConcurrentHashMap.newKeySet<String>()
    private var loadedAds: List<PopupAdItem> = emptyList()
    private var fetchedOnce = false
    private var lastScreenKey: String? = null
    private var pendingScreenKey: String? = null
    private var pendingIsAppOpen: Boolean = false

    private val _activeAd = MutableStateFlow<PopupAdItem?>(null)
    val activeAd: StateFlow<PopupAdItem?> = _activeAd.asStateFlow()

    private val _activeScreenKey = MutableStateFlow("home")
    val activeScreenKey: StateFlow<String> = _activeScreenKey.asStateFlow()

    fun fetchAndPrefetch() {
        if (fetchedOnce) return
        fetchedOnce = true
        scope.launch {
            runCatching {
                val resp = apiService.getPopupAds(app = "connect")
                if (resp.isSuccessful && resp.body()?.success == true) {
                    val ads = resp.body()?.data.orEmpty().sortedByDescending { it.priority }
                    loadedAds = ads
                    cleanupOldCache(ads)
                    ads.forEach { prefetchAd(it) }
                    // Evaluate if user is already waiting on a screen when ads finish loading
                    pendingScreenKey?.let { key ->
                        evaluateAndShow(key, isAppOpenEvent = pendingIsAppOpen)
                    }
                }
            }.onFailure {
                fetchedOnce = false
                Log.w("PopupAdManager", "Failed to load popup ads: ${it.message}")
            }
        }
    }

    private fun prefetchAd(ad: PopupAdItem) {
        val urls = listOfNotNull(
            ad.portraitUrl?.takeIf { it.isNotBlank() }?.let { "p" to it },
            ad.landscapeUrl?.takeIf { it.isNotBlank() }?.let { "l" to it }
        )
        urls.forEach { (variant, url) ->
            if (ad.isVideo) {
                scope.launch {
                    val target = File(cacheDir, "ad_${ad.adId}_${variant}.mp4")
                    if (target.exists() && target.length() > 1024L) {
                        localVideoFiles[url] = target
                        readyMediaUrls.add(url)
                        return@launch
                    }
                    runCatching {
                        val tmp = File(cacheDir, "ad_${ad.adId}_${variant}.tmp")
                        val req = Request.Builder().url(url).build()
                        httpClient.newCall(req).execute().use { res ->
                            if (!res.isSuccessful) return@use
                            val body = res.body ?: return@use
                            tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
                            if (tmp.length() > 1024L) {
                                tmp.renameTo(target)
                                localVideoFiles[url] = target
                                readyMediaUrls.add(url)
                                Log.d("PopupAdManager", "Prefetched video ad ${ad.adId} ($variant)")
                            } else {
                                tmp.delete()
                            }
                        }
                    }.onFailure {
                        Log.w("PopupAdManager", "Video prefetch failed (${ad.adId}/$variant): ${it.message}")
                    }
                }
            } else {
                val req = ImageRequest.Builder(context)
                    .data(url)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .listener(onSuccess = { _, _ -> readyMediaUrls.add(url) })
                    .build()
                imageLoader.enqueue(req)
            }
        }
    }

    fun getPlayableVideoUri(remoteUrl: String): Uri {
        val cached = localVideoFiles[remoteUrl]
        return if (cached != null && cached.exists() && cached.length() > 1024L) {
            Uri.fromFile(cached)
        } else {
            Uri.parse(remoteUrl)
        }
    }

    fun isPrefetched(url: String?): Boolean = !url.isNullOrBlank() && readyMediaUrls.contains(url)

    fun onScreenVisited(route: String?, isAppOpen: Boolean = false) {
        if (route.isNullOrBlank()) return
        val normalized = route.substringBefore("/").substringBefore("?").lowercase()
        if (normalized == "login") return

        val prevScreenKey = lastScreenKey
        if (prevScreenKey != null && prevScreenKey != normalized) {
            prefs.clearScreenVisitLock(prevScreenKey)
        }
        lastScreenKey = normalized
        pendingScreenKey = normalized
        pendingIsAppOpen = isAppOpen || pendingIsAppOpen

        if (!fetchedOnce) {
            fetchAndPrefetch()
            return
        }
        evaluateAndShow(normalized, isAppOpenEvent = isAppOpen)
    }

    private fun evaluateAndShow(screenKey: String, isAppOpenEvent: Boolean) {
        if (_activeAd.value != null) return
        val candidate = loadedAds.firstOrNull { ad ->
            val hasMedia = !ad.portraitUrl.isNullOrBlank() || !ad.landscapeUrl.isNullOrBlank()
            hasMedia && prefs.canShow(ad, screenKey, isAppOpenEvent)
        } ?: return

        val delayMs = (candidate.delaySeconds.coerceIn(0, 15)) * 1000L
        scope.launch {
            if (delayMs > 0L) delay(delayMs)
            // Ensure video/image had a chance to finish prefetching before popping up
            val primaryUrl = candidate.portraitUrl ?: candidate.landscapeUrl
            if (candidate.isVideo && !isPrefetched(primaryUrl)) {
                var waited = 0
                while (!isPrefetched(primaryUrl) && waited < 4000) {
                    delay(250)
                    waited += 250
                }
            }
            if (_activeAd.value != null) return@launch
            prefs.markShown(candidate, screenKey, isAppOpenEvent)
            _activeScreenKey.value = screenKey
            _activeAd.value = candidate
            recordEvent(candidate.adId, "impression", screenKey)
        }
    }

    fun onAdClicked(ad: PopupAdItem) {
        recordEvent(ad.adId, "click", _activeScreenKey.value)
        _activeAd.value = null
    }

    fun onAdDismissed(ad: PopupAdItem) {
        recordEvent(ad.adId, "dismiss", _activeScreenKey.value)
        _activeAd.value = null
    }

    private fun recordEvent(adId: Long, type: String, screenKey: String) {
        scope.launch {
            runCatching {
                val uid = tokenManager.getUserId()
                apiService.logPopupAdEvent(
                    adId = adId,
                    body = PopupAdEventRequest(
                        eventType = type,
                        app = "connect",
                        screenKey = screenKey,
                        userId = uid
                    )
                )
            }
        }
    }

    private fun cleanupOldCache(activeAds: List<PopupAdItem>) {
        val keepIds = activeAds.map { "ad_${it.adId}_" }.toSet()
        cacheDir.listFiles()?.forEach { file ->
            if (keepIds.none { file.name.startsWith(it) }) {
                file.delete()
            }
        }
        // Hard cap 24 MB for low-end devices
        val total = cacheDir.listFiles()?.sumOf { it.length() } ?: 0L
        if (total > 24L * 1024L * 1024L) {
            cacheDir.listFiles()?.sortedBy { it.lastModified() }?.take(2)?.forEach { it.delete() }
        }
    }
}
