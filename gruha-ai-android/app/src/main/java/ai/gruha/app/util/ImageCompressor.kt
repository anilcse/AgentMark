package ai.gruha.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImageCompressor {
    private const val MAX_BYTES = 1_800_000
    private const val MAX_DIMENSION = 1920

    fun compressToJpegFile(context: Context, sourceFile: File): File =
        compressToJpegFile(context, Uri.fromFile(sourceFile))

    /**
     * Compresses image toward max ~1.8MB for upload. Returns a JPEG file in cache.
     */
    fun compressToJpegFile(context: Context, sourceUri: Uri): File {
        val resolver = context.contentResolver
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(sourceUri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
        var sample = 1
        while (
            max(opts.outWidth, opts.outHeight) / sample > MAX_DIMENSION
        ) {
            sample *= 2
        }
        val loadOpts =
            BitmapFactory.Options().apply {
                inSampleSize = sample
            }
        var bitmap =
            resolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, loadOpts)
            } ?: error("Could not decode image")
        val w = bitmap.width
        val h = bitmap.height
        val longSide = max(w, h)
        if (longSide > MAX_DIMENSION) {
            val scale = MAX_DIMENSION.toFloat() / longSide
            val nw = (w * scale).roundToInt().coerceAtLeast(1)
            val nh = (h * scale).roundToInt().coerceAtLeast(1)
            val scaled = bitmap.scale(nw, nh)
            bitmap.recycle()
            bitmap = scaled
        }
        val out = File(context.cacheDir, "upload_${System.currentTimeMillis()}.jpg")
        var quality = 88
        fun write(): Int {
            ByteArrayOutputStream().use { bos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, bos)
                val bytes = bos.toByteArray()
                FileOutputStream(out).use { fos -> fos.write(bytes) }
                return bytes.size
            }
        }
        var size = write()
        while (size > MAX_BYTES && quality > 40) {
            quality -= 8
            size = write()
        }
        bitmap.recycle()
        return out
    }
}
