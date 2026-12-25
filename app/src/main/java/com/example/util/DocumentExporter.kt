package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.model.PerangkatDocument
import com.example.model.TeacherProfile
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface DocBlock {
    data class Heading1(val text: String) : DocBlock
    data class Heading2(val text: String) : DocBlock
    data class Heading3(val text: String) : DocBlock
    data class BulletItem(val text: String) : DocBlock
    data class NumberedItem(val prefix: String, val text: String) : DocBlock
    data class Paragraph(val text: String) : DocBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : DocBlock
    data object Divider : DocBlock
}

/**
 * Shared clean Markdown-to-structured-blocks parser used across Compose preview,
 * A4 PDF export, and Microsoft Word (.docx) export so all 3 stay 100% consistent.
 */
object MarkdownDocumentParser {
    private val numberedRegex = Regex("^(\\d+[.)]|[a-zA-Z][.)])\\s+(.+)$")
    private val tableSeparatorRegex = Regex("^\\|?[\\s:-]+(\\|[\\s:-]+)+\\|?$")

    private val htmlCommentRegex = Regex("<!--[\\s\\S]*?-->")
    private val htmlScriptStyleRegex = Regex("(?is)<(script|style)\\b[^>]*>[\\s\\S]*?</\\1>")
    private val htmlBoldOpenRegex = Regex("(?i)<(?:b|strong)\\b[^>]*>")
    private val htmlBoldCloseRegex = Regex("(?i)</(?:b|strong)>")
    private val htmlBrRegex = Regex("(?i)<br\\s*/?>")
    private val htmlHrRegex = Regex("(?i)<hr\\s*/?>")
    private val htmlHeadingRegex = Regex("(?is)<h([1-6])\\b[^>]*>(.*?)</h\\1>")
    private val htmlLiOpenRegex = Regex("(?i)<li\\b[^>]*>")
    private val htmlBlockCloseRegex = Regex("(?i)</(?:p|div|li|ul|ol|tr|section|article|blockquote|thead|tbody|tfoot|table)>")
    private val htmlBlockOpenRegex = Regex("(?i)<(?:p|div|ul|ol|tr|section|article|blockquote|thead|tbody|tfoot|table)\\b[^>]*>")
    private val htmlCellCloseRegex = Regex("(?i)</(?:td|th)>")
    private val htmlCellOpenRegex = Regex("(?i)<(?:td|th)\\b[^>]*>")
    private val htmlTagStripRegex = Regex("</?[a-zA-Z][a-zA-Z0-9:-]*(?:\\s+[^<>]*)?\\s*/?>")
    private val numericEntityRegex = Regex("&#(x?[0-9a-fA-F]+);")
    private val multiBlankLinesRegex = Regex("\n{3,}")

    /**
     * Strips any raw HTML tags and decodes HTML entities into clean Markdown/plain text
     * while preserving Markdown tables and mathematical inequality signs (e.g. x < 5).
     */
    fun sanitizeHtml(raw: String): String {
        if (raw.isBlank()) return raw
        var text = raw.replace("\r\n", "\n").replace("\r", "\n")
        text = htmlCommentRegex.replace(text, "")
        text = htmlScriptStyleRegex.replace(text, "")
        text = htmlBoldOpenRegex.replace(text, "**")
        text = htmlBoldCloseRegex.replace(text, "**")
        text = htmlHeadingRegex.replace(text) { m ->
            val level = m.groupValues[1].toIntOrNull()?.coerceIn(1, 3) ?: 2
            val inner = m.groupValues[2].trim()
            "\n${"#".repeat(level)} $inner\n"
        }

        val cleanedLines = text.lines().map { line ->
            val trimmed = line.trim()
            val isMarkdownTableLine = trimmed.startsWith("|") && trimmed.count { it == '|' } >= 2
            if (isMarkdownTableLine) {
                var row = htmlBrRegex.replace(line, "; ")
                row = htmlLiOpenRegex.replace(row, "• ")
                row = htmlBlockCloseRegex.replace(row, "; ")
                row = htmlBlockOpenRegex.replace(row, "")
                row = htmlTagStripRegex.replace(row, "")
                row = row.replace(Regex("(;\\s*){2,}"), "; ")
                row.replace(Regex("\\|\\s*;\\s*"), "| ").replace(Regex(";\\s*\\|"), " |")
            } else {
                var clean = htmlHrRegex.replace(line, "\n---\n")
                clean = htmlBrRegex.replace(clean, "\n")
                clean = htmlLiOpenRegex.replace(clean, "\n- ")
                clean = htmlCellCloseRegex.replace(clean, " | ")
                clean = htmlCellOpenRegex.replace(clean, "")
                clean = htmlBlockCloseRegex.replace(clean, "\n")
                clean = htmlBlockOpenRegex.replace(clean, "")
                htmlTagStripRegex.replace(clean, "")
            }
        }

        var result = cleanedLines.joinToString("\n")
        result = decodeHtmlEntities(result)
        result = result.replace(Regex("\\*{4,}"), "**")
        result = multiBlankLinesRegex.replace(result, "\n\n")
        return result.trim()
    }

