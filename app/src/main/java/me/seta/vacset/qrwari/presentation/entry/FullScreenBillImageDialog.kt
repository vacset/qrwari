package me.seta.vacset.qrwari.presentation.entry

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenBillImageDialog(
    imageUris: List<String>,
    initialPage: Int,
    onDismiss: (lastViewedPage: Int) -> Unit
) {
    if (imageUris.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss(0) }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = clampPageIndex(initialPage, imageUris.size),
        pageCount = { imageUris.size }
    )
    val scope = rememberCoroutineScope()
    var isCurrentPageZoomed by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        isCurrentPageZoomed = false
    }

    Dialog(
        onDismissRequest = { onDismiss(pagerState.currentPage) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isCurrentPageZoomed,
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

                LaunchedEffect(pagerState.currentPage, transform.scale) {
                    if (pagerState.currentPage == pageIndex) {
                        isCurrentPageZoomed = transform.scale > 1f
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { containerSize = it }
                        .pointerInput(uriString, pageIndex) {
                            detectTapGestures(
                                onDoubleTap = {
                                    transform = toggleDoubleTapZoom(transform)
                                }
                            )
                        }
                        .pointerInput(uriString, pageIndex) {
                            val touchSlop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var pastTouchSlop = false
                                var accumulatedPanX = 0f
                                var accumulatedPanY = 0f
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val step = evaluateFullScreenGesture(
                                        pressedCount = pressedCount,
                                        currentScale = transform.scale,
                                        pastTouchSlop = pastTouchSlop,
                                        accumulatedPanX = accumulatedPanX,
                                        accumulatedPanY = accumulatedPanY,
                                        panDeltaX = panChange.x,
                                        panDeltaY = panChange.y,
                                        touchSlop = touchSlop
                                    )
                                    pastTouchSlop = step.pastTouchSlop
                                    accumulatedPanX = step.accumulatedPanX
                                    accumulatedPanY = step.accumulatedPanY
                                    if (step.shouldTransformAndConsume) {
                                        transform = applyImageTransform(
                                            current = transform,
                                            zoomChange = if (pressedCount > 1) zoomChange else 1f,
                                            panX = panChange.x,
                                            panY = panChange.y,
                                            containerWidth = containerSize.width.toFloat(),
                                            containerHeight = containerSize.height.toFloat(),
                                            maxScale = 4f
                                        )
                                        event.changes.forEach { change ->
                                            if (change.positionChanged()) change.consume()
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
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

            // Top bar overlay: page counter (when 2+ images) + close button
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val counterText = formatFullScreenCounter(pagerState.currentPage, pagerState.pageCount)
                if (counterText != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        contentColor = Color.White
                    ) {
                        Text(
                            text = counterText,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.size(1.dp))
                }

                IconButton(
                    onClick = { onDismiss(pagerState.currentPage) },
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close full-screen viewer",
                        tint = Color.White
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
                        .safeDrawingPadding()
                        .padding(horizontal = 8.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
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
                        .safeDrawingPadding()
                        .padding(horizontal = 8.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next image",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
