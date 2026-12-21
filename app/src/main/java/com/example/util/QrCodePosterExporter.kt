package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.model.TeacherPortfolioConfig
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, ECC Level L, Versions 1–10 up to 271 bytes)
 * plus WhatsApp-ready PNG Poster generator for Teacher Digital Portfolio cards.
 * Zero external QR dependencies; works 100% offline.
 */
object QrCodePosterExporter {

    data class ExportResult(
        val file: File,
        val savedToGallery: Boolean
    )

    fun renderQrBitmap(
        content: String,
        sizePx: Int = 520,
        darkColor: Int = Color.parseColor("#1E1145"),
        lightColor: Int = Color.WHITE
    ): Bitmap? {
        val matrix = runCatching { QrMatrixEncoder.encode(content) }.getOrNull() ?: return null
        val dim = matrix.size
        val quiet = 4
        val totalModules = dim + quiet * 2
        val moduleSize = (sizePx / totalModules).coerceAtLeast(4)
        val actualSize = moduleSize * totalModules

        val bmp = Bitmap.createBitmap(actualSize, actualSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(lightColor)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkColor
            style = Paint.Style.FILL
        }
        for (r in 0 until dim) {
            val row = matrix[r]
            for (c in 0 until dim) {
                if (row[c]) {
                    val left = ((c + quiet) * moduleSize).toFloat()
                    val top = ((r + quiet) * moduleSize).toFloat()
                    canvas.drawRect(left, top, left + moduleSize, top + moduleSize, paint)
                }
            }
        }
        return bmp
    }

