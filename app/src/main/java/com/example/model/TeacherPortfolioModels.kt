package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

/**
 * Reusable structured entry for multi-item CV sections:
 * - Riwayat Kerja (title = Jabatan/Posisi, subtitle = Instansi/Sekolah, period = Tahun, description = Uraian)
 * - Pengalaman Organisasi (title = Nama Organisasi, subtitle = Jabatan/Peran, period = Tahun, description = Kegiatan)
 * - Karya & Inovasi (title = Judul Karya/Inovasi, subtitle = Jenis/Media, period = Tahun, description = Deskripsi/Link)
 * - Penghargaan & Prestasi (title = Nama Penghargaan/Prestasi, subtitle = Penyelenggara/Tingkat, period = Tahun, description = Keterangan)
 */
data class PortfolioEntryItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val subtitle: String = "",
    val period: String = "",
    val description: String = "",
    val isPublished: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("subtitle", subtitle)
        put("period", period)
        put("description", description)
        put("isPublished", isPublished)
    }

    companion object {
        fun fromJson(obj: JSONObject?): PortfolioEntryItem? {
            if (obj == null) return null
            val t = obj.optString("title", "").trim()
            if (t.isBlank()) return null
            return PortfolioEntryItem(
                id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() },
                title = t,
                subtitle = obj.optString("subtitle", "").trim(),
                period = obj.optString("period", "").trim(),
                description = obj.optString("description", "").trim(),
                isPublished = obj.optBoolean("isPublished", true)
            )
        }
    }
}

/**
 * Teacher Digital Portfolio & CV configuration synchronized between Android and Web
 * via Supabase `dsaku_app_settings` (keys: `portfolio_user_<userId>` and `portfolio_slug_<slug>`).
 *
 * Covers all 10 structured educator portfolio sections:
 * 1. Foto Profil (`photoDataUrl`)
 * 2. Nama (`fullName`)
 * 3. Nama Instansi Kerja (`schoolName`)
 * 4. Mata Pelajaran (`subjectsTaught`)
 * 5. Jenjang Pendidikan SD/SMP (`jenjangCode`)
 * 6. Riwayat Kerja (`workHistory`)
 * 7. Pengalaman Organisasi (`organizations`)
 * 8. Karya & Inovasi (`worksAndInnovations`)
 * 9. Administrasi Pembelajaran (`shareAllDocuments` / `selectedDocumentIds` from Arsip)
 * 10. Penghargaan & Prestasi (`awardsAndAchievements`)
 */
