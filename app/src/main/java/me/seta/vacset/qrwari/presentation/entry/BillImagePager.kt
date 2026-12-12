package me.seta.vacset.qrwari.presentation.entry

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BillImagePager(
    imageUris: List<String>,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { imageUris.size })
    val scope = rememberCoroutineScope()
    var fullScreenStartPage by rememberSaveable { mutableStateOf<Int?>(null) }

    LaunchedEffect(imageUris.size) {
        if (imageUris.isEmpty()) {
            fullScreenStartPage = null
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            val uriString = imageUris[pageIndex]
            var transform by remember(uriString, pageIndex) {
                mutableStateOf(ImageTransformState())
            }
            var containerSize by remember { mutableStateOf(IntSize.Zero) }

            LaunchedEffect(pagerState.currentPage) {
                if (pagerState.currentPage != pageIndex) {
                    transform = ImageTransformState()
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { containerSize = it }
                    .pointerInput(uriString, pageIndex) {
                        detectTapGestures(
                            onTap = {
                                if (shouldOpenFullScreenOnImageTap(transform.scale)) {
                                    fullScreenStartPage = pageIndex
                                }
                            }
                        )
                    }
                    .pointerInput(uriString, pageIndex) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            transform = applyImageTransform(
                                current = transform,
                                zoomChange = zoom,
                                panX = pan.x,
                                panY = pan.y,
                                containerWidth = containerSize.width.toFloat(),
                                containerHeight = containerSize.height.toFloat(),
                                maxScale = 3f
                            )
                        }
                    }
            ) {
                AsyncImage(
                    model = Uri.parse(uriString),
                    contentDescription = "Bill image ${pageIndex + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = transform.scale,
                            scaleY = transform.scale,
                            translationX = transform.offsetX,
                            translationY = transform.offsetY
                        )
                )
            }
        }

        // Previous Button
        if (pagerState.pageCount > 1 && pagerState.currentPage > 0) {
            IconButton(
                onClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(4.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous image",
                    tint = Color.White
                )
            }
        }

        // Next Button
        if (pagerState.pageCount > 1 && pagerState.currentPage < pagerState.pageCount - 1) {
            IconButton(
                onClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(4.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next image",
                    tint = Color.White
                )
            }
        }

        // Compact top-right pill: page count (when 2+ images) + expand affordance
        // Declared after arrows so it stays on top in z-order and hit-testing on compact heights.
        if (imageUris.isNotEmpty()) {
            val badgeText = formatBillPageBadge(pagerState.currentPage, pagerState.pageCount)
            Surface(
                onClick = { fullScreenStartPage = pagerState.currentPage },
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (badgeText != null) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = "Open full screen",
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }

    fullScreenStartPage?.let { startPage ->
        if (imageUris.isNotEmpty()) {
            FullScreenBillImageDialog(
                imageUris = imageUris,
                initialPage = startPage,
                onDismiss = { lastViewedPage ->
                    fullScreenStartPage = null
                    scope.launch {
                        pagerState.scrollToPage(clampPageIndex(lastViewedPage, imageUris.size))
                    }
                }
            )
        }
    }
}
