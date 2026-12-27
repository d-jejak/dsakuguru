package com.example.ai

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.data.remote.SupabaseAppSettingDto
import com.example.data.remote.SupabaseClientFactory
import com.example.model.AccountStatus
import com.example.model.UserAccount
import com.example.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * School-wide & per-teacher daily AI document generation quota policy.
 *
 * - [defaultDailyLimit]: Standard daily document limit for teachers (default = 2, range 1..100).
 * - [adminExempt]: Whether Admin accounts are exempt from the daily teacher limit (default = true).
 * - [perUserLimits]: Optional per-teacher overrides keyed by `userId`:
 *     - positive Int (1..100) = custom daily document limit for that teacher
 *     - [UNLIMITED_OVERRIDE] (-1) = unlimited daily generations for that teacher
 *     - absent key = follows [defaultDailyLimit]
 */
data class DailyAiQuotaPolicy(
    val defaultDailyLimit: Int = DEFAULT_DAILY_LIMIT,
    val adminExempt: Boolean = true,
    val perUserLimits: Map<String, Int> = emptyMap(),
    val updatedBy: String = "",
    val updatedAtMs: Long = 0L,
    val syncedWithCloud: Boolean = false,
    val cloudTableMissing: Boolean = false
) {
    fun effectiveLimitFor(user: UserAccount?): Int {
        if (user == null) return defaultDailyLimit
        if (adminExempt && user.role == UserRole.ADMIN) return UNLIMITED_OVERRIDE
        val override = perUserLimits[user.id]
        return when {
            override == UNLIMITED_OVERRIDE -> UNLIMITED_OVERRIDE
            override != null && override in MIN_DAILY_LIMIT..MAX_DAILY_LIMIT -> override
            else -> defaultDailyLimit.coerceIn(MIN_DAILY_LIMIT, MAX_DAILY_LIMIT)
        }
    }

    fun hasCustomOverride(userId: String): Boolean = perUserLimits.containsKey(userId)

    fun customOverrideFor(userId: String): Int? = perUserLimits[userId]

    fun describeLimitFor(user: UserAccount): String {
        if (adminExempt && user.role == UserRole.ADMIN) {
            return "Tanpa Batas (Admin)"
        }
        val override = perUserLimits[user.id]
        return when {
            override == UNLIMITED_OVERRIDE -> "Tanpa Batas (Khusus)"
            override != null -> "$override dok/hari (Khusus)"
            else -> "$defaultDailyLimit dok/hari (Standar)"
        }
    }

    companion object {
        const val DEFAULT_DAILY_LIMIT = 2
        const val MIN_DAILY_LIMIT = 1
        const val MAX_DAILY_LIMIT = 100
        const val UNLIMITED_OVERRIDE = -1
        val PRESET_LIMITS = listOf(2, 5, 10, 15, 25, 30)
    }
}

/**
 * Snapshot of a teacher's daily AI generation quota usage for UI banners & gating.
 */
data class TeacherDailyQuotaSummary(
    val usedToday: Int = 0,
    val dailyLimit: Int = DailyAiQuotaPolicy.DEFAULT_DAILY_LIMIT,
    val isUnlimited: Boolean = false,
    val isAdminExempt: Boolean = false,
    val isCustomOverride: Boolean = false,
    val resetAtLocalMidnightMillis: Long = TeacherDailyQuotaManager.computeNextLocalMidnightMillis()
) {
    val remaining: Int
        get() = if (isUnlimited) Int.MAX_VALUE else (dailyLimit - usedToday).coerceAtLeast(0)

    val isExhausted: Boolean
        get() = !isUnlimited && usedToday >= dailyLimit

    val progressFraction: Float
        get() = if (isUnlimited || dailyLimit <= 0) 0f else (usedToday.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f)
}

/**
 * Manages per-teacher daily AI document limits (default 2 docs/day, editable by Admin),
 * monotonic local usage tracking (deleting docs does not reset quota), and Cloud Supabase
 * sync (`dsaku_app_settings` + `dsaku_activity_logs` / `perangkat_ajar`) so teachers
 * cannot bypass limits across reinstalls or multiple phones.
 */
object TeacherDailyQuotaManager {