    fun renderPortfolioPosterBitmap(
        config: TeacherPortfolioConfig,
        shareUrl: String
    ): Bitmap {
        val width = 1080
        val height = 1420
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // 1. Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#F5F3FF"),
                    Color.parseColor("#EDE9FE"),
                    Color.parseColor("#FFFDF7")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Curved Violet Header
        val headerH = 420f
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), headerH,
                intArrayOf(
                    Color.parseColor("#4C1D95"),
                    Color.parseColor("#6D28D9"),
                    Color.parseColor("#7C3AED")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, -40f, width.toFloat(), headerH), 54f, 54f, headerPaint)
        canvas.drawCircle(width - 90f, 70f, 150f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(34, 255, 255, 255) })
        canvas.drawCircle(110f, headerH - 35f, 115f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 245, 196, 67) })

        // Top Gold Pill
        val badgeText = "D'SAKU GURU  •  PORTOFOLIO & ARSIP DIGITAL"
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B1676")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val badgeW = badgeTextPaint.measureText(badgeText) + 60f
        val badgeRect = RectF((width - badgeW) / 2f, 40f, (width + badgeW) / 2f, 90f)
        canvas.drawRoundRect(badgeRect, 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5C443") })
        canvas.drawText(badgeText, width / 2f, badgeRect.centerY() + 8f, badgeTextPaint)

        // Optional circular teacher avatar + wrapped Name & School
        val avatarBmp = ProfilePhotoHelper.decodeDataUrlToBitmap(config.photoDataUrl)
        var textTop = 114f
        if (avatarBmp != null) {
            val avSize = 96f
            val avLeft = (width - avSize) / 2f
            val avTop = 104f
            canvas.drawCircle(width / 2f, avTop + avSize / 2f, avSize / 2f + 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5C443") })
            val clipPath = android.graphics.Path().apply {
                addCircle(width / 2f, avTop + avSize / 2f, avSize / 2f, android.graphics.Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(avatarBmp, null, RectF(avLeft, avTop, avLeft + avSize, avTop + avSize), null)
            canvas.restore()
            avatarBmp.recycle()
            textTop = avTop + avSize + 16f
        }

        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val safeName = config.fullName.trim().ifBlank { "Guru D'Saku Guru" }
        val nameLayout = buildCenteredLayout(safeName, namePaint, width - 120)
        canvas.save()
        canvas.translate(60f, textTop)
        nameLayout.draw(canvas)
        canvas.restore()

        val schoolPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EDE9FE")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val safeSchool = config.schoolName.trim().ifBlank { "Satuan Pendidikan" }
        val schoolLine = "$safeSchool  •  Jenjang ${config.jenjangCode}"
        val schoolLayout = buildCenteredLayout(schoolLine, schoolPaint, width - 120)
        canvas.save()
        canvas.translate(60f, textTop + nameLayout.height + 10f)
        schoolLayout.draw(canvas)
        canvas.restore()

        val mapelText = config.subjectsTaught.take(4).joinToString(" • ")
        val headlineLine = mapelText.ifBlank {
            config.headline.trim().ifBlank { "CV Profesional & Administrasi Pembelajaran" }
        }
        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        val headlineLayout = buildCenteredLayout(headlineLine, headlinePaint, width - 140)
        canvas.save()
        canvas.translate(70f, textTop + nameLayout.height + schoolLayout.height + 18f)
        headlineLayout.draw(canvas)
        canvas.restore()

        // 3. White Center Card with QR Code
        val cardLeft = 90f
        val cardTop = headerH - 22f
        val cardRight = width - 90f
        val cardBottom = 1175f
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)
        canvas.drawRoundRect(
            RectF(cardLeft, cardTop + 10f, cardRight, cardBottom + 10f),
            42f, 42f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(28, 76, 29, 149) }
        )
        canvas.drawRoundRect(cardRect, 42f, 42f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(
            cardRect,
            42f, 42f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DDD6FE")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )

        val scanHintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5B21B6")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Pindai QR untuk Membuka Portofolio", width / 2f, cardTop + 68f, scanHintPaint)

        val qrBmp = renderQrBitmap(shareUrl, sizePx = 540)
        if (qrBmp != null) {
            val qrSize = 510f
            val qrLeft = (width - qrSize) / 2f
            val qrTop = cardTop + 98f
            val qrFrame = RectF(qrLeft - 18f, qrTop - 18f, qrLeft + qrSize + 18f, qrTop + qrSize + 18f)
            canvas.drawRoundRect(
                qrFrame,
                28f, 28f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#F5F3FF")
                }
            )
            canvas.drawBitmap(qrBmp, null, RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), null)
            qrBmp.recycle()
        }

        // Link Display Box inside Card
        val linkBox = RectF(cardLeft + 46f, cardBottom - 160f, cardRight - 46f, cardBottom - 44f)
        canvas.drawRoundRect(
            linkBox,
            22f, 22f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5F3FF") }
        )
        val linkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4C1D95")
            textSize = 26f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val displayUrl = shareUrl.removePrefix("https://").removePrefix("http://")
        val linkLayout = buildCenteredLayout(displayUrl, linkPaint, (linkBox.width() - 36f).toInt())
        canvas.save()
        canvas.translate(linkBox.left + 18f, linkBox.centerY() - linkLayout.height / 2f)
        linkLayout.draw(canvas)
        canvas.restore()

        // 4. Footer Info & Summary Pills
        val statSummary = buildList {
            if (config.documentsCount > 0) add("${config.documentsCount} Perangkat Ajar")
            if (config.classroomsCount > 0) add("${config.classroomsCount} Kelas Diampu")
            if (config.journalsCount > 0) add("${config.journalsCount} Jurnal Mengajar")
        }.joinToString("  •  ").ifBlank { "CV Pribadi  •  Arsip Perangkat Ajar  •  Siap Supervisi" }

        val statsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4C1D95")
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(statSummary, width / 2f, 1248f, statsPaint)

        val pinNote = if (config.hasAccessPin) {
            "🔒 Dilindungi PIN Akses Kepala Sekolah / Pengawas"
        } else {
            "🌐 Dapat diakses langsung tanpa login • Siap Cetak A4 & Unduh Word"
        }
        val footSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(pinNote, width / 2f, 1296f, footSubPaint)
        canvas.drawText(
            "Dibuat otomatis dengan Aplikasi D'SAKU GURU",
            width / 2f,
            1344f,
            footSubPaint
        )

        return bmp
    }

    fun exportPosterPng(
        context: Context,
        config: TeacherPortfolioConfig,
        shareUrl: String
    ): ExportResult {
        val bitmap = renderPortfolioPosterBitmap(config, shareUrl)
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeSlug = config.slug.ifBlank { "guru" }
        val fileName = "QR_Portofolio_${safeSlug}_$stamp.png"
        val outFile = File(exportsDir, fileName)

        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }

        var savedToGallery = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            savedToGallery = runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/D-Saku Guru")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { os ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, os)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            }.getOrDefault(false)
        }

        bitmap.recycle()
        return ExportResult(file = outFile, savedToGallery = savedToGallery)
    }

    fun sharePosterPng(
        context: Context,
        pngFile: File,
        teacherName: String,
        shareUrl: String
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pngFile
        )
        val caption = "Assalamu'alaikum / Selamat pagi. Berikut Kartu QR & Link Portofolio Digital + Arsip Perangkat Ajar milik $teacherName:\n$shareUrl"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Bagikan Kartu QR Portofolio (PNG)").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun buildCenteredLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(120))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(4f, 1.0f)
            .setIncludePad(false)
            .build()
    }
}

