package com.example.util

import android.content.Context
import android.util.Log
import com.example.data.remote.SupabaseAppSettingDto
import com.example.data.remote.SupabaseClientFactory
import com.example.model.NpsnHelper
import com.example.model.PortfolioSlugHelper
import com.example.model.PrincipalTeacherSummary
import com.example.model.SchoolSupervisionReview
import com.example.model.SupervisionStatus
import com.example.model.TeacherPortfolioConfig
import com.example.model.TeacherProfile
import com.example.model.UserAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Syncs per-user NPSN school membership and Principal supervision reviews using the
 * existing `dsaku_app_settings` table so no destructive schema change is required on
 * live Supabase databases. Never stores or exposes passwords or student PII.
 */
object SchoolNpsnRepository {
    private const val TAG = "SchoolNpsnRepo"
    private const val PREF_NAME = "dsaku_school_npsn_cache"
    const val NPSN_USER_PREFIX = "school_npsn_user_"
    const val SUPERVISION_PREFIX = "school_supervision_"

    fun npsnUserKey(userId: String): String = "$NPSN_USER_PREFIX${userId.trim()}"

    fun supervisionKey(npsn: String, teacherUserId: String): String =
        "$SUPERVISION_PREFIX${NpsnHelper.normalize(npsn)}_${teacherUserId.trim()}"

    fun saveLocalNpsn(context: Context, userId: String, npsn: String) {
        if (userId.isBlank()) return
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(npsnUserKey(userId), NpsnHelper.normalize(npsn))
            .apply()
    }

    fun loadLocalNpsn(context: Context, userId: String): String {
        if (userId.isBlank()) return ""
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(npsnUserKey(userId), "")
            .orEmpty()
    }

