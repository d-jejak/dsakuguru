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
        val height = 1620 // Exact 2:3 portrait ratio — roomy, balanced, print-ready
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // 1. Clean subtle print backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#F5F4FB"),
                    Color.parseColor("#ECEAF7"),
                    Color.parseColor("#F8F7FC")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Outer printable card container with soft elevation
        val cardMargin = 40f
        val cardRect = RectF(cardMargin, cardMargin, width - cardMargin, height - cardMargin)
        val cardRadius = 42f
        canvas.drawRoundRect(
            RectF(cardRect.left, cardRect.top + 10f, cardRect.right, cardRect.bottom + 10f),
            cardRadius, cardRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(24, 30, 17, 69) }
        )
        canvas.drawRoundRect(
            cardRect,
            cardRadius, cardRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        )

        // Clip everything inside the card so header and body share exact corners
        val cardClipPath = android.graphics.Path().apply {
            addRoundRect(cardRect, cardRadius, cardRadius, android.graphics.Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(cardClipPath)

        // Measure dynamic identity text first so header never collides
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.01f
        }
        val safeName = config.fullName.trim().ifBlank { "Guru D'Saku Guru" }
        val nameLayout = buildCenteredLayout(safeName, namePaint, (cardRect.width() - 120f).toInt(), maxLines = 2)

        val schoolPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EDE9FE")
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val safeSchool = config.schoolName.trim().ifBlank { "Satuan Pendidikan" }
        val schoolLine = "$safeSchool  •  Jenjang ${config.jenjangCode}"
        val schoolLayout = buildCenteredLayout(schoolLine, schoolPaint, (cardRect.width() - 120f).toInt(), maxLines = 2)

        val mapelText = config.subjectsTaught.take(4).joinToString(" • ")
        val headlineLine = mapelText.ifBlank {
            config.headline.trim().ifBlank { "Portofolio & Administrasi Pembelajaran" }
        }
        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.02f
        }
        val headlineLayout = buildCenteredLayout(headlineLine, headlinePaint, (cardRect.width() - 140f).toInt(), maxLines = 1)

        val textStartY = 496f
        val textBlockHeight = nameLayout.height + 12f + schoolLayout.height + 12f + headlineLayout.height
        val headerBottom = maxOf(674f, textStartY + textBlockHeight + 40f)

        // 2. Refined Royal Indigo-Violet Header (clipped tightly so accents never bleed into body!)
        canvas.save()
        canvas.clipRect(cardRect.left, cardRect.top, cardRect.right, headerBottom)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, headerBottom,
                intArrayOf(
                    Color.parseColor("#2E1065"),
                    Color.parseColor("#4C1D95"),
                    Color.parseColor("#6D28D9")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(cardRect.left, cardRect.top, cardRect.right, headerBottom, headerPaint)

        // Subtle executive geometric accent rings strictly inside header
        val avCx = width / 2f
        val avCy = 324f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(24, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawCircle(avCx, avCy, 270f, ringPaint)
        canvas.drawCircle(avCx, avCy, 385f, Paint(ringPaint).apply { color = Color.argb(14, 255, 255, 255) })
        canvas.drawCircle(cardRect.right - 70f, cardRect.top + 60f, 185f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(18, 255, 255, 255) })
        canvas.drawCircle(cardRect.left + 80f, headerBottom - 30f, 165f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(16, 233, 196, 106) })

        // Clean Header Title — NO yellow pill shape
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.20f
        }
        canvas.drawText("KARTU DIGITAL GURU", width / 2f, 114f, titlePaint)

        // Thin champagne-gold divider rule
        canvas.drawRoundRect(
            RectF(width / 2f - 66f, 134f, width / 2f + 66f, 138f),
            2f, 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E9C46A") }
        )

        val brandSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DDD6FE")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.24f
        }
        canvas.drawText("D'SAKU GURU", width / 2f, 166f, brandSubPaint)

        // Large Balanced Circular Portrait (260px diameter — proportional to QR code!)
        val avDiameter = 260f
        val avRadius = avDiameter / 2f

        // Multi-ring credential frame
        canvas.drawCircle(avCx, avCy, avRadius + 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(26, 255, 255, 255) })
        canvas.drawCircle(avCx, avCy, avRadius + 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawCircle(avCx, avCy, avRadius + 3.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E9C46A") })

        val avatarBmp = ProfilePhotoHelper.decodeDataUrlToBitmap(config.photoDataUrl)
        val clipAvatar = android.graphics.Path().apply {
            addCircle(avCx, avCy, avRadius, android.graphics.Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipAvatar)
        if (avatarBmp != null) {
            drawCenterCropBitmap(
                canvas = canvas,
                bitmap = avatarBmp,
                dest = RectF(avCx - avRadius, avCy - avRadius, avCx + avRadius, avCy + avRadius)
            )
            avatarBmp.recycle()
        } else {
            val monoBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    avCx - avRadius, avCy - avRadius, avCx + avRadius, avCy + avRadius,
                    intArrayOf(Color.parseColor("#5B21B6"), Color.parseColor("#7C3AED")),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(avCx, avCy, avRadius, monoBg)
            val initials = safeName.split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "G" }
            val initPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 90f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val fm = initPaint.fontMetrics
            canvas.drawText(initials, avCx, avCy - (fm.ascent + fm.descent) / 2f, initPaint)
        }
        canvas.restore()

        // Teacher identity text block
        canvas.save()
        canvas.translate(cardRect.left + 60f, textStartY)
        nameLayout.draw(canvas)
        canvas.restore()

        canvas.save()
        canvas.translate(cardRect.left + 60f, textStartY + nameLayout.height + 12f)
        schoolLayout.draw(canvas)
        canvas.restore()

        canvas.save()
        canvas.translate(cardRect.left + 70f, textStartY + nameLayout.height + 12f + schoolLayout.height + 12f)
        headlineLayout.draw(canvas)
        canvas.restore()

        canvas.restore() // end header clip

        // 3. Thin Champagne-Gold Accent Strip
        canvas.drawRect(
            cardRect.left,
            headerBottom,
            cardRect.right,
            headerBottom + 6f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    cardRect.left, headerBottom, cardRect.right, headerBottom,
                    intArrayOf(
                        Color.parseColor("#D4A94B"),
                        Color.parseColor("#F5DF98"),
                        Color.parseColor("#D4A94B")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        // 4. Lower Crisp White Body — Guaranteed non-overlapping spacing!
        val bodyTop = headerBottom + 6f
        val footerAreaH = 116f
        val metricsAreaH = 126f
        val metricsTop = cardRect.bottom - footerAreaH - metricsAreaH
        val availableQrSpace = metricsTop - bodyTop

        // Total group height = label (26) + gap (22) + qrFrame (380) + gap (28) + linkPill (68) = 524px
        val labelToFrameGap = 22f
        val scanLabelH = 26f
        val qrFrameSize = 380f
        val frameToLinkGap = 28f
        val linkPillH = 68f
        val totalQrGroupH = scanLabelH + labelToFrameGap + qrFrameSize + frameToLinkGap + linkPillH
        val groupTop = bodyTop + ((availableQrSpace - totalQrGroupH) / 2f).coerceAtLeast(16f)

        val scanHintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4C1D95")
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.12f
        }
        canvas.drawText("PINDAI QR UNTUK MEMBUKA PORTOFOLIO", width / 2f, groupTop + 21f, scanHintPaint)

        val qrFrameLeft = (width - qrFrameSize) / 2f
        val qrFrameTop = groupTop + scanLabelH + labelToFrameGap
        val qrFrameRect = RectF(qrFrameLeft, qrFrameTop, qrFrameLeft + qrFrameSize, qrFrameTop + qrFrameSize)

        canvas.drawRoundRect(
            RectF(qrFrameRect.left, qrFrameRect.top + 6f, qrFrameRect.right, qrFrameRect.bottom + 6f),
            30f, 30f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(14, 76, 29, 149) }
        )
        canvas.drawRoundRect(
            qrFrameRect,
            30f, 30f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5F3FF") }
        )
        canvas.drawRoundRect(
            qrFrameRect,
            30f, 30f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DDD6FE")
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
        )

        val qrBmp = renderQrBitmap(shareUrl, sizePx = 560)
        if (qrBmp != null) {
            val qrSize = 334f
            val qrLeft = (width - qrSize) / 2f
            val qrTop = qrFrameTop + (qrFrameSize - qrSize) / 2f
            canvas.drawRoundRect(
                RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize),
                14f, 14f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            )
            canvas.drawBitmap(qrBmp, null, RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            qrBmp.recycle()
        }

        // Clean URL Pill
        val linkPillW = 690f
        val linkPillTop = qrFrameRect.bottom + frameToLinkGap
        val linkBox = RectF((width - linkPillW) / 2f, linkPillTop, (width + linkPillW) / 2f, linkPillTop + linkPillH)
        canvas.drawRoundRect(linkBox, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5F3FF") })
        canvas.drawRoundRect(
            linkBox, 18f, 18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DDD6FE")
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }
        )

        val linkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B1676")
            textSize = 25f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val displayUrl = shareUrl.removePrefix("https://").removePrefix("http://")
        val linkLayout = buildCenteredLayout(displayUrl, linkPaint, (linkBox.width() - 40f).toInt(), maxLines = 1)
        canvas.save()
        canvas.translate(linkBox.left + 20f, linkBox.centerY() - linkLayout.height / 2f)
        linkLayout.draw(canvas)
        canvas.restore()

        // 5. Balanced 3-Column Metrics Strip
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6E2F3")
            strokeWidth = 1.8f
        }
        canvas.drawLine(cardRect.left + 68f, metricsTop, cardRect.right - 68f, metricsTop, dividerPaint)
        canvas.drawLine(cardRect.left + 68f, metricsTop + metricsAreaH, cardRect.right - 68f, metricsTop + metricsAreaH, dividerPaint)

        val colW = (cardRect.width() - 136f) / 3f
        val colStart = cardRect.left + 68f

        val metric1 = config.documentsCount to "Administrasi"
        val metric2 = if (config.workHistory.isNotEmpty() || config.classroomsCount == 0) {
            config.workHistory.size to "Riwayat Kerja"
        } else {
            config.classroomsCount to "Kelas Diampu"
        }
        val metric3 = if (config.awardsAndAchievements.isNotEmpty() || config.journalsCount == 0) {
            config.awardsAndAchievements.size to "Prestasi"
        } else {
            config.journalsCount to "Jurnal"
        }
        val metrics = listOf(metric1, metric2, metric3)

        val metricNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E1065")
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val metricLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        metrics.forEachIndexed { idx, (value, label) ->
            val cx = colStart + colW * idx + colW / 2f
            canvas.drawText(value.toString(), cx, metricsTop + 56f, metricNumPaint)
            canvas.drawText(label, cx, metricsTop + 92f, metricLabelPaint)
            if (idx > 0) {
                val sepX = colStart + colW * idx
                canvas.drawLine(sepX, metricsTop + 28f, sepX, metricsTop + metricsAreaH - 28f, dividerPaint)
            }
        }

        // 6. Clean Minimal Footer
        val pinNote = if (config.hasAccessPin) {
            "Dilindungi PIN akses supervisi  •  Siap cetak A4 & unduh Word"
        } else {
            "Dapat diakses langsung tanpa login  •  Siap cetak A4 & unduh Word"
        }
        val footMainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val footBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        canvas.drawText(pinNote, width / 2f, cardRect.bottom - 66f, footMainPaint)
        canvas.drawText("D'SAKU GURU  •  PORTOFOLIO DIGITAL PENDIDIK", width / 2f, cardRect.bottom - 32f, footBrandPaint)

        canvas.restore() // end card clip

        // Crisp subtle outer border around card for clean physical print cut edge
        canvas.drawRoundRect(
            cardRect,
            cardRadius, cardRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DCD7EE")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
        )

        return bmp
    }

    private fun drawCenterCropBitmap(canvas: Canvas, bitmap: Bitmap, dest: RectF) {
        val srcW = bitmap.width.toFloat().coerceAtLeast(1f)
        val srcH = bitmap.height.toFloat().coerceAtLeast(1f)
        val dstW = dest.width()
        val dstH = dest.height()
        val srcRatio = srcW / srcH
        val dstRatio = dstW / dstH
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = srcH * dstRatio
            val left = (srcW - cropW) / 2f
            android.graphics.Rect(left.toInt(), 0, (left + cropW).toInt(), bitmap.height)
        } else {
            val cropH = srcW / dstRatio
            val top = (srcH - cropH) / 2f
            android.graphics.Rect(0, top.toInt(), bitmap.width, (top + cropH).toInt())
        }
        canvas.drawBitmap(bitmap, srcRect, dest, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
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

    private fun buildCenteredLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        maxLines: Int = Int.MAX_VALUE
    ): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(120))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(4f, 1.0f)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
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
