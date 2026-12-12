package me.seta.vacset.qrwari.presentation.entry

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
