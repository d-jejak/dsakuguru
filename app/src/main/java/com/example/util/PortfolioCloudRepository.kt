package com.example.util

import android.content.Context
import android.util.Log
import com.example.data.remote.SupabaseAppSettingDto
import com.example.data.remote.SupabaseClientFactory
import com.example.model.PortfolioSlugHelper
import com.example.model.TeacherPortfolioConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Manages local caching, Cloud Supabase persistence (`dsaku_app_settings`), custom slug
 * uniqueness checks, and 1-click automatic shortlink generation (`is.gd` / `tinyurl.com`)
 * for Teacher Digital Portfolios.
 */
object PortfolioCloudRepository {
    private const val TAG = "PortfolioCloudRepo"
    private const val PREF_NAME = "dsaku_teacher_portfolio_cache"
    private const val KEY_GLOBAL_WEB_BASE = "portfolio_web_base_url"

    private val shortenerClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun userKey(userId: String): String = "portfolio_user_${userId.trim()}"
    fun slugKey(slug: String): String = "portfolio_slug_${PortfolioSlugHelper.sanitizeSlug(slug)}"

    fun loadLocal(context: Context, userId: String): TeacherPortfolioConfig? {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(userKey(userId), null)
            ?: return null
        return TeacherPortfolioConfig.fromJsonString(raw)
    }

    fun saveLocal(context: Context, config: TeacherPortfolioConfig) {
        if (config.userId.isBlank()) return
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(userKey(config.userId), config.toJsonString())
            .apply()
    }

