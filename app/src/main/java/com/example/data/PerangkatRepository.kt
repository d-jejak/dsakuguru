package com.example.data

import android.util.Log
import com.example.data.local.PerangkatDao
import com.example.data.local.PerangkatEntity
import com.example.data.remote.SupabaseClientFactory
import com.example.data.remote.SupabasePerangkatDto
import com.example.data.remote.SupabasePerangkatLegacyDto
import com.example.data.remote.SupabasePostgrestApi
import com.example.model.PerangkatDocument
import com.example.model.SupabaseConnectionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException

private const val TAG = "PerangkatRepository"

data class SyncResult(
    val pushedCount: Int,
    val pulledCount: Int,
    val message: String,
    val success: Boolean
)

class PerangkatRepository(
    private val dao: PerangkatDao,
    private val supabaseApiProvider: () -> SupabasePostgrestApi? = { SupabaseClientFactory.createApi() }
) {
    private val supabaseApi: SupabasePostgrestApi? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        supabaseApiProvider()
    }

    val documentsFlow: Flow<List<PerangkatDocument>> = dao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    val isSupabaseConfigured: Boolean
        get() = SupabaseClientFactory.isConfigured()

    suspend fun getDocumentById(id: String): PerangkatDocument? = withContext(Dispatchers.IO) {
        dao.getById(id)?.toDomain()
    }

    suspend fun saveDocument(doc: PerangkatDocument): Pair<PerangkatDocument, String> =
        withContext(Dispatchers.IO) {
            val localEntity = PerangkatEntity.fromDomain(doc.copy(syncedToSupabase = false))
            dao.upsert(localEntity)

            val api = supabaseApi ?: return@withContext Pair(
                doc.copy(syncedToSupabase = false),
                "Tersimpan di perangkat (atur Secrets Supabase untuk sinkron cloud)."
            )

            try {
                val (response, _) = upsertWithOwnerFallback(api, doc, skipOwnerColumn = false)
                if (response.isSuccessful) {
                    dao.markSynced(doc.id, true)
                    Pair(
                        doc.copy(syncedToSupabase = true),
                        "Tersimpan lokal & tersinkron ke Supabase."
                    )
                } else {
                    val detail = formatSupabaseError(response.code(), response.errorBody()?.string())
                    Log.w(TAG, "Supabase upsert failed: $detail")
                    Pair(
                        doc.copy(syncedToSupabase = false),
                        "Tersimpan lokal. $detail"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Supabase upsert error: ${e.message}")
                Pair(
                    doc.copy(syncedToSupabase = false),
                    "Tersimpan lokal. Gagal mengirim ke Supabase (cek koneksi)."
                )
            }
        }

    suspend fun deleteDocument(id: String): String = withContext(Dispatchers.IO) {
        dao.deleteById(id)
        val api = supabaseApi ?: return@withContext "Dokumen dihapus dari perangkat."

        try {
            val response = api.deletePerangkat(idFilter = "eq.$id")
            if (response.isSuccessful) {
                "Dokumen dihapus dari perangkat & Supabase."
            } else {
                val detail = formatSupabaseError(response.code(), response.errorBody()?.string())
                Log.w(TAG, "Supabase delete failed: $detail")
                "Dihapus lokal. $detail"
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Supabase delete failed: ${e.message}")
            "Dihapus lokal. Gagal menghapus di Supabase."
        }
    }

    suspend fun testSupabaseConnection(): SupabaseConnectionState = withContext(Dispatchers.IO) {
        val api = supabaseApi ?: return@withContext SupabaseConnectionState.NotConfigured
        try {
            val response = api.pingTable()
            if (response.isSuccessful) {
                SupabaseConnectionState.Connected("Terhubung ke tabel perangkat_ajar di Supabase")
            } else {
                SupabaseConnectionState.Error(
                    formatSupabaseError(response.code(), response.errorBody()?.string())
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SupabaseConnectionState.Error("Gagal terhubung ke Supabase: ${e.localizedMessage ?: "Cek koneksi internet"}")
        }
    }

    suspend fun syncWithSupabase(
        ownerUserId: String = "",
        authorNames: List<String> = emptyList(),
        ownerSchool: String = ""
    ): SyncResult = withContext(Dispatchers.IO) {
        val api = supabaseApi ?: return@withContext SyncResult(
            pushedCount = 0,
            pulledCount = 0,
            message = "SUPABASE_URL & SUPABASE_ANON_KEY belum terpasang saat build APK (pastikan sudah diisi di GitHub Secrets lalu build ulang APK).",
            success = false
        )

        val cleanOwnerId = ownerUserId.trim()
        var pushed = 0
        var pulled = 0
        var firstPushError: String? = null
        var ownerColumnMissing = false

        try {
            // Claim legacy local docs with blank ownerUserId belonging to this user so they get stamped & synced.
            if (cleanOwnerId.isNotBlank()) {
                val allLocal = dao.getAllOnce()
                for (entity in allLocal) {
                    if (entity.ownerUserId.isBlank() &&
                        isLegacyAuthorMatch(entity.namaGuru, entity.namaSekolah, authorNames, ownerSchool)
                    ) {
                        dao.assignOwnerAndMarkUnsynced(entity.id, cleanOwnerId)
                    }
                }
            }

            val unsyncedIdsStillLocal = mutableSetOf<String>()
            val unsynced = dao.getUnsynced()
            for (entity in unsynced) {
                val docToPush = if (entity.ownerUserId.isBlank() && cleanOwnerId.isNotBlank() &&
                    isLegacyAuthorMatch(entity.namaGuru, entity.namaSekolah, authorNames, ownerSchool)
                ) {
                    entity.toDomain().copy(ownerUserId = cleanOwnerId)
                } else {
                    entity.toDomain()
                }
                val (res, missingCol) = upsertWithOwnerFallback(api, docToPush, ownerColumnMissing)
                if (missingCol) ownerColumnMissing = true
                if (res.isSuccessful) {
                    dao.markSynced(entity.id, true)
                    pushed++
                } else {
                    unsyncedIdsStillLocal.add(entity.id)
                    if (firstPushError == null) {
                        firstPushError = formatSupabaseError(res.code(), res.errorBody()?.string())
                    }
                }
            }

            val collectedById = LinkedHashMap<String, PerangkatEntity>()
            var pullError: String? = null
            var primaryOwnerPullSucceeded = false

            // 1. Primary query by account ID (owner_user_id) — immune to name/title/school edits.
            if (cleanOwnerId.isNotBlank() && !ownerColumnMissing) {
                val ownerResp = api.getAllPerangkat(
                    ownerUserIdFilter = "eq.$cleanOwnerId",
                    limit = 500
                )
                if (ownerResp.isSuccessful) {
                    primaryOwnerPullSucceeded = true
                    ownerResp.body().orEmpty().forEach { dto ->
                        val doc = dto.toDomain()
                        if (doc.id.isNotBlank() && doc.id !in unsyncedIdsStillLocal) {
                            collectedById[doc.id] = PerangkatEntity.fromDomain(doc)
                        }
                    }
                } else {
                    val errBody = ownerResp.errorBody()?.string()
                    if (isMissingOwnerColumnError(ownerResp.code(), errBody)) {
                        ownerColumnMissing = true
                    } else {
                        pullError = formatSupabaseError(ownerResp.code(), errBody)
                    }
                }
            }

            // 2. Legacy fallback query by base name (before comma/degree) to rescue rows created
            //    before owner_user_id was added. Never claims rows owned by another account.
            val searchPatterns = authorNames
                .flatMap { raw ->
                    val base = extractBaseAuthorName(raw)
                    val fullSanitized = sanitizePostgrestFilterValue(raw)
                    listOfNotNull(
                        base.takeIf { it.length >= 3 }?.let { "*$it*" },
                        fullSanitized.takeIf { it.length >= 3 && !it.equals(base, ignoreCase = true) }?.let { "*$it*" }
                    )
                }
                .distinctBy { it.lowercase() }

            if (cleanOwnerId.isBlank() && searchPatterns.isEmpty()) {
                val remoteResponse = api.getAllPerangkat(limit = 500)
                if (remoteResponse.isSuccessful) {
                    remoteResponse.body().orEmpty().forEach { dto ->
                        val doc = dto.toDomain()
                        if (doc.id.isNotBlank() && doc.id !in unsyncedIdsStillLocal) {
                            collectedById[doc.id] = PerangkatEntity.fromDomain(doc)
                        }
                    }
                } else if (pullError == null) {
                    pullError = formatSupabaseError(
                        remoteResponse.code(),
                        remoteResponse.errorBody()?.string()
                    )
                }
            } else {
                for (pattern in searchPatterns) {
                    val remoteResponse = api.getAllPerangkat(
                        namaGuruFilter = "ilike.$pattern",
                        limit = 500
                    )
                    if (remoteResponse.isSuccessful) {
                        remoteResponse.body().orEmpty().forEach { dto ->
                            val rawDoc = dto.toDomain()
                            if (rawDoc.id.isBlank() || rawDoc.id in unsyncedIdsStillLocal) return@forEach
                            if (collectedById.containsKey(rawDoc.id)) return@forEach

                            val remoteOwner = rawDoc.ownerUserId.trim()
                            if (remoteOwner.isNotBlank()) {
                                // Only keep if owned by this account; never adopt another user's doc.
                                if (cleanOwnerId.isBlank() || remoteOwner == cleanOwnerId) {
                                    collectedById[rawDoc.id] = PerangkatEntity.fromDomain(rawDoc)
                                }
                            } else if (cleanOwnerId.isNotBlank() &&
                                isLegacyAuthorMatch(rawDoc.namaGuru, rawDoc.namaSekolah, authorNames, ownerSchool)
                            ) {
                                val stampedDoc = rawDoc.copy(ownerUserId = cleanOwnerId)
                                collectedById[stampedDoc.id] = PerangkatEntity.fromDomain(stampedDoc)
                                // Best-effort backfill of owner_user_id on cloud once column exists.
                                if (!ownerColumnMissing) {
                                    runCatching {
                                        api.upsertPerangkat(payload = SupabasePerangkatDto.fromDomain(stampedDoc))
                                    }
                                }
                            } else if (cleanOwnerId.isBlank()) {
                                collectedById[rawDoc.id] = PerangkatEntity.fromDomain(rawDoc)
                            }
                        }
                    } else if (pullError == null && !primaryOwnerPullSucceeded) {
                        pullError = formatSupabaseError(
                            remoteResponse.code(),
                            remoteResponse.errorBody()?.string()
                        )
                    }
                }
            }

            if (pullError == null || collectedById.isNotEmpty()) {
                val entities = collectedById.values.toList()
                if (entities.isNotEmpty()) {
                    dao.upsertAll(entities)
                    pulled = entities.size
                }
                if (firstPushError != null) {
                    SyncResult(
                        pushedCount = pushed,
                        pulledCount = pulled,
                        message = "Unduh berhasil ($pulled), tetapi unggah gagal: $firstPushError",
                        success = false
                    )
                } else {
                    SyncResult(
                        pushedCount = pushed,
                        pulledCount = pulled,
                        message = "Sinkronisasi selesai: $pushed diunggah, $pulled dimuat dari Supabase.",
                        success = true
                    )
                }
            } else {
                SyncResult(
                    pushedCount = pushed,
                    pulledCount = 0,
                    message = pullError,
                    success = false
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Log.w(TAG, "Supabase sync skipped (network): ${e.javaClass.simpleName}: ${e.message}")
            SyncResult(
                pushedCount = pushed,
                pulledCount = pulled,
                message = "Tidak dapat terhubung ke server Cloud saat ini. Data tetap aman di perangkat dan akan disinkronkan saat koneksi stabil.",
                success = false
            )
        } catch (e: Exception) {
            Log.w(TAG, "Supabase sync failed: ${e.javaClass.simpleName}: ${e.message}")
            SyncResult(
                pushedCount = pushed,
                pulledCount = pulled,
                message = "Gagal sinkronisasi: ${e.localizedMessage ?: "Kesalahan pemrosesan data Cloud"}",
                success = false
            )
        }
    }

    private suspend fun upsertWithOwnerFallback(
        api: SupabasePostgrestApi,
        doc: PerangkatDocument,
        skipOwnerColumn: Boolean
    ): Pair<Response<List<SupabasePerangkatDto>>, Boolean> {
        if (skipOwnerColumn) {
            return Pair(
                api.upsertPerangkatLegacy(payload = SupabasePerangkatLegacyDto.fromDomain(doc)),
                true
            )
        }
        val response = api.upsertPerangkat(payload = SupabasePerangkatDto.fromDomain(doc))
        if (!response.isSuccessful) {
            val rawErr = response.errorBody()?.string()
            if (isMissingOwnerColumnError(response.code(), rawErr)) {
                Log.i(TAG, "perangkat_ajar.owner_user_id column missing on cloud; retrying with legacy payload")
                val legacyRes = api.upsertPerangkatLegacy(payload = SupabasePerangkatLegacyDto.fromDomain(doc))
                return Pair(legacyRes, true)
            }
            // Note: errorBody was consumed above, so rebuild a lightweight error response preserving code & text.
            return Pair(
                Response.error(
                    response.code(),
                    okhttp3.ResponseBody.create(null, rawErr.orEmpty())
                ),
                false
            )
        }
        return Pair(response, false)
    }

    private fun isMissingOwnerColumnError(code: Int, rawBody: String?): Boolean {
        if (code != 400 && code != 404) return false
        val text = rawBody.orEmpty().lowercase()
        return text.contains("owner_user_id") &&
            (text.contains("pgrst204") || text.contains("42703") || text.contains("column") || text.contains("schema"))
    }

    private fun isLegacyAuthorMatch(
        docNamaGuru: String,
        docNamaSekolah: String,
        authorNames: List<String>,
        ownerSchool: String
    ): Boolean {
        val docKey = normalizeAuthorKey(docNamaGuru)
        val docBaseKey = normalizeAuthorKey(docNamaGuru.substringBefore(','))
        val docSchoolKey = docNamaSekolah.trim().lowercase()
        val ownerSchoolKey = ownerSchool.trim().lowercase()
        val sameSchoolOrBlank = docSchoolKey.isBlank() || ownerSchoolKey.isBlank() || docSchoolKey == ownerSchoolKey
        if (docKey.isBlank()) return false
        return authorNames.any { raw ->
            val fullKey = normalizeAuthorKey(raw)
            val baseKey = normalizeAuthorKey(raw.substringBefore(','))
            (fullKey.isNotBlank() && docKey == fullKey) ||
                (baseKey.length >= 4 && docBaseKey == baseKey && sameSchoolOrBlank)
        }
    }

    private fun normalizeAuthorKey(raw: String): String =
        raw.lowercase()
            .replace(Regex("[,.;:()\"']"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun extractBaseAuthorName(raw: String): String {
        val beforeComma = raw.substringBefore(',')
        return sanitizePostgrestFilterValue(beforeComma)
    }

    private fun sanitizePostgrestFilterValue(raw: String): String =
        raw.trim().replace(Regex("[,()*%\"']"), " ").replace(Regex("\\s+"), " ").trim()

    private fun formatSupabaseError(code: Int, rawErrorBody: String?): String {
        val serverDetail = extractSupabaseDetail(rawErrorBody)
        val detailSuffix = if (!serverDetail.isNullOrBlank()) " — $serverDetail" else ""

        if (code == 401 && SupabaseClientFactory.isSecretKeyMisconfigured) {
            return "Supabase HTTP 401: Anda memakai Secret Key (sb_secret_...). Ganti SUPABASE_ANON_KEY di Secrets dengan Publishable Key (sb_publishable_...) atau Legacy anon key (eyJ...)."
        }

        val isPermissionDenied = rawErrorBody?.contains("permission denied", ignoreCase = true) == true ||
            rawErrorBody?.contains("42501") == true

        return when {
            isPermissionDenied ->
                "Supabase HTTP $code: Role anon belum punya izin GRANT pada tabel perangkat_ajar. Jalankan ulang SQL terbaru (yang berisi GRANT) di SQL Editor Supabase$detailSuffix."
            code == 401 ->
                "Supabase HTTP 401 (${SupabaseClientFactory.keyFormatLabel()}): Kunci SUPABASE_ANON_KEY ditolak atau GRANT tabel belum dijalankan$detailSuffix."
            code == 403 ->
                "Supabase HTTP 403: Akses ditolak kebijakan RLS pada tabel perangkat_ajar$detailSuffix."
            code == 404 ->
                "Supabase HTTP 404: Tabel perangkat_ajar tidak ditemukan atau SUPABASE_URL salah$detailSuffix."
            else ->
                "Supabase HTTP $code$detailSuffix."
        }
    }

    private fun extractSupabaseDetail(rawBody: String?): String? {
        if (rawBody.isNullOrBlank()) return null
        val msg = Regex(""""message"\s*:\s*"([^"]+)"""").find(rawBody)?.groupValues?.getOrNull(1)
        val hint = Regex(""""hint"\s*:\s*"([^"]+)"""").find(rawBody)?.groupValues?.getOrNull(1)
        val errDesc = Regex(""""error_description"\s*:\s*"([^"]+)"""").find(rawBody)?.groupValues?.getOrNull(1)
        val combined = listOfNotNull(msg ?: errDesc, hint)
            .filter { it.isNotBlank() && it != "null" }
            .joinToString(" | ")
        if (combined.isNotBlank()) return combined.take(160)
        return rawBody.replace(Regex("\\s+"), " ").trim().take(120)
    }
}
