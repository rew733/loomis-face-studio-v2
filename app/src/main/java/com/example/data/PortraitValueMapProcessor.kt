package com.example.data

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.ValueMapMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Generates classical artist value studies (Grayscale, 2-value Notan, 3-value shadow/midtone/light,
 * and 5-value graphite study) off the main thread for shadow-shape analysis.
 */
object PortraitValueMapProcessor {

    private const val MAX_PROCESSING_DIM = 920

    suspend fun generateValueMap(
        source: Bitmap,
        mode: ValueMapMode,
        thresholdBias: Float
    ): Bitmap = withContext(Dispatchers.Default) {
        if (mode == ValueMapMode.OFF) return@withContext source

        val workBitmap = downscaleIfNeeded(source)
        val width = workBitmap.width
        val height = workBitmap.height
        val pixels = IntArray(width * height)
        workBitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val biasShift = (thresholdBias.coerceIn(-0.25f, 0.25f) * 255f)
        val outPixels = IntArray(pixels.size)

        // Classical warm-charcoal & parchment value palette (easy on artist eyes)
        val cNotanDark = Color.rgb(26, 23, 21)
        val cNotanLight = Color.rgb(243, 236, 224)

        val c3Dark = Color.rgb(28, 25, 23)
        val c3Mid = Color.rgb(134, 128, 120)
        val c3Light = Color.rgb(242, 235, 224)

        val c5Values = intArrayOf(
            Color.rgb(24, 21, 20),
            Color.rgb(76, 72, 68),
            Color.rgb(134, 128, 121),
            Color.rgb(190, 184, 174),
            Color.rgb(244, 238, 228)
        )

        for (i in pixels.indices) {
            val px = pixels[i]
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF

            // Perceptual Rec.709 luminance shifted by artist shadow cutoff bias
            val lum = (0.299f * r + 0.587f * g + 0.114f * b + biasShift).coerceIn(0f, 255f)

            outPixels[i] = when (mode) {
                ValueMapMode.OFF -> px
                ValueMapMode.GRAYSCALE -> {
                    val v = lum.roundToInt().coerceIn(0, 255)
                    Color.rgb(v, v, v)
                }
                ValueMapMode.NOTAN_2 -> {
                    if (lum < 126f) cNotanDark else cNotanLight
                }
                ValueMapMode.VALUES_3 -> {
                    when {
                        lum < 88f -> c3Dark
                        lum < 172f -> c3Mid
                        else -> c3Light
                    }
                }
                ValueMapMode.VALUES_5 -> {
                    val idx = when {
                        lum < 56f -> 0
                        lum < 108f -> 1
                        lum < 156f -> 2
                        lum < 204f -> 3
                        else -> 4
                    }
                    c5Values[idx]
                }
            }
        }

        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPixels, 0, width, 0, 0, width, height)
        }
    }

    private fun downscaleIfNeeded(source: Bitmap): Bitmap {
        val maxSide = max(source.width, source.height)
        if (maxSide <= MAX_PROCESSING_DIM) return source
        val scale = MAX_PROCESSING_DIM.toFloat() / maxSide.toFloat()
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
