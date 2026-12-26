package com.example.util

import com.example.model.FeatureType
import com.example.model.PerangkatDocument
import com.example.model.TeacherProfile
import java.util.Locale

/**
 * Shared Tata Naskah Dinas formatting utilities for official Kepala Sekolah
 * decrees (SK) and official correspondence (Surat Dinas, Surat Tugas,
 * Surat Keterangan, SKL, Dispensasi, Kuasa, Berita Acara).
 */
object OfficialDocumentFormat {

    private val centeredDecreePrefixes = listOf(
        "keputusan kepala",
        "surat keputusan",
        "surat tugas",
        "surat perintah tugas",
        "surat keterangan lulus",
        "surat keterangan",
        "surat dispensasi",
        "surat rekomendasi",
        "surat kuasa",
        "surat mandat",
        "surat edaran",
        "berita acara",
        "nomor :",
        "nomor:",
        "tentang",
        "memutuskan",
        "menugaskan",
        "memerintahkan"
    )

    private val lampiranRegex = Regex("^lampiran(\\s+[ivxlcdm0-9]+)?\\b", RegexOption.IGNORE_CASE)
    private val letterMetaRegex = Regex("^(nomor|sifat|lampiran|hal|perihal)\\s*:\\s*(.+)$", RegexOption.IGNORE_CASE)
    private val signatureLeadRegex = Regex("^(ditetapkan di|pada tanggal|yang bertanda tangan|pihak pertama|pihak kedua|saksi[-\\s])", RegexOption.IGNORE_CASE)
    private val nipLineRegex = Regex("^\\*?\\*?nip\\.?\\s*[:\\s]", RegexOption.IGNORE_CASE)

    fun isOfficialSk(featureType: FeatureType): Boolean =
        featureType == FeatureType.KS_SK_PEMBAGIAN_TUGAS

    fun isOfficialSk(document: PerangkatDocument): Boolean =
        isOfficialSk(document.featureType)

    fun isOfficialSurat(featureType: FeatureType): Boolean =
        featureType == FeatureType.KS_SURAT_DINAS

    fun isOfficialSurat(document: PerangkatDocument): Boolean =
        isOfficialSurat(document.featureType)

    fun isOfficialTataNaskah(featureType: FeatureType): Boolean =
        isOfficialSk(featureType) || isOfficialSurat(featureType)

    fun isOfficialTataNaskah(document: PerangkatDocument): Boolean =
        isOfficialTataNaskah(document.featureType)

    fun isCenteredDecreeHeading(text: String): Boolean {
        val clean = text.replace("**", "").trim()
        if (clean.isEmpty()) return false
        val lower = clean.lowercase(Locale.ROOT)
        if (lower.startsWith("lampiran") && clean.length <= 24) return false
        if (centeredDecreePrefixes.any { lower.startsWith(it) }) return true
        if (lower.startsWith("kepala ") && clean.length <= 80 && !clean.endsWith(",")) return true
        return false
    }

    fun isLampiranHeading(text: String): Boolean {
        val clean = text.replace("**", "").trim()
        return lampiranRegex.containsMatchIn(clean) && clean.length <= 60
    }

    fun isLetterMetadataLine(text: String): Boolean {
        val clean = text.replace("**", "").trim()
        return letterMetaRegex.matches(clean)
    }

    fun splitLetterMetadata(text: String): Pair<String, String>? {
        val clean = text.replace("**", "").trim()
        val match = letterMetaRegex.matchEntire(clean) ?: return null
        val key = match.groupValues[1].trim()
        val value = match.groupValues[2].trim()
        return key to value
    }

    fun isSignatureTriggerLine(text: String): Boolean {
        val clean = text.replace("**", "").trim()
        return clean.startsWith("ditetapkan di", ignoreCase = true) ||
            clean.startsWith("pada tanggal", ignoreCase = true) ||
            clean.contains("(Tanda Tangan", ignoreCase = true)
    }

    fun isRightAlignedClosingLine(text: String): Boolean {
        val clean = text.replace("**", "").trim()
        return clean.startsWith("Ditetapkan di", ignoreCase = true) ||
            clean.startsWith("Pada tanggal", ignoreCase = true) ||
            clean.contains("(Tanda Tangan", ignoreCase = true) ||
            nipLineRegex.containsMatchIn(clean)
    }

    fun isDualSignatureDocument(document: PerangkatDocument): Boolean {
        val hint = "${document.alokasiWaktu} ${document.judul}".lowercase(Locale.ROOT)
        return "kuasa" in hint || "mandat" in hint || "berita acara" in hint
    }

    /**
     * Checks whether the generated document body already contains a closing
     * signature section so exporters do not append a duplicate block.
     */
    fun hasEmbeddedSignature(konten: String): Boolean {
        val tailLines = konten.lines()
            .map { it.replace("**", "").trim() }
            .filter { it.isNotEmpty() }
            .takeLast(18)
        if (tailLines.isEmpty()) return false
        val hasNipOrStamp = tailLines.any {
            nipLineRegex.containsMatchIn(it) ||
                it.contains("(Tanda Tangan", ignoreCase = true) ||
                it.contains("Meterai", ignoreCase = true)
        }
        val hasRoleOrLead = tailLines.any {
            it.startsWith("Kepala ", ignoreCase = true) ||
                it.startsWith("Ditetapkan di", ignoreCase = true) ||
                signatureLeadRegex.containsMatchIn(it)
        }
        return hasNipOrStamp && hasRoleOrLead
    }