data class TeacherPortfolioConfig(
    val userId: String = "",
    val slug: String = "",
    val isPublished: Boolean = false,
    val photoDataUrl: String = "",
    val fullName: String = "",
    val nip: String = "-",
    val schoolName: String = "",
    val jenjangCode: String = "SD",
    val kota: String = "",
    val academicYear: String = "2026/2027",
    val subjectsTaught: List<String> = emptyList(),
    val headline: String = "",
    val bio: String = "",
    val workHistory: List<PortfolioEntryItem> = emptyList(),
    val organizations: List<PortfolioEntryItem> = emptyList(),
    val worksAndInnovations: List<PortfolioEntryItem> = emptyList(),
    val awardsAndAchievements: List<PortfolioEntryItem> = emptyList(),
    val contactEmail: String = "",
    val contactWhatsapp: String = "",
    val shareAllDocuments: Boolean = true,
    val selectedDocumentIds: List<String> = emptyList(),
    val showTeachingStats: Boolean = true,
    val showScheduleSummary: Boolean = true,
    val accessPinHash: String = "",
    val customShortUrl: String = "",
    val webBaseUrlOverride: String = "",
    val classroomsCount: Int = 0,
    val journalsCount: Int = 0,
    val schedulesCount: Int = 0,
    val documentsCount: Int = 0,
    val scheduleSummary: List<String> = emptyList(),
    val authorNameForDocs: String = "",
    val updatedAtMs: Long = 0L
) {
    val hasAccessPin: Boolean get() = accessPinHash.isNotBlank()

    fun resolvedFullUrl(defaultBaseUrl: String): String {
        val rawOverride = webBaseUrlOverride.trim()
        val base = if (rawOverride.isNotBlank() && !PortfolioSlugHelper.isLegacyGithubPagesUrl(rawOverride)) {
            PortfolioSlugHelper.normalizeWebBaseUrl(rawOverride)
        } else {
            PortfolioSlugHelper.normalizeWebBaseUrl(defaultBaseUrl)
        }
        val cleanSlug = PortfolioSlugHelper.sanitizeSlug(slug)
        if (base.isBlank() || cleanSlug.isBlank()) return ""
        return "$base/$cleanSlug"
    }

    fun bestShareableUrl(defaultBaseUrl: String): String {
        return resolvedFullUrl(defaultBaseUrl)
    }

    fun toJsonString(): String {
        val root = JSONObject()
        root.put("userId", userId)
        root.put("slug", slug)
        root.put("isPublished", isPublished)
        root.put("photoDataUrl", photoDataUrl)
        root.put("fullName", fullName)
        root.put("nip", nip)
        root.put("schoolName", schoolName)
        root.put("jenjangCode", jenjangCode)
        root.put("kota", kota)
        root.put("academicYear", academicYear)
        root.put("subjectsTaught", JSONArray(subjectsTaught))
        root.put("headline", headline)
        root.put("bio", bio)
        root.put("workHistory", JSONArray().apply { workHistory.forEach { put(it.toJson()) } })
        root.put("organizations", JSONArray().apply { organizations.forEach { put(it.toJson()) } })
        root.put("worksAndInnovations", JSONArray().apply { worksAndInnovations.forEach { put(it.toJson()) } })
        root.put("awardsAndAchievements", JSONArray().apply { awardsAndAchievements.forEach { put(it.toJson()) } })
        root.put("contactEmail", contactEmail)
        root.put("contactWhatsapp", contactWhatsapp)
        root.put("shareAllDocuments", shareAllDocuments)
        root.put("selectedDocumentIds", JSONArray(selectedDocumentIds))
        root.put("showTeachingStats", showTeachingStats)
        root.put("showScheduleSummary", showScheduleSummary)
        root.put("accessPinHash", accessPinHash)
        root.put("customShortUrl", customShortUrl)
        root.put("webBaseUrlOverride", webBaseUrlOverride)
        root.put(
            "stats",
            JSONObject().apply {
                put("classroomsCount", classroomsCount)
                put("journalsCount", journalsCount)
                put("schedulesCount", schedulesCount)
                put("documentsCount", documentsCount)
            }
        )
        root.put("scheduleSummary", JSONArray(scheduleSummary))
        root.put("authorNameForDocs", authorNameForDocs)
        root.put("updatedAtMs", updatedAtMs)
        return root.toString()
    }

    companion object {
        fun fromJsonString(json: String): TeacherPortfolioConfig? {
            return runCatching {
                val root = JSONObject(json)
                val stats = root.optJSONObject("stats")

                // Backward-compatible migration if older plain-text fields exist
                val parsedWork = readEntryList(root.optJSONArray("workHistory")).ifEmpty {
                    linesToEntries(root.optString("experience", ""))
                }
                val parsedAwards = readEntryList(root.optJSONArray("awardsAndAchievements")).ifEmpty {
                    linesToEntries(root.optString("achievements", ""))
                }

                TeacherPortfolioConfig(
                    userId = root.optString("userId", ""),
                    slug = root.optString("slug", ""),
                    isPublished = root.optBoolean("isPublished", false),
                    photoDataUrl = root.optString("photoDataUrl", ""),
                    fullName = root.optString("fullName", ""),
                    nip = root.optString("nip", "-"),
                    schoolName = root.optString("schoolName", ""),
                    jenjangCode = root.optString("jenjangCode", "SD"),
                    kota = root.optString("kota", ""),
                    academicYear = root.optString("academicYear", "2026/2027"),
                    subjectsTaught = readStringList(root.optJSONArray("subjectsTaught")),
                    headline = root.optString("headline", ""),
                    bio = root.optString("bio", ""),
                    workHistory = parsedWork,
                    organizations = readEntryList(root.optJSONArray("organizations")),
                    worksAndInnovations = readEntryList(root.optJSONArray("worksAndInnovations")),
                    awardsAndAchievements = parsedAwards,
                    contactEmail = root.optString("contactEmail", ""),
                    contactWhatsapp = root.optString("contactWhatsapp", ""),
                    shareAllDocuments = root.optBoolean("shareAllDocuments", true),
                    selectedDocumentIds = readStringList(root.optJSONArray("selectedDocumentIds")),
                    showTeachingStats = root.optBoolean("showTeachingStats", true),
                    showScheduleSummary = root.optBoolean("showScheduleSummary", true),
                    accessPinHash = root.optString("accessPinHash", ""),
                    customShortUrl = root.optString("customShortUrl", ""),
                    webBaseUrlOverride = root.optString("webBaseUrlOverride", ""),
                    classroomsCount = stats?.optInt("classroomsCount", 0) ?: 0,
                    journalsCount = stats?.optInt("journalsCount", 0) ?: 0,
                    schedulesCount = stats?.optInt("schedulesCount", 0) ?: 0,
                    documentsCount = stats?.optInt("documentsCount", 0) ?: 0,
                    scheduleSummary = readStringList(root.optJSONArray("scheduleSummary")),
                    authorNameForDocs = root.optString("authorNameForDocs", ""),
                    updatedAtMs = root.optLong("updatedAtMs", 0L)
                )
            }.getOrNull()
        }

        private fun readStringList(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i, "").trim()
                    if (v.isNotBlank()) add(v)
                }
            }
        }

        private fun readEntryList(arr: JSONArray?): List<PortfolioEntryItem> {
            if (arr == null) return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    PortfolioEntryItem.fromJson(arr.optJSONObject(i))?.let { add(it) }
                }
            }
        }

        private fun linesToEntries(raw: String): List<PortfolioEntryItem> {
            return raw.lines()
                .map { it.trim().removePrefix("-").removePrefix("•").trim() }
                .filter { it.isNotBlank() }
                .map { PortfolioEntryItem(title = it) }
        }
    }
}

