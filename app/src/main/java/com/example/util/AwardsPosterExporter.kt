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
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.ui.components.UserFunAward
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Renders a vibrant, WhatsApp-ready PNG poster for Admin's "Gelar Lucu Pengguna Teraktif"
 * awards, saves a copy to the device Pictures folder (Android 10+), and opens Android's
 * native Share Sheet (image/png) ready to send directly to a school WhatsApp group.
 */
object AwardsPosterExporter {

    data class ExportResult(
        val file: File,
        val savedToGallery: Boolean
    )

    fun renderPosterBitmap(
        awards: List<UserFunAward>,
        schoolName: String
    ): Bitmap {
        val width = 1080
        val sidePad = 60f
        val contentWidth = (width - sidePad * 2).toInt()
        val headerHeight = 360f
        val cardGap = 24f
        val footerHeight = 170f

        val dateLabel = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
        val safeSchool = schoolName.trim().ifBlank { "Komunitas Guru Aktif" }

        // Pre-measure award cards dynamically so no text is ever clipped
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D2440")
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5B21B6")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val statPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val textMaxWidth = (contentWidth - 150).coerceAtLeast(360)
        data class MeasuredCard(
            val award: UserFunAward,
            val nameLayout: StaticLayout,
            val titleLayout: StaticLayout,
            val statLayout: StaticLayout,
            val cardHeight: Float
        )

        val measuredCards = awards.map { award ->
            val nameLayout = buildStaticLayout(award.userName, namePaint, textMaxWidth)
            val titleLayout = buildStaticLayout(award.title, titlePaint, textMaxWidth)
            val statLayout = buildStaticLayout(award.statText, statPaint, textMaxWidth)
            val innerH = nameLayout.height + titleLayout.height + statLayout.height + 24f
            val cardH = maxOf(154f, innerH + 56f)
            MeasuredCard(award, nameLayout, titleLayout, statLayout, cardH)
        }

        val cardsTotalH = measuredCards.sumOf { it.cardHeight.toDouble() }.toFloat() +
            (measuredCards.size - 1).coerceAtLeast(0) * cardGap
        val totalHeight = (headerHeight + 44f + cardsTotalH + footerHeight).toInt().coerceAtLeast(1080)

        val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Soft cream/lavender poster background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), totalHeight.toFloat(),
                intArrayOf(
                    Color.parseColor("#F7F5FF"),
                    Color.parseColor("#F1EDFF"),
                    Color.parseColor("#FFFDF7")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), totalHeight.toFloat(), bgPaint)

        // 2. Curved Violet-Gold Header Banner
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), headerHeight,
                intArrayOf(
                    Color.parseColor("#4C1D95"),
                    Color.parseColor("#6D28D9"),
                    Color.parseColor("#7C3AED")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val headerRect = RectF(0f, -40f, width.toFloat(), headerHeight)
        canvas.drawRoundRect(headerRect, 48f, 48f, headerPaint)

        // Decorative glowing orbs on header
        val orbPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(38, 255, 255, 255) }
        val orbPaint2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 245, 183, 39) }
        canvas.drawCircle(width - 90f, 70f, 150f, orbPaint1)
        canvas.drawCircle(110f, headerHeight - 30f, 110f, orbPaint2)

        // Top Gold Pill Badge
        val badgeText = "D'SAKU GURU  •  APRESIASI PENGGUNA"
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B1676")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val badgeWidth = badgeTextPaint.measureText(badgeText) + 64f
        val badgeRect = RectF(
            (width - badgeWidth) / 2f,
            48f,
            (width + badgeWidth) / 2f,
            102f
        )
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5C443")
        }
        canvas.drawRoundRect(badgeRect, 30f, 30f, badgeBgPaint)
        canvas.drawText(badgeText, width / 2f, badgeRect.centerY() + 9f, badgeTextPaint)

        // Main Title
        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("🏆 GELAR GURU TERAKTIF", width / 2f, 188f, headerTitlePaint)

        // School & Period Subtitle
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EDE9FE")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("$safeSchool  •  $dateLabel", width / 2f, 246f, headerSubPaint)

        val headerTaglinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A")
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Julukan seru otomatis berdasarkan keaktifan guru di aplikasi",
            width / 2f,
            296f,
            headerTaglinePaint
        )

        // 3. Draw each Award Card
        var cursorY = headerHeight + 36f
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5DFF7")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val cardShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(24, 76, 29, 149)
        }
        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 50f
            textAlign = Paint.Align.CENTER
        }

        measuredCards.forEach { card ->
            val accentColor = card.award.accent.toArgb()
            val cardRect = RectF(sidePad, cursorY, width - sidePad, cursorY + card.cardHeight)

            // Soft shadow
            val shadowRect = RectF(cardRect.left, cardRect.top + 8f, cardRect.right, cardRect.bottom + 8f)
            canvas.drawRoundRect(shadowRect, 30f, 30f, cardShadowPaint)

            // Card surface & subtle border
            canvas.drawRoundRect(cardRect, 30f, 30f, cardBgPaint)
            canvas.drawRoundRect(cardRect, 30f, 30f, cardBorderPaint)

            // Left accent bar
            val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            val stripeRect = RectF(
                cardRect.left + 12f,
                cardRect.top + 20f,
                cardRect.left + 24f,
                cardRect.bottom - 20f
            )
            canvas.drawRoundRect(stripeRect, 8f, 8f, stripePaint)

            // Emoji badge circle
            val circleBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(34, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            }
            val cx = cardRect.left + 90f
            val cy = cardRect.centerY()
            canvas.drawCircle(cx, cy, 46f, circleBgPaint)
            canvas.drawText(card.award.emoji, cx, cy + 18f, emojiPaint)

            // Text block (Teacher Name, Fun Award Title, Stat)
            val textX = cardRect.left + 158f
            val totalTextH = card.nameLayout.height + card.titleLayout.height + card.statLayout.height + 16f
            var ty = cardRect.centerY() - totalTextH / 2f

            canvas.save()
            canvas.translate(textX, ty)
            card.nameLayout.draw(canvas)
            canvas.restore()

            ty += card.nameLayout.height + 6f
            titlePaint.color = accentColor
            val coloredTitleLayout = buildStaticLayout(card.award.title, titlePaint, textMaxWidth)
            canvas.save()
            canvas.translate(textX, ty)
            coloredTitleLayout.draw(canvas)
            canvas.restore()

            ty += coloredTitleLayout.height + 8f
            canvas.save()
            canvas.translate(textX, ty)
            card.statLayout.draw(canvas)
            canvas.restore()

            cursorY += card.cardHeight + cardGap
        }

        // 4. Footer Banner
        val footerTop = cursorY + 12f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DDD6FE")
            strokeWidth = 2f
        }
        canvas.drawLine(sidePad + 60f, footerTop, width - sidePad - 60f, footerTop, dividerPaint)

        val footerMainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4C1D95")
            textSize = 29f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Terima kasih atas semangat & dedikasi Bapak/Ibu Guru! 🎉",
            width / 2f,
            footerTop + 56f,
            footerMainPaint
        )

        val footerBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Dicetak otomatis dari Aplikasi D'SAKU GURU",
            width / 2f,
            footerTop + 98f,
            footerBrandPaint
        )

        return bitmap
    }

    fun exportPosterPng(
        context: Context,
        awards: List<UserFunAward>,
        schoolName: String
    ): ExportResult {
        val bitmap = renderPosterBitmap(awards, schoolName)
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "Poster_Gelar_Guru_$stamp.png"
        val outFile = File(exportsDir, fileName)

        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }

        // Also save to Pictures/D-Saku Guru on Android 10+ (zero permissions required via MediaStore)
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

    fun sharePosterToWhatsAppOrChooser(
        context: Context,
        pngFile: File,
        schoolName: String
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pngFile
        )
        val safeSchool = schoolName.trim().ifBlank { "Sekolah Kita" }
        val caption = "🏆 Apresiasi Gelar Guru Teraktif $safeSchool — D'SAKU GURU! Terima kasih atas dedikasi Bapak/Ibu Guru! 🎉"

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Bagikan Poster PNG ke Grup WA").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun buildStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.0f)
            .setIncludePad(false)
            .build()
    }
}
