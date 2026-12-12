package me.seta.vacset.qrwari.presentation.entry

import kotlin.math.hypot

data class ImageTransformState(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
)

fun applyImageTransform(
    current: ImageTransformState,
    zoomChange: Float,
    panX: Float,
    panY: Float,
    containerWidth: Float,
    containerHeight: Float,
    maxScale: Float
): ImageTransformState {
    val safeMaxScale = maxScale.coerceAtLeast(1f)
    val newScale = (current.scale * zoomChange).coerceIn(1f, safeMaxScale)
    if (newScale <= 1f || containerWidth <= 0f || containerHeight <= 0f) {
        return ImageTransformState(scale = newScale, offsetX = 0f, offsetY = 0f)
    }

    val maxOffsetX = (containerWidth * (newScale - 1f)) / 2f
    val maxOffsetY = (containerHeight * (newScale - 1f)) / 2f
    return ImageTransformState(
        scale = newScale,
        offsetX = (current.offsetX + panX).coerceIn(-maxOffsetX, maxOffsetX),
        offsetY = (current.offsetY + panY).coerceIn(-maxOffsetY, maxOffsetY)
    )
}

fun toggleDoubleTapZoom(
    current: ImageTransformState,
    zoomedScale: Float = 2f
): ImageTransformState {
    return if (current.scale > 1f) {
        ImageTransformState()
    } else {
        ImageTransformState(scale = zoomedScale.coerceAtLeast(1f))
    }
}

fun formatBillPageBadge(currentPage: Int, pageCount: Int): String? {
    if (pageCount <= 1) return null
    val clamped = clampPageIndex(currentPage, pageCount)
    return "${clamped + 1}/$pageCount"
}

fun formatFullScreenCounter(currentPage: Int, pageCount: Int): String? {
    if (pageCount <= 1) return null
    val clamped = clampPageIndex(currentPage, pageCount)
    return "${clamped + 1} / $pageCount"
}

fun shouldOpenFullScreenOnImageTap(scale: Float): Boolean = scale <= 1f

fun clampPageIndex(index: Int, pageCount: Int): Int {
    if (pageCount <= 0) return 0
    return index.coerceIn(0, pageCount - 1)
}

data class FullScreenGestureStep(
    val pastTouchSlop: Boolean,
    val accumulatedPanX: Float,
    val accumulatedPanY: Float,
    val shouldTransformAndConsume: Boolean
)

fun evaluateFullScreenGesture(
    pressedCount: Int,
    currentScale: Float,
    pastTouchSlop: Boolean,
    accumulatedPanX: Float,
    accumulatedPanY: Float,
    panDeltaX: Float,
    panDeltaY: Float,
    touchSlop: Float
): FullScreenGestureStep {
    if (pressedCount > 1) {
        return FullScreenGestureStep(
            pastTouchSlop = true,
            accumulatedPanX = accumulatedPanX + panDeltaX,
            accumulatedPanY = accumulatedPanY + panDeltaY,
            shouldTransformAndConsume = true
        )
    }

    if (currentScale > 1f) {
        val nextAccX = accumulatedPanX + panDeltaX
        val nextAccY = accumulatedPanY + panDeltaY
        val crossedSlop = pastTouchSlop || hypot(nextAccX, nextAccY) > touchSlop
        return FullScreenGestureStep(
            pastTouchSlop = crossedSlop,
            accumulatedPanX = nextAccX,
            accumulatedPanY = nextAccY,
            shouldTransformAndConsume = crossedSlop
        )
    }

    return FullScreenGestureStep(
        pastTouchSlop = false,
        accumulatedPanX = 0f,
        accumulatedPanY = 0f,
        shouldTransformAndConsume = false
    )
}
