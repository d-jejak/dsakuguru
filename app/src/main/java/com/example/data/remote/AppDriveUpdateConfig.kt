package com.example.data.remote

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class AndroidDriveUpdateConfig(
    val driveFileId: String = AppDriveUpdateConfig.DEFAULT_DRIVE_FILE_ID,
    val versionLabel: String = AppDriveUpdateConfig.DEFAULT_VERSION_LABEL,
    val releaseNotes: String = "",
    val updatedBy: String = "",
    val updatedAtMs: Long = 0L
) {
    val downloadUrl: String
        get() = AppDriveUpdateConfig.buildDirectDownloadUrl(driveFileId)

    val apkFileName: String
        get() = AppDriveUpdateConfig.buildApkFileName(versionLabel)
}

/**
 * Manages the Cloud-synced Google Drive APK update link stored in Supabase
 * `dsaku_app_settings` (`key = "android_apk_update_config"`). Shared 1:1 with the Web app.
 */
object AppDriveUpdateConfig {
    private const val TAG = "AppDriveUpdateConfig"
    private const val PREF_NAME = "dsaku_drive_update_cache"
    private const val KEY_CACHE_JSON = "config_json"

    const val SETTINGS_KEY = "android_apk_update_config"
    const val DEFAULT_DRIVE_FILE_ID = "1hkDcjOREuT0JoandIRH10N27Xhupeb16"
    const val DEFAULT_VERSION_LABEL = "v1.0.74"

    private val PURE_ID_REGEX = Regex("^[A-Za-z0-9_-]{15,80}$")
    private val URL_PATH_ID_REGEX = Regex("/file/d/([A-Za-z0-9_-]{15,80})")
    private val URL_QUERY_ID_REGEX = Regex("[?&]id=([A-Za-z0-9_-]{15,80})")

    /**
     * Accepts a raw Google Drive file ID or any standard Drive URL
     * (`/file/d/<ID>/view`, `open?id=<ID>`, `uc?id=<ID>`, `drive.usercontent.google.com/download?id=<ID>`)
     * and returns the sanitized file ID, or null if invalid.
     */
    fun extractGoogleDriveFileId(rawInput: String): String? {
        val cleaned = rawInput.trim()
        if (cleaned.isEmpty()) return null
        if (PURE_ID_REGEX.matches(cleaned)) return cleaned
        URL_PATH_ID_REGEX.find(cleaned)?.groupValues?.getOrNull(1)?.let { return it }
        URL_QUERY_ID_REGEX.find(cleaned)?.groupValues?.getOrNull(1)?.let { return it }
        return null
    }

    fun buildDirectDownloadUrl(fileId: String): String {
        val safeId = extractGoogleDriveFileId(fileId) ?: DEFAULT_DRIVE_FILE_ID
        return "https://drive.usercontent.google.com/download?id=$safeId&export=download&confirm=t"
    }

    fun buildApkFileName(versionLabel: String): String {
        val clean = versionLabel.trim().replace(Regex("[^A-Za-z0-9._-]"), "")
        val normalized = if (clean.isBlank()) DEFAULT_VERSION_LABEL else clean
        return "DSakuGuru-$normalized.apk"
    }

    fun readCached(context: Context): AndroidDriveUpdateConfig {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CACHE_JSON, null)
            .orEmpty()
        return parseJson(raw) ?: AndroidDriveUpdateConfig()
    }

    private fun saveCache(context: Context, config: AndroidDriveUpdateConfig) {
        val json = toJsonString(config)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CACHE_JSON, json)
            .apply()
    }

    private fun parseJson(raw: String): AndroidDriveUpdateConfig? {
        if (raw.isBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val id = extractGoogleDriveFileId(obj.optString("driveFileId")) ?: return null
            val version = obj.optString("versionLabel").trim().ifBlank { DEFAULT_VERSION_LABEL }
            AndroidDriveUpdateConfig(
                driveFileId = id,
                versionLabel = version.take(32),
                releaseNotes = obj.optString("releaseNotes").trim().take(500),
                updatedBy = obj.optString("updatedBy").trim().take(80),
                updatedAtMs = obj.optLong("updatedAtMs", 0L)
            )
        }.getOrNull()
    }

    private fun toJsonString(config: AndroidDriveUpdateConfig): String = JSONObject().apply {
        put("driveFileId", config.driveFileId)
        put("versionLabel", config.versionLabel)
        put("releaseNotes", config.releaseNotes)
        put("updatedBy", config.updatedBy)
        put("updatedAtMs", config.updatedAtMs)
    }.toString()

    suspend fun loadFromCloud(context: Context): AndroidDriveUpdateConfig = withContext(Dispatchers.IO) {
        val cached = readCached(context)
        val api = SupabaseClientFactory.createSuiteApi() ?: return@withContext cached
        try {
            val resp = api.getAppSettings(keyFilter = "eq.$SETTINGS_KEY", limit = 1)
            if (resp.isSuccessful) {
                val rawValue = resp.body().orEmpty().firstOrNull()?.value.orEmpty()
                val parsed = parseJson(rawValue)
                if (parsed != null) {
                    saveCache(context, parsed)
                    return@withContext parsed
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gagal memuat konfigurasi update Drive: ${e.message}")
        }
        cached
    }

    suspend fun saveToCloud(
        context: Context,
        rawFileIdOrUrl: String,
        versionLabel: String,
        releaseNotes: String,
        updatedBy: String
    ): Result<AndroidDriveUpdateConfig> = withContext(Dispatchers.IO) {
        val cleanId = extractGoogleDriveFileId(rawFileIdOrUrl)
            ?: return@withContext Result.failure(
                IllegalArgumentException("File ID atau tautan Google Drive tidak valid. Tempel File ID (misal: 1hkDcj...) atau link share Google Drive.")
            )
        val cleanVersion = versionLabel.trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "")
            .ifBlank { DEFAULT_VERSION_LABEL }
            .take(32)
        val config = AndroidDriveUpdateConfig(
            driveFileId = cleanId,
            versionLabel = cleanVersion,
            releaseNotes = releaseNotes.trim().take(500),
            updatedBy = updatedBy.trim().ifBlank { "Admin" }.take(80),
            updatedAtMs = System.currentTimeMillis()
        )
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return@withContext Result.failure(IllegalStateException("Koneksi Cloud Database belum tersedia."))

        return@withContext try {
            val resp = api.upsertAppSettings(
                payload = listOf(
                    SupabaseAppSettingDto(
                        key = SETTINGS_KEY,
                        value = toJsonString(config),
                        updatedBy = config.updatedBy,
                        updatedAtMs = config.updatedAtMs
                    )
                )
            )
            if (resp.isSuccessful) {
                saveCache(context, config)
                Result.success(config)
            } else {
                Result.failure(IllegalStateException("Gagal menyimpan ke Cloud (HTTP ${resp.code()})."))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Gagal menyimpan ke Cloud: ${e.message ?: "Periksa koneksi internet."}"))
        }
    }
}
