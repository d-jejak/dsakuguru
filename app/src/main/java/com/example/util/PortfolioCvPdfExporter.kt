package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.model.PerangkatDocument
import com.example.model.PortfolioEntryItem
import com.example.model.TeacherPortfolioConfig
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Generates a print-ready A4 PDF of the Teacher's Digital Portfolio CV
 * honoring all per-item publish toggles (Riwayat Kerja, Organisasi, Karya & Inovasi,
 * Penghargaan & Prestasi, and active Administrasi Pembelajaran from Arsip).
 */
object PortfolioCvPdfExporter {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 42f
    private const val MARGIN_TOP = 38f
    private const val MARGIN_BOTTOM = 42f
    private const val CONTENT_W = (PAGE_W - MARGIN_X * 2).toInt()

    fun generateCvPdfFile(
        context: Context,
        config: TeacherPortfolioConfig,
        activeDocuments: List<PerangkatDocument>,
        shareUrl: String
    ): Result<File> = runCatching {
        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN_TOP

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_H - MARGIN_BOTTOM) {
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                canvas = page.canvas
                y = MARGIN_TOP
            }
        }

        // 1. Foto Profil centered at top (without card/form)
        val avatarSize = 78f
        val avatarCx = PAGE_W / 2f
        val avatarCy = y + avatarSize / 2f
        val avatarBmp = ProfilePhotoHelper.decodeDataUrlToBitmap(config.photoDataUrl)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7C3AED")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawCircle(avatarCx, avatarCy, avatarSize / 2f + 2.5f, ringPaint)
        if (avatarBmp != null) {
            canvas.save()
            val clipPath = Path().apply { addCircle(avatarCx, avatarCy, avatarSize / 2f, Path.Direction.CW) }
            canvas.clipPath(clipPath)
            val dst = RectF(
                avatarCx - avatarSize / 2f,
                avatarCy - avatarSize / 2f,
                avatarCx + avatarSize / 2f,
                avatarCy + avatarSize / 2f
            )
            canvas.drawBitmap(avatarBmp, Rect(0, 0, avatarBmp.width, avatarBmp.height), dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            avatarBmp.recycle()
        } else {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#6D28D9") }
            canvas.drawCircle(avatarCx, avatarCy, avatarSize / 2f, fillPaint)
            val initPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val fm = initPaint.fontMetrics
            canvas.drawText(
                ProfilePhotoHelper.initialsFromName(config.fullName),
                avatarCx,
                avatarCy - (fm.ascent + fm.descent) / 2f,
                initPaint
            )
        }
        y += avatarSize + 12f

        // 2. Nama Guru
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1B4B")
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        y += drawWrapped(canvas, config.fullName.ifBlank { "Guru D'SAKU GURU" }, namePaint, MARGIN_X, y, CONTENT_W, Layout.Alignment.ALIGN_CENTER) + 4f

        // 3. Nama Sekolah + Jenjang
        val jenjangLabel = when (config.jenjangCode.uppercase()) {
            "SMK", "MAK" -> "SMK / MAK"
            "SMA", "MA" -> "SMA / MA"
            "SMP", "MTS" -> "SMP / MTs"
            else -> "SD / MI"
        }
        val schoolLine = listOf(config.schoolName.ifBlank { "Satuan Pendidikan" }, jenjangLabel)
            .joinToString("  •  ")
        val schoolPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        y += drawWrapped(canvas, schoolLine, schoolPaint, MARGIN_X, y, CONTENT_W, Layout.Alignment.ALIGN_CENTER) + 2f

        if (config.nip.isNotBlank() && config.nip != "-") {
            val nipPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 9.5f
            }
            y += drawWrapped(canvas, "NIP. ${config.nip}", nipPaint, MARGIN_X, y, CONTENT_W, Layout.Alignment.ALIGN_CENTER) + 2f
        }

        // 4. Mata Pelajaran
        if (config.subjectsTaught.isNotEmpty()) {
            val mapelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6D28D9")
                textSize = 10f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            y += drawWrapped(canvas, config.subjectsTaught.joinToString(" • "), mapelPaint, MARGIN_X, y + 3f, CONTENT_W, Layout.Alignment.ALIGN_CENTER) + 6f
        }

        // 5. Moto Diri inside form box
        if (config.bio.isNotBlank()) {
            val motoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            }
            val motoLayout = buildLayout("“${config.bio}”", motoPaint, CONTENT_W - 28, Layout.Alignment.ALIGN_CENTER)
            val boxH = motoLayout.height + 28f
            ensureSpace(boxH + 10f)
            val boxRect = RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + boxH)
            canvas.drawRoundRect(boxRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5F3FF") })
            canvas.drawRoundRect(boxRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DDD6FE")
                style = Paint.Style.STROKE
                strokeWidth = 1f
            })
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6D28D9")
                textSize = 8.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("MOTO DIRI", PAGE_W / 2f, y + 14f, labelPaint)
            canvas.save()
            canvas.translate(MARGIN_X + 14f, y + 20f)
            motoLayout.draw(canvas)
            canvas.restore()
            y += boxH + 10f
        }

        // 6. Kontak Person (Email & WhatsApp)
        val contacts = buildList {
            if (config.contactEmail.isNotBlank()) add("Email: ${config.contactEmail}")
            if (config.contactWhatsapp.isNotBlank()) add("WhatsApp: ${config.contactWhatsapp}")
            if (shareUrl.isNotBlank()) add("Portofolio: ${shareUrl.removePrefix("https://").removePrefix("http://")}")
        }
        if (contacts.isNotEmpty()) {
            val contactPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                textSize = 9.5f
            }
            val cLayout = buildLayout(contacts.joinToString("   |   "), contactPaint, CONTENT_W - 20, Layout.Alignment.ALIGN_CENTER)
            val cBoxH = cLayout.height + 24f
            ensureSpace(cBoxH + 10f)
            val cRect = RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + cBoxH)
            canvas.drawRoundRect(cRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") })
            canvas.drawRoundRect(cRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                style = Paint.Style.STROKE
                strokeWidth = 1f
            })
            val cHeadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("KONTAK PERSON", PAGE_W / 2f, y + 14f, cHeadPaint)
            canvas.save()
            canvas.translate(MARGIN_X + 10f, y + 19f)
            cLayout.draw(canvas)
            canvas.restore()
            y += cBoxH + 12f
        }

        // Helper for Colored Banner + List Sections
        fun drawColoredBanner(title: String, hexColor: String) {
            ensureSpace(34f)
            val rect = RectF(MARGIN_X, y, PAGE_W - MARGIN_X, y + 24f)
            canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(hexColor) })
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(title, MARGIN_X + 12f, y + 16f, paint)
            y += 30f
        }

        val itemTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val itemMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D28D9")
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val itemDescPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 9.2f
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#7C3AED") }
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.75f
        }

        fun drawEntrySection(title: String, hexColor: String, allItems: List<PortfolioEntryItem>) {
            val active = allItems.filter { it.isPublished }
            if (active.isEmpty()) return
            drawColoredBanner(title, hexColor)
            active.forEachIndexed { idx, it ->
                val meta = listOf(it.subtitle, it.period).filter { s -> s.isNotBlank() }.joinToString(" • ")
                val tLayout = buildLayout(it.title, itemTitlePaint, CONTENT_W - 18, Layout.Alignment.ALIGN_NORMAL)
                val mLayout = if (meta.isNotBlank()) buildLayout(meta, itemMetaPaint, CONTENT_W - 18, Layout.Alignment.ALIGN_NORMAL) else null
                val dLayout = if (it.description.isNotBlank()) buildLayout(it.description, itemDescPaint, CONTENT_W - 18, Layout.Alignment.ALIGN_NORMAL) else null
                val blockH = tLayout.height + (mLayout?.height ?: 0) + (dLayout?.height ?: 0) + 12f
                ensureSpace(blockH)
                canvas.drawCircle(MARGIN_X + 6f, y + 6f, 2.5f, dotPaint)
                canvas.save()
                canvas.translate(MARGIN_X + 16f, y)
                tLayout.draw(canvas)
                var dy = tLayout.height.toFloat() + 1.5f
                if (mLayout != null) {
                    canvas.translate(0f, dy)
                    mLayout.draw(canvas)
                    dy = mLayout.height.toFloat() + 1.5f
                }
                if (dLayout != null) {
                    canvas.translate(0f, dy)
                    dLayout.draw(canvas)
                }
                canvas.restore()
                y += blockH
                if (idx < active.lastIndex) {
                    canvas.drawLine(MARGIN_X + 16f, y - 4f, PAGE_W - MARGIN_X, y - 4f, divPaint)
                }
            }
            y += 6f
        }

        drawEntrySection("RIWAYAT KERJA", "#4F46E5", config.workHistory)
        drawEntrySection("PENGALAMAN ORGANISASI", "#0D9488", config.organizations)
        drawEntrySection("KARYA & INOVASI", "#2563EB", config.worksAndInnovations)
        drawEntrySection("PENGHARGAAN & PRESTASI", "#D97706", config.awardsAndAchievements)

        if (activeDocuments.isNotEmpty()) {
            drawColoredBanner("ADMINISTRASI PEMBELAJARAN", "#6D28D9")
            activeDocuments.forEachIndexed { idx, doc ->
                val meta = listOf(doc.featureType.shortLabel, doc.mapel, doc.kelas, doc.semester)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                val tLayout = buildLayout(doc.judul, itemTitlePaint, CONTENT_W - 18, Layout.Alignment.ALIGN_NORMAL)
                val mLayout = buildLayout(meta, itemMetaPaint, CONTENT_W - 18, Layout.Alignment.ALIGN_NORMAL)
                val blockH = tLayout.height + mLayout.height + 10f
                ensureSpace(blockH)
                canvas.drawCircle(MARGIN_X + 6f, y + 6f, 2.5f, dotPaint)
                canvas.save()
                canvas.translate(MARGIN_X + 16f, y)
                tLayout.draw(canvas)
                canvas.translate(0f, tLayout.height.toFloat() + 1.5f)
                mLayout.draw(canvas)
                canvas.restore()
                y += blockH
                if (idx < activeDocuments.lastIndex) {
                    canvas.drawLine(MARGIN_X + 16f, y - 4f, PAGE_W - MARGIN_X, y - 4f, divPaint)
                }
            }
        }

        pdf.finishPage(page)

        val dir = File(context.cacheDir, "portfolio_pdf").apply { mkdirs() }
        val safeSlug = config.slug.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "guru" }
        val outFile = File(dir, "CV_Portofolio_${safeSlug}.pdf")
        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()

        outFile
    }

    /**
     * Must be invoked on the Main (UI) thread.
     */
    fun launchPrintOrShare(
        context: Context,
        pdfFile: File,
        teacherName: String
    ) {
        val jobTitle = "CV Portofolio - ${teacherName.ifBlank { "Guru" }}"
        val activity = findActivity(context)
        val printManager = activity?.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager != null) {
            val adapter = SimplePdfPrintAdapter(pdfFile, jobTitle)
            val attrs = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()
            printManager.print(jobTitle, adapter, attrs)
        } else {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_SUBJECT, jobTitle)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Cetak / Bagikan CV Portofolio PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    private fun buildLayout(text: String, paint: TextPaint, width: Int, align: Layout.Alignment): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(60))
            .setAlignment(align)
            .setIncludePad(false)
            .build()

    private fun drawWrapped(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int,
        align: Layout.Alignment
    ): Float {
        val layout = buildLayout(text, paint, width, align)
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun findActivity(context: Context): Activity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    private class SimplePdfPrintAdapter(
        private val file: File,
        private val jobName: String
    ) : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("$jobName.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            try {
                FileInputStream(file).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        input.copyTo(output)
                    }
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            }
        }
    }
}