    private const val TAG = "TeacherDailyQuota"
    private const val PREF_NAME = "dsaku_teacher_daily_quota"
    private const val KEY_POLICY_JSON = "quota_policy_json"
    private const val KEY_UPDATED_BY = "quota_updated_by"
    private const val KEY_UPDATED_AT = "quota_updated_at_ms"
    private const val KEY_CLOUD_SYNCED = "quota_cloud_synced"
    private const val KEY_TABLE_MISSING = "quota_table_missing"
    private const val SETTING_KEY_CLOUD = "ai_quota_policy"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    fun startOfTodayLocalMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun computeNextLocalMidnightMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun loadPolicy(context: Context): DailyAiQuotaPolicy {
        val p = prefs(context)
        val raw = p.getString(KEY_POLICY_JSON, null)
        val base = parsePolicyJson(raw)
        return base.copy(
            updatedBy = p.getString(KEY_UPDATED_BY, "").orEmpty(),
            updatedAtMs = p.getLong(KEY_UPDATED_AT, 0L),
            syncedWithCloud = p.getBoolean(KEY_CLOUD_SYNCED, false),
            cloudTableMissing = p.getBoolean(KEY_TABLE_MISSING, false)
        )
    }

    private fun savePolicyLocal(context: Context, policy: DailyAiQuotaPolicy) {
        val json = serializePolicyJson(policy)
        prefs(context).edit()
            .putString(KEY_POLICY_JSON, json)
            .putString(KEY_UPDATED_BY, policy.updatedBy)
            .putLong(KEY_UPDATED_AT, policy.updatedAtMs)
            .putBoolean(KEY_CLOUD_SYNCED, policy.syncedWithCloud)
            .putBoolean(KEY_TABLE_MISSING, policy.cloudTableMissing)
            .apply()
    }

    private fun usagePrefKey(userId: String, dateKey: String): String =
        "used_${userId.trim()}_$dateKey"

    fun getLocalUsageToday(context: Context, userId: String): Int {
        if (userId.isBlank()) return 0
        return prefs(context).getInt(usagePrefKey(userId, todayDateKey()), 0).coerceAtLeast(0)
    }

    fun recordSuccessfulGeneration(context: Context, userId: String): Int {
        if (userId.isBlank()) return 0
        val key = usagePrefKey(userId, todayDateKey())
        val p = prefs(context)
        val next = (p.getInt(key, 0) + 1).coerceAtLeast(1)
        p.edit().putInt(key, next).apply()
        return next
    }

    fun bumpUsageFloorToday(context: Context, userId: String, observedCount: Int): Int {
        if (userId.isBlank() || observedCount <= 0) return getLocalUsageToday(context, userId)
        val key = usagePrefKey(userId, todayDateKey())
        val p = prefs(context)
        val current = p.getInt(key, 0)
        val merged = maxOf(current, observedCount)
        if (merged != current) {
            p.edit().putInt(key, merged).apply()
        }
        return merged
    }

    fun buildSummary(
        context: Context,
        user: UserAccount?,
        policy: DailyAiQuotaPolicy,
        roomDocsCreatedToday: Int = 0
    ): TeacherDailyQuotaSummary {
        val userId = user?.id.orEmpty()
        val localCount = if (userId.isNotBlank()) {
            bumpUsageFloorToday(context, userId, roomDocsCreatedToday)
        } else {
            roomDocsCreatedToday.coerceAtLeast(0)
        }
        val isAdminExempt = user != null && policy.adminExempt && user.role == UserRole.ADMIN
        val effectiveLimit = policy.effectiveLimitFor(user)
        val isUnlimited = effectiveLimit == DailyAiQuotaPolicy.UNLIMITED_OVERRIDE
        return TeacherDailyQuotaSummary(
            usedToday = localCount,
            dailyLimit = if (isUnlimited) policy.defaultDailyLimit else effectiveLimit,
            isUnlimited = isUnlimited,
            isAdminExempt = isAdminExempt,
            isCustomOverride = user != null && policy.hasCustomOverride(user.id),
            resetAtLocalMidnightMillis = computeNextLocalMidnightMillis()
        )
    }

    /**
     * Pulls the latest Admin quota policy from Supabase (`dsaku_app_settings`).
     * Gracefully keeps local policy if offline or if table has not yet been migrated.
     */
    suspend fun syncPolicyFromCloud(context: Context): DailyAiQuotaPolicy = withContext(Dispatchers.IO) {
        val local = loadPolicy(context)
        val api = SupabaseClientFactory.createSuiteApi() ?: return@withContext local
        try {
            val resp = api.getAppSettings(keyFilter = "eq.$SETTING_KEY_CLOUD", limit = 1)
            when {
                resp.isSuccessful -> {
                    val row = resp.body().orEmpty().firstOrNull()
                    if (row != null) {
                        val remotePolicy = parsePolicyJson(row.value).copy(
                            updatedBy = row.updatedBy,
                            updatedAtMs = row.updatedAtMs,
                            syncedWithCloud = true,
                            cloudTableMissing = false
                        )
                        savePolicyLocal(context, remotePolicy)
                        remotePolicy
                    } else {
                        val updated = local.copy(syncedWithCloud = true, cloudTableMissing = false)
                        savePolicyLocal(context, updated)
                        updated
                    }
                }
                resp.code() == 404 -> {
                    val updated = local.copy(syncedWithCloud = false, cloudTableMissing = true)
                    savePolicyLocal(context, updated)
                    updated
                }
                else -> local
            }
        } catch (e: Exception) {
            Log.d(TAG, "Policy cloud sync skipped (offline): ${e.message}")
            local
        }
    }

