package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.model.PerangkatDocument
import com.example.model.TeacherProfile
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates genuine, print-ready Microsoft Word (.docx) OOXML documents
 * natively using ZipOutputStream with A4 page layout, official school header (Kop),
 * bordered identity table, markdown table support, headings, lists, and a 2-column
 * formal signature block.
 */
object DocxExporter {

    private const val DOCX_MIME =
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

    fun exportAndShareDocx(
        context: Context,
        document: PerangkatDocument,
        profile: TeacherProfile
    ): Result<File> {
        return runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = buildSafeBaseName(document) + ".docx"
            val outFile = File(exportDir, safeName)

            fun readDims(file: File?): Pair<Int, Int>? = if (file != null) {
                runCatching {
                    val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeFile(file.absolutePath, opts)
                    Pair(opts.outWidth.coerceAtLeast(1), opts.outHeight.coerceAtLeast(1))
                }.getOrNull()
            } else null

            val logoKiriFile = profile.kopLogoPath.takeIf { SchoolLogoHelper.isValidLogoFile(it) }?.let { File(it) }
            val logoKananFile = profile.kopLogoKananPath.takeIf { SchoolLogoHelper.isValidLogoFile(it) }?.let { File(it) }
            val hasKiri = logoKiriFile != null
            val hasKanan = logoKananFile != null
            val hasAnyLogo = hasKiri || hasKanan
            val logoKiriDims = readDims(logoKiriFile)
            val logoKananDims = readDims(logoKananFile)

            ZipOutputStream(FileOutputStream(outFile)).use { zip ->
                writeEntry(zip, "[Content_Types].xml", contentTypesXml(hasAnyLogo))
                writeEntry(zip, "_rels/.rels", rootRelsXml())
                writeEntry(zip, "word/_rels/document.xml.rels", documentRelsXml(hasKiri, hasKanan))
                writeEntry(zip, "word/styles.xml", stylesXml())
                if (logoKiriFile != null) {
                    zip.putNextEntry(ZipEntry("word/media/kop_logo_kiri.png"))
                    logoKiriFile.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
                if (logoKananFile != null) {
                    zip.putNextEntry(ZipEntry("word/media/kop_logo_kanan.png"))
                    logoKananFile.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
                writeEntry(zip, "word/document.xml", buildDocumentXml(document, profile, logoKiriDims, logoKananDims))
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = DOCX_MIME
                putExtra(Intent.EXTRA_SUBJECT, document.judul)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Simpan / Bagikan File Word (.docx)")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)

            outFile
        }
    }

    internal fun buildSafeBaseName(document: PerangkatDocument): String {
        val partType = document.featureType.shortLabel.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_")
        val partMapel = document.mapel.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_")
        val partKelas = document.kelas.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_")
        return "${partType}_${partMapel}_${partKelas}".trim('_').ifBlank { "perangkat_ajar" }
    }

    private fun writeEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun xmlEscape(raw: String): String = buildString(raw.length + 16) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\t' || ch == '\n') append(ch)
            }
        }
    }

    private fun buildDocumentXml(
        doc: PerangkatDocument,
        profile: TeacherProfile,
        logoKiriDims: Pair<Int, Int>? = null,
        logoKananDims: Pair<Int, Int>? = null
    ): String {
        val body = StringBuilder()
        val isOfficial = OfficialDocumentFormat.isOfficialTataNaskah(doc)
        val isSk = OfficialDocumentFormat.isOfficialSk(doc)
        val isSmk = doc.kelas.contains("SMK", ignoreCase = true) ||
            doc.kelas.contains("MAK", ignoreCase = true)
        val isSma = !isSmk && (doc.kelas.contains("SMA", ignoreCase = true) ||
            doc.fase.contains("E", ignoreCase = true) ||
            doc.fase.contains("F", ignoreCase = true))
        val isSmp = !isSmk && !isSma && (doc.kelas.contains("SMP", ignoreCase = true) || doc.fase.contains("D", ignoreCase = true))
        val jenjangHeader = when {
            isSmk -> "SEKOLAH MENENGAH KEJURUAN"
            isSma -> "SEKOLAH MENENGAH ATAS"
            isSmp -> "SEKOLAH MENENGAH PERTAMA"
            else -> "SEKOLAH DASAR"
        }
        val peranGuru = if (isSmk || isSma || isSmp) "Guru Mata Pelajaran" else "Guru Kelas"
        val tanggal = SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID"))
            .format(Date(doc.createdAt))

        if (isOfficial) {
            // 1. Official Formal Tata Naskah Dinas Kop Surat (honors custom Kop Sekolah & optional logo)
            val kop = OfficialDocumentFormat.buildFormalKopDetails(doc.namaSekolah, profile)
            val kopTextXml = buildString {
                append(
                    """
                    <w:p>
                      <w:pPr><w:jc w:val="center"/><w:spacing w:after="20"/></w:pPr>
                      <w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:b/><w:sz w:val="22"/><w:color w:val="111827"/></w:rPr><w:t>${xmlEscape(kop.instansiLine.uppercase(Locale.ROOT))}</w:t></w:r>
                    </w:p>
                    <w:p>
                      <w:pPr><w:jc w:val="center"/><w:spacing w:after="20"/></w:pPr>
                      <w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:b/><w:sz w:val="22"/><w:color w:val="111827"/></w:rPr><w:t>${xmlEscape(kop.subInstansiLine.uppercase(Locale.ROOT))}</w:t></w:r>
                    </w:p>
                    <w:p>
                      <w:pPr><w:jc w:val="center"/><w:spacing w:after="24"/></w:pPr>
                      <w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:b/><w:sz w:val="30"/><w:color w:val="000000"/></w:rPr><w:t>${xmlEscape(kop.schoolName.uppercase(Locale.ROOT))}</w:t></w:r>
                    </w:p>
                    <w:p>
                      <w:pPr><w:jc w:val="center"/><w:spacing w:after="${if (kop.contactLine.isNotBlank()) "16" else "40"}"/></w:pPr>
                      <w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:sz w:val="18"/><w:color w:val="1F2937"/></w:rPr><w:t>${xmlEscape(kop.addressLine)}</w:t></w:r>
                    </w:p>
                    """.trimIndent()
                )
                if (kop.contactLine.isNotBlank()) {
                    append(
                        """
                        <w:p>
                          <w:pPr><w:jc w:val="center"/><w:spacing w:after="40"/></w:pPr>
                          <w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:sz w:val="17"/><w:color w:val="374151"/></w:rPr><w:t>${xmlEscape(kop.contactLine)}</w:t></w:r>
                        </w:p>
                        """.trimIndent()
                    )
                }
            }
            body.append(wrapKopWithOptionalLogosXml(kopTextXml, logoKiriDims, logoKananDims, doubleBorderColor = "000000", borderSz = 14))

            // 2. Render Official SK / Surat Content (NO Kurikulum Merdeka Identity Table!)
            val blocks = MarkdownDocumentParser.parse(doc.konten)
            var idx = 0
            var inRightSig = false
            while (idx < blocks.size) {
                val block = blocks[idx]
                // Skip divider right before LAMPIRAN page break
                if (block is DocBlock.Divider && idx + 1 < blocks.size) {
                    val next = blocks[idx + 1]
                    if (next is DocBlock.Heading1 && OfficialDocumentFormat.isLampiranHeading(next.text)) {
                        idx++
                        continue
                    }
                }
                // Group consecutive Nomor/Sifat/Lampiran/Hal lines into a crisp borderless table
                if (block is DocBlock.Paragraph && OfficialDocumentFormat.isLetterMetadataLine(block.text)) {
                    inRightSig = false
                    val metaPairs = mutableListOf<Pair<String, String>>()
                    while (idx < blocks.size) {
                        val b = blocks[idx]
                        if (b is DocBlock.Paragraph) {
                            val pair = OfficialDocumentFormat.splitLetterMetadata(b.text)
                            if (pair != null) {
                                metaPairs.add(pair)
                                idx++
                                continue
                            }
                        }
                        break
                    }
                    body.append(buildBorderlessMetadataTableXml(metaPairs))
                    body.append(emptyParagraphXml(80))
                    continue
                }

                when (block) {
                    is DocBlock.Heading1 -> {
                        inRightSig = false
                        val isLampiran = OfficialDocumentFormat.isLampiranHeading(block.text)
                        val isCentered = OfficialDocumentFormat.isCenteredDecreeHeading(block.text)
                        body.append(officialHeading1Xml(block.text, centered = isCentered && !isLampiran, pageBreakBefore = isLampiran))
                    }
                    is DocBlock.Heading2 -> {
                        inRightSig = false
                        val isLampiran = OfficialDocumentFormat.isLampiranHeading(block.text)
                        val isCentered = OfficialDocumentFormat.isCenteredDecreeHeading(block.text)
                        body.append(officialHeading1Xml(block.text, centered = isCentered && !isLampiran, pageBreakBefore = isLampiran, sizeHalfPt = 22))
                    }
                    is DocBlock.Heading3 -> {
                        inRightSig = false
                        body.append(officialHeading3Xml(block.text))
                    }
                    is DocBlock.BulletItem -> {
                        inRightSig = false
                        body.append(officialBulletParagraphXml(block.text))
                    }
                    is DocBlock.NumberedItem -> {
                        inRightSig = false
                        body.append(officialNumberedParagraphXml(block.prefix, block.text))
                    }
                    is DocBlock.Paragraph -> {
                        val clean = block.text.replace("**", "").trim()
                        if (OfficialDocumentFormat.isSignatureTriggerLine(clean) ||
                            OfficialDocumentFormat.isDatePlaceSignatureLine(clean)
                        ) {
                            inRightSig = true
                        }
                        if (inRightSig) {
                            val isStampPlaceholder = clean.contains("(Tanda Tangan", ignoreCase = true)
                            if (isStampPlaceholder) {
                                body.append(emptyParagraphXml(680))
                            } else {
                                val isNip = clean.startsWith("NIP.", ignoreCase = true) || clean.startsWith("NIP ", ignoreCase = true)
                                val isBoldName = !clean.contains(":") && !clean.startsWith("Kepala ", ignoreCase = true) && !isNip && block.text.contains("**")
                                body.append(
                                    officialRightAlignedLineXml(
                                        text = clean,
                                        bold = isBoldName,
                                        underline = isBoldName,
                                        afterTwips = if (clean.startsWith("Kepala ", ignoreCase = true)) 120 else if (isNip) 160 else 30
                                    )
                                )
                                if (isNip) inRightSig = false
                            }
                        } else {
                            body.append(officialBodyParagraphXml(block.text))
                        }
                    }
                    is DocBlock.Table -> {
                        inRightSig = false
                        body.append(buildOfficialMarkdownTableXml(block.headers, block.rows))
                    }
                    is DocBlock.Divider -> {
                        inRightSig = false
                        body.append(dividerParagraphXml())
                    }
                }
                idx++
            }

            // 3. Single right-aligned Principal signature ONLY if the AI didn't already embed one
            if (!OfficialDocumentFormat.hasEmbeddedSignature(doc.konten) &&
                !OfficialDocumentFormat.isDualSignatureDocument(doc)
            ) {
                val (kepsekName, kepsekNip) = OfficialDocumentFormat.resolvePrincipalNameAndNip(doc, profile)
                body.append(emptyParagraphXml(160))
                body.append(
                    buildSinglePrincipalSignatureXml(
                        kota = profile.kota,
                        tanggal = tanggal,
                        namaSekolah = doc.namaSekolah,
                        namaKepsek = kepsekName,
                        nipKepsek = kepsekNip,
                        isSk = isSk
                    )
                )
            }
        } else {
            // Standard Perangkat Pembelajaran Layout (honors custom Kop Sekolah & optional logo)
            val kop = OfficialDocumentFormat.buildFormalKopDetails(doc.namaSekolah, profile)
            val stdKopTextXml = buildString {
                if (profile.kopBaris1.isNotBlank()) {
                    append(
                        """
                        <w:p>
                          <w:pPr><w:jc w:val="center"/><w:spacing w:after="16"/></w:pPr>
                          <w:r><w:rPr><w:b/><w:sz w:val="20"/><w:color w:val="1E243B"/></w:rPr><w:t>${xmlEscape(kop.instansiLine.uppercase(Locale.ROOT))}</w:t></w:r>
                        </w:p>
                        """.trimIndent()
                    )
                }
                if (profile.kopBaris2.isNotBlank()) {
                    append(
                        """
                        <w:p>
                          <w:pPr><w:jc w:val="center"/><w:spacing w:after="16"/></w:pPr>
                          <w:r><w:rPr><w:b/><w:sz w:val="20"/><w:color w:val="1E243B"/></w:rPr><w:t>${xmlEscape(kop.subInstansiLine.uppercase(Locale.ROOT))}</w:t></w:r>
                        </w:p>
                        """.trimIndent()
                    )
                }
                append(
                    """
                    <w:p>
                      <w:pPr><w:jc w:val="center"/><w:spacing w:after="24"/></w:pPr>
                      <w:r><w:rPr><w:b/><w:sz w:val="28"/><w:color w:val="1E243B"/></w:rPr><w:t>${xmlEscape(kop.schoolName.uppercase(Locale.ROOT))}</w:t></w:r>
                    </w:p>
                    """.trimIndent()
                )
                if (profile.kopAlamat.isNotBlank()) {
                    append(
                        """
                        <w:p>
                          <w:pPr><w:jc w:val="center"/><w:spacing w:after="14"/></w:pPr>
                          <w:r><w:rPr><w:sz w:val="17"/><w:color w:val="475569"/></w:rPr><w:t>${xmlEscape(profile.kopAlamat.trim())}</w:t></w:r>
                        </w:p>
                        """.trimIndent()
                    )
                }
                if (profile.kopKontak.isNotBlank()) {
                    append(
                        """
                        <w:p>
                          <w:pPr><w:jc w:val="center"/><w:spacing w:after="20"/></w:pPr>
                          <w:r><w:rPr><w:sz w:val="17"/><w:color w:val="475569"/></w:rPr><w:t>${xmlEscape(profile.kopKontak.trim())}</w:t></w:r>
                        </w:p>
                        """.trimIndent()
                    )
                }
                append(
                    """
                    <w:p>
                      <w:pPr><w:jc w:val="center"/><w:spacing w:after="24"/></w:pPr>
                      <w:r><w:rPr><w:b/><w:sz w:val="22"/><w:color w:val="4C1D95"/></w:rPr><w:t>${xmlEscape("PERANGKAT PEMBELAJARAN KURIKULUM MERDEKA ($jenjangHeader)")}</w:t></w:r>
                    </w:p>
                    <w:p>
                      <w:pPr><w:jc w:val="center"/><w:spacing w:after="40"/></w:pPr>
                      <w:r><w:rPr><w:sz w:val="20"/><w:color w:val="475569"/></w:rPr><w:t>${xmlEscape("${doc.featureType.shortLabel.uppercase(Locale.ROOT)} • Tahun Ajaran ${profile.tahunAjaran} • ${profile.kota}")}</w:t></w:r>
                    </w:p>
                    """.trimIndent()
                )
            }
            body.append(wrapKopWithOptionalLogosXml(stdKopTextXml, logoKiriDims, logoKananDims, doubleBorderColor = "1E243B", borderSz = 12))

            val identityRows = listOf(
                listOf("Satuan Pendidikan", doc.namaSekolah),
                listOf("Mata Pelajaran", doc.mapel),
                listOf("Kelas / Fase", "${doc.kelas} (${doc.fase})"),
                listOf("Semester / Tahun Ajaran", "${doc.semester} / ${profile.tahunAjaran}"),
                listOf("Topik / Materi Pokok", doc.topik),
                listOf("Alokasi Waktu", doc.alokasiWaktu),
                listOf("Penyusun ($peranGuru)", "${doc.namaGuru} (NIP: ${profile.nipGuru})")
            )
            body.append(buildKeyValueTableXml(identityRows))
            body.append(emptyParagraphXml(120))

            val blocks = MarkdownDocumentParser.parse(doc.konten)
            for (block in blocks) {
                when (block) {
                    is DocBlock.Heading1 -> body.append(heading1Xml(block.text))
                    is DocBlock.Heading2 -> body.append(heading2Xml(block.text))
                    is DocBlock.Heading3 -> body.append(heading3Xml(block.text))
                    is DocBlock.BulletItem -> body.append(bulletParagraphXml(block.text))
                    is DocBlock.NumberedItem -> body.append(numberedParagraphXml(block.prefix, block.text))
                    is DocBlock.Paragraph -> body.append(bodyParagraphXml(block.text))
                    is DocBlock.Table -> body.append(buildMarkdownTableXml(block.headers, block.rows))
                    is DocBlock.Divider -> body.append(dividerParagraphXml())
                }
            }

            body.append(emptyParagraphXml(200))
            body.append(
                buildSignatureTableXml(
                    kota = profile.kota,
                    tanggal = tanggal,
                    peranGuru = peranGuru,
                    namaGuru = doc.namaGuru,
                    nipGuru = profile.nipGuru,
                    namaKepsek = profile.kepalaSekolah,
                    nipKepsek = profile.nipKepalaSekolah
                )
            )
        }

        val hasAnyLogo = logoKiriDims != null || logoKananDims != null
        val extraNs = if (hasAnyLogo) {
            """ xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture""""
        } else ""
        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"$extraNs>
              <w:body>
                $body
                <w:sectPr>
                  <w:pgSz w:w="11906" w:h="16838"/>
                  <w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1418" w:header="708" w:footer="708" w:gutter="0"/>
                </w:sectPr>
              </w:body>
            </w:document>
        """.trimIndent()
    }

    private fun buildLogoDrawingParagraphXml(
        dimsPx: Pair<Int, Int>?,
        relId: String,
        docPrId: Int,
        name: String
    ): String {
        if (dimsPx == null) {
            return """<w:p><w:pPr><w:spacing w:after="0"/></w:pPr></w:p>"""
        }
        val maxEmu = 620000L // ~1.72 cm
        val (srcW, srcH) = dimsPx
        val scale = minOf(maxEmu.toDouble() / srcW.coerceAtLeast(1), maxEmu.toDouble() / srcH.coerceAtLeast(1))
        val cx = (srcW * scale).toLong().coerceAtLeast(1L)
        val cy = (srcH * scale).toLong().coerceAtLeast(1L)
        return """
            <w:p>
              <w:pPr><w:jc w:val="center"/><w:spacing w:after="0"/></w:pPr>
              <w:r>
                <w:drawing>
                  <wp:inline distT="0" distB="0" distL="0" distR="0">
                    <wp:extent cx="$cx" cy="$cy"/>
                    <wp:docPr id="$docPrId" name="$name"/>
                    <a:graphic>
                      <a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
                        <pic:pic>
                          <pic:nvPicPr>
                            <pic:cNvPr id="$docPrId" name="$name.png"/>
                            <pic:cNvPicPr/>
                          </pic:nvPicPr>
                          <pic:blipFill>
                            <a:blip r:embed="$relId"/>
                            <a:stretch><a:fillRect/></a:stretch>
                          </pic:blipFill>
                          <pic:spPr>
                            <a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm>
                            <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
                          </pic:spPr>
                        </pic:pic>
                      </a:graphicData>
                    </a:graphic>
                  </wp:inline>
                </w:drawing>
              </w:r>
            </w:p>
        """.trimIndent()
    }

    private fun wrapKopWithOptionalLogosXml(
        innerParagraphsXml: String,
        logoKiriDims: Pair<Int, Int>?,
        logoKananDims: Pair<Int, Int>?,
        doubleBorderColor: String,
        borderSz: Int
    ): String {
        val rulePara = """
            <w:p>
              <w:pPr>
                <w:spacing w:before="20" w:after="160"/>
                <w:pBdr><w:bottom w:val="double" w:sz="$borderSz" w:space="4" w:color="$doubleBorderColor"/></w:pBdr>
              </w:pPr>
            </w:p>
        """.trimIndent()
        if (logoKiriDims == null && logoKananDims == null) {
            return innerParagraphsXml + rulePara
        }
        val leftCellXml = buildLogoDrawingParagraphXml(logoKiriDims, "rId2", 1, "Logo Kiri")
        val rightCellXml = buildLogoDrawingParagraphXml(logoKananDims, "rId3", 2, "Logo Kanan")
        return """
            <w:tbl>
              <w:tblPr>
                <w:tblW w:w="9354" w:type="dxa"/>
                <w:tblBorders>
                  <w:top w:val="none"/><w:left w:val="none"/>
                  <w:bottom w:val="double" w:sz="$borderSz" w:space="0" w:color="$doubleBorderColor"/>
                  <w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>
                </w:tblBorders>
              </w:tblPr>
              <w:tr>
                <w:tc>
                  <w:tcPr><w:tcW w:w="1300" w:type="dxa"/><w:vAlign w:val="center"/></w:tcPr>
                  $leftCellXml
                </w:tc>
                <w:tc>
                  <w:tcPr><w:tcW w:w="6754" w:type="dxa"/><w:vAlign w:val="center"/></w:tcPr>
                  $innerParagraphsXml
                </w:tc>
                <w:tc>
                  <w:tcPr><w:tcW w:w="1300" w:type="dxa"/><w:vAlign w:val="center"/></w:tcPr>
                  $rightCellXml
                </w:tc>
              </w:tr>
            </w:tbl>
            ${emptyParagraphXml(120)}
        """.trimIndent()
    }

    private fun emptyParagraphXml(afterTwips: Int): String =
        """<w:p><w:pPr><w:spacing w:after="$afterTwips"/></w:pPr></w:p>"""

    private fun dividerParagraphXml(): String =
        """
        <w:p>
          <w:pPr>
            <w:spacing w:before="80" w:after="120"/>
            <w:pBdr><w:bottom w:val="single" w:sz="6" w:space="4" w:color="CBD5E1"/></w:pBdr>
          </w:pPr>
        </w:p>
        """.trimIndent()

    private fun heading1Xml(text: String): String =
        """
        <w:p>
          <w:pPr>
            <w:keepNext/>
            <w:shd w:val="clear" w:color="auto" w:fill="EDE6FE"/>
            <w:spacing w:before="200" w:after="100"/>
            <w:ind w:left="80" w:right="80"/>
          </w:pPr>
          <w:r>
            <w:rPr><w:b/><w:sz w:val="24"/><w:color w:val="4C1D95"/></w:rPr>
            <w:t>${xmlEscape(text)}</w:t>
          </w:r>
        </w:p>
        """.trimIndent()

    private fun heading2Xml(text: String): String =
        """
        <w:p>
          <w:pPr>
            <w:keepNext/>
            <w:spacing w:before="160" w:after="60"/>
            <w:pBdr><w:bottom w:val="single" w:sz="4" w:space="2" w:color="DDD6FE"/></w:pBdr>
          </w:pPr>
          <w:r>
            <w:rPr><w:b/><w:sz w:val="22"/><w:color w:val="5B21B6"/></w:rPr>
            <w:t>${xmlEscape(text)}</w:t>
          </w:r>
        </w:p>
        """.trimIndent()

    private fun heading3Xml(text: String): String =
        """
        <w:p>
          <w:pPr>
            <w:keepNext/>
            <w:spacing w:before="120" w:after="40"/>
          </w:pPr>
          <w:r>
            <w:rPr><w:b/><w:sz w:val="21"/><w:color w:val="1E243B"/></w:rPr>
            <w:t>${xmlEscape(text)}</w:t>
          </w:r>
        </w:p>
        """.trimIndent()

    private fun bodyParagraphXml(text: String): String =
        """
        <w:p>
          <w:pPr>
            <w:jc w:val="both"/>
            <w:spacing w:after="80" w:line="276" w:lineRule="auto"/>
          </w:pPr>
          ${inlineRunsXml(text, sizeHalfPt = 21)}
        </w:p>
        """.trimIndent()

    private fun bulletParagraphXml(text: String): String =
        """
        <w:p>
          <w:pPr>
            <w:ind w:left="420" w:hanging="220"/>
            <w:spacing w:after="50" w:line="264" w:lineRule="auto"/>
          </w:pPr>
          <w:r>
            <w:rPr><w:b/><w:sz w:val="21"/><w:color w:val="5B21B6"/></w:rPr>
            <w:t xml:space="preserve">•  </w:t>
          </w:r>
          ${inlineRunsXml(text, sizeHalfPt = 21)}
        </w:p>
        """.trimIndent()

    private fun numberedParagraphXml(prefix: String, text: String): String =
        """
        <w:p>
          <w:pPr>
            <w:ind w:left="420" w:hanging="280"/>
            <w:spacing w:after="50" w:line="264" w:lineRule="auto"/>
          </w:pPr>
          <w:r>
            <w:rPr><w:b/><w:sz w:val="21"/><w:color w:val="1E243B"/></w:rPr>
            <w:t xml:space="preserve">${xmlEscape(prefix)} </w:t>
          </w:r>
          ${inlineRunsXml(text, sizeHalfPt = 21)}
        </w:p>
        """.trimIndent()

    private fun inlineRunsXml(text: String, sizeHalfPt: Int): String {
        val sb = StringBuilder()
        var idx = 0
        while (idx < text.length) {
            val start = text.indexOf("**", idx)
            if (start == -1) {
                sb.append(runXml(text.substring(idx), bold = false, sizeHalfPt = sizeHalfPt))
                break
            }
            if (start > idx) {
                sb.append(runXml(text.substring(idx, start), bold = false, sizeHalfPt = sizeHalfPt))
            }
            val end = text.indexOf("**", start + 2)
            if (end == -1) {
                sb.append(runXml(text.substring(start + 2), bold = false, sizeHalfPt = sizeHalfPt))
                break
            }
            sb.append(runXml(text.substring(start + 2, end), bold = true, sizeHalfPt = sizeHalfPt))
            idx = end + 2
        }
        return sb.toString()
    }

    private fun runXml(text: String, bold: Boolean, sizeHalfPt: Int): String {
        if (text.isEmpty()) return ""
        val boldTag = if (bold) "<w:b/>" else ""
        return """<w:r><w:rPr>$boldTag<w:sz w:val="$sizeHalfPt"/><w:color w:val="1E243B"/></w:rPr><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r>"""
    }

    private fun buildKeyValueTableXml(rows: List<List<String>>): String {
        val rowsXml = StringBuilder()
        for ((label, value) in rows) {
            rowsXml.append(
                """
                <w:tr>
                  <w:tc>
                    <w:tcPr>
                      <w:tcW w:w="3000" w:type="dxa"/>
                      <w:shd w:val="clear" w:color="auto" w:fill="F4F3FF"/>
                    </w:tcPr>
                    <w:p>
                      <w:pPr><w:spacing w:before="40" w:after="40"/></w:pPr>
                      <w:r><w:rPr><w:b/><w:sz w:val="20"/><w:color w:val="1E243B"/></w:rPr><w:t>${xmlEscape(label)}</w:t></w:r>
                    </w:p>
                  </w:tc>
                  <w:tc>
                    <w:tcPr><w:tcW w:w="6354" w:type="dxa"/></w:tcPr>
                    <w:p>
                      <w:pPr><w:spacing w:before="40" w:after="40"/></w:pPr>
                      <w:r><w:rPr><w:sz w:val="20"/><w:color w:val="1E243B"/></w:rPr><w:t>${xmlEscape(value)}</w:t></w:r>
                    </w:p>
                  </w:tc>
                </w:tr>
                """.trimIndent()
            )
        }

        return """
            <w:tbl>
              <w:tblPr>
                <w:tblW w:w="9354" w:type="dxa"/>
                <w:tblBorders>
                  <w:top w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
                  <w:left w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
                  <w:bottom w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
                  <w:right w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
                  <w:insideH w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
                  <w:insideV w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
                </w:tblBorders>
                <w:tblCellMar>
                  <w:top w:w="60" w:type="dxa"/>
                  <w:left w:w="110" w:type="dxa"/>
                  <w:bottom w:w="60" w:type="dxa"/>
                  <w:right w:w="110" w:type="dxa"/>
                </w:tblCellMar>
              </w:tblPr>
              $rowsXml
            </w:tbl>
        """.trimIndent()
    }

    private fun buildMarkdownTableXml(headers: List<String>, rows: List<List<String>>): String {
        val colCount = headers.size.coerceAtLeast(1)
        val colWidth = 9354 / colCount
        val sb = StringBuilder()

        // Header Row
        sb.append("<w:tr><w:trPr><w:tblHeader/><w:cantSplit/></w:trPr>")
        for (h in headers) {
            sb.append(
                """
                <w:tc>
                  <w:tcPr>
                    <w:tcW w:w="$colWidth" w:type="dxa"/>
                    <w:shd w:val="clear" w:color="auto" w:fill="EDE6FE"/>
                  </w:tcPr>
                  <w:p>
                    <w:pPr><w:spacing w:before="40" w:after="40"/></w:pPr>
                    <w:r><w:rPr><w:b/><w:sz w:val="19"/><w:color w:val="3B0764"/></w:rPr><w:t>${xmlEscape(h.replace("**", ""))}</w:t></w:r>
                  </w:p>
                </w:tc>
                """.trimIndent()
            )
        }
        sb.append("</w:tr>")

        // Data Rows
        for (row in rows) {
            sb.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>")
            for (c in 0 until colCount) {
                val cellText = row.getOrElse(c) { "" }
                sb.append(
                    """
                    <w:tc>
                      <w:tcPr><w:tcW w:w="$colWidth" w:type="dxa"/></w:tcPr>
                      <w:p>
                        <w:pPr><w:spacing w:before="40" w:after="40" w:line="240" w:lineRule="auto"/></w:pPr>
                        ${inlineRunsXml(cellText, sizeHalfPt = 19)}
                      </w:p>
                    </w:tc>
                    """.trimIndent()
                )
            }
            sb.append("</w:tr>")
        }

        return """
            <w:tbl>
              <w:tblPr>
                <w:tblW w:w="9354" w:type="dxa"/>
                <w:tblBorders>
                  <w:top w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
                  <w:left w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
                  <w:bottom w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
                  <w:right w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
                  <w:insideH w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
                  <w:insideV w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
                </w:tblBorders>
                <w:tblCellMar>
                  <w:top w:w="60" w:type="dxa"/>
                  <w:left w:w="100" w:type="dxa"/>
                  <w:bottom w:w="60" w:type="dxa"/>
                  <w:right w:w="100" w:type="dxa"/>
                </w:tblCellMar>
              </w:tblPr>
              $sb
            </w:tbl>
            ${emptyParagraphXml(100)}
        """.trimIndent()
    }

    private fun officialHeading1Xml(
        text: String,
        centered: Boolean,
        pageBreakBefore: Boolean,
        sizeHalfPt: Int = 24
    ): String {
        val jc = if (centered) "center" else "left"
        val pageBreak = if (pageBreakBefore) "<w:pageBreakBefore/>" else ""
        val underlineTag = if (
            text.equals("SURAT TUGAS", true) ||
            text.startsWith("SURAT KETERANGAN", true) ||
            text.equals("SURAT DISPENSASI", true) ||
            text.equals("SURAT KUASA", true) ||
            text.equals("BERITA ACARA", true) ||
            text.equals("MEMUTUSKAN", true) ||
            text.equals("MENUGASKAN", true)
        ) """<w:u w:val="single"/>""" else ""
        return """
        <w:p>
          <w:pPr>
            $pageBreak
            <w:keepNext/>
            <w:jc w:val="$jc"/>
            <w:spacing w:before="${if (pageBreakBefore) 40 else if (centered) 40 else 140}" w:after="40"/>
          </w:pPr>
          <w:r>
            <w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:b/>$underlineTag<w:sz w:val="$sizeHalfPt"/><w:color w:val="000000"/></w:rPr>
            <w:t>${xmlEscape(text)}</w:t>
          </w:r>
        </w:p>
        """.trimIndent()
    }

    private fun officialHeading3Xml(text: String): String =
        """
        <w:p>
          <w:pPr><w:keepNext/><w:spacing w:before="100" w:after="40"/></w:pPr>
          <w:r>
            <w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:b/><w:sz w:val="22"/><w:color w:val="000000"/></w:rPr>
            <w:t>${xmlEscape(text)}</w:t>
          </w:r>
        </w:p>
        """.trimIndent()

    private fun officialBodyParagraphXml(text: String): String =
        """
        <w:p>
          <w:pPr>
            <w:jc w:val="both"/>
            <w:spacing w:after="60" w:line="276" w:lineRule="auto"/>
          </w:pPr>
          ${inlineRunsSerifXml(text, sizeHalfPt = 22)}
        </w:p>
        """.trimIndent()

    private fun officialBulletParagraphXml(text: String): String =
        """
        <w:p>
          <w:pPr>
            <w:ind w:left="420" w:hanging="200"/>
            <w:spacing w:after="40" w:line="264" w:lineRule="auto"/>
          </w:pPr>
          <w:r>
            <w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:sz w:val="22"/><w:color w:val="000000"/></w:rPr>
            <w:t xml:space="preserve">-  </w:t>
          </w:r>
          ${inlineRunsSerifXml(text, sizeHalfPt = 22)}
        </w:p>
        """.trimIndent()

    private fun officialNumberedParagraphXml(prefix: String, text: String): String =
        """
        <w:p>
          <w:pPr>
            <w:jc w:val="both"/>
            <w:ind w:left="460" w:hanging="280"/>
            <w:spacing w:after="40" w:line="264" w:lineRule="auto"/>
          </w:pPr>
          <w:r>
            <w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:sz w:val="22"/><w:color w:val="000000"/></w:rPr>
            <w:t xml:space="preserve">${xmlEscape(prefix)} </w:t>
          </w:r>
          ${inlineRunsSerifXml(text, sizeHalfPt = 22)}
        </w:p>
        """.trimIndent()

    private fun officialRightAlignedLineXml(
        text: String,
        bold: Boolean = false,
        underline: Boolean = false,
        afterTwips: Int = 30
    ): String {
        val b = if (bold) "<w:b/>" else ""
        val u = if (underline) """<w:u w:val="single"/>""" else ""
        return """
        <w:p>
          <w:pPr>
            <w:ind w:left="5200"/>
            <w:spacing w:after="$afterTwips"/>
          </w:pPr>
          <w:r>
            <w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/>$b$u<w:sz w:val="22"/><w:color w:val="000000"/></w:rPr>
            <w:t>${xmlEscape(text)}</w:t>
          </w:r>
        </w:p>
        """.trimIndent()
    }

    private fun inlineRunsSerifXml(text: String, sizeHalfPt: Int): String {
        val sb = StringBuilder()
        var idx = 0
        while (idx < text.length) {
            val start = text.indexOf("**", idx)
            if (start == -1) {
                sb.append(serifRunXml(text.substring(idx), bold = false, sizeHalfPt = sizeHalfPt))
                break
            }
            if (start > idx) {
                sb.append(serifRunXml(text.substring(idx, start), bold = false, sizeHalfPt = sizeHalfPt))
            }
            val end = text.indexOf("**", start + 2)
            if (end == -1) {
                sb.append(serifRunXml(text.substring(start + 2), bold = false, sizeHalfPt = sizeHalfPt))
                break
            }
            sb.append(serifRunXml(text.substring(start + 2, end), bold = true, sizeHalfPt = sizeHalfPt))
            idx = end + 2
        }
        return sb.toString()
    }

    private fun serifRunXml(text: String, bold: Boolean, sizeHalfPt: Int): String {
        if (text.isEmpty()) return ""
        val boldTag = if (bold) "<w:b/>" else ""
        return """<w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/>$boldTag<w:sz w:val="$sizeHalfPt"/><w:color w:val="000000"/></w:rPr><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r>"""
    }

    private fun buildBorderlessMetadataTableXml(rows: List<Pair<String, String>>): String {
        val sb = StringBuilder()
        for ((key, value) in rows) {
            sb.append(
                """
                <w:tr>
                  <w:tc><w:tcPr><w:tcW w:w="1500" w:type="dxa"/></w:tcPr>
                    <w:p><w:pPr><w:spacing w:after="20"/></w:pPr>${serifRunXml(key, bold = false, sizeHalfPt = 22)}</w:p>
                  </w:tc>
                  <w:tc><w:tcPr><w:tcW w:w="300" w:type="dxa"/></w:tcPr>
                    <w:p><w:pPr><w:spacing w:after="20"/></w:pPr>${serifRunXml(":", bold = false, sizeHalfPt = 22)}</w:p>
                  </w:tc>
                  <w:tc><w:tcPr><w:tcW w:w="7554" w:type="dxa"/></w:tcPr>
                    <w:p><w:pPr><w:spacing w:after="20"/></w:pPr>${serifRunXml(value, bold = key.equals("Hal", true) || key.equals("Perihal", true), sizeHalfPt = 22)}</w:p>
                  </w:tc>
                </w:tr>
                """.trimIndent()
            )
        }
        return """
        <w:tbl>
          <w:tblPr>
            <w:tblW w:w="9354" w:type="dxa"/>
            <w:tblBorders>
              <w:top w:val="none"/><w:left w:val="none"/><w:bottom w:val="none"/>
              <w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>
            </w:tblBorders>
          </w:tblPr>
          $sb
        </w:tbl>
        """.trimIndent()
    }

    private fun buildOfficialMarkdownTableXml(headers: List<String>, rows: List<List<String>>): String {
        val colCount = headers.size.coerceAtLeast(1)
        val colWidth = 9354 / colCount
        val sb = StringBuilder()

        sb.append("<w:tr><w:trPr><w:tblHeader/><w:cantSplit/></w:trPr>")
        for (h in headers) {
            sb.append(
                """
                <w:tc>
                  <w:tcPr>
                    <w:tcW w:w="$colWidth" w:type="dxa"/>
                    <w:shd w:val="clear" w:color="auto" w:fill="F1F5F9"/>
                  </w:tcPr>
                  <w:p>
                    <w:pPr><w:jc w:val="center"/><w:spacing w:before="40" w:after="40"/></w:pPr>
                    ${serifRunXml(h.replace("**", ""), bold = true, sizeHalfPt = 20)}
                  </w:p>
                </w:tc>
                """.trimIndent()
            )
        }
        sb.append("</w:tr>")

        for (row in rows) {
            sb.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>")
            for (c in 0 until colCount) {
                val cellText = row.getOrElse(c) { "" }
                sb.append(
                    """
                    <w:tc>
                      <w:tcPr><w:tcW w:w="$colWidth" w:type="dxa"/></w:tcPr>
                      <w:p>
                        <w:pPr><w:spacing w:before="40" w:after="40" w:line="240" w:lineRule="auto"/></w:pPr>
                        ${inlineRunsSerifXml(cellText, sizeHalfPt = 20)}
                      </w:p>
                    </w:tc>
                    """.trimIndent()
                )
            }
            sb.append("</w:tr>")
        }

        return """
        <w:tbl>
          <w:tblPr>
            <w:tblW w:w="9354" w:type="dxa"/>
            <w:tblBorders>
              <w:top w:val="single" w:sz="6" w:space="0" w:color="111827"/>
              <w:left w:val="single" w:sz="6" w:space="0" w:color="111827"/>
              <w:bottom w:val="single" w:sz="6" w:space="0" w:color="111827"/>
              <w:right w:val="single" w:sz="6" w:space="0" w:color="111827"/>
              <w:insideH w:val="single" w:sz="4" w:space="0" w:color="334155"/>
              <w:insideV w:val="single" w:sz="4" w:space="0" w:color="334155"/>
            </w:tblBorders>
            <w:tblCellMar>
              <w:top w:w="60" w:type="dxa"/>
              <w:left w:w="90" w:type="dxa"/>
              <w:bottom w:w="60" w:type="dxa"/>
              <w:right w:w="90" w:type="dxa"/>
            </w:tblCellMar>
          </w:tblPr>
          $sb
        </w:tbl>
        ${emptyParagraphXml(100)}
        """.trimIndent()
    }

    private fun buildSinglePrincipalSignatureXml(
        kota: String,
        tanggal: String,
        namaSekolah: String,
        namaKepsek: String,
        nipKepsek: String,
        isSk: Boolean
    ): String {
        val lines = OfficialDocumentFormat.buildOfficialSignatureBlockLines(
            kota = kota,
            tanggal = tanggal,
            namaSekolah = namaSekolah,
            namaKepsek = namaKepsek,
            nipKepsek = nipKepsek,
            isSk = isSk
        )
        return lines.joinToString("\n") { ln ->
            when {
                ln.isEmpty() -> emptyParagraphXml(680)
                ln == namaKepsek -> officialRightAlignedLineXml(ln, bold = true, underline = true, afterTwips = 20)
                ln.startsWith("Kepala ", true) -> officialRightAlignedLineXml(ln, afterTwips = 120)
                else -> officialRightAlignedLineXml(ln, afterTwips = 20)
            }
        }
    }

    private fun buildSignatureTableXml(
        kota: String,
        tanggal: String,
        peranGuru: String,
        namaGuru: String,
        nipGuru: String,
        namaKepsek: String,
        nipKepsek: String
    ): String {
        fun sigLine(text: String, bold: Boolean = false, underline: Boolean = false, after: Int = 40): String {
            val b = if (bold) "<w:b/>" else ""
            val u = if (underline) """<w:u w:val="single"/>""" else ""
            return """
                <w:p>
                  <w:pPr><w:jc w:val="center"/><w:spacing w:after="$after"/></w:pPr>
                  <w:r><w:rPr>$b$u<w:sz w:val="20"/><w:color w:val="1E243B"/></w:rPr><w:t>${xmlEscape(text)}</w:t></w:r>
                </w:p>
            """.trimIndent()
        }

        return """
            <w:tbl>
              <w:tblPr>
                <w:tblW w:w="9354" w:type="dxa"/>
                <w:tblBorders>
                  <w:top w:val="none"/><w:left w:val="none"/><w:bottom w:val="none"/>
                  <w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>
                </w:tblBorders>
              </w:tblPr>
              <w:tr>
                <w:trPr><w:cantSplit/></w:trPr>
                <w:tc>
                  <w:tcPr><w:tcW w:w="4677" w:type="dxa"/></w:tcPr>
                  ${sigLine("Mengetahui,")}
                  ${sigLine("Kepala Sekolah", after = 900)}
                  ${sigLine(namaKepsek, bold = true, underline = true, after = 20)}
                  ${sigLine("NIP. $nipKepsek", after = 40)}
                </w:tc>
                <w:tc>
                  <w:tcPr><w:tcW w:w="4677" w:type="dxa"/></w:tcPr>
                  ${sigLine("$kota, $tanggal")}
                  ${sigLine(peranGuru, after = 900)}
                  ${sigLine(namaGuru, bold = true, underline = true, after = 20)}
                  ${sigLine("NIP. $nipGuru", after = 40)}
                </w:tc>
              </w:tr>
            </w:tbl>
        """.trimIndent()
    }

    private fun contentTypesXml(hasLogo: Boolean): String {
        val pngDefault = if (hasLogo) "\n          <Default Extension=\"png\" ContentType=\"image/png\"/>" else ""
        return (
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
                "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">\n" +
                "  <Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>\n" +
                "  <Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                pngDefault + "\n" +
                "  <Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>\n" +
                "  <Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>\n" +
                "</Types>"
            )
    }

    private fun rootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
        </Relationships>
    """.trimIndent()

    private fun documentRelsXml(hasKiri: Boolean, hasKanan: Boolean): String {
        val kiriRel = if (hasKiri) {
            "\n  <Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"media/kop_logo_kiri.png\"/>"
        } else ""
        val kananRel = if (hasKanan) {
            "\n  <Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"media/kop_logo_kanan.png\"/>"
        } else ""
        return (
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
                "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">\n" +
                "  <Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>" +
                kiriRel + kananRel + "\n" +
                "</Relationships>"
            )
    }

    private fun stylesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
          <w:docDefaults>
            <w:rPrDefault>
              <w:rPr>
                <w:rFonts w:ascii="Calibri" w:hAnsi="Calibri" w:cs="Calibri"/>
                <w:sz w:val="21"/>
                <w:color w:val="1E243B"/>
              </w:rPr>
            </w:rPrDefault>
          </w:docDefaults>
        </w:styles>
    """.trimIndent()
}
