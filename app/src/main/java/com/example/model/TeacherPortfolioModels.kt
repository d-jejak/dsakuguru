package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

/**
 * Teacher Digital Portfolio & CV configuration synchronized between Android and Web
 * via Supabase `dsaku_app_settings` (keys: `portfolio_user_<userId>` and `portfolio_slug_<slug>`).
 *
 * PRIVACY GUARANTEE: Only teacher CV, chosen Perangkat Ajar IDs, and aggregate teaching counts
 * are stored here. Student personal data (names, grades, attendance details, parent contacts)
 * is NEVER included.
 */
data class TeacherPortfolioConfig(
    val userId: String = "",
    val slug: String = "",
    val isPublished: Boolean = false,
    val fullName: String = "",
    val nip: String = "-",
    val schoolName: String = "",
    val jenjangCode: String = "SD",
    val kota: String = "",
    val academicYear: String = "2026/2027",
    val subjectsTaught: List<String> = emptyList(),
    val headline: String = "",
    val bio: String = "",
    val education: String = "",
    val experience: String = "",
    val certifications: String = "",
    val achievements: String = "",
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
        val base = (webBaseUrlOverride.trim().ifBlank { defaultBaseUrl.trim() })
            .trimEnd('/')
        val cleanSlug = PortfolioSlugHelper.sanitizeSlug(slug)
        if (base.isBlank() || cleanSlug.isBlank()) return ""
        return "$base/#p/$cleanSlug"
    }

    fun bestShareableUrl(defaultBaseUrl: String): String {
        val shortClean = customShortUrl.trim()
        if (shortClean.startsWith("http://") || shortClean.startsWith("https://")) {
            return shortClean
        }
        return resolvedFullUrl(defaultBaseUrl)
    }

    fun toJsonString(): String {
        val root = JSONObject()
        root.put("userId", userId)
        root.put("slug", slug)
        root.put("isPublished", isPublished)
        root.put("fullName", fullName)
        root.put("nip", nip)
        root.put("schoolName", schoolName)
        root.put("jenjangCode", jenjangCode)
        root.put("kota", kota)
        root.put("academicYear", academicYear)
        root.put("subjectsTaught", JSONArray(subjectsTaught))
        root.put("headline", headline)
        root.put("bio", bio)
        root.put("education", education)
        root.put("experience", experience)
        root.put("certifications", certifications)
        root.put("achievements", achievements)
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
                TeacherPortfolioConfig(
                    userId = root.optString("userId", ""),
                    slug = root.optString("slug", ""),
                    isPublished = root.optBoolean("isPublished", false),
                    fullName = root.optString("fullName", ""),
                    nip = root.optString("nip", "-"),
                    schoolName = root.optString("schoolName", ""),
                    jenjangCode = root.optString("jenjangCode", "SD"),
                    kota = root.optString("kota", ""),
                    academicYear = root.optString("academicYear", "2026/2027"),
                    subjectsTaught = readStringList(root.optJSONArray("subjectsTaught")),
                    headline = root.optString("headline", ""),
                    bio = root.optString("bio", ""),
                    education = root.optString("education", ""),
                    experience = root.optString("experience", ""),
                    certifications = root.optString("certifications", ""),
                    achievements = root.optString("achievements", ""),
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
    }
}

object PortfolioSlugHelper {
    private val NON_ALNUM = Regex("[^a-z0-9]+")
    private val MULTI_DASH = Regex("-{2,}")

    /**
     * Generates a friendly default slug like `dsakuguru-budi` from a teacher's name.
     */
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

    /**
     * Sanitizes any user-entered custom slug to lowercase alphanumeric + hyphens, max 42 chars.
     */
    fun sanitizeSlug(raw: String): String {
        return raw
            .trim()
            .lowercase(Locale.US)
            .replace(NON_ALNUM, "-")
            .replace(MULTI_DASH, "-")
            .trim('-')
            .take(42)
    }

    /**
     * Builds an is.gd-compatible alias (letters, digits, underscores only; max 30 chars).
     */
    fun toShortenerAlias(slug: String): String {
        return sanitizeSlug(slug)
            .replace('-', '_')
            .take(30)
            .trim('_')
    }

    /**
     * Derives the default GitHub Pages Web URL from `owner/repo` configured in BuildConfig.
     */
    fun deriveWebBaseUrlFromGithubRepo(githubRepo: String, globalOverride: String = ""): String {
        val override = globalOverride.trim().trimEnd('/')
        if (override.startsWith("http://") || override.startsWith("https://")) {
            return override
        }
        val clean = githubRepo.trim().removePrefix("https://github.com/").removePrefix("http://github.com/").trim('/')
        val parts = clean.split("/").filter { it.isNotBlank() }
        if (parts.size >= 2) {
            val owner = parts[0].lowercase(Locale.US)
            val repo = parts[1]
            return if (repo.equals("$owner.github.io", ignoreCase = true)) {
                "https://$owner.github.io"
            } else {
                "https://$owner.github.io/$repo"
            }
        }
        return ""
    }

    /**
     * Computes SHA-256 hex digest for optional Principal/Supervisor Access PIN verification.
     */
    fun sha256Hex(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
