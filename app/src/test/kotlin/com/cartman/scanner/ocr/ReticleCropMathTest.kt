package com.cartman.scanner.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReticleCropMathTest {

    @Test
    fun maps4x3UprightCameraFrameOntoTall20x9PhoneViewport() {
        // Upright 3:4 sensor (720x960) displayed in a 20:9 phone viewport (1080x2400).
        // Under FILL_CENTER, visible width is 960 * (1080 / 2400) = 432px, centered horizontally.
        val box = ReticleCropMath.computeFillCenterCrop(
            bitmapWidth = 720,
            bitmapHeight = 960,
            viewportWidth = 1080,
            viewportHeight = 2400,
        )

        // Expected crop width = 432 * 0.72 = 311px, centered around x = 360 (within 1px integer rounding).
        assertEquals(311, box.width)
        assertTrue(kotlin.math.abs((box.left + box.width / 2) - 360) <= 1)
        // Expected vertical center = 960 * 0.37 = 355px.
        assertTrue(kotlin.math.abs((box.top + box.height / 2) - 355) <= 2)
        assertTrue(box.left >= 0 && box.top >= 0)
        assertTrue(box.left + box.width <= 720 && box.top + box.height <= 960)
    }

    @Test
    fun maps16x9CameraFrameOntoMatching16x9Viewport() {
        val box = ReticleCropMath.computeFillCenterCrop(
            bitmapWidth = 720,
            bitmapHeight = 1280,
            viewportWidth = 1080,
            viewportHeight = 1920,
        )

        assertEquals(518, box.width)
        assertEquals(101, box.left)
        assertTrue(box.height in 190..210)
        assertTrue(kotlin.math.abs((box.top + box.height / 2) - (1280 * 0.37f).toInt()) <= 2)
    }

    @Test
    fun fallsBackSafelyWhenViewportNotYetMeasured() {
        val box = ReticleCropMath.computeFillCenterCrop(
            bitmapWidth = 480,
            bitmapHeight = 640,
            viewportWidth = 0,
            viewportHeight = 0,
        )

        assertTrue(box.width > 0 && box.height > 0)
        assertTrue(box.left >= 0 && box.top >= 0)
        assertTrue(box.left + box.width <= 480 && box.top + box.height <= 640)
    }
}
