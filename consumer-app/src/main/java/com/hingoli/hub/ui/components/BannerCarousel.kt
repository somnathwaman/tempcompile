package com.hingoli.hub.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.hingoli.hub.data.model.Banner
import com.hingoli.hub.ui.theme.Primary
import com.hingoli.hub.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue

/**
 * Smooth, non-recomposing BannerCarousel:
 * Pager offset is read inside graphicsLayer{} only so swiping never triggers recomposition.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BannerCarousel(
    banners: List<Banner>,
    onBannerClick: (Banner) -> Unit,
    modifier: Modifier = Modifier,
    autoScrollDelayMs: Long = 4500
) {
    if (banners.isEmpty()) return

    val isCarousel = banners.size > 1
    val virtualCount = if (isCarousel) Int.MAX_VALUE else banners.size
    val initialPage = remember(banners.size) {
        if (isCarousel) {
            val mid = Int.MAX_VALUE / 2
            mid - (mid % banners.size)
        } else 0
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { virtualCount })
    val context = LocalContext.current

    if (isCarousel) {
        LaunchedEffect(banners.size) {
            while (true) {
                delay(autoScrollDelayMs)
                if (!pagerState.isScrollInProgress) {
                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp),
            contentPadding = if (isCarousel) {
                PaddingValues(horizontal = 32.dp)
            } else {
                PaddingValues(horizontal = 16.dp)
            },
            pageSpacing = 6.dp,
            beyondViewportPageCount = 2
        ) { page ->
            val realIndex = page % banners.size
            val banner = banners[realIndex]
            val imageRequest = remember(banner.imageUrl) {
                ImageRequest.Builder(context)
                    .data(banner.imageUrl)
                    .size(900, 420)
                    .precision(Precision.INEXACT)
                    .crossfade(false)
                    .build()
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .graphicsLayer {
                        val pageOffset = (
                            (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        ).absoluteValue
                        // Only subtly scale vertically so side peeks hug tightly with minimal whitespace
                        val scaleYVal = 1f - (pageOffset * 0.06f).coerceIn(0f, 0.06f)
                        scaleY = scaleYVal
                        alpha = 0.86f + (1f - pageOffset.coerceIn(0f, 1f)) * 0.14f
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(InputBorder)
                    .clickable { onBannerClick(banner) }
            ) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = banner.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }

        if (isCarousel) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(banners.size) { index ->
                    val isSelected by remember { derivedStateOf { (pagerState.currentPage % banners.size) == index } }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .width(if (isSelected) 18.dp else 6.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) Primary else DisabledButton
                            )
                    )
                }
            }
        }
    }
}