    fun loadCachedGlobalWebBaseUrl(context: Context): String {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GLOBAL_WEB_BASE, "")
            .orEmpty()
        return PortfolioSlugHelper.normalizeWebBaseUrl(raw)
    }

    private fun saveCachedGlobalWebBaseUrl(context: Context, url: String) {
        val normalized = PortfolioSlugHelper.normalizeWebBaseUrl(url)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GLOBAL_WEB_BASE, normalized)
            .apply()
    }

    data class LoadedPortfolioResult(
        val config: TeacherPortfolioConfig?,
        val globalWebBaseUrl: String,
        val syncedFromCloud: Boolean
    )

    suspend fun loadFromCloud(
        context: Context,
        userId: String
    ): LoadedPortfolioResult = withContext(Dispatchers.IO) {
        val local = loadLocal(context, userId)
        var globalBase = loadCachedGlobalWebBaseUrl(context)
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return@withContext LoadedPortfolioResult(local, globalBase, false)

        try {
            val baseResp = api.getAppSettings(keyFilter = "eq.$KEY_GLOBAL_WEB_BASE", limit = 1)
            if (baseResp.isSuccessful) {
                val remoteBase = baseResp.body().orEmpty().firstOrNull()?.value?.trim().orEmpty()
                if (remoteBase.startsWith("http://") || remoteBase.startsWith("https://")) {
                    val normalizedBase = PortfolioSlugHelper.normalizeWebBaseUrl(remoteBase)
                    globalBase = normalizedBase
                    saveCachedGlobalWebBaseUrl(context, normalizedBase)
                }
            }

            val resp = api.getAppSettings(keyFilter = "eq.${userKey(userId)}", limit = 1)
            if (resp.isSuccessful) {
                val row = resp.body().orEmpty().firstOrNull()
                if (row != null) {
                    val parsed = TeacherPortfolioConfig.fromJsonString(row.value)
                    if (parsed != null) {
                        saveLocal(context, parsed)
                        return@withContext LoadedPortfolioResult(parsed, globalBase, true)
                    }
                }
                return@withContext LoadedPortfolioResult(local, globalBase, true)
            }
        } catch (e: Exception) {
            Log.d(TAG, "Cloud portfolio load skipped (offline): ${e.message}")
        }
        LoadedPortfolioResult(local, globalBase, false)
    }

    data class SavePortfolioResult(
        val config: TeacherPortfolioConfig,
        val syncedToCloud: Boolean,
        val message: String
    )

    suspend fun saveToCloud(
        context: Context,
        config: TeacherPortfolioConfig,
        previousSlug: String = ""
    ): Result<SavePortfolioResult> = withContext(Dispatchers.IO) {
        val cleanSlug = PortfolioSlugHelper.sanitizeSlug(config.slug)
        if (cleanSlug.length < 4) {
            return@withContext Result.failure(
                IllegalArgumentException("Alamat link khusus minimal 4 karakter (huruf, angka, atau tanda hubung).")
            )
        }
        if (PortfolioSlugHelper.isReservedSlug(cleanSlug)) {
            return@withContext Result.failure(
                IllegalArgumentException("Nama link \"$cleanSlug\" dicadangkan oleh sistem. Silakan pilih nama lain.")
            )
        }

        val now = System.currentTimeMillis()
        val finalConfig = config.copy(
            slug = cleanSlug,
            updatedAtMs = now
        )

        val api = SupabaseClientFactory.createSuiteApi()
        if (api == null) {
            saveLocal(context, finalConfig)
            return@withContext Result.success(
                SavePortfolioResult(
                    config = finalConfig,
                    syncedToCloud = false,
                    message = "Portofolio disimpan di perangkat. Hubungkan Supabase agar link bisa dibuka publik."
                )
            )
        }

        try {
            // 1. Verify custom slug uniqueness across all teachers
            val slugCheckResp = api.getAppSettings(keyFilter = "eq.${slugKey(cleanSlug)}", limit = 1)
            if (slugCheckResp.isSuccessful) {
                val existingRow = slugCheckResp.body().orEmpty().firstOrNull()
                if (existingRow != null) {
                    val ownerId = runCatching { JSONObject(existingRow.value).optString("userId", "") }
                        .getOrDefault("")
                    if (ownerId.isNotBlank() && ownerId != finalConfig.userId) {
                        return@withContext Result.failure(
                            IllegalStateException("Nama link \"$cleanSlug\" sudah dipakai guru lain. Silakan tambahkan angka atau nama sekolah.")
                        )
                    }
                }
            }

            // 2. Prepare user portfolio payload + slug pointer payload
            val payload = mutableListOf(
                SupabaseAppSettingDto(
                    key = userKey(finalConfig.userId),
                    value = finalConfig.toJsonString(),
                    updatedBy = finalConfig.fullName,
                    updatedAtMs = now
                ),
                SupabaseAppSettingDto(
                    key = slugKey(cleanSlug),
                    value = JSONObject().apply {
                        put("userId", finalConfig.userId)
                        put("slug", cleanSlug)
                        put("fullName", finalConfig.fullName)
                        put("isPublished", finalConfig.isPublished)
                        put("updatedAtMs", now)
                    }.toString(),
                    updatedBy = finalConfig.fullName,
                    updatedAtMs = now
                )
            )

            // 3. Deactivate old slug pointer if teacher renamed their custom slug
            val oldClean = PortfolioSlugHelper.sanitizeSlug(previousSlug)
            if (oldClean.isNotBlank() && oldClean != cleanSlug) {
                payload.add(
                    SupabaseAppSettingDto(
                        key = slugKey(oldClean),
                        value = JSONObject().apply {
                            put("userId", finalConfig.userId)
                            put("slug", oldClean)
                            put("fullName", finalConfig.fullName)
                            put("isPublished", false)
                            put("redirectSlug", cleanSlug)
                            put("updatedAtMs", now)
                        }.toString(),
                        updatedBy = finalConfig.fullName,
                        updatedAtMs = now
                    )
                )
            }

            val saveResp = api.upsertAppSettings(payload = payload)
            if (saveResp.isSuccessful) {
                saveLocal(context, finalConfig)
                val msg = if (finalConfig.isPublished) {
                    "Portofolio berhasil disimpan & aktif di publik!"
                } else {
                    "Portofolio berhasil disimpan (status privat / nonaktif)."
                }
                Result.success(SavePortfolioResult(finalConfig, syncedToCloud = true, message = msg))
            } else {
                saveLocal(context, finalConfig)
                Result.failure(IllegalStateException("Gagal menyinkronkan ke Cloud (HTTP ${saveResp.code()})."))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving portfolio to cloud", e)
            saveLocal(context, finalConfig)
            Result.failure(IllegalStateException("Tersimpan lokal, namun gagal sinkron ke Cloud: ${e.message ?: "cek koneksi internet"}."))
        }
    }

    data class ShortlinkResult(
        val shortUrl: String,
        val provider: String,
        val usedCustomAlias: Boolean
    )

    /**
     * Generates a free, permanent shortlink via `is.gd` (trying teacher's custom alias first,
     * then random short code) with `tinyurl.com` automatic fallback. Zero API key required.
     */
    suspend fun generateShortLink(
        longUrl: String,
        preferredSlug: String
    ): Result<ShortlinkResult> = withContext(Dispatchers.IO) {
        val cleanLong = longUrl.trim()
        if (!cleanLong.startsWith("http://") && !cleanLong.startsWith("https://")) {
            return@withContext Result.failure(
                IllegalArgumentException("Alamat web dasar belum valid. Pastikan link lengkap diawali https://.")
            )
        }
        val encodedUrl = URLEncoder.encode(cleanLong, "UTF-8")
        val alias = PortfolioSlugHelper.toShortenerAlias(preferredSlug)

        // Attempt 1: is.gd with custom readable alias (e.g. https://is.gd/dsakuguru_budi)
        if (alias.length >= 5) {
            val encodedAlias = URLEncoder.encode(alias, "UTF-8")
            val customResp = requestPlainShortUrl(
                "https://is.gd/create.php?format=simple&url=$encodedUrl&shorturl=$encodedAlias"
            )
            if (customResp != null) {
                return@withContext Result.success(
                    ShortlinkResult(customResp, provider = "is.gd", usedCustomAlias = true)
                )
            }
        }

        // Attempt 2: is.gd automatic short alias (if custom alias was already taken)
        val autoIsGd = requestPlainShortUrl(
            "https://is.gd/create.php?format=simple&url=$encodedUrl"
        )
        if (autoIsGd != null) {
            return@withContext Result.success(
                ShortlinkResult(autoIsGd, provider = "is.gd", usedCustomAlias = false)
            )
        }

        // Attempt 3: TinyURL fallback
        val tinyResp = requestPlainShortUrl(
            "https://tinyurl.com/api-create.php?url=$encodedUrl"
        )
        if (tinyResp != null) {
            return@withContext Result.success(
                ShortlinkResult(tinyResp, provider = "tinyurl.com", usedCustomAlias = false)
            )
        }

        Result.failure(
            IllegalStateException("Layanan pemendek link sedang sibuk. Anda tetap bisa membagikan link lengkap atau menempelkan link s.id pribadi.")
        )
    }

    private fun requestPlainShortUrl(endpoint: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(endpoint)
                .header("User-Agent", "DSakuGuru-Android/1.6")
                .get()
                .build()
            shortenerClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string()?.trim().orEmpty()
                if (resp.isSuccessful && (body.startsWith("https://") || body.startsWith("http://"))) {
                    body
                } else {
                    null
                }
            }
        }.getOrNull()
    }
}