    /**
     * Updates the global or per-teacher daily AI quota policy (Admin-only) and pushes to Cloud.
     */
    suspend fun savePolicyByAdmin(
        context: Context,
        actor: UserAccount,
        newPolicy: DailyAiQuotaPolicy
    ): Result<Pair<DailyAiQuotaPolicy, String>> = withContext(Dispatchers.IO) {
        if (actor.role != UserRole.ADMIN || actor.status != AccountStatus.APPROVED) {
            return@withContext Result.failure(
                IllegalAccessException("Hanya Admin aktif yang dapat mengatur kuota harian AI.")
            )
        }
        val cleanDefault = newPolicy.defaultDailyLimit.coerceIn(
            DailyAiQuotaPolicy.MIN_DAILY_LIMIT,
            DailyAiQuotaPolicy.MAX_DAILY_LIMIT
        )
        val cleanOverrides = newPolicy.perUserLimits
            .filterKeys { isSafeId(it) }
            .mapValues { (_, v) ->
                if (v == DailyAiQuotaPolicy.UNLIMITED_OVERRIDE) {
                    DailyAiQuotaPolicy.UNLIMITED_OVERRIDE
                } else {
                    v.coerceIn(DailyAiQuotaPolicy.MIN_DAILY_LIMIT, DailyAiQuotaPolicy.MAX_DAILY_LIMIT)
                }
            }

        val now = System.currentTimeMillis()
        var saved = DailyAiQuotaPolicy(
            defaultDailyLimit = cleanDefault,
            adminExempt = newPolicy.adminExempt,
            perUserLimits = cleanOverrides,
            updatedBy = actor.fullName,
            updatedAtMs = now,
            syncedWithCloud = false,
            cloudTableMissing = false
        )

        val api = SupabaseClientFactory.createSuiteApi()
        if (api == null) {
            savePolicyLocal(context, saved)
            return@withContext Result.success(
                saved to "Kuota harian disimpan lokal ($cleanDefault dok/hari). Hubungkan Database agar berlaku ke semua perangkat guru."
            )
        }

        try {
            val dto = SupabaseAppSettingDto(
                key = SETTING_KEY_CLOUD,
                value = serializePolicyJson(saved),
                updatedBy = actor.fullName,
                updatedAtMs = now
            )
            val resp = api.upsertAppSettings(payload = listOf(dto))
            when {
                resp.isSuccessful -> {
                    saved = saved.copy(syncedWithCloud = true, cloudTableMissing = false)
                    savePolicyLocal(context, saved)
                    Result.success(
                        saved to "Pengaturan kuota ($cleanDefault dok/hari) tersimpan & tersinkron ke semua guru."
                    )
                }
                resp.code() == 404 -> {
                    saved = saved.copy(syncedWithCloud = false, cloudTableMissing = true)
                    savePolicyLocal(context, saved)
                    Result.success(
                        saved to "Disimpan di perangkat ini. Jalankan Skrip SQL 14 tabel di Profil agar kuota otomatis sinkron ke semua HP guru."
                    )
                }
                else -> {
                    savePolicyLocal(context, saved)
                    Result.success(
                        saved to "Kuota disimpan lokal ($cleanDefault dok/hari). Sinkron Cloud tertunda (HTTP ${resp.code()})."
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to push quota policy to cloud: ${e.message}")
            savePolicyLocal(context, saved)
            Result.success(
                saved to "Kuota disimpan lokal ($cleanDefault dok/hari). Akan tersinkron saat koneksi stabil."
            )
        }
    }

    /**
     * Automatically assigns the default daily AI quota (2 docs/day) to newly registered users
     * if they do not already have an entry in `perUserLimits`, ensuring new members always start
     * at 2/day regardless of any higher legacy global policy value.
     */
    suspend fun ensureNewUserDefaultDailyLimit(
        context: Context,
        userId: String,
        initialLimit: Int = DailyAiQuotaPolicy.DEFAULT_DAILY_LIMIT
    ) = withContext(Dispatchers.IO) {
        if (!isSafeId(userId)) return@withContext
        val cleanLimit = initialLimit.coerceIn(
            DailyAiQuotaPolicy.MIN_DAILY_LIMIT,
            DailyAiQuotaPolicy.MAX_DAILY_LIMIT
        )
        val latest = syncPolicyFromCloud(context)
        if (latest.perUserLimits.containsKey(userId)) return@withContext

        val updatedOverrides = latest.perUserLimits.toMutableMap().apply {
            this[userId] = cleanLimit
        }
        val now = System.currentTimeMillis()
        val updatedPolicy = latest.copy(
            perUserLimits = updatedOverrides,
            updatedBy = "Sistem (Registrasi Baru)",
            updatedAtMs = now
        )
        savePolicyLocal(context, updatedPolicy)

        val api = SupabaseClientFactory.createSuiteApi() ?: return@withContext
        runCatching {
            api.upsertAppSettings(
                payload = listOf(
                    SupabaseAppSettingDto(
                        key = SETTING_KEY_CLOUD,
                        value = serializePolicyJson(updatedPolicy),
                        updatedBy = updatedPolicy.updatedBy,
                        updatedAtMs = now
                    )
                )
            )
        }.onFailure { err ->
            Log.d(TAG, "Deferred new-user quota sync: ${err.message}")
        }
    }

    /**
     * Queries Cloud Supabase for today's AI generations by this teacher so reinstalling
     * or logging in on another phone cannot bypass the daily limit.
     */
    suspend fun syncTeacherUsageTodayFromCloud(
        context: Context,
        user: UserAccount
    ): Int = withContext(Dispatchers.IO) {
        val startOfToday = startOfTodayLocalMillis()
        var observedMax = getLocalUsageToday(context, user.id)

        val suiteApi = SupabaseClientFactory.createSuiteApi()
        if (suiteApi != null && isSafeId(user.id)) {
            runCatching {
                val resp = suiteApi.getActivityLogs(
                    select = "id",
                    userIdFilter = "eq.${user.id}",
                    actionTypeFilter = "eq.GENERATE_AI",
                    createdAtFilter = "gte.$startOfToday",
                    limit = 150
                )
                if (resp.isSuccessful) {
                    val cloudLogCount = resp.body().orEmpty().size
                    observedMax = maxOf(observedMax, cloudLogCount)
                }
            }
        }

        val perangkatApi = SupabaseClientFactory.createApi()
        if (perangkatApi != null && isSafeId(user.id)) {
            runCatching {
                val resp = perangkatApi.getAllPerangkat(
                    select = "id",
                    ownerUserIdFilter = "eq.${user.id}",
                    createdAtFilter = "gte.$startOfToday",
                    limit = 150
                )
                if (resp.isSuccessful) {
                    val cloudDocCount = resp.body().orEmpty().size
                    observedMax = maxOf(observedMax, cloudDocCount)
                }
            }
        }

        bumpUsageFloorToday(context, user.id, observedMax)
    }

    private fun serializePolicyJson(policy: DailyAiQuotaPolicy): String {
        val root = JSONObject()
        root.put("defaultDailyLimit", policy.defaultDailyLimit)
        root.put("adminExempt", policy.adminExempt)
        val overridesObj = JSONObject()
        policy.perUserLimits.forEach { (userId, limit) ->
            overridesObj.put(userId, limit)
        }
        root.put("perUserLimits", overridesObj)
        return root.toString()
    }

    private fun parsePolicyJson(raw: String?): DailyAiQuotaPolicy {
        if (raw.isNullOrBlank()) return DailyAiQuotaPolicy()
        return runCatching {
            val root = JSONObject(raw)
            val defaultLimit = root.optInt("defaultDailyLimit", DailyAiQuotaPolicy.DEFAULT_DAILY_LIMIT)
                .coerceIn(DailyAiQuotaPolicy.MIN_DAILY_LIMIT, DailyAiQuotaPolicy.MAX_DAILY_LIMIT)
            val adminExempt = root.optBoolean("adminExempt", true)
            val overrides = mutableMapOf<String, Int>()
            val overridesObj = root.optJSONObject("perUserLimits")
            if (overridesObj != null) {
                val keys = overridesObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val v = overridesObj.optInt(key, Int.MIN_VALUE)
                    if (v == DailyAiQuotaPolicy.UNLIMITED_OVERRIDE ||
                        v in DailyAiQuotaPolicy.MIN_DAILY_LIMIT..DailyAiQuotaPolicy.MAX_DAILY_LIMIT
                    ) {
                        overrides[key] = v
                    }
                }
            }
            DailyAiQuotaPolicy(
                defaultDailyLimit = defaultLimit,
                adminExempt = adminExempt,
                perUserLimits = overrides
            )
        }.getOrDefault(DailyAiQuotaPolicy())
    }

    private fun isSafeId(id: String): Boolean =
        id.isNotBlank() && id.length <= 80 && id.all { it.isLetterOrDigit() || it == '-' || it == '_' }

    private fun isSafePostgrestValue(value: String): Boolean =
        value.isNotBlank() && ',' !in value && '(' !in value && ')' !in value && '*' !in value
}
