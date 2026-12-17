package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

data class ImportedStudentRow(
    val fullName: String,
    val nisn: String,
    val gender: String, // "L" or "P"
    val parentPhone: String,
    val notes: String
)

data class StudentImportPreview(
    val sourceFileName: String,
    val rows: List<ImportedStudentRow>,
    val skippedCount: Int,
    val detectedFormat: String
)

/**
 * Native zero-dependency bulk student importer supporting both CSV (.csv) and
 * Microsoft Excel (.xlsx) files selected through Android Storage Access Framework (SAF).
 */
object StudentSpreadsheetImporter {

    private const val MAX_FILE_BYTES = 5 * 1024 * 1024 // 5 MB safety limit
    private const val MAX_ROWS = 1_000

    fun parseFromUri(context: Context, uri: Uri): Result<StudentImportPreview> {
        return runCatching {
            val fileName = resolveFileName(context, uri)
            val bytes = readBoundedBytes(context, uri)
                ?: throw IllegalArgumentException("File tidak dapat dibaca. Coba pilih ulang file Excel atau CSV.")

            val isZipXlsx = bytes.size >= 4 &&
                bytes[0] == 0x50.toByte() &&
                bytes[1] == 0x4B.toByte()

            val rawGrid: List<List<String>>
            val formatLabel: String
            if (isZipXlsx || fileName.endsWith(".xlsx", ignoreCase = true)) {
                rawGrid = parseXlsxFirstSheet(bytes)
                formatLabel = "Excel (.xlsx)"
            } else {
                rawGrid = parseCsv(bytes)
                formatLabel = "CSV (.csv)"
            }

            if (rawGrid.isEmpty()) {
                throw IllegalArgumentException("File kosong atau tidak berisi tabel siswa.")
            }

            mapRowsToStudents(fileName = fileName, formatLabel = formatLabel, grid = rawGrid)
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(0)
                    } else null
                }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "daftar_siswa"
    }

    private fun readBoundedBytes(context: Context, uri: Uri): ByteArray? {
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
                val n = stream.read(buf)
                if (n <= 0) break
                total += n
                if (total > MAX_FILE_BYTES) {
                    throw IllegalArgumentException("Ukuran file terlalu besar (maksimal 5 MB).")
                }
                out.write(buf, 0, n)
            }
            out.toByteArray()
        }
    }

    private fun parseCsv(bytes: ByteArray): List<List<String>> {
        val text = bytes.toString(StandardCharsets.UTF_8).removePrefix("\uFEFF")
        val lines = text.replace("\r\n", "\n").replace("\r", "\n")
            .split("\n")
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        // Detect delimiter (; is common on Indonesian regional Excel exports, , is standard CSV, \t is TSV)
        val sampleLine = lines.first()
        val delimiter = when {
            sampleLine.count { it == ';' } >= sampleLine.count { it == ',' } && sampleLine.contains(';') -> ';'
            sampleLine.count { it == '\t' } > sampleLine.count { it == ',' } -> '\t'
            else -> ','
        }

        val rows = mutableListOf<List<String>>()
        for (line in lines) {
            if (rows.size >= MAX_ROWS + 10) break
            rows.add(splitCsvLine(line, delimiter))
        }
        return rows
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    private fun parseXlsxFirstSheet(bytes: ByteArray): List<List<String>> {
        var sharedStringsBytes: ByteArray? = null
        var firstSheetBytes: ByteArray? = null
        var fallbackSheetBytes: ByteArray? = null

        ZipInputStream(BufferedInputStream(ByteArrayInputStream(bytes))).use { zip ->
            var entry = zip.nextEntry
            var entriesCount = 0
            while (entry != null && entriesCount < 200) {
                entriesCount++
                val name = entry.name.lowercase()
                when {
                    name == "xl/sharedstrings.xml" -> {
                        sharedStringsBytes = readZipEntryBounded(zip)
                    }
                    name == "xl/worksheets/sheet1.xml" -> {
                        firstSheetBytes = readZipEntryBounded(zip)
                    }
                    fallbackSheetBytes == null &&
                        name.startsWith("xl/worksheets/sheet") &&
                        name.endsWith(".xml") -> {
                        fallbackSheetBytes = readZipEntryBounded(zip)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val sheetBytes = firstSheetBytes ?: fallbackSheetBytes
            ?: throw IllegalArgumentException("Format file Excel (.xlsx) tidak berisi lembar kerja.")

        val sharedStrings = sharedStringsBytes?.let { parseSharedStrings(it) } ?: emptyList()
        return parseWorksheetXml(sheetBytes, sharedStrings)
    }

    private fun readZipEntryBounded(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            if (total > MAX_FILE_BYTES * 2) {
                throw IllegalArgumentException("Isi file Excel melebihi batas aman.")
            }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val strings = mutableListOf<String>()
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(BufferedReader(InputStreamReader(ByteArrayInputStream(xmlBytes), StandardCharsets.UTF_8)))
        }
        var inSi = false
        var inT = false
        val current = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> {
                        inSi = true
                        current.clear()
                    }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inSi && inT) {
                    current.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> {
                        strings.add(current.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return strings
    }

    private fun parseWorksheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(BufferedReader(InputStreamReader(ByteArrayInputStream(xmlBytes), StandardCharsets.UTF_8)))
        }

        var currentRow = mutableListOf<String>()
        var cellType = ""
        var cellColIndex = -1
        var inValue = false
        var inInlineText = false
        val cellText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && rows.size < MAX_ROWS + 15) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> {
                        cellType = parser.getAttributeValue(null, "t").orEmpty()
                        val ref = parser.getAttributeValue(null, "r").orEmpty()
                        cellColIndex = columnIndexFromCellRef(ref)
                        cellText.clear()
                    }
                    "v" -> inValue = true
                    "t" -> inInlineText = true
                }
                XmlPullParser.TEXT -> if (inValue || inInlineText) {
                    cellText.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inValue = false
                    "t" -> inInlineText = false
                    "c" -> {
                        val rawVal = cellText.toString().trim()
                        val resolved = when (cellType) {
                            "s" -> {
                                val idx = rawVal.toIntOrNull()
                                if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                            }
                            else -> cleanNumericString(rawVal)
                        }
                        if (cellColIndex >= 0 && cellColIndex < 50) {
                            while (currentRow.size <= cellColIndex) {
                                currentRow.add("")
                            }
                            currentRow[cellColIndex] = resolved.trim()
                        } else {
                            currentRow.add(resolved.trim())
                        }
                    }
                    "row" -> {
                        if (currentRow.any { it.isNotBlank() }) {
                            rows.add(currentRow.toList())
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun columnIndexFromCellRef(ref: String): Int {
        if (ref.isBlank()) return -1
        var col = 0
        var hasLetters = false
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
                hasLetters = true
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
                hasLetters = true
            } else {
                break
            }
        }
        return if (hasLetters) col - 1 else -1
    }

    private fun cleanNumericString(raw: String): String {
        // Avoid trailing ".0" on Excel numeric NISN/phone cells
        return if (raw.endsWith(".0") && raw.dropLast(2).all { it.isDigit() }) {
            raw.dropLast(2)
        } else {
            raw
        }
    }

    private fun mapRowsToStudents(
        fileName: String,
        formatLabel: String,
        grid: List<List<String>>
    ): StudentImportPreview {
        var headerRowIndex = -1
        var nameCol = -1
        var nisnCol = -1
        var genderCol = -1
        var phoneCol = -1
        var notesCol = -1

        // Scan first 8 rows to find a header row (supports Dapodik / school title rows above the table)
        val scanLimit = minOf(grid.size, 8)
        for (r in 0 until scanLimit) {
            val row = grid[r].map { it.trim().lowercase() }
            val candidateName = row.indexOfFirst { col ->
                col.contains("nama") || col == "siswa" || col == "peserta didik" || col == "name"
            }
            if (candidateName >= 0) {
                headerRowIndex = r
                nameCol = candidateName
                nisnCol = row.indexOfFirst { it.contains("nisn") || it == "nis" || it.contains("nomor induk") }
                genderCol = row.indexOfFirst {
                    it == "l/p" || it == "jk" || it.contains("kelamin") || it.contains("gender")
                }
                phoneCol = row.indexOfFirst {
                    it.contains("hp") || it.contains("telp") || it.contains("wa") || it.contains("ortu") || it.contains("wali")
                }
                notesCol = row.indexOfFirst { it.contains("catatan") || it.contains("ket") || it.contains("note") }
                break
            }
        }

        // If no header row was found, assume standard column order: Nama, NISN, L/P, HP Ortu, Catatan
        val dataStartIndex = if (headerRowIndex >= 0) headerRowIndex + 1 else 0
        if (nameCol < 0) {
            // If first column looks like row numbers (1, 2, 3), shift name to col 1
            val firstCellIsNumber = grid.getOrNull(0)?.getOrNull(0)?.trim()?.toIntOrNull() != null
            nameCol = if (firstCellIsNumber && (grid.getOrNull(0)?.size ?: 0) >= 2) 1 else 0
            nisnCol = nameCol + 1
            genderCol = nameCol + 2
            phoneCol = nameCol + 3
            notesCol = nameCol + 4
        }

        val parsed = mutableListOf<ImportedStudentRow>()
        var skipped = 0

        for (i in dataStartIndex until grid.size) {
            if (parsed.size >= MAX_ROWS) {
                skipped += (grid.size - i)
                break
            }
            val row = grid[i]
            val rawName = sanitizeCell(row.getOrNull(nameCol).orEmpty())
            if (rawName.length < 2 || rawName.equals("nama lengkap", ignoreCase = true) || rawName.equals("nama", ignoreCase = true)) {
                skipped++
                continue
            }
            val rawNisn = sanitizeCell(if (nisnCol >= 0) row.getOrNull(nisnCol).orEmpty() else "").ifBlank { "-" }
            val rawGender = sanitizeCell(if (genderCol >= 0) row.getOrNull(genderCol).orEmpty() else "")
            val normalizedGender = normalizeGender(rawGender)
            val rawPhone = sanitizeCell(if (phoneCol >= 0) row.getOrNull(phoneCol).orEmpty() else "")
            val rawNotes = sanitizeCell(if (notesCol >= 0) row.getOrNull(notesCol).orEmpty() else "")

            parsed.add(
                ImportedStudentRow(
                    fullName = rawName.take(120),
                    nisn = rawNisn.take(32),
                    gender = normalizedGender,
                    parentPhone = rawPhone.take(28),
                    notes = rawNotes.take(200)
                )
            )
        }

        if (parsed.isEmpty()) {
            throw IllegalArgumentException(
                "Tidak ada baris siswa yang valid ditemukan. Pastikan terdapat kolom 'Nama Lengkap' pada file Excel/CSV."
            )
        }

        return StudentImportPreview(
            sourceFileName = fileName,
            rows = parsed,
            skippedCount = skipped,
            detectedFormat = formatLabel
        )
    }

    private fun normalizeGender(raw: String): String {
        val clean = raw.trim().uppercase()
        return when {
            clean.startsWith("P") || clean.startsWith("W") || clean == "FEMALE" || clean == "PEREMPUAN" -> "P"
            else -> "L"
        }
    }

    private fun sanitizeCell(raw: String): String {
        return raw.trim()
            .replace("\u0000", "")
            .trimStart('=', '@')
    }
}