/**
 * Compact ISO/IEC 18004 QR Code Matrix Encoder (Byte mode, ECC Level L, Versions 1..10).
 * Supports URLs up to 271 UTF-8 bytes with standard Reed-Solomon GF(256) ECC and mask evaluation.
 */
private object QrMatrixEncoder {
    private data class VersionSpec(
        val version: Int,
        val totalDataCodewords: Int,
        val ecPerBlock: Int,
        val group1Blocks: Int,
        val group1Data: Int,
        val group2Blocks: Int,
        val group2Data: Int,
        val alignmentCenters: IntArray
    )

    // Exact ISO/IEC 18004 Table 9 specs for ECC Level L (Versions 1..10)
    private val SPECS = listOf(
        VersionSpec(1, 19, 7, 1, 19, 0, 0, intArrayOf()),
        VersionSpec(2, 34, 10, 1, 34, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 55, 15, 1, 55, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 80, 20, 1, 80, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 108, 26, 1, 108, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 136, 18, 2, 68, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 156, 20, 2, 78, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 194, 24, 2, 97, 0, 0, intArrayOf(6, 24, 42)),
        VersionSpec(9, 232, 30, 2, 116, 0, 0, intArrayOf(6, 26, 46)),
        VersionSpec(10, 274, 18, 2, 68, 2, 69, intArrayOf(6, 28, 50))
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    fun encode(text: String): Array<BooleanArray> {
        val dataBytes = text.toByteArray(Charsets.UTF_8)
        val spec = SPECS.firstOrNull { s ->
            val countBits = if (s.version <= 9) 8 else 16
            val neededBits = 4 + countBits + dataBytes.size * 8
            neededBits <= s.totalDataCodewords * 8
        } ?: throw IllegalArgumentException("URL terlalu panjang untuk QR Code (${dataBytes.size} byte).")

        val codewords = buildFinalCodewords(dataBytes, spec)
        val size = 17 + 4 * spec.version
        val isFunction = Array(size) { BooleanArray(size) }
        val baseModules = Array(size) { BooleanArray(size) }

        drawFunctionPatterns(baseModules, isFunction, spec)
        placeDataBits(baseModules, isFunction, codewords)

        // Pick lowest-penalty mask pattern (0..7)
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestGrid = baseModules
        for (mask in 0..7) {
            val candidate = Array(size) { r -> baseModules[r].clone() }
            applyMask(candidate, isFunction, mask)
            drawFormatBits(candidate, mask)
            val penalty = computePenalty(candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestGrid = candidate
            }
        }
        // Format bits already drawn on bestGrid for bestMask
        if (bestMask < 0) drawFormatBits(bestGrid, 0)
        return bestGrid
    }

    private fun buildFinalCodewords(dataBytes: ByteArray, spec: VersionSpec): ByteArray {
        val bits = ArrayList<Boolean>(spec.totalDataCodewords * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add(((value ushr i) and 1) != 0)
            }
        }
        // Mode: Byte (0100)
        appendBits(0b0100, 4)
        // Character count
        appendBits(dataBytes.size, if (spec.version <= 9) 8 else 16)
        // Data bytes
        for (b in dataBytes) {
            appendBits(b.toInt() and 0xFF, 8)
        }
        val capBits = spec.totalDataCodewords * 8
        // Terminator (up to 4 zeros)
        repeat(minOf(4, capBits - bits.size)) { bits.add(false) }
        // Byte boundary padding
        while (bits.size % 8 != 0) bits.add(false)
        // Pad codewords 0xEC, 0x11
        var padToggle = true
        while (bits.size < capBits) {
            appendBits(if (padToggle) 0xEC else 0x11, 8)
            padToggle = !padToggle
        }

        val rawData = ByteArray(spec.totalDataCodewords) { i ->
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or if (bits[i * 8 + b]) 1 else 0
            }
            v.toByte()
        }