object PortfolioSlugHelper {
    const val DEFAULT_WEB_BASE_URL = "https://dsakuguru.my.id"
    private val NON_ALNUM = Regex("[^a-z0-9]+")
    private val MULTI_DASH = Regex("-{2,}")

    fun suggestDefaultSlug(fullName: String, fallbackSeed: String = "guru"): String {
        val withoutTitles = fullName
            .substringBefore(",")
            .replace(Regex("(?i)\\b(ibu|bapak|pak|bu|drs|dr|prof|hj|h)\\.?\\s*"), "")
            .trim()
        val firstTokens = withoutTitles
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("-")
        val cleanedToken = firstTokens
            .lowercase(Locale.US)
            .replace(NON_ALNUM, "-")
            .replace(MULTI_DASH, "-")
            .trim('-')
            .ifBlank { fallbackSeed.lowercase(Locale.US).replace(NON_ALNUM, "").take(6).ifBlank { "guru" } }
        return sanitizeSlug("dsakuguru-$cleanedToken")
    }

    private val RESERVED_SLUGS: Set<String> = setOf(
        "index", "login", "masuk", "daftar", "register", "beranda", "home", "sebaran",
        "profil", "profile", "arsip", "jadwal", "jurnal", "kelas", "nilai", "presensi",
        "admin", "pesan", "messages", "exam", "examgo", "portofolio", "portfolio",
        "assets", "css", "js", "api", "config", "styles", "manifest", "favicon",
        "robots", "sitemap", "static", "public", "sw", "app"
    )

    fun isReservedSlug(raw: String): Boolean {
        val clean = sanitizeSlug(raw)
        return clean.isBlank() || clean in RESERVED_SLUGS
    }

    fun sanitizeSlug(raw: String): String {
        return raw
            .trim()
            .lowercase(Locale.US)
            .replace(NON_ALNUM, "-")
            .replace(MULTI_DASH, "-")
            .trim('-')
            .take(42)
    }

    fun toShortenerAlias(slug: String): String {
        return sanitizeSlug(slug)
            .replace('-', '_')
            .take(30)
            .trim('_')
    }

    fun isLegacyGithubPagesUrl(raw: String): Boolean {
        val lower = raw.trim().lowercase(Locale.US)
        return lower.contains("d-jejak.github.io/dsakuguru") ||
            lower.contains(".github.io/dsakuguru")
    }

    fun normalizeWebBaseUrl(raw: String): String {
        val clean = raw.trim().trimEnd('/')
        if (clean.isBlank() || isLegacyGithubPagesUrl(clean)) {
            return DEFAULT_WEB_BASE_URL
        }
        return if (clean.startsWith("http://") || clean.startsWith("https://")) {
            clean
        } else {
            DEFAULT_WEB_BASE_URL
        }
    }

    fun deriveWebBaseUrlFromGithubRepo(githubRepo: String, globalOverride: String = ""): String {
        return normalizeWebBaseUrl(globalOverride)
    }

    fun sha256Hex(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
