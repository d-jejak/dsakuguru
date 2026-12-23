package com.example.util

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer

/**
 * Strict validator for Google Form exam URLs & lightweight offline ZXing QR decoder.
 */
object ExamUrlValidator {
    fun normalizeAndValidateGoogleFormUrl(rawInput: String?): String? {
        val trimmed = rawInput.orEmpty().trim()
        if (trimmed.isBlank()) return null
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val uri = runCatching { android.net.Uri.parse(withScheme) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "https" && scheme != "http") return null
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path?.lowercase().orEmpty()
        val isFormsShort = host == "forms.gle" && path.length > 1
        val isDocsForm = (host == "docs.google.com" || host.endsWith(".docs.google.com")) &&
            path.startsWith("/forms/")
        return if (isFormsShort || isDocsForm) {
            if (scheme == "http") withScheme.replaceFirst("http://", "https://", ignoreCase = true)
            else withScheme
        } else {
            null
        }
    }

    /**
     * Allowlist for WebView navigation inside Anti-Nyontek Exam mode:
     * only Google Forms + Google sign-in/static resources required to render & submit forms.
     */
    fun isAllowedDuringExamNavigation(url: String?): Boolean {
        val uri = runCatching { android.net.Uri.parse(url.orEmpty()) }.getOrNull() ?: return false
        val host = uri.host?.lowercase().orEmpty()
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "https" && scheme != "about" && scheme != "data") return false
        if (scheme == "about" || scheme == "data") return true
        return host == "docs.google.com" ||
            host == "forms.gle" ||
            host == "accounts.google.com" ||
            host == "myaccount.google.com" ||
            host.endsWith(".googleusercontent.com") ||
            host.endsWith(".gstatic.com") ||
            host == "www.google.com" && (uri.path.orEmpty().startsWith("/recaptcha") || uri.path.orEmpty().startsWith("/accounts"))
    }

    fun decodeQrFromYuv(
        data: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int
    ): String? {
        return runCatching {
            val clean = if (rowStride == width) {
                data
            } else {
                val out = ByteArray(width * height)
                var srcOffset = 0
                var dstOffset = 0
                for (row in 0 until height) {
                    val copyLen = minOf(width, data.size - srcOffset)
                    if (copyLen <= 0) break
                    System.arraycopy(data, srcOffset, out, dstOffset, copyLen)
                    srcOffset += rowStride
                    dstOffset += width
                }
                out
            }
            val source = PlanarYUVLuminanceSource(clean, width, height, 0, 0, width, height, false)
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            val reader = MultiFormatReader().apply {
                setHints(mapOf(DecodeHintType.TRY_HARDER to true))
            }
            reader.decode(bitmap).text
        }.getOrNull()
    }

    fun decodeQrFromGalleryUri(context: Context, uri: Uri): String? {
        return runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val w = bmp.width
            val h = bmp.height
            val pixels = IntArray(w * h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            val source = RGBLuminanceSource(w, h, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            val reader = MultiFormatReader().apply {
                setHints(mapOf(DecodeHintType.TRY_HARDER to true))
            }
            reader.decode(binaryBitmap).text
        }.getOrNull()
    }
}
