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

            ZipOutputStream(FileOutputStream(outFile)).use { zip ->
                writeEntry(zip, "[Content_Types].xml", contentTypesXml())
                writeEntry(zip, "_rels/.rels", rootRelsXml())
                writeEntry(zip, "word/_rels/document.xml.rels", documentRelsXml())
                writeEntry(zip, "word/styles.xml", stylesXml())
                writeEntry(zip, "word/document.xml", buildDocumentXml(document, profile))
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

    private fun buildDocumentXml(doc: PerangkatDocument, profile: TeacherProfile): String {
        val body = StringBuilder()
        val isSma = doc.kelas.contains("SMA", ignoreCase = true) ||
            doc.kelas.contains("SMK", ignoreCase = true) ||
            doc.fase.contains("E", ignoreCase = true) ||
            doc.fase.contains("F", ignoreCase = true)
        val isSmp = !isSma && (doc.kelas.contains("SMP", ignoreCase = true) || doc.fase.contains("D", ignoreCase = true))
        val jenjangHeader = when {
            isSma -> "SEKOLAH MENENGAH ATAS"
            isSmp -> "SEKOLAH MENENGAH PERTAMA"
            else -> "SEKOLAH DASAR"
        }
        val peranGuru = if (isSma || isSmp) "Guru Mata Pelajaran" else "Guru Kelas"
        val tanggal = SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID"))
            .format(Date(doc.createdAt))

        // 1. Official Kop Header
        body.append(
            """
            <w:p>
              <w:pPr>
                <w:jc w:val="center"/>
                <w:spacing w:after="40"/>
              </w:pPr>
              <w:r>
                <w:rPr><w:b/><w:sz w:val="28"/><w:color w:val="1E243B"/></w:rPr>
                <w:t>${xmlEscape(doc.namaSekolah.uppercase(Locale.ROOT))}</w:t>
              </w:r>
            </w:p>
            <w:p>
              <w:pPr>
                <w:jc w:val="center"/>
                <w:spacing w:after="40"/>
              </w:pPr>
              <w:r>
                <w:rPr><w:b/><w:sz w:val="22"/><w:color w:val="4C1D95"/></w:rPr>
                <w:t>${xmlEscape("PERANGKAT PEMBELAJARAN KURIKULUM MERDEKA ($jenjangHeader)")}</w:t>
              </w:r>
            </w:p>
            <w:p>
              <w:pPr>
                <w:jc w:val="center"/>
                <w:spacing w:after="180"/>
                <w:pBdr>
                  <w:bottom w:val="double" w:sz="12" w:space="6" w:color="1E243B"/>
                </w:pBdr>
              </w:pPr>
              <w:r>
                <w:rPr><w:sz w:val="20"/><w:color w:val="475569"/></w:rPr>
                <w:t>${xmlEscape("${doc.featureType.shortLabel.uppercase(Locale.ROOT)} • Tahun Ajaran ${profile.tahunAjaran} • ${profile.kota}")}</w:t>
              </w:r>
            </w:p>
            """.trimIndent()
        )

        // 2. Formal Bordered Identity Table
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

        // 3. Structured Markdown Content (Headings, Tables, Lists, Paragraphs)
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

        // 4. Formal 2-Column Signature Block (Kepala Sekolah & Guru)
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

        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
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

    private fun contentTypesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
          <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
        </Types>
    """.trimIndent()

    private fun rootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
        </Relationships>
    """.trimIndent()

    private fun documentRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
        </Relationships>
    """.trimIndent()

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
