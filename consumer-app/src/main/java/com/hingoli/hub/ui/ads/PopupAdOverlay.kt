package com.hingoli.hub.ui.ads

import com.hingoli.hub.ui.theme.*

import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.hingoli.core.ads.PopupAdItem
import kotlinx.coroutines.delay

/**
 * Full-screen orientation-aware Popup Ad Overlay (Image & Video).
 * Minimal chrome: ONLY top-right Cross (X) with optional auto-dismiss ring + bottom single CTA button.
 */
@OptIn(UnstableApi::class)
@Composable
fun PopupAdOverlay(
    ad: PopupAdItem,
    playableVideoUriProvider: (String) -> Uri,
    onDismiss: () -> Unit,
    onCtaClick: (PopupAdItem) -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val mediaUrl = remember(ad.adId, isLandscape) { ad.pickMediaUrl(isLandscape) } ?: run {
        LaunchedEffect(ad.adId) { onDismiss() }
        return
    }

    val ctaColor = remember(ad.ctaColor) {
        runCatching { Color(AndroidColor.parseColor(ad.ctaColor)) }.getOrDefault(Primary)
    }

    var isMuted by remember(ad.adId) { mutableStateOf(ad.muteVideoByDefault) }
    var remainingSeconds by remember(ad.adId) { mutableIntStateOf(ad.autoDismissSeconds) }
    val totalAutoSeconds = ad.autoDismissSeconds

    // Auto-dismiss countdown timer
    LaunchedEffect(ad.adId, totalAutoSeconds) {
        if (totalAutoSeconds > 0) {
            remainingSeconds = totalAutoSeconds
            while (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds -= 1
            }
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
        ) {
            // Centered Portrait (9:16) or Landscape (16:9) Media Container
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(enabled = ad.deeplinkUrl.isNotBlank()) { onCtaClick(ad) },
                contentAlignment = Alignment.Center
            ) {
                if (ad.isVideo) {
                    val context = LocalContext.current
                    val videoUri = remember(mediaUrl) { playableVideoUriProvider(mediaUrl) }
                    val exoPlayer = remember(videoUri) {
                        ExoPlayer.Builder(context).build().apply {
                            setMediaItem(MediaItem.fromUri(videoUri))
                            repeatMode = if (ad.dismissOnVideoEnd && totalAutoSeconds == 0) {
                                Player.REPEAT_MODE_OFF
                            } else {
                                Player.REPEAT_MODE_ONE
                            }
                            volume = if (isMuted) 0f else 1f
                            playWhenReady = true
                            prepare()
                        }
                    }

                    LaunchedEffect(isMuted) {
                        exoPlayer.volume = if (isMuted) 0f else 1f
                    }

                    DisposableEffect(exoPlayer) {
                        val listener = object : Player.Listener {
                            override fun onPlaybackStateChanged(state: Int) {
                                if (state == Player.STATE_ENDED && ad.dismissOnVideoEnd && totalAutoSeconds == 0) {
                                    onDismiss()
                                }
                            }
                        }
                        exoPlayer.addListener(listener)
                        onDispose {
                            exoPlayer.removeListener(listener)
                            exoPlayer.release()
                        }
                    }

                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                player = exoPlayer
                            }
                        },
                        update = { it.player = exoPlayer },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = mediaUrl,
                        contentDescription = ad.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Discreet Mute/Unmute toggle (videos only) at top-left
            if (ad.isVideo) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(start = 16.dp, top = 14.dp)
                        .size(40.dp)
                        .clickable { isMuted = !isMuted }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Top-right Cross (X) button with subtle auto-dismiss countdown ring
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(end = 16.dp, top = 12.dp)
                    .size(44.dp)
                    .clickable(onClick = onDismiss)
            ) {
                if (totalAutoSeconds > 0) {
                    CircularProgressIndicator(
                        progress = { (remainingSeconds.toFloat() / totalAutoSeconds.toFloat()).coerceIn(0f, 1f) },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(42.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Single bottom CTA button
            if (ad.ctaText.isNotBlank()) {
                Button(
                    onClick = { onCtaClick(ad) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ctaColor),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = if (isLandscape) 80.dp else 20.dp, vertical = 18.dp)
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = ad.ctaText,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
