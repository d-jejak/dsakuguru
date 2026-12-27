package com.example.util

import android.content.Context
import android.util.Log
import com.example.data.remote.SupabaseAppSettingDto
import com.example.data.remote.SupabaseClientFactory
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Classroom
import com.example.model.NpsnHelper
import com.example.model.PrincipalTeacherSummary
import com.example.model.SchoolAttendanceCounts
import com.example.model.SchoolClassBrief
import com.example.model.SchoolInternalNotice
import com.example.model.SchoolLeaveScheduleItem
import com.example.model.SchoolScheduleBrief
import com.example.model.SchoolTeacherLeave
import com.example.model.Student
import com.example.model.TeacherLeaveStatus
import com.example.model.TeacherLeaveType
import com.example.model.TeacherPortfolioConfig
import com.example.model.TeacherProfile
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
import com.example.model.UserAccount
import com.example.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Syncs per-user NPSN school membership and non-PII operational monitoring aggregates
 * (teacher profile, class names, student totals, teaching schedules, daily journal/attendance counts)
 * using the existing `dsaku_app_settings` table so no destructive schema change is required on
 * live Supabase databases. Never stores or exposes passwords or student PII.
 */
object SchoolNpsnRepository {
    private const val TAG = "SchoolNpsnRepo"
    private const val PREF_NAME = "dsaku_school_npsn_cache"
    const val NPSN_USER_PREFIX = "school_npsn_user_"
    const val LEAVE_PREFIX = "school_leave_"
    const val NOTICE_PREFIX = "school_notice_"

    fun currentIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun npsnUserKey(userId: String): String = "$NPSN_USER_PREFIX${userId.trim()}"

    fun leaveKey(npsn: String, userId: String, dateIso: String): String =
        "$LEAVE_PREFIX${NpsnHelper.normalize(npsn)}_${userId.trim()}_${dateIso.trim()}"

