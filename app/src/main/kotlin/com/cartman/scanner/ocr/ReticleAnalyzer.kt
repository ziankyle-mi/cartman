package com.cartman.scanner.ocr

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToInt

/**
 * Analyzes only the center shelf-tag reticle region:
 * 1. Measures mean Y-plane luma inside reticle (< 55 => low-light amber hint).
 * 2. Rotates & crops ImageProxy to the reticle bounds.
 * 3. Runs on-device ML Kit Text Recognition v2 -> PriceParser -> FrameStabilizer.
 * 4. Keeps the latest cropped 160x80 bitmap so Add can save a thumbnail without ImageCapture.
 */
class ReticleAnalyzer(
    private val onResult: (lockedPriceCents: Long?, isLowLight: Boolean) -> Unit,
) : ImageAnalysis.Analyzer {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val stabilizer = FrameStabilizer()
    private val paused = AtomicBoolean(false)
    private val busy = AtomicBoolean(false)
    private val latestThumbRef = AtomicReference<Bitmap?>(null)

    fun setPaused(isPaused: Boolean) {
        val changed = paused.getAndSet(isPaused) != isPaused
        if (isPaused && changed) {
            stabilizer.reset()
        }
    }

    fun snapshotThumbnail(): Bitmap? {
        val bmp = latestThumbRef.get() ?: return null
        return if (!bmp.isRecycled) bmp.copy(Bitmap.Config.ARGB_8888, false) else null
    }

    fun close() {
        recognizer.close()
    }

    override fun analyze(imageProxy: ImageProxy) {
        if (paused.get() || !busy.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        val lowLight = try {
            computeCenterLuma(imageProxy) < LOW_LIGHT_LUMA_THRESHOLD
        } catch (_: Exception) {
            false
        }

        val cropped = try {
            cropToReticle(imageProxy)
        } catch (_: Exception) {
            null
        }

        if (cropped == null) {
            busy.set(false)
            imageProxy.close()
            return
        }

        val input = InputImage.fromBitmap(cropped, 0)
        recognizer.process(input)
            .addOnSuccessListener { visionText ->
                val lines = visionText.textBlocks.flatMap { block ->
                    block.lines.mapNotNull { line ->
                        val box = line.boundingBox ?: return@mapNotNull null
                        val elements = line.elements.mapNotNull { el ->
                            val eBox = el.boundingBox ?: return@mapNotNull null
                            OcrElement(
                                text = el.text,
                                heightPx = eBox.height(),
                                topPx = eBox.top,
                            )
                        }
                        OcrLine(
                            text = line.text,
                            heightPx = box.height(),
                            elements = elements,
                        )
                    }
                }
                val parsed = PriceParser.parseBestPrice(lines)
                val locked = stabilizer.submit(parsed)
                if (locked != null) {
                    val thumb = Bitmap.createScaledBitmap(cropped, THUMB_WIDTH, THUMB_HEIGHT, true)
                    latestThumbRef.set(thumb)
                }
                onResult(locked, lowLight)
            }
            .addOnFailureListener {
                onResult(stabilizer.submit(null), lowLight)
            }
            .addOnCompleteListener {
                if (!cropped.isRecycled) cropped.recycle()
                busy.set(false)
                imageProxy.close()
            }
    }

    private fun computeCenterLuma(imageProxy: ImageProxy): Float {
        val yPlane = imageProxy.planes.firstOrNull() ?: return 128f
        val buffer = yPlane.buffer
        val rowStride = yPlane.rowStride
        val width = imageProxy.width
        val height = imageProxy.height
        val startX = (width * 0.25f).toInt()
        val endX = (width * 0.75f).toInt()
        val startY = (height * 0.35f).toInt()
        val endY = (height * 0.65f).toInt()

        var sum = 0L
        var count = 0
        var y = startY
        while (y < endY) {
            var x = startX
            val rowOffset = y * rowStride
            while (x < endX) {
                val idx = rowOffset + x
                if (idx in 0 until buffer.limit()) {
                    sum += (buffer.get(idx).toInt() and 0xFF)
                    count++
                }
                x += 16
            }
            y += 16
        }
        return if (count == 0) 128f else sum.toFloat() / count
    }

    private fun cropToReticle(imageProxy: ImageProxy): Bitmap? {
        val raw = imageProxy.toBitmap()
        val rotation = imageProxy.imageInfo.rotationDegrees
        val upright = if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }

        // Matches the centered horizontal 2.6:1 shelf-tag reticle in ScannerScreen.
        val cropW = (upright.width * RETICLE_WIDTH_FRACTION).roundToInt().coerceIn(64, upright.width)
        val cropH = (upright.height * RETICLE_HEIGHT_FRACTION).roundToInt().coerceIn(48, upright.height)
        val left = ((upright.width - cropW) / 2).coerceIn(0, upright.width - cropW)
        val top = ((upright.height * RETICLE_CENTER_Y_FRACTION) - cropH / 2f)
            .roundToInt()
            .coerceIn(0, upright.height - cropH)

        return Bitmap.createBitmap(upright, left, top, cropW, cropH).also {
            if (it !== upright) upright.recycle()
        }
    }

    companion object {
        private const val LOW_LIGHT_LUMA_THRESHOLD = 55f
        private const val RETICLE_WIDTH_FRACTION = 0.74f
        private const val RETICLE_HEIGHT_FRACTION = 0.22f
        private const val RETICLE_CENTER_Y_FRACTION = 0.44f
        private const val THUMB_WIDTH = 160
        private const val THUMB_HEIGHT = 80
    }
}
