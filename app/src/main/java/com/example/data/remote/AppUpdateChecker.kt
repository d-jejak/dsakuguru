package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val publishedAt: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long?,
    val releasePageUrl: String
) {
    val primaryDownloadUrl: String
        get() = apkDownloadUrl?.takeIf { it.isNotBlank() } ?: releasePageUrl

    val formattedSizeMb: String?
        get() = apkSizeBytes?.takeIf { it > 0L }?.let { bytes ->
            String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
}

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object NotConfigured : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String,
        val checkedAtMillis: Long,
        val releaseNotes: String = "",
        val publishedAt: String = ""
    ) : AppUpdateState

    data class UpdateAvailable(val release: AppReleaseInfo) : AppUpdateState
    data class Error(val message: String) : AppUpdateState
}

object AppUpdateChecker {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private val slugRegex = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

    /**
     * Accepts "owner/repo", "https://github.com/owner/repo", "github.com/owner/repo.git", etc.
     * Returns strictly sanitized "owner/repo" or null if invalid.
     */
    fun normalizeGithubRepo(rawInput: String): String? {
        val cleaned = rawInput.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .removePrefix("github.com/")
            .trim('/')
            .removeSuffix(".git")

        val parts = cleaned.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val slug = "${parts[0]}/${parts[1]}"
        return slug.takeIf { slugRegex.matches(it) }
    }

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remoteNums = extractVersionNumbers(remoteVersion)
        val currentNums = extractVersionNumbers(currentVersion)
        if (remoteNums.isEmpty()) return false
        val maxLen = maxOf(remoteNums.size, currentNums.size)
        for (i in 0 until maxLen) {
            val r = remoteNums.getOrElse(i) { 0 }
            val c = currentNums.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun extractVersionNumbers(raw: String): List<Int> {
        val normalized = raw.trim().removePrefix("v").removePrefix("V")
        return Regex("\\d+").findAll(normalized)
            .mapNotNull { it.value.toIntOrNull() }
            .toList()
    }

    suspend fun checkLatestRelease(
        rawRepo: String,
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): AppUpdateState = withContext(Dispatchers.IO) {
        val repoSlug = normalizeGithubRepo(rawRepo)
            ?: return@withContext AppUpdateState.NotConfigured

        val request = Request.Builder()
            .url("https://api.github.com/repos/$repoSlug/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "DSakuGuru-Android/${currentVersionName}")
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    200 -> {
                        val body = response.body?.string().orEmpty()
                        if (body.isBlank()) {
                            return@withContext AppUpdateState.Error("Respons server GitHub kosong.")
                        }
                        val json = JSONObject(body)
                        val tagName = json.optString("tag_name").trim()
                        val cleanVersion = tagName.removePrefix("v").removePrefix("V").ifBlank { tagName }
                        val releaseTitle = json.optString("name").trim().ifBlank { "D'SAKU GURU $tagName" }
                        val releaseNotes = json.optString("body").trim()
                            .ifBlank { "Pembaruan fitur dan peningkatan stabilitas aplikasi D'SAKU GURU." }
                        val publishedAt = json.optString("published_at").take(10)
                        val releasePageUrl = json.optString("html_url").trim()
                            .ifBlank { "https://github.com/$repoSlug/releases/latest" }

                        var apkDownloadUrl: String? = null
                        var apkFileName: String? = null
                        var apkSizeBytes: Long? = null

                        val assets = json.optJSONArray("assets")
                        if (assets != null) {
                            for (i in 0 until assets.length()) {
                                val asset = assets.optJSONObject(i) ?: continue
                                val name = asset.optString("name")
                                val dlUrl = asset.optString("browser_download_url")
                                if (name.endsWith(".apk", ignoreCase = true) && dlUrl.startsWith("https://")) {
                                    apkDownloadUrl = dlUrl
                                    apkFileName = name
                                    apkSizeBytes = asset.optLong("size", 0L).takeIf { it > 0L }
                                    break
                                }
                            }
                        }

                        if (isNewerVersion(cleanVersion, currentVersionName)) {
                            AppUpdateState.UpdateAvailable(
                                AppReleaseInfo(
                                    tagName = tagName.ifBlank { "v$cleanVersion" },
                                    versionName = cleanVersion,
                                    releaseTitle = releaseTitle,
                                    releaseNotes = releaseNotes,
                                    publishedAt = publishedAt,
                                    apkDownloadUrl = apkDownloadUrl,
                                    apkFileName = apkFileName,
                                    apkSizeBytes = apkSizeBytes,
                                    releasePageUrl = releasePageUrl
                                )
                            )
                        } else {
                            AppUpdateState.UpToDate(
                                currentVersion = currentVersionName,
                                latestVersion = cleanVersion.ifBlank { currentVersionName },
                                checkedAtMillis = System.currentTimeMillis(),
                                releaseNotes = releaseNotes,
                                publishedAt = publishedAt
                            )
                        }
                    }

                    404 -> AppUpdateState.Error(
                        "Belum ada rilis APK di repositori $repoSlug. Pastikan repositori bersifat Public dan workflow GitHub Actions sudah selesai berjalan."
                    )

                    403 -> AppUpdateState.Error(
                        "Batas pengecekan GitHub sementara penuh. Coba cek kembali beberapa menit lagi."
                    )

                    else -> AppUpdateState.Error(
                        "Gagal memeriksa pembaruan (HTTP ${response.code}). Periksa alamat repositori GitHub."
                    )
                }
            }
        } catch (_: IOException) {
            AppUpdateState.Error("Tidak ada koneksi internet. Cek pembaruan saat jaringan tersedia.")
        } catch (e: Exception) {
            AppUpdateState.Error("Gagal membaca informasi pembaruan: ${e.message ?: "Kesalahan tidak diketahui"}")
        }
    }
}