    fun resolvePrincipalNameAndNip(
        document: PerangkatDocument,
        profile: TeacherProfile
    ): Pair<String, String> {
        val isKepsekUser = profile.teacherRoleType.equals("KEPALA_SEKOLAH", ignoreCase = true)
        return if (isKepsekUser) {
            val name = document.namaGuru.ifBlank { profile.namaGuru }.ifBlank { "[Nama Kepala Sekolah]" }
            val nip = profile.nipGuru.ifBlank { profile.nipKepalaSekolah }.ifBlank { "[NIP Kepala Sekolah]" }
            name to nip
        } else {
            val name = profile.kepalaSekolah.ifBlank { document.namaGuru }.ifBlank { "[Nama Kepala Sekolah]" }
            val nip = profile.nipKepalaSekolah.ifBlank { profile.nipGuru }.ifBlank { "[NIP Kepala Sekolah]" }
            name to nip
        }
    }

    data class FormalKopDetails(
        val instansiLine: String,
        val subInstansiLine: String,
        val schoolName: String,
        val addressLine: String,
        val contactLine: String,
        val logoPath: String,
        val logoKananPath: String = ""
    ) {
        val combinedMetaLine: String
            get() = listOf(addressLine, contactLine)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .joinToString(" • ")
    }

    fun buildFormalKopDetails(
        fallbackSchoolName: String,
        profile: TeacherProfile
    ): FormalKopDetails {
        val schoolName = profile.resolvedKopSchoolName(fallbackSchoolName).ifBlank { "SATUAN PENDIDIKAN" }
        val schoolUpper = schoolName.uppercase(Locale.ROOT)
        val isPrivate = schoolUpper.contains("SWASTA") || schoolUpper.contains("YAYASAN")
        val kotaRaw = profile.kota.trim()
        val instansiLine = profile.kopBaris1.trim().ifBlank {
            when {
                isPrivate -> "YAYASAN / PENYELENGGARA PENDIDIKAN [NAMA YAYASAN]"
                kotaRaw.isBlank() -> "PEMERINTAH KABUPATEN/KOTA [NAMA DAERAH]"
                kotaRaw.startsWith("Kota ", ignoreCase = true) ||
                    kotaRaw.startsWith("Kab", ignoreCase = true) ->
                    "PEMERINTAH ${kotaRaw.uppercase(Locale.ROOT)}"
                else -> "PEMERINTAH KABUPATEN/KOTA ${kotaRaw.uppercase(Locale.ROOT)}"
            }
        }
        val subInstansiLine = profile.kopBaris2.trim().ifBlank {
            if (isPrivate) "SATUAN PENDIDIKAN SWASTA" else "DINAS PENDIDIKAN"
        }
        val npsnText = profile.npsn.trim()
        val kotaDisplay = kotaRaw.ifBlank { "[Kota/Kabupaten]" }
        val customAlamat = profile.kopAlamat.trim()
        val customKontak = profile.kopKontak.trim()
        val addressLine = when {
            customAlamat.isNotBlank() -> customAlamat
            customKontak.isNotBlank() -> if (npsnText.isNotBlank()) "NPSN: $npsnText • $kotaDisplay" else kotaDisplay
            else -> "Alamat: [Alamat Lengkap Sekolah] • NPSN: ${npsnText.ifBlank { "[NPSN]" }} • $kotaDisplay • Email: [email@sekolah.sch.id]"
        }
        val contactLine = when {
            customKontak.isNotBlank() -> {
                if (npsnText.isNotBlank() && !customKontak.contains("NPSN", ignoreCase = true) && !addressLine.contains("NPSN", ignoreCase = true)) {
                    "NPSN: $npsnText • $customKontak"
                } else {
                    customKontak
                }
            }
            customAlamat.isNotBlank() && npsnText.isNotBlank() -> "NPSN: $npsnText"
            else -> ""
        }
        return FormalKopDetails(
            instansiLine = instansiLine,
            subInstansiLine = subInstansiLine,
            schoolName = schoolName,
            addressLine = addressLine,
            contactLine = contactLine,
            logoPath = profile.kopLogoPath.trim(),
            logoKananPath = profile.kopLogoKananPath.trim()
        )
    }

    fun buildFormalKopLines(
        document: PerangkatDocument,
        profile: TeacherProfile
    ): Triple<String, String, String> {
        val d = buildFormalKopDetails(document.namaSekolah, profile)
        return Triple(d.instansiLine, d.subInstansiLine, d.combinedMetaLine)
    }

    /**
     * Checks if a block is a standalone horizontal date line like "Bandung, 26 Desember 2026"
     * or "[Kota], [Tanggal]" that immediately precedes a right-aligned signature block.
     */
    fun isDatePlaceSignatureLine(text: String): Boolean {
        val clean = text.replace("**", "").trim()
        if (clean.length > 60 || !clean.contains(",")) return false
        val lower = clean.lowercase(Locale.ROOT)
        return lower.contains("[tanggal") ||
            Regex(",\\s*\\d{1,2}\\s+[a-z]+\\s+\\d{4}$", RegexOption.IGNORE_CASE).containsMatchIn(clean)
    }

    fun buildOfficialSignatureBlockLines(
        kota: String,
        tanggal: String,
        namaSekolah: String,
        namaKepsek: String,
        nipKepsek: String,
        isSk: Boolean
    ): List<String> {
        val kotaClean = kota.trim().ifBlank { "[Kota]" }
        val sekolahClean = namaSekolah.trim().ifBlank { "Sekolah" }
        return if (isSk) {
            listOf(
                "Ditetapkan di : $kotaClean",
                "Pada tanggal  : $tanggal",
                "Kepala $sekolahClean,",
                "",
                namaKepsek,
                "NIP. $nipKepsek"
            )
        } else {
            listOf(
                "$kotaClean, $tanggal",
                "Kepala $sekolahClean,",
                "",
                namaKepsek,
                "NIP. $nipKepsek"
            )
        }
    }
}
