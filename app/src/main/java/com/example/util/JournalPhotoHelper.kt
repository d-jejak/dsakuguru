package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Saves optional journal class proof photos picked via zero-permission Android Photo Picker
 * into app-internal filesDir/journal_photos/ with clean downscaling and JPEG compression.
 */
object JournalPhotoHelper {

    private const val DIR_NAME = "journal_photos"
    private const val MAX_DIMENSION = 1280

    suspend fun savePickedPhoto(context: Context, sourceUri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                // 1. Read bounds first to calculate safe inSampleSize
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(sourceUri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, bounds)
                } ?: throw IllegalStateException("Tidak dapat membaca foto yang dipilih.")

                val srcWidth = bounds.outWidth
                val srcHeight = bounds.outHeight
                if (srcWidth <= 0 || srcHeight <= 0) {
                    throw IllegalStateException("Format gambar tidak dikenali.")
                }

                var sampleSize = 1
                while ((srcWidth / sampleSize) > MAX_DIMENSION * 2 || (srcHeight / sampleSize) > MAX_DIMENSION * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(sourceUri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, decodeOpts)
                } ?: throw IllegalStateException("Gagal memproses foto bukti kelas.")

                // 2. Final scale down if still > MAX_DIMENSION
                val finalBitmap = scaleDownIfNeeded(decoded, MAX_DIMENSION)

                val targetDir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
                val outFile = File(targetDir, "journal_${UUID.randomUUID().toString().take(12)}.jpg")
                FileOutputStream(outFile).use { fos ->
                    finalBitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                }
                if (finalBitmap !== decoded) {
                    finalBitmap.recycle()
                }
                decoded.recycle()
                outFile.absolutePath
            }
        }

    fun deletePhotoQuietly(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val f = File(path)
            if (f.exists() && f.isFile) f.delete()
        }
    }

    fun decodeThumbnail(path: String, maxSizePx: Int = 640): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxSizePx * 2 || bounds.outHeight / sample > maxSizePx * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = maxOf(w, h)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
