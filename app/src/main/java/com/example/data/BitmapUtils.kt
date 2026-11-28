package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.annotation.DrawableRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

object BitmapUtils {

    private const val MAX_DIMENSION = 1024

    suspend fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.isMutableRequired = false
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                val largest = max(width, height)
                if (largest > MAX_DIMENSION) {
                    val scale = MAX_DIMENSION.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (width * scale).roundToInt().coerceAtLeast(1),
                        (height * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            while (max(boundsOpts.outWidth / sampleSize, boundsOpts.outHeight / sampleSize) > MAX_DIMENSION) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: throw IllegalStateException("تعذر قراءة الصورة المختارة.")
        }

        ensureScaledRgb(rawBitmap)
    }

    suspend fun loadBitmapFromDrawable(
        context: Context,
        @DrawableRes resId: Int
    ): Bitmap = withContext(Dispatchers.IO) {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, boundsOpts)
        var sampleSize = 1
        while (max(boundsOpts.outWidth / sampleSize, boundsOpts.outHeight / sampleSize) > MAX_DIMENSION) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
            ?: throw IllegalStateException("تعذر تحميل الصورة المرجعية.")
        ensureScaledRgb(rawBitmap)
    }

    private fun ensureScaledRgb(source: Bitmap): Bitmap {
        val largest = max(source.width, source.height)
        val scaled = if (largest > MAX_DIMENSION) {
            val ratio = MAX_DIMENSION.toFloat() / largest.toFloat()
            val targetW = (source.width * ratio).roundToInt().coerceAtLeast(1)
            val targetH = (source.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(source, targetW, targetH, true)
        } else {
            source
        }
        return if (scaled.config != Bitmap.Config.ARGB_8888) {
            scaled.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            scaled
        }
    }
}