    private fun decodeHtmlEntities(input: String): String {
        if (!input.contains('&')) return input
        var out = input
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&ndash;", "–")
            .replace("&mdash;", "—")
            .replace("&times;", "×")
            .replace("&divide;", "÷")
            .replace("&le;", "≤")
            .replace("&ge;", "≥")
            .replace("&ne;", "≠")
            .replace("&plusmn;", "±")
            .replace("&deg;", "°")
            .replace("&bull;", "•")
            .replace("&rarr;", "→")
            .replace("&larr;", "←")
            .replace("&hellip;", "…")
        out = numericEntityRegex.replace(out) { m ->
            val rawCode = m.groupValues[1]
            val codePoint = if (rawCode.startsWith("x", ignoreCase = true)) {
                rawCode.drop(1).toIntOrNull(16)
            } else {
                rawCode.toIntOrNull(10)
            }
            if (codePoint != null && codePoint in 32..0x10FFFF) {
                runCatching { String(Character.toChars(codePoint)) }.getOrDefault(m.value)
            } else {
                m.value
            }
        }
        return out
    }

    fun parse(markdown: String): List<DocBlock> {
        val lines = sanitizeHtml(markdown).lines()
        val blocks = mutableListOf<DocBlock>()
        var i = 0

        while (i < lines.size) {
            val trimmed = lines[i].trim()
            if (trimmed.isEmpty()) {
                i++
                continue
            }

            // Detect Markdown Table
            if (trimmed.startsWith("|") && trimmed.contains("|") && i + 1 < lines.size) {
                val nextTrimmed = lines[i + 1].trim()
                if (tableSeparatorRegex.matches(nextTrimmed)) {
                    val headers = splitTableRow(trimmed)
                    i += 2
                    val rows = mutableListOf<List<String>>()
                    while (i < lines.size) {
                        val rowLine = lines[i].trim()
                        if (!rowLine.startsWith("|") || rowLine.isEmpty()) break
                        if (!tableSeparatorRegex.matches(rowLine)) {
                            rows.add(splitTableRow(rowLine))
                        }
                        i++
                    }
                    if (headers.isNotEmpty()) {
                        blocks.add(DocBlock.Table(headers, rows))
                    }
                    continue
                }
            }

            when {
                trimmed == "---" || trimmed == "***" || trimmed == "___" -> {
                    blocks.add(DocBlock.Divider)
                }
                trimmed.startsWith("# ") -> {
                    blocks.add(DocBlock.Heading1(cleanHeading(trimmed)))
                }
                trimmed.startsWith("## ") -> {
                    blocks.add(DocBlock.Heading2(cleanHeading(trimmed)))
                }
                trimmed.startsWith("### ") || trimmed.startsWith("#### ") -> {
                    blocks.add(DocBlock.Heading3(cleanHeading(trimmed)))
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                    blocks.add(DocBlock.BulletItem(trimmed.drop(2).trim()))
                }
                else -> {
                    val numMatch = numberedRegex.matchEntire(trimmed)
                    if (numMatch != null) {
                        blocks.add(
                            DocBlock.NumberedItem(
                                prefix = numMatch.groupValues[1],
                                text = numMatch.groupValues[2].trim()
                            )
                        )
                    } else {
                        blocks.add(DocBlock.Paragraph(trimmed))
                    }
                }
            }
            i++
        }
        return blocks
    }

    private fun cleanHeading(line: String): String =
        line.replace(Regex("^#+\\s*"), "").replace("**", "").trim()

