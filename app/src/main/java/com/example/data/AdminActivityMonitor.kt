package com.example.data

import android.util.Log
import com.example.data.local.TeacherSuiteDao
import com.example.data.remote.SupabaseActivityLogDto
import com.example.data.remote.SupabaseClientFactory
import com.example.model.AdminActivitySnapshot
import com.example.model.FeatureType
import com.example.model.TeacherActivityDigest
import com.example.model.UserActivityItem
import com.example.model.UserActivityType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Collections

private const val TAG = "AdminActivityMonitor"

/**
 * Records lightweight real-time teacher activities to Supabase (`dsaku_activity_logs`)
 * and builds the Admin Activity Monitor snapshot by combining real activity logs
 * with existing cloud records (Perangkat Ajar AI, Journals, Classrooms, Assessments, Users)
 * so Admin sees live usage immediately even before optional SQL table migration.
 */
object AdminActivityMonitor {

    private val localRecentBuffer: MutableList<UserActivityItem> =
        Collections.synchronizedList(mutableListOf())

    private val recentDedupeTimestamps: MutableMap<String, Long> =
        Collections.synchronizedMap(mutableMapOf())

    suspend fun recordActivity(
        item: UserActivityItem,
        throttleKey: String? = null,
        throttleWindowMs: Long = 0L
    ) = withContext(Dispatchers.IO) {
        if (throttleKey != null && throttleWindowMs > 0L) {
            val now = System.currentTimeMillis()
            val last = recentDedupeTimestamps[throttleKey]
            if (last != null && now - last < throttleWindowMs) {
                return@withContext
            }
            recentDedupeTimestamps[throttleKey] = now
        }

        synchronized(localRecentBuffer) {
            localRecentBuffer.add(0, item)
            if (localRecentBuffer.size > 120) {
                localRecentBuffer.subList(120, localRecentBuffer.size).clear()
            }
        }

        val api = SupabaseClientFactory.createSuiteApi() ?: return@withContext
        runCatching {
            api.upsertActivityLogs(payload = listOf(SupabaseActivityLogDto.fromDomain(item)))
        }.onFailure { err ->
            Log.d(TAG, "Activity log cloud push skipped: ${err.message}")
        }
    }

