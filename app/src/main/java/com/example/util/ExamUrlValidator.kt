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
    /**
     * Accepts any valid web exam URL (`https://` or `http://`) such as Google Form,
     * Quizizz, Wordwall, Microsoft Forms, school CBT, shortlinks (bit.ly, s.id), etc.
     * Blocks dangerous or non-web schemes (`javascript:`, `file:`, `intent:`, `data:`, etc.).
     */
    fun normalizeAndValidateExamUrl(rawInput: String?): String? {
        val trimmed = rawInput.orEmpty().trim()
        if (trimmed.isBlank()) return null
        val lower = trimmed.lowercase()
        // Explicitly reject non-web schemes
        val colonIdx = lower.indexOf(':')
        if (colonIdx > 0 && !lower.startsWith("http://") && !lower.startsWith("https://")) {
            val maybeScheme = lower.substring(0, colonIdx)
            val isDomainWithPort = maybeScheme.contains('.') && !maybeScheme.contains(' ')
            if (!isDomainWithPort) return null
        }
        val withScheme = if (lower.startsWith("http://") || lower.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val uri = runCatching { android.net.Uri.parse(withScheme) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "https" && scheme != "http") return null
        val host = uri.host?.lowercase().orEmpty()
        if (host.isBlank() || host.contains(' ')) return null
        val looksLikeValidHost = host.contains('.') || host == "localhost"
        return if (looksLikeValidHost) withScheme else null
    }

    /**
     * Backward-compatible alias used by older call sites.
     */
    fun normalizeAndValidateGoogleFormUrl(rawInput: String?): String? =
        normalizeAndValidateExamUrl(rawInput)

    /**
     * Allowlist for WebView navigation inside Anti-Nyontek Exam mode:
     * allows standard web pages (`https://`, `http://`, `about:`, `data:`) so redirects
     * and non-Google-Form CBT platforms work smoothly, while blocking app-escape schemes
     * (`intent:`, `whatsapp:`, `tel:`, `mailto:`, `market:`, `file:`, `javascript:`).
     */
    fun isAllowedDuringExamNavigation(url: String?): Boolean {
        val uri = runCatching { android.net.Uri.parse(url.orEmpty()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme == "about" || scheme == "data" || scheme == "blob") return true
        if (scheme != "https" && scheme != "http") return false
        val host = uri.host?.lowercase().orEmpty()
        return host.isNotBlank()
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
