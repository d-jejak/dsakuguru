package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

/**
 * Zero-permission profile photo storage helper using Android Photo Picker URIs.
 * Uses ImageDecoder on API 28+ (handling HEIC, WebP, EXIF rotation, and Photo Picker URIs)
 * with single-pass BitmapFactory fallback on older Android versions, plus an in-memory cache
 * for instant, flicker-free rendering across Beranda and Profil.
 */
object ProfilePhotoHelper {

    private const val TAG = "ProfilePhotoHelper"
    private const val MAX_AVATAR_PX = 512

    private val memoryCache = ConcurrentHashMap<String, ImageBitmap>()

    fun getCachedBitmap(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        return memoryCache[path]
    }

    fun saveProfilePhotoFromUri(context: Context, userId: String, uri: Uri): String? {
        return runCatching {
            val safeId = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "user" }
            val decoded = decodeBitmapFromUri(context, uri) ?: return null

            val softwareBitmap = if (decoded.config == Bitmap.Config.ARGB_8888) {
                decoded
            } else {
                decoded.copy(Bitmap.Config.ARGB_8888, false).also {
                    if (it !== decoded) decoded.recycle()
                }
            }

            val squareSize = min(softwareBitmap.width, softwareBitmap.height).coerceAtLeast(1)
            val offsetX = (softwareBitmap.width - squareSize) / 2
            val offsetY = (softwareBitmap.height - squareSize) / 2
            val cropped = Bitmap.createBitmap(softwareBitmap, offsetX, offsetY, squareSize, squareSize)
            if (cropped !== softwareBitmap) softwareBitmap.recycle()

            val finalBitmap = if (squareSize > MAX_AVATAR_PX) {
                Bitmap.createScaledBitmap(cropped, MAX_AVATAR_PX, MAX_AVATAR_PX, true).also {
                    if (it !== cropped) cropped.recycle()
                }
            } else {
                cropped
            }

            val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
            avatarsDir.listFiles { file ->
                file.name.startsWith("avatar_${safeId}_") && file.name.endsWith(".jpg")
            }?.forEach { oldFile ->
                memoryCache.remove(oldFile.absolutePath)
                runCatching { oldFile.delete() }
            }

            val outFile = File(avatarsDir, "avatar_${safeId}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                val ok = finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                fos.flush()
                if (!ok) {
                    finalBitmap.recycle()
                    return null
                }
            }

            if (!outFile.exists() || outFile.length() == 0L) {
                finalBitmap.recycle()
                return null
            }

            // Populate in-memory cache immediately with an independent copy so UI shows it right away
            val displayCopy = finalBitmap.copy(Bitmap.Config.ARGB_8888, false)
            finalBitmap.recycle()
            if (displayCopy != null) {
                memoryCache[outFile.absolutePath] = displayCopy.asImageBitmap()
            }

            outFile.absolutePath
        }.onFailure { err ->
            Log.e(TAG, "Failed to save profile photo from URI: $uri", err)
        }.getOrNull()
    }

    private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver

        // Path 1: Android 9+ ImageDecoder (best support for Photo Picker, HEIC, WebP & EXIF rotation)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val viaImageDecoder = runCatching {
                val source = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val maxDim = maxOf(w, h)
                    if (maxDim > MAX_AVATAR_PX * 2) {
                        val scale = (MAX_AVATAR_PX * 2).toFloat() / maxDim.toFloat()
                        val targetW = (w * scale).toInt().coerceAtLeast(1)
                        val targetH = (h * scale).toInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "ImageDecoder failed, falling back to BitmapFactory", err)
            }.getOrNull()
            if (viaImageDecoder != null) return viaImageDecoder
        }

        // Path 2: Single-pass ByteArray read (avoids opening Photo Picker stream twice)
        val bytes = runCatching {
            resolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
        if (bytes != null && bytes.isNotEmpty()) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val sampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            if (decoded != null) return decoded
        }

        // Path 3: ParcelFileDescriptor fallback
        return runCatching {
            resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                val fd = pfd.fileDescriptor
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFileDescriptor(fd, null, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeFileDescriptor(fd, null, opts)
            }
        }.getOrNull()
    }

    private fun computeSampleSize(srcW: Int, srcH: Int): Int {
        if (srcW <= 0 || srcH <= 0) return 1
        var sampleSize = 1
        while ((srcW / sampleSize) > MAX_AVATAR_PX * 2 && (srcH / sampleSize) > MAX_AVATAR_PX * 2) {
            sampleSize *= 2
        }
        return sampleSize
    }

    fun loadAvatarBitmap(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        memoryCache[path]?.let { return it }

        val file = File(path)
        if (!file.exists() || !file.isFile || file.length() == 0L) return null

        return runCatching {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()?.also { img ->
                memoryCache[path] = img
            }
        }.onFailure { err ->
            Log.e(TAG, "Failed to decode saved avatar file: $path", err)
        }.getOrNull()
    }

    fun initialsFromName(fullName: String): String {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "GU"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
        }
    }
}