    suspend fun fetchAdminSnapshot(dao: TeacherSuiteDao): AdminActivitySnapshot =
        withContext(Dispatchers.IO) {
            val suiteApi = SupabaseClientFactory.createSuiteApi()
            val perangkatApi = SupabaseClientFactory.createApi()

            val users = dao.getAllUsersOnce().map { it.toDomain() }
            val userById = users.associateBy { it.id }

            val collected = mutableListOf<UserActivityItem>()
            var activityLogTableReady = true
            var cloudReachable = false

            // 1. Add local session buffer first (instant feedback for current device)
            synchronized(localRecentBuffer) {
                collected.addAll(localRecentBuffer)
            }

            // 2. Pull dedicated dsaku_activity_logs from Supabase (if configured & table exists)
            if (suiteApi != null) {
                runCatching {
                    val resp = suiteApi.getActivityLogs(limit = 200)
                    when {
                        resp.isSuccessful -> {
                            cloudReachable = true
                            resp.body().orEmpty().forEach { dto ->
                                collected.add(dto.toDomain())
                            }
                        }
                        resp.code() == 404 -> {
                            activityLogTableReady = false
                        }
                    }
                }.onFailure {
                    Log.w(TAG, "Failed to pull dsaku_activity_logs: ${it.message}")
                }

                // 3. Synthesize recent real activities from existing cloud tables (works immediately!)
                runCatching {
                    val journalsResp = suiteApi.getJournals(limit = 80)
                    if (journalsResp.isSuccessful) {
                        cloudReachable = true
                        journalsResp.body().orEmpty().forEach { j ->
                            val owner = userById[j.ownerUserId]
                            collected.add(
                                UserActivityItem(
                                    id = "journal_${j.id}",
                                    userId = j.ownerUserId,
                                    userName = owner?.fullName ?: "Guru",
                                    userEmail = owner?.email.orEmpty(),
                                    schoolName = owner?.schoolName.orEmpty(),
                                    type = UserActivityType.JURNAL,
                                    title = "Menulis Jurnal ${j.subject}",
                                    detail = "${j.classroomName} • ${j.topic.ifBlank { j.dateIso }}",
                                    createdAt = j.createdAtMs
                                )
                            )
                        }
                    }
                }

                runCatching {
                    val classResp = suiteApi.getClassrooms(limit = 80)
                    if (classResp.isSuccessful) {
                        cloudReachable = true
                        classResp.body().orEmpty().forEach { c ->
                            val owner = userById[c.ownerUserId]
                            collected.add(
                                UserActivityItem(
                                    id = "class_${c.id}",
                                    userId = c.ownerUserId,
                                    userName = owner?.fullName ?: c.homeroomTeacher.ifBlank { "Guru" },
                                    userEmail = owner?.email.orEmpty(),
                                    schoolName = owner?.schoolName.orEmpty(),
                                    type = UserActivityType.KELAS,
                                    title = "Membuat Kelas ${c.name}",
                                    detail = "${c.jenjangCode} ${c.gradeLevel} • ${c.subjectFocus}",
                                    createdAt = c.createdAtMs
                                )
                            )
                        }
                    }
                }

                runCatching {
                    val formResp = suiteApi.getFormativeAssessments(limit = 60)
                    if (formResp.isSuccessful) {
                        cloudReachable = true
                        formResp.body().orEmpty().forEach { f ->
                            val owner = userById[f.ownerUserId]
                            collected.add(
                                UserActivityItem(
                                    id = "formative_${f.id}",
                                    userId = f.ownerUserId,
                                    userName = owner?.fullName ?: "Guru",
                                    userEmail = owner?.email.orEmpty(),
                                    schoolName = owner?.schoolName.orEmpty(),
                                    type = UserActivityType.PENILAIAN,
                                    title = "Asesmen Formatif: ${f.title}",
                                    detail = "${f.classroomName} • ${f.subject}",
                                    createdAt = f.createdAtMs
                                )
                            )
                        }
                    }
                }

                runCatching {
                    val sumResp = suiteApi.getSummativeAssessments(limit = 60)
                    if (sumResp.isSuccessful) {
                        cloudReachable = true
                        sumResp.body().orEmpty().forEach { s ->
                            val owner = userById[s.ownerUserId]
                            collected.add(
                                UserActivityItem(
                                    id = "summative_${s.id}",
                                    userId = s.ownerUserId,
                                    userName = owner?.fullName ?: "Guru",
                                    userEmail = owner?.email.orEmpty(),
                                    schoolName = owner?.schoolName.orEmpty(),
                                    type = UserActivityType.PENILAIAN,
                                    title = "Nilai Sumatif: ${s.title}",
                                    detail = "${s.classroomName} • ${s.subject}",
                                    createdAt = s.createdAtMs
                                )
                            )
                        }
                    }
                }
            }

            // 4. Pull latest AI-generated Perangkat Ajar across all teachers from Supabase
            if (perangkatApi != null) {
                runCatching {
                    val docsResp = perangkatApi.getAllPerangkat(limit = 300)
                    if (docsResp.isSuccessful) {
                        cloudReachable = true
                        docsResp.body().orEmpty().forEach { dto ->
                            val d = dto.toDomain()
                            if (d.id.isBlank()) return@forEach
                            val ownerId = d.ownerUserId.trim()
                            val matchedUser = if (ownerId.isNotBlank()) userById[ownerId] else null
                            val feature = d.featureType
                            collected.add(
                                UserActivityItem(
                                    id = "ai_doc_${d.id}",
                                    userId = ownerId.ifBlank { d.namaGuru.trim().lowercase() },
                                    userName = matchedUser?.fullName?.ifBlank { null } ?: d.namaGuru.ifBlank { "Guru" },
                                    userEmail = matchedUser?.email.orEmpty(),
                                    schoolName = matchedUser?.schoolName?.ifBlank { null } ?: d.namaSekolah,
                                    type = UserActivityType.GENERATE_AI,
                                    title = "Generate ${feature.shortLabel}: ${d.mapel}",
                                    detail = "${d.kelas} • ${d.topik}",
                                    createdAt = d.createdAt
                                )
                            )
                        }
                    }
                }
            }

            // 5. Add teacher account registrations (from synced Room users)
            users.forEach { u ->
                if (u.createdAt > 0L) {
                    collected.add(
                        UserActivityItem(
                            id = "reg_${u.id}",
                            userId = u.id,
                            userName = u.fullName,
                            userEmail = u.email,
                            schoolName = u.schoolName,
                            type = UserActivityType.REGISTRASI,
                            title = "Pendaftaran Akun (${u.role.label})",
                            detail = "${u.schoolName.ifBlank { u.email }} • Status: ${u.status.label}",
                            createdAt = u.createdAt
                        )
                    )
                }
            }

            // Deduplicate: keep unique IDs and merge near-duplicate events (e.g., direct log + synthesized doc)
            val byId = LinkedHashMap<String, UserActivityItem>()
            for (item in collected.filter { it.createdAt > 0L }.sortedByDescending { it.createdAt }) {
                if (!byId.containsKey(item.id)) {
                    val nearDup = byId.values.any { existing ->
                        existing.type == item.type &&
                            existing.userId == item.userId &&
                            existing.title.equals(item.title, ignoreCase = true) &&
                            kotlin.math.abs(existing.createdAt - item.createdAt) < 120_000L
                    }
                    if (!nearDup) {
                        byId[item.id] = item
                    }
                }
            }

            val finalItems = byId.values
                .sortedByDescending { it.createdAt }
                .take(200)

            val startOfToday = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val todayItems = finalItems.filter { it.createdAt >= startOfToday }
            val activeTeachersToday = todayItems
                .map { it.userId.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .size

            val digests = finalItems
                .groupBy { item -> item.userId.trim().ifBlank { item.userName.trim().lowercase() } }
                .map { (key, list) ->
                    val latest = list.maxByOrNull { it.createdAt } ?: list.first()
                    val canonicalUser = userById[key]
                    TeacherActivityDigest(
                        userKey = key,
                        userName = canonicalUser?.fullName?.ifBlank { null } ?: latest.userName.ifBlank { "Guru" },
                        schoolName = canonicalUser?.schoolName?.ifBlank { null } ?: latest.schoolName,
                        totalActions = list.size,
                        aiGenerateCount = list.count { it.type == UserActivityType.GENERATE_AI },
                        lastActiveAt = latest.createdAt
                    )
                }
                .sortedByDescending { it.lastActiveAt }
                .take(30)

            val note = when {
                suiteApi == null -> "Menampilkan aktivitas lokal (Cloud Supabase belum terhubung)."
                !cloudReachable -> "Mode offline — menampilkan data tersimpan terakhir."
                !activityLogTableReady ->
                    "Menampilkan aktivitas dari Perangkat AI, Jurnal, Kelas, Nilai & Akun. Jalankan Skrip SQL terbaru (14 tabel) di Profil agar log Login & Presensi real-time ikut tercatat."
                else -> "Terhubung real-time ke Cloud Supabase."
            }

            AdminActivitySnapshot(
                items = finalItems,
                teacherDigests = digests,
                todayCount = todayItems.size,
                activeTeachersToday = activeTeachersToday,
                aiGenerationsTotal = finalItems.count { it.type == UserActivityType.GENERATE_AI },
                activityLogTableReady = activityLogTableReady,
                lastRefreshedAt = System.currentTimeMillis(),
                statusNote = note
            )
        }
}
