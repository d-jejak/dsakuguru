package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import java.io.File
import java.io.FileOutputStream

/**
 * Zero-permission School Letterhead (Kop Sekolah) logo storage helper.
 * Accepts Android Photo Picker URIs, preserves transparency and aspect ratio,
 * saves scaled PNG files inside app-internal storage (`filesDir/kop_logos`).
 */
object SchoolLogoHelper {

    private const val TAG = "SchoolLogoHelper"
    private const val MAX_LOGO_PX = 320

    private fun sanitizeToken(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_").ifBlank { "school" }

    fun isValidLogoFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val file = File(path)
        return file.exists() && file.isFile && file.length() > 0L
    }

    fun saveLogoFromUri(
        context: Context,
        userId: String,
        uri: Uri,
        side: String = "kiri"
    ): String? {
        return runCatching {
            val appCtx = context.applicationContext
            val decoded = decodeBitmap(appCtx, uri) ?: return null
            val srcW = decoded.width.coerceAtLeast(1)
            val srcH = decoded.height.coerceAtLeast(1)
            val maxDim = maxOf(srcW, srcH)
            val finalBitmap = if (maxDim > MAX_LOGO_PX) {
                val scale = MAX_LOGO_PX.toFloat() / maxDim.toFloat()
                val targetW = (srcW * scale).toInt().coerceAtLeast(1)
                val targetH = (srcH * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val dir = File(appCtx.filesDir, "kop_logos").apply { mkdirs() }
            val cleanSide = if (side.equals("kanan", ignoreCase = true)) "kanan" else "kiri"
            val prefix = "kop_logo_${sanitizeToken(userId)}_${cleanSide}_"
            val ts = System.currentTimeMillis()
            val tempFile = File(dir, "${prefix}${ts}.tmp")
            val outFile = File(dir, "${prefix}${ts}.png")

            FileOutputStream(tempFile).use { fos ->
                val ok = finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                fos.flush()
                runCatching { fos.fd.sync() }
                finalBitmap.recycle()
                if (!ok) {
                    runCatching { tempFile.delete() }
                    return null
                }
            }

            val target = if (tempFile.renameTo(outFile)) {
                outFile
            } else {
                tempFile.copyTo(outFile, overwrite = true)
                runCatching { tempFile.delete() }
                outFile
            }

            if (!isValidLogoFile(target.absolutePath)) return null

            // Clean up previous logo files for this user & side only after new file succeeds
            dir.listFiles { f ->
                f.absolutePath != target.absolutePath &&
                    f.name.startsWith(prefix, ignoreCase = true) &&
                    f.name.endsWith(".png", ignoreCase = true)
            }?.forEach { old -> runCatching { old.delete() } }

            target.absolutePath
        }.onFailure { err ->
            Log.e(TAG, "Failed to save school logo from URI: $uri", err)
        }.getOrNull()
    }

    fun loadLogoBitmap(path: String?): Bitmap? {
        if (!isValidLogoFile(path)) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(path, opts)
        }.onFailure { err ->
            Log.w(TAG, "Failed to decode school logo at $path", err)
        }.getOrNull()
    }

    fun deleteLogoFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.absolutePath.contains("kop_logos")) {
                file.delete()
            }
        }
    }

    private fun decodeBitmap(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val viaDecoder = runCatching {
                val source = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val maxDim = maxOf(w, h)
                    if (maxDim > MAX_LOGO_PX * 2) {
                        val scale = (MAX_LOGO_PX * 2).toFloat() / maxDim.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
            if (viaDecoder != null) return viaDecoder
        }

        val bytes = runCatching { resolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while ((bounds.outWidth / sample) > MAX_LOGO_PX * 2 && (bounds.outHeight / sample) > MAX_LOGO_PX * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }
}