    fun noticeKey(npsn: String, noticeId: String): String =
        "$NOTICE_PREFIX${NpsnHelper.normalize(npsn)}_${noticeId.trim()}"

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
     * Publishes the signed-in user's 8-digit NPSN directory entry plus non-PII operational counts
     * (class names, student totals, schedules, daily journal & attendance counts).
     * Strictly NEVER includes passwords, student names, NISN, or parent phone numbers.
     */
    suspend fun pushUserNpsnRecord(
        context: Context,
        user: UserAccount,
        profile: TeacherProfile,
        classrooms: List<Classroom>? = null,
        students: List<Student>? = null,
        schedules: List<TeachingSchedule>? = null,
        journals: List<TeachingJournal>? = null,
        attendanceRecords: List<AttendanceRecord>? = null,
        documentsCount: Int? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val cleanNpsn = NpsnHelper.normalize(profile.npsn)
        saveLocalNpsn(context, user.id, cleanNpsn)
        if (!NpsnHelper.isValid(cleanNpsn)) {
            return@withContext Result.success(false)
        }
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return@withContext Result.success(false)

        return@withContext try {
            val today = currentIsoDate()
            val effectiveRoleType = profile.effectiveRoleType(user.role)
            val json = JSONObject().apply {
                put("userId", user.id)
                put("npsn", cleanNpsn)
                put("fullName", profile.namaGuru.ifBlank { user.fullName }.take(120))
                put("nip", profile.nipGuru.ifBlank { user.nip }.take(40))
                put("schoolName", profile.namaSekolah.ifBlank { user.schoolName }.take(140))
                put("jenjangCode", profile.defaultJenjang.code)
                put("subjectsSummary", profile.subjectSummaryLabel(user.role).take(120))
                put("roleCode", user.role.code)
                put("teacherRoleType", if (user.role == UserRole.ADMIN) "" else effectiveRoleType.code)
                put("selectedSubjects", JSONArray(profile.resolvedSubjects(profile.defaultJenjang, user.role)))
                put("whatsappNumber", profile.whatsappNumber.filter { it in '0'..'9' }.take(15))
                if (profile.roleConfirmedLocked) {
                    put("roleConfirmedLocked", true)
                    put("roleConfirmedAtMs", profile.roleConfirmedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis())
                }
                put("updatedAtMs", System.currentTimeMillis())

                if (classrooms != null) {
                    val countByClassId = students.orEmpty().groupingBy { it.classroomId }.eachCount()
                    val classArr = JSONArray()
                    classrooms.take(60).forEach { c ->
                        classArr.put(
                            JSONObject().apply {
                                put("name", c.name.trim().take(60))
                                put("gradeLevel", c.gradeLevel.trim().take(40))
                                put("studentsCount", countByClassId[c.id] ?: 0)
                            }
                        )
                    }
                    put("classrooms", classArr)
                    put("classroomsCount", classrooms.size)
                }
                if (students != null) {
                    put("studentsCount", students.size)
                }
                if (schedules != null) {
                    val schedArr = JSONArray()
                    schedules
                        .sortedWith(compareBy({ it.dayOfWeek.order }, { it.startTime }))
                        .take(150)
                        .forEach { s ->
                            schedArr.put(
                                JSONObject().apply {
                                    put("dayOrder", s.dayOfWeek.order)
                                    put("startTime", s.startTime.trim().take(12))
                                    put("endTime", s.endTime.trim().take(12))
                                    put("classroomName", s.classroomName.trim().take(60))
                                    put("subject", s.subject.trim().take(80))
                                    put("room", s.room.trim().take(40))
                                }
                            )
                        }
                    put("schedules", schedArr)
                }
                if (journals != null) {
                    put("journalsCount", journals.size)
                    put("todayJournalsCount", journals.count { it.dateIso == today })
                }
                if (attendanceRecords != null) {
                    val todayAtt = attendanceRecords.filter { it.dateIso == today }
                    put("todayAttendanceCount", todayAtt.size)
                    put(
                        "todayAttendanceSummary",
                        JSONObject().apply {
                            put("hadir", todayAtt.count { it.status == AttendanceStatus.HADIR })
                            put("sakit", todayAtt.count { it.status == AttendanceStatus.SAKIT })
                            put("izin", todayAtt.count { it.status == AttendanceStatus.IZIN })
                            put("alpa", todayAtt.count { it.status == AttendanceStatus.ALPA })
                        }
                    )
                }
                if (documentsCount != null) {
                    put("documentsCount", documentsCount)
                }
                if (classrooms != null || schedules != null || journals != null || attendanceRecords != null) {
                    put("lastUpdatedDateIso", today)
                }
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
        val whatsappNumber: String = "",
        val roleConfirmedLocked: Boolean = false,
        val roleConfirmedAtMs: Long = 0L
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
                        whatsappNumber = obj.optString("whatsappNumber", "").filter { it in '0'..'9' }.take(15),
                        roleConfirmedLocked = obj.optBoolean("roleConfirmedLocked", false),
                        roleConfirmedAtMs = obj.optLong("roleConfirmedAtMs", 0L)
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

    /**
     * Loads a lightweight map of userId -> CloudUserProfileMeta (role type & subjects) for Admin management.
     */
    suspend fun loadUserRoleMetaMap(): Map<String, CloudUserProfileMeta> = withContext(Dispatchers.IO) {
        val api = SupabaseClientFactory.createSuiteApi() ?: return@withContext emptyMap()
        return@withContext try {
            val resp = api.getAppSettings(
                keyFilter = "like.${NPSN_USER_PREFIX}*",
                limit = 500
            )
            if (!resp.isSuccessful) return@withContext emptyMap()
            val result = mutableMapOf<String, CloudUserProfileMeta>()
            for (row in resp.body().orEmpty()) {
                val obj = runCatching { JSONObject(row.value) }.getOrNull() ?: continue
                val uid = obj.optString("userId").trim()
                    .ifBlank { row.key.removePrefix(NPSN_USER_PREFIX).trim() }
                if (uid.isBlank()) continue
                val arr = obj.optJSONArray("selectedSubjects")
                val subjects = mutableListOf<String>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "").trim()
                        if (s.isNotBlank()) subjects += s
                    }
                }
                result[uid] = CloudUserProfileMeta(
                    npsn = NpsnHelper.normalize(obj.optString("npsn", "")),
                    jenjangCode = obj.optString("jenjangCode", "").trim(),
                    teacherRoleType = obj.optString("teacherRoleType", "").trim(),
                    selectedSubjects = subjects.distinct(),
                    whatsappNumber = obj.optString("whatsappNumber", "").filter { it in '0'..'9' }.take(15),
                    roleConfirmedLocked = obj.optBoolean("roleConfirmedLocked", false),
                    roleConfirmedAtMs = obj.optLong("roleConfirmedAtMs", 0L)
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    /**
     * Synchronizes roleCode, teacherRoleType, isGuruKelasSd, selectedSubjects, and subjectsSummary
     * in cloud metadata when an Admin changes a user's role. Creates a minimal metadata row if one
     * does not yet exist (with blank npsn so Principal NPSN matching remains unaffected).
     */
    suspend fun syncUserRoleInNpsnMeta(
        userId: String,
        newRole: UserRole,
        updatedBy: String,
        explicitRoleType: String = "",
        selectedSubjects: List<String> = emptyList(),
        jenjangCode: String = ""
    ) = withContext(Dispatchers.IO) {
        val api = SupabaseClientFactory.createSuiteApi() ?: return@withContext
        runCatching {
            val key = npsnUserKey(userId)
            val resp = api.getAppSettings(keyFilter = "eq.$key", limit = 1)
            val raw = if (resp.isSuccessful) resp.body().orEmpty().firstOrNull()?.value.orEmpty() else ""
            val obj = if (raw.isNotBlank()) {
                runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
            } else {
                JSONObject().put("userId", userId.trim())
            }
            if (!obj.has("userId") || obj.optString("userId").isBlank()) {
                obj.put("userId", userId.trim())
            }
            obj.put("roleCode", newRole.code)
            if (jenjangCode.isNotBlank() && obj.optString("jenjangCode").isBlank()) {
                obj.put("jenjangCode", jenjangCode.trim().uppercase())
            }
            val effectiveJenjang = com.example.model.JenjangPendidikan.fromCode(
                jenjangCode.ifBlank { obj.optString("jenjangCode", "SD") }
            )
            val newRoleType = when (newRole) {
                UserRole.KEPALA_SEKOLAH -> "KEPALA_SEKOLAH"
                UserRole.GURU_BK -> "GURU_BK"
                UserRole.ADMIN -> ""
                UserRole.GURU -> when {
                    explicitRoleType.equals("GURU_MAPEL", ignoreCase = true) -> "GURU_MAPEL"
                    explicitRoleType.equals("GURU_KELAS", ignoreCase = true) -> "GURU_KELAS"
                    obj.optString("teacherRoleType").equals("GURU_MAPEL", ignoreCase = true) -> "GURU_MAPEL"
                    else -> "GURU_KELAS"
                }
            }
            val resolvedSubjects = when (newRole) {
                UserRole.ADMIN, UserRole.KEPALA_SEKOLAH -> emptyList()
                UserRole.GURU_BK -> listOf(com.example.model.RegistrationRoleType.SUBJECT_BK)
                UserRole.GURU -> {
                    val regType = com.example.model.RegistrationRoleType.fromCode(newRoleType, newRole)
                    com.example.model.RegistrationRoleType.sanitizeSelectedSubjects(
                        roleType = regType,
                        jenjang = effectiveJenjang,
                        selected = selectedSubjects
                    )
                }
            }
            val isGuruKelasSd = newRole == UserRole.GURU &&
                newRoleType == "GURU_KELAS" &&
                effectiveJenjang == com.example.model.JenjangPendidikan.SD
            val summary = when (newRole) {
                UserRole.ADMIN -> "Administrator"
                UserRole.KEPALA_SEKOLAH -> "Kepala Sekolah"
                UserRole.GURU_BK -> com.example.model.RegistrationRoleType.SUBJECT_BK
                UserRole.GURU -> when {
                    newRoleType == "GURU_MAPEL" && resolvedSubjects.isNotEmpty() ->
                        "Guru Mapel • ${resolvedSubjects.joinToString(", ")}"
                    newRoleType == "GURU_MAPEL" -> "Guru Mata Pelajaran"
                    isGuruKelasSd -> "Guru Kelas SD (Tematik & Mapel Umum)"
                    else -> "Guru Kelas"
                }
            }
            val nowMs = System.currentTimeMillis()
            obj.put("teacherRoleType", newRoleType)
            obj.put("isGuruKelasSd", isGuruKelasSd)
            obj.put("selectedSubjects", JSONArray(resolvedSubjects))
            obj.put("subjectsSummary", summary.take(120))
            obj.put("roleConfirmedLocked", true)
            obj.put("roleConfirmedAtMs", obj.optLong("roleConfirmedAtMs", 0L).takeIf { it > 0L } ?: nowMs)
            obj.put("updatedAtMs", nowMs)
            api.upsertAppSettings(
                payload = listOf(
                    SupabaseAppSettingDto(
                        key = key,
                        value = obj.toString(),
                        updatedBy = updatedBy.take(80),
                        updatedAtMs = nowMs
                    )
                )
            )
        }
    }

    data class PrincipalDashboardData(
        val teachers: List<PrincipalTeacherSummary>,
        val webBaseUrl: String,
        val fromCloud: Boolean
    )

    /**
     * Loads ONLY accounts whose verified cloud NPSN matches the Principal's own 8-digit NPSN.
     * Returns strictly non-PII operational summaries: teacher profiles, class names, student totals,
     * schedules, daily journal/attendance counts, document counts, and optional portfolio links.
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

                val classList = mutableListOf<SchoolClassBrief>()
                val classArr = obj.optJSONArray("classrooms")
                if (classArr != null) {
                    for (i in 0 until classArr.length()) {
                        val cObj = classArr.optJSONObject(i) ?: continue
                        val cName = cObj.optString("name", "").trim()
                        if (cName.isNotBlank()) {
                            classList += SchoolClassBrief(
                                name = cName,
                                gradeLevel = cObj.optString("gradeLevel", "").trim(),
                                studentsCount = cObj.optInt("studentsCount", 0).coerceAtLeast(0)
                            )
                        }
                    }
                }

                val schedList = mutableListOf<SchoolScheduleBrief>()
                val schedArr = obj.optJSONArray("schedules")
                if (schedArr != null) {
                    for (i in 0 until schedArr.length()) {
                        val sObj = schedArr.optJSONObject(i) ?: continue
                        val dayOrder = sObj.optInt("dayOrder", 0)
                        val cName = sObj.optString("classroomName", "").trim()
                        val subj = sObj.optString("subject", "").trim()
                        if (dayOrder in 1..6 && (cName.isNotBlank() || subj.isNotBlank())) {
                            schedList += SchoolScheduleBrief(
                                dayOrder = dayOrder,
                                startTime = sObj.optString("startTime", "").trim(),
                                endTime = sObj.optString("endTime", "").trim(),
                                classroomName = cName,
                                subject = subj,
                                room = sObj.optString("room", "").trim()
                            )
                        }
                    }
                }

                val computedStudents = if (obj.has("studentsCount")) {
                    obj.optInt("studentsCount", 0).coerceAtLeast(0)
                } else {
                    classList.sumOf { it.studentsCount }
                }
                val computedClassrooms = maxOf(
                    obj.optInt("classroomsCount", 0),
                    classList.size,
                    pf?.classroomsCount ?: 0
                )
                val computedDocs = maxOf(
                    obj.optInt("documentsCount", 0),
                    pf?.documentsCount ?: 0
                )
                val computedJournals = maxOf(
                    obj.optInt("journalsCount", 0),
                    pf?.journalsCount ?: 0
                )

                val attSumObj = obj.optJSONObject("todayAttendanceSummary")
                val attCounts = SchoolAttendanceCounts(
                    hadir = attSumObj?.optInt("hadir", 0)?.coerceAtLeast(0) ?: 0,
                    sakit = attSumObj?.optInt("sakit", 0)?.coerceAtLeast(0) ?: 0,
                    izin = attSumObj?.optInt("izin", 0)?.coerceAtLeast(0) ?: 0,
                    alpa = attSumObj?.optInt("alpa", 0)?.coerceAtLeast(0) ?: 0
                )

                PrincipalTeacherSummary(
                    userId = uid,
                    fullName = obj.optString("fullName").ifBlank { "Guru" },
                    nip = obj.optString("nip").ifBlank { "-" },
                    schoolName = obj.optString("schoolName"),
                    jenjangCode = obj.optString("jenjangCode").ifBlank { "SD" },
                    npsn = cleanNpsn,
                    roleCode = obj.optString("roleCode").ifBlank { "GURU" },
                    teacherRoleType = obj.optString("teacherRoleType"),
                    whatsappNumber = obj.optString("whatsappNumber").filter { it in '0'..'9' }.take(15),
                    portfolioPublished = pf?.isPublished == true,
                    portfolioUrl = safeUrl,
                    documentsCount = computedDocs,
                    classroomsCount = computedClassrooms,
                    studentsCount = computedStudents,
                    journalsCount = computedJournals,
                    todayJournalsCount = obj.optInt("todayJournalsCount", 0).coerceAtLeast(0),
                    todayAttendanceCount = obj.optInt("todayAttendanceCount", 0).coerceAtLeast(0),
                    todayAttendanceCounts = attCounts,
                    lastUpdatedDateIso = obj.optString("lastUpdatedDateIso"),
                    subjectsSummary = obj.optString("subjectsSummary"),
                    classrooms = classList,
                    schedules = schedList
                )
            }.sortedBy { it.fullName.lowercase() }

            Result.success(PrincipalDashboardData(summaries, webBaseUrl, true))
        } catch (e: Exception) {
            Log.w(TAG, "loadTeachersForSchoolNpsn failed: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Checks whether the given 8-digit NPSN already has at least one registered Kepala Sekolah.
     * Used so the teacher "Lapor Izin / Sakit" feature only appears when a Principal is present.
     */
    suspend fun checkSchoolHasPrincipal(npsn: String): Boolean = withContext(Dispatchers.IO) {
        val cleanNpsn = NpsnHelper.normalize(npsn)
        if (!NpsnHelper.isValid(cleanNpsn)) return@withContext false
        val api = SupabaseClientFactory.createSuiteApi() ?: return@withContext false
        return@withContext try {
            val resp = api.getAppSettings(keyFilter = "like.${NPSN_USER_PREFIX}*", limit = 500)
            if (!resp.isSuccessful) return@withContext false
            resp.body().orEmpty().any { row ->
                val obj = runCatching { JSONObject(row.value) }.getOrNull() ?: return@any false
                NpsnHelper.normalize(obj.optString("npsn")) == cleanNpsn &&
                    (obj.optString("roleCode").equals("KEPALA_SEKOLAH", ignoreCase = true) ||
                        obj.optString("teacherRoleType").equals("KEPALA_SEKOLAH", ignoreCase = true))
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun submitTeacherLeave(
        user: UserAccount,
        profile: TeacherProfile,
        dateIso: String,
        type: TeacherLeaveType,
        note: String,
        affectedSchedules: List<TeachingSchedule>
    ): Result<SchoolTeacherLeave> = withContext(Dispatchers.IO) {
        val cleanNpsn = NpsnHelper.normalize(profile.npsn)
        if (!NpsnHelper.isValid(cleanNpsn)) {
            return@withContext Result.failure(IllegalArgumentException("NPSN sekolah harus 8 digit angka."))
        }
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return@withContext Result.failure(IllegalStateException("Cloud Supabase belum terhubung."))
        val now = System.currentTimeMillis()
        val id = "${user.id}_${dateIso.trim()}"
        val items = affectedSchedules
            .sortedBy { it.startTime }
            .map {
                SchoolLeaveScheduleItem(
                    startTime = it.startTime.trim(),
                    endTime = it.endTime.trim(),
                    classroomName = it.classroomName.trim(),
                    subject = it.subject.trim()
                )
            }
        val classes = items.map { it.classroomName }.filter { it.isNotBlank() }.distinct()
        val leave = SchoolTeacherLeave(
            id = id,
            npsn = cleanNpsn,
            userId = user.id,
            fullName = profile.namaGuru.ifBlank { user.fullName }.take(120),
            roleCode = user.role.code,
            subjectsSummary = profile.subjectSummaryLabel(user.role).take(120),
            dateIso = dateIso.trim(),
            type = type,
            note = note.trim().take(500),
            affectedClasses = classes,
            affectedSchedules = items,
            status = TeacherLeaveStatus.MENUNGGU,
            updatedAtMs = now
        )
        return@withContext saveLeaveRecord(leave, user.fullName)
    }

    suspend fun updateTeacherLeaveSubstitute(
        principal: UserAccount,
        leave: SchoolTeacherLeave,
        substituteUserId: String,
        substituteName: String,
        status: TeacherLeaveStatus
    ): Result<SchoolTeacherLeave> = withContext(Dispatchers.IO) {
        val updated = leave.copy(
            substituteUserId = substituteUserId.trim(),
            substituteName = substituteName.trim().take(120),
            status = status,
            updatedAtMs = System.currentTimeMillis()
        )
        saveLeaveRecord(updated, principal.fullName)
    }

    private suspend fun saveLeaveRecord(
        leave: SchoolTeacherLeave,
        updatedBy: String
    ): Result<SchoolTeacherLeave> {
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return Result.failure(IllegalStateException("Cloud Supabase belum terhubung."))
        val json = JSONObject().apply {
            put("id", leave.id)
            put("npsn", leave.npsn)
            put("userId", leave.userId)
            put("fullName", leave.fullName)
            put("roleCode", leave.roleCode)
            put("subjectsSummary", leave.subjectsSummary)
            put("dateIso", leave.dateIso)
            put("type", leave.type.code)
            put("note", leave.note)
            put("affectedClasses", JSONArray(leave.affectedClasses))
            val schArr = JSONArray()
            leave.affectedSchedules.forEach { s ->
                schArr.put(
                    JSONObject().apply {
                        put("startTime", s.startTime)
                        put("endTime", s.endTime)
                        put("classroomName", s.classroomName)
                        put("subject", s.subject)
                    }
                )
            }
            put("affectedSchedules", schArr)
            put("substituteUserId", leave.substituteUserId)
            put("substituteName", leave.substituteName)
            put("status", leave.status.code)
            put("updatedAtMs", leave.updatedAtMs)
        }
        return try {
            val resp = api.upsertAppSettings(
                payload = listOf(
                    SupabaseAppSettingDto(
                        key = leaveKey(leave.npsn, leave.userId, leave.dateIso),
                        value = json.toString(),
                        updatedBy = updatedBy.take(80),
                        updatedAtMs = leave.updatedAtMs
                    )
                )
            )
            if (!resp.isSuccessful) Result.failure(IllegalStateException("Gagal menyimpan izin (${resp.code()})."))
            else Result.success(leave)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loadSchoolLeaves(npsn: String): Result<List<SchoolTeacherLeave>> = withContext(Dispatchers.IO) {
        val cleanNpsn = NpsnHelper.normalize(npsn)
        if (!NpsnHelper.isValid(cleanNpsn)) return@withContext Result.success(emptyList())
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return@withContext Result.failure(IllegalStateException("Cloud Supabase belum terhubung."))
        return@withContext try {
            val resp = api.getAppSettings(keyFilter = "like.${LEAVE_PREFIX}${cleanNpsn}_*", limit = 200)
            if (!resp.isSuccessful) {
                return@withContext Result.failure(IllegalStateException("Gagal memuat laporan izin (${resp.code()})."))
            }
            val list = resp.body().orEmpty().mapNotNull { row ->
                val obj = runCatching { JSONObject(row.value) }.getOrNull() ?: return@mapNotNull null
                if (NpsnHelper.normalize(obj.optString("npsn")) != cleanNpsn) return@mapNotNull null
                val clsArr = obj.optJSONArray("affectedClasses")
                val classes = mutableListOf<String>()
                if (clsArr != null) {
                    for (i in 0 until clsArr.length()) {
                        clsArr.optString(i).trim().takeIf { it.isNotBlank() }?.let { classes += it }
                    }
                }
                val schArr = obj.optJSONArray("affectedSchedules")
                val schedules = mutableListOf<SchoolLeaveScheduleItem>()
                if (schArr != null) {
                    for (i in 0 until schArr.length()) {
                        val sObj = schArr.optJSONObject(i) ?: continue
                        schedules += SchoolLeaveScheduleItem(
                            startTime = sObj.optString("startTime"),
                            endTime = sObj.optString("endTime"),
                            classroomName = sObj.optString("classroomName"),
                            subject = sObj.optString("subject")
                        )
                    }
                }
                SchoolTeacherLeave(
                    id = obj.optString("id"),
                    npsn = cleanNpsn,
                    userId = obj.optString("userId"),
                    fullName = obj.optString("fullName").ifBlank { "Guru" },
                    roleCode = obj.optString("roleCode").ifBlank { "GURU" },
                    subjectsSummary = obj.optString("subjectsSummary"),
                    dateIso = obj.optString("dateIso"),
                    type = TeacherLeaveType.fromCode(obj.optString("type")),
                    note = obj.optString("note"),
                    affectedClasses = classes,
                    affectedSchedules = schedules,
                    substituteUserId = obj.optString("substituteUserId"),
                    substituteName = obj.optString("substituteName"),
                    status = TeacherLeaveStatus.fromCode(obj.optString("status")),
                    updatedAtMs = obj.optLong("updatedAtMs", 0L)
                )
            }.sortedWith(compareByDescending<SchoolTeacherLeave> { it.dateIso }.thenByDescending { it.updatedAtMs })
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun publishSchoolNotice(
        principal: UserAccount,
        npsn: String,
        title: String,
        message: String
    ): Result<SchoolInternalNotice> = withContext(Dispatchers.IO) {
        val cleanNpsn = NpsnHelper.normalize(npsn)
        if (!NpsnHelper.isValid(cleanNpsn)) {
            return@withContext Result.failure(IllegalArgumentException("NPSN sekolah harus 8 digit angka."))
        }
        val cleanTitle = title.trim().take(120)
        val cleanMsg = message.trim().take(1000)
        if (cleanTitle.isBlank() || cleanMsg.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Judul dan isi pengumuman wajib diisi."))
        }
        val notice = SchoolInternalNotice(
            id = UUID.randomUUID().toString(),
            npsn = cleanNpsn,
            title = cleanTitle,
            message = cleanMsg,
            authorId = principal.id,
            authorName = principal.fullName.take(120),
            createdAtMs = System.currentTimeMillis(),
            readBy = emptyList()
        )
        saveSchoolNotice(notice, principal.fullName)
    }

    suspend fun markSchoolNoticeRead(
        notice: SchoolInternalNotice,
        userId: String
    ): Result<SchoolInternalNotice> = withContext(Dispatchers.IO) {
        if (userId.isBlank() || userId in notice.readBy) return@withContext Result.success(notice)
        val updated = notice.copy(readBy = (notice.readBy + userId).distinct())
        saveSchoolNotice(updated, userId)
    }

    private suspend fun saveSchoolNotice(
        notice: SchoolInternalNotice,
        updatedBy: String
    ): Result<SchoolInternalNotice> {
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return Result.failure(IllegalStateException("Cloud Supabase belum terhubung."))
        val json = JSONObject().apply {
            put("id", notice.id)
            put("npsn", notice.npsn)
            put("title", notice.title)
            put("message", notice.message)
            put("authorId", notice.authorId)
            put("authorName", notice.authorName)
            put("createdAtMs", notice.createdAtMs)
            put("readBy", JSONArray(notice.readBy))
        }
        return try {
            val resp = api.upsertAppSettings(
                payload = listOf(
                    SupabaseAppSettingDto(
                        key = noticeKey(notice.npsn, notice.id),
                        value = json.toString(),
                        updatedBy = updatedBy.take(80),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            )
            if (!resp.isSuccessful) Result.failure(IllegalStateException("Gagal menyimpan pengumuman (${resp.code()})."))
            else Result.success(notice)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loadSchoolNotices(npsn: String): Result<List<SchoolInternalNotice>> = withContext(Dispatchers.IO) {
        val cleanNpsn = NpsnHelper.normalize(npsn)
        if (!NpsnHelper.isValid(cleanNpsn)) return@withContext Result.success(emptyList())
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return@withContext Result.failure(IllegalStateException("Cloud Supabase belum terhubung."))
        return@withContext try {
            val resp = api.getAppSettings(keyFilter = "like.${NOTICE_PREFIX}${cleanNpsn}_*", limit = 100)
            if (!resp.isSuccessful) {
                return@withContext Result.failure(IllegalStateException("Gagal memuat pengumuman sekolah (${resp.code()})."))
            }
            val list = resp.body().orEmpty().mapNotNull { row ->
                val obj = runCatching { JSONObject(row.value) }.getOrNull() ?: return@mapNotNull null
                if (NpsnHelper.normalize(obj.optString("npsn")) != cleanNpsn) return@mapNotNull null
                val rArr = obj.optJSONArray("readBy")
                val readBy = mutableListOf<String>()
                if (rArr != null) {
                    for (i in 0 until rArr.length()) {
                        rArr.optString(i).trim().takeIf { it.isNotBlank() }?.let { readBy += it }
                    }
                }
                SchoolInternalNotice(
                    id = obj.optString("id"),
                    npsn = cleanNpsn,
                    title = obj.optString("title"),
                    message = obj.optString("message"),
                    authorId = obj.optString("authorId"),
                    authorName = obj.optString("authorName").ifBlank { "Kepala Sekolah" },
                    createdAtMs = obj.optLong("createdAtMs", 0L),
                    readBy = readBy.distinct()
                )
            }.sortedByDescending { it.createdAtMs }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
