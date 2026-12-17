package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Zero-permission profile photo storage helper using Android Photo Picker URIs.
 * Copies and downscales the picked image into app-private internal storage so it
 * persists cleanly across app restarts without requiring any storage permissions.
 */
object ProfilePhotoHelper {

    private const val MAX_AVATAR_PX = 512

    fun saveProfilePhotoFromUri(context: Context, userId: String, uri: Uri): String? {
        return runCatching {
            val safeId = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "user" }
            val resolver = context.contentResolver

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return null

            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return null

            var sampleSize = 1
            while ((srcW / sampleSize) > MAX_AVATAR_PX * 2 && (srcH / sampleSize) > MAX_AVATAR_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val squareSize = min(decoded.width, decoded.height)
            val offsetX = (decoded.width - squareSize) / 2
            val offsetY = (decoded.height - squareSize) / 2
            val cropped = Bitmap.createBitmap(decoded, offsetX, offsetY, squareSize, squareSize)
            if (cropped !== decoded) decoded.recycle()

            val finalBitmap = if (squareSize > MAX_AVATAR_PX) {
                Bitmap.createScaledBitmap(cropped, MAX_AVATAR_PX, MAX_AVATAR_PX, true).also {
                    if (it !== cropped) cropped.recycle()
                }
            } else {
                cropped
            }

            val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
            // Remove previous avatar files for this user to keep storage clean
            avatarsDir.listFiles { file ->
                file.name.startsWith("avatar_${safeId}_") && file.name.endsWith(".jpg")
            }?.forEach { oldFile -> runCatching { oldFile.delete() } }

            val outFile = File(avatarsDir, "avatar_${safeId}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            finalBitmap.recycle()

            outFile.absolutePath
        }.getOrNull()
    }

    fun loadAvatarBitmap(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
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
