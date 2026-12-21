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
 * Persists avatars atomically to app-internal storage (`filesDir/avatars`) with `fd.sync()`,
 * commits synchronous SharedPreferences indexes keyed by BOTH userId and normalized email
 * (surviving force-close and cloud user-id changes), and supports direct disk recovery.
 */
object ProfilePhotoHelper {

    private const val TAG = "ProfilePhotoHelper"
    private const val MAX_AVATAR_PX = 512
    private const val AVATAR_PREFS_NAME = "dsaku_avatar_prefs"

    private val memoryCache = ConcurrentHashMap<String, ImageBitmap>()

    fun getCachedBitmap(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        return memoryCache[path]
    }

    internal fun clearMemoryCache() {
        memoryCache.clear()
    }

    fun normalizeEmailKey(email: String?): String {
        return email.orEmpty().trim().lowercase()
    }

    private fun sanitizeFileToken(raw: String): String {
        return raw.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_").ifBlank { "user" }
    }

    fun isValidAvatarFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val file = File(path)
        return file.exists() && file.isFile && file.length() > 0L
    }

    fun persistPhotoPathSync(
        context: Context,
        userId: String,
        userEmail: String = "",
        path: String?
    ) {
        val prefs = context.applicationContext.getSharedPreferences(AVATAR_PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        val cleanId = userId.trim()
        val cleanEmail = normalizeEmailKey(userEmail)
        if (path.isNullOrBlank()) {
            if (cleanId.isNotBlank()) editor.remove("id_$cleanId")
            if (cleanEmail.isNotBlank()) editor.remove("email_$cleanEmail")
        } else {
            if (cleanId.isNotBlank()) editor.putString("id_$cleanId", path)
            if (cleanEmail.isNotBlank()) editor.putString("email_$cleanEmail", path)
        }
        // commit() guarantees synchronous flush to disk even if app is closed immediately
        editor.commit()
    }

    fun resolveSavedAvatarPath(
        context: Context,
        userId: String,
        userEmail: String = "",
        preferredCandidate: String? = null
    ): String? {
        if (isValidAvatarFile(preferredCandidate)) {
            return preferredCandidate
        }

        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(AVATAR_PREFS_NAME, Context.MODE_PRIVATE)
        val cleanId = userId.trim()
        val cleanEmail = normalizeEmailKey(userEmail)

        if (cleanId.isNotBlank()) {
            val fromId = prefs.getString("id_$cleanId", null)
            if (isValidAvatarFile(fromId)) return fromId
        }
        if (cleanEmail.isNotBlank()) {
            val fromEmail = prefs.getString("email_$cleanEmail", null)
            if (isValidAvatarFile(fromEmail)) return fromEmail
        }

        // Fallback: scan internal avatars directory directly for matching files
        val avatarsDir = File(appCtx.filesDir, "avatars")
        if (!avatarsDir.exists() || !avatarsDir.isDirectory) return null

        val candidatePrefixes = buildList {
            if (cleanEmail.isNotBlank()) {
                add("avatar_email_${sanitizeFileToken(cleanEmail)}_")
            }
            if (cleanId.isNotBlank()) {
                add("avatar_${sanitizeFileToken(cleanId)}_")
                // Legacy mixed-case token compatibility from older versions
                val legacyId = cleanId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "user" }
                add("avatar_${legacyId}_")
            }
        }.distinct()

        val matchedFile = avatarsDir.listFiles { file ->
            file.isFile &&
                file.length() > 0L &&
                file.name.endsWith(".jpg", ignoreCase = true) &&
                candidatePrefixes.any { prefix -> file.name.startsWith(prefix, ignoreCase = true) }
        }?.maxByOrNull { it.lastModified() }

        return matchedFile?.absolutePath?.also { recoveredPath ->
            persistPhotoPathSync(appCtx, cleanId, cleanEmail, recoveredPath)
        }
    }

    fun saveProfilePhotoFromUri(
        context: Context,
        userId: String,
        uri: Uri,
        userEmail: String = ""
    ): String? {
        return runCatching {
            val appCtx = context.applicationContext
            val cleanId = userId.trim()
            val cleanEmail = normalizeEmailKey(userEmail)
            val decoded = decodeBitmapFromUri(appCtx, uri) ?: return null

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

            val avatarsDir = File(appCtx.filesDir, "avatars").apply { mkdirs() }
            val filePrefix = if (cleanEmail.isNotBlank()) {
                "avatar_email_${sanitizeFileToken(cleanEmail)}_"
            } else {
                "avatar_${sanitizeFileToken(cleanId)}_"
            }
            val timestamp = System.currentTimeMillis()
            val tempFile = File(avatarsDir, "${filePrefix}${timestamp}.tmp")
            val outFile = File(avatarsDir, "${filePrefix}${timestamp}.jpg")

            FileOutputStream(tempFile).use { fos ->
                val ok = finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                fos.flush()
                runCatching { fos.fd.sync() }
                if (!ok) {
                    finalBitmap.recycle()
                    runCatching { tempFile.delete() }
                    return null
                }
            }

            if (!tempFile.exists() || tempFile.length() == 0L) {
                finalBitmap.recycle()
                runCatching { tempFile.delete() }
                return null
            }

            val targetFile = if (tempFile.renameTo(outFile)) {
                outFile
            } else {
                tempFile.copyTo(outFile, overwrite = true)
                runCatching { tempFile.delete() }
                outFile
            }

            if (!isValidAvatarFile(targetFile.absolutePath)) {
                finalBitmap.recycle()
                return null
            }

            // Clean up older avatar files for this account only AFTER the new file is safely on disk
            val oldPrefixes = buildList {
                add(filePrefix)
                if (cleanId.isNotBlank()) {
                    add("avatar_${sanitizeFileToken(cleanId)}_")
                    val legacyId = cleanId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "user" }
                    add("avatar_${legacyId}_")
                }
            }.distinct()

            avatarsDir.listFiles { file ->
                file.absolutePath != targetFile.absolutePath &&
                    file.name.endsWith(".jpg", ignoreCase = true) &&
                    oldPrefixes.any { prefix -> file.name.startsWith(prefix, ignoreCase = true) }
            }?.forEach { oldFile ->
                memoryCache.remove(oldFile.absolutePath)
                runCatching { oldFile.delete() }
            }

            // Persist synchronously to SharedPreferences immediately so force-close cannot lose the path
            persistPhotoPathSync(appCtx, cleanId, cleanEmail, targetFile.absolutePath)

            // Populate in-memory cache immediately with an independent copy so UI shows it right away
            val displayCopy = finalBitmap.copy(Bitmap.Config.ARGB_8888, false)
            finalBitmap.recycle()
            if (displayCopy != null) {
                memoryCache[targetFile.absolutePath] = displayCopy.asImageBitmap()
            }

            targetFile.absolutePath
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
            val decoded = BitmapFactory.decodeFile(file.absolutePath, opts)
                ?: runCatching {
                    val bytes = file.readBytes()
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                }.getOrNull()
            decoded?.asImageBitmap()?.also { img ->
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

    /**
     * Encodes a saved avatar file (or Photo Picker URI) into a compact 220x220 JPEG Data URL
     * (~10-18 KB) suitable for syncing inside the teacher's Cloud Digital Portfolio JSON.
     */
    fun encodeFileToDataUrl(path: String?, maxDim: Int = 220, quality: Int = 78): String {
        if (path.isNullOrBlank()) return ""
        val file = File(path)
        if (!file.exists() || !file.isFile || file.length() == 0L) return ""
        return runCatching {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return ""
            val encoded = bitmapToSquareJpegDataUrl(raw, maxDim, quality)
            raw.recycle()
            encoded
        }.getOrDefault("")
    }

    fun encodeUriToDataUrl(context: Context, uri: Uri, maxDim: Int = 220, quality: Int = 78): String {
        return runCatching {
            val raw = decodeBitmapFromUri(context.applicationContext, uri) ?: return ""
            val encoded = bitmapToSquareJpegDataUrl(raw, maxDim, quality)
            raw.recycle()
            encoded
        }.getOrDefault("")
    }

    private fun bitmapToSquareJpegDataUrl(source: Bitmap, maxDim: Int, quality: Int): String {
        val soft = if (source.config == Bitmap.Config.ARGB_8888) source else source.copy(Bitmap.Config.ARGB_8888, false)
        val sq = min(soft.width, soft.height).coerceAtLeast(1)
        val crop = Bitmap.createBitmap(soft, (soft.width - sq) / 2, (soft.height - sq) / 2, sq, sq)
        val scaled = if (sq > maxDim) Bitmap.createScaledBitmap(crop, maxDim, maxDim, true) else crop
        val baos = java.io.ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        if (scaled !== crop) scaled.recycle()
        if (crop !== soft) crop.recycle()
        if (soft !== source) soft.recycle()
        val b64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    fun decodeDataUrlToBitmap(dataUrl: String?): Bitmap? {
        if (dataUrl.isNullOrBlank()) return null
        val comma = dataUrl.indexOf(',')
        if (comma < 0) return null
        return runCatching {
            val bytes = android.util.Base64.decode(dataUrl.substring(comma + 1), android.util.Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
