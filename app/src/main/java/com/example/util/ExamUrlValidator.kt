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
    private val embeddedHttpUrlRegex = Regex("""https?://[^\s"'<>\]\)]+""", RegexOption.IGNORE_CASE)
    private val fallbackUrlRegex = Regex("""S\.browser_fallback_url=([^;\s]+)""", RegexOption.IGNORE_CASE)
    private val base64CandidateRegex = Regex("""^[A-Za-z0-9+/=_-]{16,}$""")

    /**
     * Accepts any valid web exam URL (`https://` or `http://`) — including Google Form,
     * Quizizz, Wordwall, Microsoft Forms, school CBT, IP:port servers, shortlinks,
     * URLs embedded inside text/JSON, `intent://` fallback URLs, and Base64-encoded URLs.
     * Blocks dangerous non-web schemes (`javascript:`, `file:`, `data:`, etc.).
     */
    fun normalizeAndValidateExamUrl(rawInput: String?): String? {
        val cleaned = rawInput.orEmpty()
            .replace("\uFEFF", "")
            .replace("\u200B", "")
            .trim()
        if (cleaned.isBlank()) return null

        // 1. Check intent:// fallback URL (e.g., from school app QR codes)
        fallbackUrlRegex.find(cleaned)?.groupValues?.getOrNull(1)?.let { encoded ->
            val decoded = runCatching { android.net.Uri.decode(encoded) }.getOrNull()
            validateSingleHttpUrl(decoded)?.let { return it }
        }

        // 2. Try direct HTTP/HTTPS or bare domain/IP validation
        validateSingleHttpUrl(cleaned)?.let { return it }

        // 3. Extract first embedded http(s) URL from text, JSON, or wrapper strings
        embeddedHttpUrlRegex.find(cleaned)?.value?.let { match ->
            val trimmedMatch = match.trimEnd('.', ',', ';', ')', ']', '"', '\'')
            validateSingleHttpUrl(trimmedMatch)?.let { return it }
        }

        // 4. Try Base64 decoding (used by some CBT / Exambro QR generators)
        val compact = cleaned.replace("\\s+".toRegex(), "")
        if (base64CandidateRegex.matches(compact)) {
            val decodedText = runCatching {
                val flags = if (compact.contains('-') || compact.contains('_')) {
                    android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
                } else {
                    android.util.Base64.DEFAULT
                }
                String(android.util.Base64.decode(compact, flags), Charsets.UTF_8).trim()
            }.getOrNull()
            if (!decodedText.isNullOrBlank()) {
                validateSingleHttpUrl(decodedText)?.let { return it }
                embeddedHttpUrlRegex.find(decodedText)?.value?.let { match ->
                    val trimmedMatch = match.trimEnd('.', ',', ';', ')', ']', '"', '\'')
                    validateSingleHttpUrl(trimmedMatch)?.let { return it }
                }
            }
        }

        return null
    }

    private fun validateSingleHttpUrl(raw: String?): String? {
        val trimmed = raw.orEmpty().trim()
        if (trimmed.isBlank()) return null
        val lower = trimmed.lowercase()
        val colonIdx = lower.indexOf(':')
        if (colonIdx > 0 && !lower.startsWith("http://") && !lower.startsWith("https://")) {
            val beforeColon = lower.substring(0, colonIdx)
            val isDomainOrIpWithPort = (beforeColon.contains('.') || beforeColon == "localhost") &&
                !beforeColon.contains(' ') && !beforeColon.contains('/')
            if (!isDomainOrIpWithPort) return null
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
     * allows standard web pages (`https://`, `http://`, `about:`, `data:`, `blob:`),
     * while blocking app-escape schemes (`intent:`, `whatsapp:`, `tel:`, `mailto:`, `market:`, `file:`, `javascript:`).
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
