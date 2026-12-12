package me.seta.vacset.qrwari.presentation.entry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BillImageTransformTest {

    @Test
    fun `zoom clamps between 1f and maxScale`() {
        val zoomedOut = applyImageTransform(
            current = ImageTransformState(scale = 1f),
            zoomChange = 0.5f,
            panX = 0f,
            panY = 0f,
            containerWidth = 400f,
            containerHeight = 600f,
            maxScale = 3f
        )
        assertEquals(1f, zoomedOut.scale, 0.0001f)

        val inlineMax = applyImageTransform(
            current = ImageTransformState(scale = 1f),
            zoomChange = 5f,
            panX = 0f,
            panY = 0f,
            containerWidth = 400f,
            containerHeight = 600f,
            maxScale = 3f
        )
        assertEquals(3f, inlineMax.scale, 0.0001f)

        val fullScreenMax = applyImageTransform(
            current = ImageTransformState(scale = 1f),
            zoomChange = 5f,
            panX = 0f,
            panY = 0f,
            containerWidth = 400f,
            containerHeight = 600f,
            maxScale = 4f
        )
        assertEquals(4f, fullScreenMax.scale, 0.0001f)
    }

    @Test
    fun `pan resets to zero when scale returns to 1f`() {
        val result = applyImageTransform(
            current = ImageTransformState(scale = 2f, offsetX = 50f, offsetY = -30f),
            zoomChange = 0.4f,
            panX = 20f,
            panY = 15f,
            containerWidth = 400f,
            containerHeight = 600f,
            maxScale = 3f
        )
        assertEquals(1f, result.scale, 0.0001f)
        assertEquals(0f, result.offsetX, 0.0001f)
        assertEquals(0f, result.offsetY, 0.0001f)
    }

    @Test
    fun `pan clamps within container bounds when zoomed`() {
        val result = applyImageTransform(
            current = ImageTransformState(scale = 2f, offsetX = 0f, offsetY = 0f),
            zoomChange = 1f,
            panX = 500f,
            panY = -500f,
            containerWidth = 400f,
            containerHeight = 600f,
            maxScale = 3f
        )
        assertEquals(2f, result.scale, 0.0001f)
        assertEquals(200f, result.offsetX, 0.0001f)
        assertEquals(-300f, result.offsetY, 0.0001f)
    }

    @Test
    fun `zero container dimensions clamp offsets safely to zero`() {
        val result = applyImageTransform(
            current = ImageTransformState(scale = 1f, offsetX = 0f, offsetY = 0f),
            zoomChange = 2f,
            panX = 100f,
            panY = 100f,
            containerWidth = 0f,
            containerHeight = 0f,
            maxScale = 4f
        )
        assertEquals(2f, result.scale, 0.0001f)
        assertEquals(0f, result.offsetX, 0.0001f)
        assertEquals(0f, result.offsetY, 0.0001f)
    }

    @Test
    fun `double tap toggles between 1x and zoomed scale and resets offset`() {
        val zoomedIn = toggleDoubleTapZoom(ImageTransformState(scale = 1f))
        assertEquals(2f, zoomedIn.scale, 0.0001f)
        assertEquals(0f, zoomedIn.offsetX, 0.0001f)
        assertEquals(0f, zoomedIn.offsetY, 0.0001f)

        val zoomedOut = toggleDoubleTapZoom(ImageTransformState(scale = 2.5f, offsetX = 40f, offsetY = -20f))
        assertEquals(1f, zoomedOut.scale, 0.0001f)
        assertEquals(0f, zoomedOut.offsetX, 0.0001f)
        assertEquals(0f, zoomedOut.offsetY, 0.0001f)
    }

    @Test
    fun `badge and counter formatters return null for single or empty page and 1-based text for multiple pages`() {
        assertNull(formatBillPageBadge(0, 0))
        assertNull(formatBillPageBadge(0, 1))
        assertEquals("2/3", formatBillPageBadge(1, 3))
        assertEquals("3/3", formatBillPageBadge(9, 3))
        assertEquals("1/3", formatBillPageBadge(-2, 3))

        assertNull(formatFullScreenCounter(0, 0))
        assertNull(formatFullScreenCounter(0, 1))
        assertEquals("2 / 3", formatFullScreenCounter(1, 3))
        assertEquals("3 / 3", formatFullScreenCounter(9, 3))
    }

    @Test
    fun `shouldOpenFullScreenOnImageTap is true at 1x and false when zoomed`() {
        assertTrue(shouldOpenFullScreenOnImageTap(1f))
        assertFalse(shouldOpenFullScreenOnImageTap(1.05f))
        assertFalse(shouldOpenFullScreenOnImageTap(3f))
    }

    @Test
    fun `clampPageIndex handles empty, negative, in-range, and out-of-range indices`() {
        assertEquals(0, clampPageIndex(0, 0))
        assertEquals(0, clampPageIndex(2, 0))
        assertEquals(0, clampPageIndex(-1, 3))
        assertEquals(1, clampPageIndex(1, 3))
        assertEquals(2, clampPageIndex(5, 3))
    }

    @Test
    fun `full-screen gesture ignores sub-slop single-finger jitter while zoomed so double-tap works`() {
        val step = evaluateFullScreenGesture(
            pressedCount = 1,
            currentScale = 2f,
            pastTouchSlop = false,
            accumulatedPanX = 0f,
            accumulatedPanY = 0f,
            panDeltaX = 2f,
            panDeltaY = -2f,
            touchSlop = 16f
        )
        assertFalse(step.pastTouchSlop)
        assertFalse(step.shouldTransformAndConsume)
        assertEquals(2f, step.accumulatedPanX, 0.0001f)
        assertEquals(-2f, step.accumulatedPanY, 0.0001f)
    }

    @Test
    fun `full-screen gesture consumes single-finger pan while zoomed once past touch slop`() {
        val first = evaluateFullScreenGesture(
            pressedCount = 1,
            currentScale = 2f,
            pastTouchSlop = false,
            accumulatedPanX = 0f,
            accumulatedPanY = 0f,
            panDeltaX = 10f,
            panDeltaY = 0f,
            touchSlop = 16f
        )
        assertFalse(first.shouldTransformAndConsume)

        val second = evaluateFullScreenGesture(
            pressedCount = 1,
            currentScale = 2f,
            pastTouchSlop = first.pastTouchSlop,
            accumulatedPanX = first.accumulatedPanX,
            accumulatedPanY = first.accumulatedPanY,
            panDeltaX = 10f,
            panDeltaY = 0f,
            touchSlop = 16f
        )
        assertTrue(second.pastTouchSlop)
        assertTrue(second.shouldTransformAndConsume)
    }

    @Test
    fun `full-screen gesture leaves single-finger drag unconsumed at 1x for pager swipe`() {
        val step = evaluateFullScreenGesture(
            pressedCount = 1,
            currentScale = 1f,
            pastTouchSlop = false,
            accumulatedPanX = 0f,
            accumulatedPanY = 0f,
            panDeltaX = 40f,
            panDeltaY = 0f,
            touchSlop = 16f
        )
        assertFalse(step.pastTouchSlop)
        assertFalse(step.shouldTransformAndConsume)
    }

    @Test
    fun `full-screen gesture consumes multi-touch pinch immediately at 1x`() {
        val step = evaluateFullScreenGesture(
            pressedCount = 2,
            currentScale = 1f,
            pastTouchSlop = false,
            accumulatedPanX = 0f,
            accumulatedPanY = 0f,
            panDeltaX = 0f,
            panDeltaY = 0f,
            touchSlop = 16f
        )
        assertTrue(step.pastTouchSlop)
        assertTrue(step.shouldTransformAndConsume)
    }
}