        // Split into RS blocks & compute ECC
        val dataBlocks = ArrayList<ByteArray>()
        val eccBlocks = ArrayList<ByteArray>()
        var offset = 0
        repeat(spec.group1Blocks) {
            val block = rawData.copyOfRange(offset, offset + spec.group1Data)
            offset += spec.group1Data
            dataBlocks.add(block)
            eccBlocks.add(rsComputeEcc(block, spec.ecPerBlock))
        }
        repeat(spec.group2Blocks) {
            val block = rawData.copyOfRange(offset, offset + spec.group2Data)
            offset += spec.group2Data
            dataBlocks.add(block)
            eccBlocks.add(rsComputeEcc(block, spec.ecPerBlock))
        }

        // Interleave data codewords, then ECC codewords
        val maxDataLen = maxOf(spec.group1Data, spec.group2Data)
        val out = ArrayList<Byte>(spec.totalDataCodewords + (spec.group1Blocks + spec.group2Blocks) * spec.ecPerBlock)
        for (i in 0 until maxDataLen) {
            for (blk in dataBlocks) {
                if (i < blk.size) out.add(blk[i])
            }
        }
        for (i in 0 until spec.ecPerBlock) {
            for (ecc in eccBlocks) {
                out.add(ecc[i])
            }
        }
        return out.toByteArray()
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun rsComputeEcc(data: ByteArray, ecLen: Int): ByteArray {
        var gen = intArrayOf(1)
        for (i in 0 until ecLen) {
            val next = IntArray(gen.size + 1)
            val factor = GF_EXP[i]
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], factor)
            }
            gen = next
        }
        val rem = IntArray(ecLen)
        for (b in data) {
            val factor = (b.toInt() and 0xFF) xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecLen - 1)
            rem[ecLen - 1] = 0
            if (factor != 0) {
                for (j in 0 until ecLen) {
                    rem[j] = rem[j] xor gfMul(gen[j + 1], factor)
                }
            }
        }
        return ByteArray(ecLen) { rem[it].toByte() }
    }

    private fun drawFunctionPatterns(m: Array<BooleanArray>, f: Array<BooleanArray>, spec: VersionSpec) {
        val size = m.size
        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                m[r][c] = dark
                f[r][c] = true
            }
        }

        // Timing patterns
        for (i in 0 until size) {
            setFunc(6, i, i % 2 == 0)
            setFunc(i, 6, i % 2 == 0)
        }

        // Finder patterns + separators
        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    if (r in 0 until size && c in 0 until size) {
                        val dist = maxOf(kotlin.math.abs(dr - 3), kotlin.math.abs(dc - 3))
                        setFunc(r, c, dist != 2 && dist != 4)
                    }
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (cr in centers) {
            for (cc in centers) {
                val isCorner = (cr == 6 && cc == 6) ||
                    (cr == 6 && cc == centers.last()) ||
                    (cr == centers.last() && cc == 6)
                if (!isCorner) {
                    for (dr in -2..2) {
                        for (dc in -2..2) {
                            val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                            setFunc(cr + dr, cc + dc, dist != 1)
                        }
                    }
                }
            }
        }

        // Reserve format info areas + dark module
        for (i in 0..8) {
            if (i != 6) {
                setFunc(8, i, false)
                setFunc(i, 8, false)
            }
        }
        for (i in 0..7) {
            setFunc(8, size - 1 - i, false)
            setFunc(size - 1 - i, 8, false)
        }
        setFunc(size - 8, 8, true) // Dark module

        // Version info for v >= 7
        if (spec.version >= 7) {
            var rem = spec.version
            repeat(12) { rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25) }
            val bits = (spec.version shl 12) or rem
            for (i in 0 until 18) {
                val dark = ((bits ushr i) and 1) != 0
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFunc(a, b, dark)
                setFunc(b, a, dark)
            }
        }
    }

    private fun placeDataBits(m: Array<BooleanArray>, f: Array<BooleanArray>, codewords: ByteArray) {
        val size = m.size
        var bitIdx = 0
        val totalBits = codewords.size * 8
        var col = size - 1
        var upward = true
        while (col >= 1) {
            if (col == 6) col--
            for (i in 0 until size) {
                val row = if (upward) size - 1 - i else i
                for (dc in 0..1) {
                    val c = col - dc
                    if (!f[row][c]) {
                        val dark = if (bitIdx < totalBits) {
                            (((codewords[bitIdx ushr 3].toInt() and 0xFF) ushr (7 - (bitIdx and 7))) and 1) != 0
                        } else {
                            false
                        }
                        m[row][c] = dark
                        bitIdx++
                    }
                }
            }
            upward = !upward
            col -= 2
        }
    }

    private fun applyMask(m: Array<BooleanArray>, f: Array<BooleanArray>, mask: Int) {
        val size = m.size
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (!f[r][c]) {
                    val invert = when (mask) {
                        0 -> (r + c) % 2 == 0
                        1 -> r % 2 == 0
                        2 -> c % 3 == 0
                        3 -> (r + c) % 3 == 0
                        4 -> (r / 2 + c / 3) % 2 == 0
                        5 -> (r * c) % 2 + (r * c) % 3 == 0
                        6 -> ((r * c) % 2 + (r * c) % 3) % 2 == 0
                        7 -> ((r + c) % 2 + (r * c) % 3) % 2 == 0
                        else -> false
                    }
                    if (invert) m[r][c] = !m[r][c]
                }
            }
        }
    }

    private fun drawFormatBits(m: Array<BooleanArray>, mask: Int) {
        val size = m.size
        val data = (0b01 shl 3) or mask // ECC Level L = 01
        var rem = data
        repeat(10) { rem = (rem shl 1) xor ((rem ushr 9) * 0x537) }
        val bits = ((data shl 10) or rem) xor 0x5412

        // First copy around top-left finder
        for (i in 0..5) m[i][8] = ((bits ushr i) and 1) != 0
        m[7][8] = ((bits ushr 6) and 1) != 0
        m[8][8] = ((bits ushr 7) and 1) != 0
        m[8][7] = ((bits ushr 8) and 1) != 0
        for (i in 9..14) m[8][14 - i] = ((bits ushr i) and 1) != 0

        // Second copy along top-right and bottom-left
        for (i in 0..7) m[8][size - 1 - i] = ((bits ushr i) and 1) != 0
        for (i in 8..14) m[size - 15 + i][8] = ((bits ushr i) and 1) != 0
    }

    private fun computePenalty(m: Array<BooleanArray>): Int {
        val size = m.size
        var penalty = 0
        // Horizontal runs
        for (r in 0 until size) {
            var runColor = m[r][0]
            var runLen = 1
            for (c in 1 until size) {
                if (m[r][c] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = m[r][c]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        // Vertical runs
        for (c in 0 until size) {
            var runColor = m[0][c]
            var runLen = 1
            for (r in 1 until size) {
                if (m[r][c] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = m[r][c]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        // 2x2 blocks
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val color = m[r][c]
                if (m[r][c + 1] == color && m[r + 1][c] == color && m[r + 1][c + 1] == color) {
                    penalty += 3
                }
            }
        }
        return penalty
    }
}