    /**
     * Publishes the signed-in user's 8-digit NPSN directory entry (without passwords or student data)
     * so Principals belonging to the exact same NPSN can monitor summary readiness & supervise portfolios.
     */
    suspend fun pushUserNpsnRecord(
        context: Context,
        user: UserAccount,
        profile: TeacherProfile
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val cleanNpsn = NpsnHelper.normalize(profile.npsn)
        saveLocalNpsn(context, user.id, cleanNpsn)
        if (!NpsnHelper.isValid(cleanNpsn)) {
            return@withContext Result.success(false)
        }
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return@withContext Result.success(false)

        return@withContext try {
            val json = JSONObject().apply {
                put("userId", user.id)
                put("npsn", cleanNpsn)
                put("fullName", profile.namaGuru.ifBlank { user.fullName }.take(120))
                put("nip", profile.nipGuru.ifBlank { user.nip }.take(40))
                put("schoolName", profile.namaSekolah.ifBlank { user.schoolName }.take(140))
                put("jenjangCode", profile.defaultJenjang.code)
                put("subjectsSummary", profile.subjectSummaryLabel(user.role).take(120))
                put("roleCode", user.role.code)
                put("teacherRoleType", profile.effectiveRoleType(user.role).code)
                put("selectedSubjects", JSONArray(profile.resolvedSubjects(profile.defaultJenjang, user.role)))
                put("whatsappNumber", profile.whatsappNumber.filter { it in '0'..'9' }.take(15))
                put("updatedAtMs", System.currentTimeMillis())
            }
            val resp = api.upsertAppSettings(
                payload = listOf(
                    SupabaseAppSettingDto(
                        key = npsnUserKey(user.id),
                        value = json.toString(),
                        updatedBy = user.fullName.take(80),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            )
            Result.success(resp.isSuccessful)
        } catch (e: Exception) {
            Log.w(TAG, "pushUserNpsnRecord skipped (offline): ${e.message}")
            Result.failure(e)
        }
    }

    data class CloudUserProfileMeta(
        val npsn: String = "",
        val jenjangCode: String = "",
        val teacherRoleType: String = "",
        val selectedSubjects: List<String> = emptyList(),
        val whatsappNumber: String = ""
    )

    /**
     * Fetches the current user's NPSN, role type, chosen subjects, jenjang, and WhatsApp number from cloud.
     */
    suspend fun pullUserProfileMeta(context: Context, userId: String): CloudUserProfileMeta? = withContext(Dispatchers.IO) {
        val api = SupabaseClientFactory.createSuiteApi() ?: return@withContext null
        return@withContext try {
            val resp = api.getAppSettings(keyFilter = "eq.${npsnUserKey(userId)}", limit = 1)
            if (resp.isSuccessful) {
                val raw = resp.body().orEmpty().firstOrNull()?.value.orEmpty()
                if (raw.isNotBlank()) {
                    val obj = JSONObject(raw)
                    val cloudNpsn = NpsnHelper.normalize(obj.optString("npsn", ""))
                    if (NpsnHelper.isValid(cloudNpsn)) {
                        saveLocalNpsn(context, userId, cloudNpsn)
                    }
                    val arr = obj.optJSONArray("selectedSubjects")
                    val subjects = mutableListOf<String>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val s = arr.optString(i, "").trim()
                            if (s.isNotBlank()) subjects += s
                        }
                    }
                    return@withContext CloudUserProfileMeta(
                        npsn = cloudNpsn,
                        jenjangCode = obj.optString("jenjangCode", "").trim(),
                        teacherRoleType = obj.optString("teacherRoleType", "").trim(),
                        selectedSubjects = subjects.distinct(),
                        whatsappNumber = obj.optString("whatsappNumber", "").filter { it in '0'..'9' }.take(15)
                    )
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Fetches the current user's NPSN from cloud (useful when logging in on a new phone).
     */
    suspend fun pullUserNpsn(context: Context, userId: String): String = withContext(Dispatchers.IO) {
        val local = loadLocalNpsn(context, userId)
        val meta = pullUserProfileMeta(context, userId)
        if (meta != null && NpsnHelper.isValid(meta.npsn)) {
            return@withContext meta.npsn
        }
        local
    }

    data class PrincipalDashboardData(
        val teachers: List<PrincipalTeacherSummary>,
        val webBaseUrl: String,
        val fromCloud: Boolean
    )

    /**
     * Loads ONLY teachers whose verified cloud NPSN matches the Principal's own 8-digit NPSN.
     * Returns only summary metadata (name, NIP, school, counts, portfolio link, supervision status).
     */
    suspend fun loadTeachersForSchoolNpsn(
        context: Context,
        principalNpsn: String
    ): Result<PrincipalDashboardData> = withContext(Dispatchers.IO) {
        val cleanNpsn = NpsnHelper.normalize(principalNpsn)
        if (!NpsnHelper.isValid(cleanNpsn)) {
            return@withContext Result.failure(
                IllegalArgumentException("NPSN sekolah harus tepat 8 digit angka.")
            )
        }
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return@withContext Result.failure(
                IllegalStateException("Cloud Supabase belum terhubung.")
            )

        return@withContext try {
            val npsnResp = api.getAppSettings(
                keyFilter = "like.${NPSN_USER_PREFIX}*",
                limit = 500
            )
            if (!npsnResp.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException("Gagal memuat data sekolah dari server (${npsnResp.code()}).")
                )
            }

            val webBaseUrl = runCatching {
                api.getAppSettings(keyFilter = "eq.portfolio_web_base_url", limit = 1)
                    .body().orEmpty().firstOrNull()?.value?.trim().orEmpty()
            }.getOrDefault(PortfolioCloudRepository.loadCachedGlobalWebBaseUrl(context))

            val matched = mutableListOf<JSONObject>()
            for (row in npsnResp.body().orEmpty()) {
                val obj = runCatching { JSONObject(row.value) }.getOrNull() ?: continue
                val rowNpsn = NpsnHelper.normalize(obj.optString("npsn", ""))
                if (rowNpsn == cleanNpsn && obj.optString("userId").isNotBlank()) {
                    matched += obj
                }
            }

            if (matched.isEmpty()) {
                return@withContext Result.success(
                    PrincipalDashboardData(emptyList(), webBaseUrl, true)
                )
            }

            // Load supervision reviews strictly scoped to THIS NPSN
            val supResp = api.getAppSettings(
                keyFilter = "like.${SUPERVISION_PREFIX}${cleanNpsn}_*",
                limit = 500
            )
            val supervisionMap = mutableMapOf<String, SchoolSupervisionReview>()
            if (supResp.isSuccessful) {
                for (row in supResp.body().orEmpty()) {
                    val obj = runCatching { JSONObject(row.value) }.getOrNull() ?: continue
                    val tid = obj.optString("teacherUserId")
                    if (tid.isBlank() || NpsnHelper.normalize(obj.optString("npsn")) != cleanNpsn) continue
                    supervisionMap[tid] = SchoolSupervisionReview(
                        npsn = cleanNpsn,
                        teacherUserId = tid,
                        status = SupervisionStatus.fromCode(obj.optString("status")),
                        note = obj.optString("note"),
                        principalId = obj.optString("principalId"),
                        principalName = obj.optString("principalName"),
                        updatedAtMs = obj.optLong("updatedAtMs", 0L)
                    )
                }
            }

            // Load portfolio summaries (only public metadata & counts, no private student records)
            val portfolioResp = api.getAppSettings(
                keyFilter = "like.portfolio_user_*",
                limit = 500
            )
            val portfolioMap = mutableMapOf<String, TeacherPortfolioConfig>()
            if (portfolioResp.isSuccessful) {
                for (row in portfolioResp.body().orEmpty()) {
                    val cfg = TeacherPortfolioConfig.fromJsonString(row.value) ?: continue
                    if (cfg.userId.isNotBlank()) {
                        portfolioMap[cfg.userId] = cfg
                    }
                }
            }

            val summaries = matched.map { obj ->
                val uid = obj.optString("userId")
                val pf = portfolioMap[uid]
                val safeUrl = if (pf != null && pf.isPublished) {
                    val resolved = pf.bestShareableUrl(webBaseUrl)
                    if (resolved.startsWith("https://") || resolved.startsWith("http://")) resolved else ""
                } else ""

                PrincipalTeacherSummary(
                    userId = uid,
                    fullName = obj.optString("fullName").ifBlank { "Guru" },
                    nip = obj.optString("nip").ifBlank { "-" },
                    schoolName = obj.optString("schoolName"),
                    jenjangCode = obj.optString("jenjangCode").ifBlank { "SD" },
                    npsn = cleanNpsn,
                    portfolioPublished = pf?.isPublished == true,
                    portfolioUrl = safeUrl,
                    documentsCount = pf?.documentsCount ?: 0,
                    classroomsCount = pf?.classroomsCount ?: 0,
                    journalsCount = pf?.journalsCount ?: 0,
                    subjectsSummary = obj.optString("subjectsSummary"),
                    supervision = supervisionMap[uid]
                )
            }.sortedBy { it.fullName.lowercase() }

            Result.success(PrincipalDashboardData(summaries, webBaseUrl, true))
        } catch (e: Exception) {
            Log.w(TAG, "loadTeachersForSchoolNpsn failed: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Saves a Principal's supervision verdict & feedback note for a teacher within the same NPSN.
     */
    suspend fun saveSupervisionReview(
        principal: UserAccount,
        principalNpsn: String,
        teacherUserId: String,
        status: SupervisionStatus,
        note: String
    ): Result<SchoolSupervisionReview> = withContext(Dispatchers.IO) {
        val cleanNpsn = NpsnHelper.normalize(principalNpsn)
        if (!NpsnHelper.isValid(cleanNpsn)) {
            return@withContext Result.failure(IllegalArgumentException("NPSN sekolah harus 8 digit angka."))
        }
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return@withContext Result.failure(IllegalStateException("Cloud Supabase belum terhubung."))

        val now = System.currentTimeMillis()
        val review = SchoolSupervisionReview(
            npsn = cleanNpsn,
            teacherUserId = teacherUserId.trim(),
            status = status,
            note = note.trim().take(600),
            principalId = principal.id,
            principalName = principal.fullName.take(120),
            updatedAtMs = now
        )
        val json = JSONObject().apply {
            put("npsn", review.npsn)
            put("teacherUserId", review.teacherUserId)
            put("status", review.status.code)
            put("note", review.note)
            put("principalId", review.principalId)
            put("principalName", review.principalName)
            put("updatedAtMs", review.updatedAtMs)
        }
        return@withContext try {
            val resp = api.upsertAppSettings(
                payload = listOf(
                    SupabaseAppSettingDto(
                        key = supervisionKey(cleanNpsn, teacherUserId),
                        value = json.toString(),
                        updatedBy = principal.fullName.take(80),
                        updatedAtMs = now
                    )
                )
            )
            if (!resp.isSuccessful) {
                Result.failure(IllegalStateException("Gagal menyimpan catatan supervisi (${resp.code()})."))
            } else {
                Result.success(review)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