    private fun splitTableRow(row: String): List<String> {
        val inner = row.trim().removePrefix("|").removeSuffix("|")
        return inner.split("|").map { it.trim() }
    }
}

object DocumentExporter {

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val cleanText = MarkdownDocumentParser.sanitizeHtml(text)
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, cleanText))
    }

    fun sharePlainText(context: Context, title: String, content: String) {
        val cleanContent = MarkdownDocumentParser.sanitizeHtml(content)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, cleanContent)
        }
        val chooser = Intent.createChooser(intent, "Bagikan Perangkat Pembelajaran")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun exportAndShareWord(
        context: Context,
        document: PerangkatDocument,
        profile: TeacherProfile
    ): Result<File> = DocxExporter.exportAndShareDocx(context, document, profile)

    /**
     * Generates a print-ready A4 PDF with official Kop Surat Sekolah,
     * bordered Identitas table, formatted headings, multi-column bordered tables,
     * clean bullet/numbered lists, page footers, and a 2-column formal signature block.
     */
    fun exportAndSharePdf(
        context: Context,
        document: PerangkatDocument,
        profile: TeacherProfile
    ): Result<File> {
        return runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val pdfFile = File(exportDir, DocxExporter.buildSafeBaseName(document) + ".pdf")

            val pdf = PdfDocument()
            val pageWidth = 595 // A4 width (pt)
            val pageHeight = 842 // A4 height (pt)
            val marginLeft = 48f
            val marginRight = 42f
            val marginTop = 44f
            val marginBottom = 46f
            val contentWidth = pageWidth - marginLeft - marginRight

            val isSma = document.kelas.contains("SMA", ignoreCase = true) ||
                document.kelas.contains("SMK", ignoreCase = true) ||
                document.fase.contains("E", ignoreCase = true) ||
                document.fase.contains("F", ignoreCase = true)
            val isSmp = !isSma && (document.kelas.contains("SMP", ignoreCase = true) ||
                document.fase.contains("D", ignoreCase = true))
            val jenjangHeader = when {
                isSma -> "SEKOLAH MENENGAH ATAS"
                isSmp -> "SEKOLAH MENENGAH PERTAMA"
                else -> "SEKOLAH DASAR"
            }
            val peranGuru = if (isSma || isSmp) "Guru Mata Pelajaran" else "Guru Kelas"
            val tanggal = SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID"))
                .format(Date(document.createdAt))

            val kopSchoolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 36, 59)
                textSize = 13.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val kopSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(91, 33, 182)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val kopMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(71, 85, 105)
                textSize = 9f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            val h1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(76, 29, 149)
                textSize = 11.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val h2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(91, 33, 182)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val h3Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 36, 59)
                textSize = 10f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(59, 7, 100)
                textSize = 8.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val tableBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = 8.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val fillBannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(237, 230, 254)
                style = Paint.Style.FILL
            }
            val fillTableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(244, 243, 255)
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(203, 213, 225)
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
            val darkRulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 36, 59)
                strokeWidth = 1.8f
            }
            val thinRulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 36, 59)
                strokeWidth = 0.7f
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(100, 116, 139)
                textSize = 8f
            }

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            var page = pdf.startPage(pageInfo)
            var canvas = page.canvas
            var y = marginTop

            fun drawFooter(c: Canvas, pageNum: Int) {
                c.drawLine(marginLeft, pageHeight - 30f, pageWidth - marginRight, pageHeight - 30f, borderPaint)
                c.drawText(
                    "${document.namaSekolah} • ${document.featureType.shortLabel} ${document.mapel} ${document.kelas}",
                    marginLeft,
                    pageHeight - 17f,
                    footerPaint
                )
                val label = "Halaman $pageNum"
                c.drawText(label, pageWidth - marginRight - footerPaint.measureText(label), pageHeight - 17f, footerPaint)
            }

            fun startNewPage() {
                drawFooter(canvas, pageNumber)
                pdf.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = marginTop
            }

            fun ensureSpace(needed: Float) {
                if (y + needed > pageHeight - marginBottom) {
                    startNewPage()
                }
            }

            fun wrapLines(text: String, paint: Paint, maxWidth: Float): List<String> {
                val clean = text.replace("**", "").trim()
                if (clean.isEmpty()) return emptyList()
                val words = clean.split(Regex("\\s+"))
                val out = mutableListOf<String>()
                val line = StringBuilder()
                for (w in words) {
                    val candidate = if (line.isEmpty()) w else "$line $w"
                    if (paint.measureText(candidate) <= maxWidth) {
                        line.clear()
                        line.append(candidate)
                    } else {
                        if (line.isNotEmpty()) out.add(line.toString())
                        line.clear()
                        line.append(w)
                    }
                }
                if (line.isNotEmpty()) out.add(line.toString())
                return out
            }

            fun drawWrapped(text: String, paint: Paint, x: Float, maxWidth: Float, lineHeight: Float) {
                val wrapped = wrapLines(text, paint, maxWidth)
                for (ln in wrapped) {
                    ensureSpace(lineHeight)
                    canvas.drawText(ln, x, y, paint)
                    y += lineHeight
                }
            }

            fun drawBorderedTable(
                headers: List<String>?,
                rows: List<List<String>>,
                colWidths: List<Float>,
                shadeFirstCol: Boolean = false
            ) {
                val cellPadX = 6f
                val cellPadY = 5f
                val lineH = 11.5f

                fun renderRow(cells: List<String>, isHeader: Boolean) {
                    val cellLines = cells.mapIndexed { idx, txt ->
                        val p = if (isHeader || (shadeFirstCol && idx == 0)) tableHeaderPaint else tableBodyPaint
                        wrapLines(txt, p, (colWidths.getOrElse(idx) { 80f } - cellPadX * 2).coerceAtLeast(24f))
                    }
                    val maxLines = (cellLines.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
                    val rowHeight = maxLines * lineH + cellPadY * 2

                    ensureSpace(rowHeight + 4f)
                    val top = y
                    var x = marginLeft
                    for (idx in colWidths.indices) {
                        val w = colWidths[idx]
                        val rect = RectF(x, top, x + w, top + rowHeight)
                        if (isHeader || (shadeFirstCol && idx == 0)) {
                            canvas.drawRect(rect, fillTableHeaderPaint)
                        }
                        canvas.drawRect(rect, borderPaint)
                        val p = if (isHeader || (shadeFirstCol && idx == 0)) tableHeaderPaint else tableBodyPaint
                        val linesForCell = cellLines.getOrElse(idx) { emptyList() }
                        var cy = top + cellPadY + lineH - 2f
                        for (ln in linesForCell) {
                            canvas.drawText(ln, x + cellPadX, cy, p)
                            cy += lineH
                        }
                        x += w
                    }
                    y += rowHeight
                }

                if (headers != null) {
                    renderRow(headers, isHeader = true)
                }
                for (r in rows) {
                    renderRow(r, isHeader = false)
                }
                y += 8f
            }

            // 1. Official School Kop Surat
            val centerX = pageWidth / 2f
            canvas.drawText(document.namaSekolah.uppercase(Locale.ROOT), centerX, y, kopSchoolPaint)
            y += 15f
            canvas.drawText("PERANGKAT PEMBELAJARAN KURIKULUM MERDEKA ($jenjangHeader)", centerX, y, kopSubPaint)
            y += 13f
            canvas.drawText(
                "${document.featureType.shortLabel.uppercase(Locale.ROOT)} • Tahun Ajaran ${profile.tahunAjaran} • ${profile.kota}",
                centerX,
                y,
                kopMetaPaint
            )
            y += 7f
            canvas.drawLine(marginLeft, y, pageWidth - marginRight, y, darkRulePaint)
            y += 3f
            canvas.drawLine(marginLeft, y, pageWidth - marginRight, y, thinRulePaint)
            y += 14f

            // 2. Formal Bordered Identity Table
            val identityRows = listOf(
                listOf("Satuan Pendidikan", document.namaSekolah),
                listOf("Mata Pelajaran", document.mapel),
                listOf("Kelas / Fase", "${document.kelas} (${document.fase})"),
                listOf("Semester / Tahun Ajaran", "${document.semester} / ${profile.tahunAjaran}"),
                listOf("Topik / Materi Pokok", document.topik),
                listOf("Alokasi Waktu", document.alokasiWaktu),
                listOf("Penyusun ($peranGuru)", "${document.namaGuru} (NIP: ${profile.nipGuru})")
            )
            drawBorderedTable(
                headers = null,
                rows = identityRows,
                colWidths = listOf(contentWidth * 0.32f, contentWidth * 0.68f),
                shadeFirstCol = true
            )
            y += 4f

            // 3. Render Structured Markdown Blocks
            val blocks = MarkdownDocumentParser.parse(document.konten)
            for (block in blocks) {
                when (block) {
                    is DocBlock.Heading1 -> {
                        val lines = wrapLines(block.text, h1Paint, contentWidth - 16f)
                        val boxHeight = lines.size * 15f + 12f
                        ensureSpace(boxHeight + 16f)
                        y += 6f
                        val rect = RectF(marginLeft, y, pageWidth - marginRight, y + boxHeight)
                        canvas.drawRoundRect(rect, 4f, 4f, fillBannerPaint)
                        var ty = y + 16f
                        for (ln in lines) {
                            canvas.drawText(ln, marginLeft + 8f, ty, h1Paint)
                            ty += 15f
                        }
                        y += boxHeight + 8f
                    }
                    is DocBlock.Heading2 -> {
                        ensureSpace(26f)
                        y += 6f
                        drawWrapped(block.text, h2Paint, marginLeft, contentWidth, 14.5f)
                        canvas.drawLine(marginLeft, y - 3f, pageWidth - marginRight, y - 3f, borderPaint)
                        y += 5f
                    }
                    is DocBlock.Heading3 -> {
                        ensureSpace(20f)
                        y += 4f
                        drawWrapped(block.text, h3Paint, marginLeft, contentWidth, 13.5f)
                        y += 2f
                    }
                    is DocBlock.BulletItem -> {
                        ensureSpace(14f)
                        canvas.drawText("•", marginLeft + 6f, y, bodyBoldPaint)
                        drawWrapped(block.text, bodyPaint, marginLeft + 18f, contentWidth - 18f, 13.5f)
                    }
                    is DocBlock.NumberedItem -> {
                        ensureSpace(14f)
                        canvas.drawText(block.prefix, marginLeft + 4f, y, bodyBoldPaint)
                        drawWrapped(block.text, bodyPaint, marginLeft + 24f, contentWidth - 24f, 13.5f)
                    }
                    is DocBlock.Paragraph -> {
                        drawWrapped(block.text, bodyPaint, marginLeft, contentWidth, 13.5f)
                        y += 3f
                    }
                    is DocBlock.Table -> {
                        val colCount = block.headers.size.coerceAtLeast(1)
                        val colW = contentWidth / colCount
                        drawBorderedTable(
                            headers = block.headers,
                            rows = block.rows,
                            colWidths = List(colCount) { colW }
                        )
                    }
                    is DocBlock.Divider -> {
                        ensureSpace(12f)
                        canvas.drawLine(marginLeft, y, pageWidth - marginRight, y, borderPaint)
                        y += 10f
                    }
                }
            }

            // 4. Formal 2-Column Signature Block (Always Kept Together)
            ensureSpace(120f)
            y += 14f
            val leftSigX = marginLeft + contentWidth * 0.24f
            val rightSigX = marginLeft + contentWidth * 0.76f
            val sigNormal = Paint(bodyPaint).apply { textAlign = Paint.Align.CENTER }
            val sigBold = Paint(bodyBoldPaint).apply {
                textAlign = Paint.Align.CENTER
                isUnderlineText = true
            }

            canvas.drawText("Mengetahui,", leftSigX, y, sigNormal)
            canvas.drawText("${profile.kota}, $tanggal", rightSigX, y, sigNormal)
            y += 14f
            canvas.drawText("Kepala Sekolah", leftSigX, y, sigNormal)
            canvas.drawText(peranGuru, rightSigX, y, sigNormal)
            y += 52f
            canvas.drawText(profile.kepalaSekolah, leftSigX, y, sigBold)
            canvas.drawText(document.namaGuru, rightSigX, y, sigBold)
            y += 13f
            canvas.drawText("NIP. ${profile.nipKepalaSekolah}", leftSigX, y, sigNormal)
            canvas.drawText("NIP. ${profile.nipGuru}", rightSigX, y, sigNormal)

            drawFooter(canvas, pageNumber)
            pdf.finishPage(page)

            FileOutputStream(pdfFile).use { output ->
                pdf.writeTo(output)
            }
            pdf.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_SUBJECT, document.judul)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Simpan / Bagikan File PDF")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)

            pdfFile
        }
    }
}
