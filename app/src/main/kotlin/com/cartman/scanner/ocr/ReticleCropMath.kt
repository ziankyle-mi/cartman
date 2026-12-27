package com.cartman.scanner.ocr

import kotlin.math.roundToInt

data class CropBox(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
)

/**
 * Maps the UI reticle overlay (drawn in PreviewView coordinates) onto the upright
 * camera bitmap when PreviewView uses ScaleType.FILL_CENTER.
 *
 * Reticle geometry matches ScannerScreen's ReticleScrimOverlay:
 * - width = 72% of viewport width
 * - height = min(width / 2.55, 16% of viewport height)
 * - centered horizontally, vertical center at 37% of viewport height
 */
object ReticleCropMath {
    const val RETICLE_WIDTH_FRACTION = 0.72f
    const val RETICLE_ASPECT_RATIO = 2.55f
    const val RETICLE_MAX_HEIGHT_FRACTION = 0.16f
    const val RETICLE_CENTER_Y_FRACTION = 0.37f

    fun computeFillCenterCrop(
        bitmapWidth: Int,
        bitmapHeight: Int,
        viewportWidth: Int,
        viewportHeight: Int,
    ): CropBox {
        require(bitmapWidth > 0 && bitmapHeight > 0) { "Bitmap dimensions must be positive" }

        // Fallback when PreviewView has not reported layout bounds yet.
        val viewW = if (viewportWidth > 0) viewportWidth.toFloat() else bitmapWidth.toFloat()
        val viewH = if (viewportHeight > 0) viewportHeight.toFloat() else bitmapHeight.toFloat()

        val bitmapAspect = bitmapWidth.toFloat() / bitmapHeight.toFloat()
        val viewAspect = viewW / viewH

        // Visible sensor sub-rect shown inside PreviewView under FILL_CENTER.
        val visibleW: Float
        val visibleH: Float
        val visibleOffsetX: Float
        val visibleOffsetY: Float
        if (bitmapAspect > viewAspect) {
            visibleH = bitmapHeight.toFloat()
            visibleW = visibleH * viewAspect
            visibleOffsetX = (bitmapWidth - visibleW) / 2f
            visibleOffsetY = 0f
        } else {
            visibleW = bitmapWidth.toFloat()
            visibleH = visibleW / viewAspect
            visibleOffsetX = 0f
            visibleOffsetY = (bitmapHeight - visibleH) / 2f
        }

        // Reticle bounds in viewport pixels -> normalized [0..1] fractions of visible area.
        val reticleViewW = viewW * RETICLE_WIDTH_FRACTION
        val reticleViewH = (reticleViewW / RETICLE_ASPECT_RATIO).coerceAtMost(viewH * RETICLE_MAX_HEIGHT_FRACTION)
        val normLeft = ((viewW - reticleViewW) / 2f) / viewW
        val normTop = (viewH * RETICLE_CENTER_Y_FRACTION - reticleViewH / 2f) / viewH
        val normW = reticleViewW / viewW
        val normH = reticleViewH / viewH

        val rawW = (visibleW * normW).roundToInt().coerceIn(1, bitmapWidth)
        val rawH = (visibleH * normH).roundToInt().coerceIn(1, bitmapHeight)
        val rawLeft = (visibleOffsetX + visibleW * normLeft).roundToInt().coerceIn(0, bitmapWidth - rawW)
        val rawTop = (visibleOffsetY + visibleH * normTop).roundToInt().coerceIn(0, bitmapHeight - rawH)

        return CropBox(left = rawLeft, top = rawTop, width = rawW, height = rawH)
    }
}
