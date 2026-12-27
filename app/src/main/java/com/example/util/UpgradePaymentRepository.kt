package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.data.remote.SupabaseAppSettingDto
import com.example.data.remote.SupabaseClientFactory
import com.example.model.AccountStatus
import com.example.model.UpgradePackage
import com.example.model.UpgradePaymentConfig
import com.example.model.UpgradePaymentMethod
import com.example.model.UpgradePaymentRequest
import com.example.model.UpgradeRequestStatus
import com.example.model.UserAccount
import com.example.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID

/**
 * Cloud-synchronized repository for semi-automated BRI / QRIS upgrade payments.
 * Stored in Supabase `dsaku_app_settings` (zero extra schema migration required).
 */
object UpgradePaymentRepository {
    private const val TAG = "UpgradePaymentRepo"
    private const val PREFS_NAME = "dsaku_upgrade_payment"
    private const val KEY_LOCAL_CONFIG = "config_json"
    private const val KEY_LOCAL_REQUESTS = "requests_json"
    private const val CLOUD_CONFIG_KEY = "upgrade_payment_config"
    private const val CLOUD_REQUEST_PREFIX = "upgrade_req_"

    private fun requestKey(userId: String): String = "$CLOUD_REQUEST_PREFIX$userId"

    suspend fun loadConfig(context: Context): UpgradePaymentConfig = withContext(Dispatchers.IO) {
        val local = loadLocalConfig(context)
        val api = SupabaseClientFactory.createSuiteApi() ?: return@withContext local
        return@withContext try {
            val resp = api.getAppSettings(keyFilter = "eq.$CLOUD_CONFIG_KEY", limit = 1)
            if (resp.isSuccessful) {
                val raw = resp.body().orEmpty().firstOrNull()?.value.orEmpty()
                if (raw.isNotBlank()) {
                    val parsed = parseConfig(raw)
                    saveLocalConfig(context, parsed)
                    return@withContext parsed
                }
            }
            local
        } catch (e: Exception) {
            Log.d(TAG, "loadConfig offline fallback: ${e.message}")
            local
        }
    }

    suspend fun saveConfigByAdmin(
        context: Context,
        actor: UserAccount,
        config: UpgradePaymentConfig
    ): Result<UpgradePaymentConfig> = withContext(Dispatchers.IO) {
        if (actor.role != UserRole.ADMIN || actor.status != AccountStatus.APPROVED) {
            return@withContext Result.failure(IllegalAccessException("Hanya Admin aktif yang berwenang mengatur pembayaran."))
        }
        val clean = config.copy(
            bankName = config.bankName.trim().ifBlank { "BRI" }.take(30),
            accountNumber = config.accountNumber.filter { it in '0'..'9' || it == ' ' || it == '-' }.take(32),
            accountHolder = config.accountHolder.trim().take(80),
            adminWhatsapp = config.adminWhatsapp.filter { it in '0'..'9' }.take(15),
            memberGroupUrl = config.memberGroupUrl.trim().ifBlank { UpgradePaymentConfig.DEFAULT_MEMBER_GROUP_URL }.take(240),
            note = config.note.trim().take(240),
            updatedBy = actor.fullName.take(80),
            updatedAtMs = System.currentTimeMillis()
        )
        saveLocalConfig(context, clean)
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return@withContext Result.success(clean)
        return@withContext try {
            val resp = api.upsertAppSettings(
                payload = listOf(
                    SupabaseAppSettingDto(
                        key = CLOUD_CONFIG_KEY,
                        value = serializeConfig(clean),
                        updatedBy = clean.updatedBy,
                        updatedAtMs = clean.updatedAtMs
                    )
                )
            )
            if (resp.isSuccessful) Result.success(clean)
            else Result.failure(IllegalStateException("Gagal menyimpan ke cloud (HTTP ${resp.code()}). Data tersimpan lokal."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Tersimpan lokal, gagal sinkron cloud: ${e.message}"))
        }
    }

    suspend fun submitRequest(
        context: Context,
        request: UpgradePaymentRequest
    ): Result<UpgradePaymentRequest> = withContext(Dispatchers.IO) {
        val clean = request.copy(
            id = request.id.ifBlank { UUID.randomUUID().toString() },
            senderName = request.senderName.trim().take(80),
            note = request.note.trim().take(200),
            status = UpgradeRequestStatus.PENDING,
            createdAtMs = System.currentTimeMillis()
        )
        saveLocalRequest(context, clean)
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return@withContext Result.success(clean)
        return@withContext try {
            val resp = api.upsertAppSettings(
                payload = listOf(
                    SupabaseAppSettingDto(
                        key = requestKey(clean.userId),
                        value = serializeRequest(clean),
                        updatedBy = clean.userName.take(80),
                        updatedAtMs = clean.createdAtMs
                    )
                )
            )
            if (resp.isSuccessful) Result.success(clean)
            else Result.success(clean)
        } catch (e: Exception) {
            Log.w(TAG, "submitRequest cloud pending: ${e.message}")
            Result.success(clean)
        }
    }

    suspend fun loadMyLatestRequest(context: Context, userId: String): UpgradePaymentRequest? =
        withContext(Dispatchers.IO) {
            val local = loadLocalRequests(context).firstOrNull { it.userId == userId }
            val api = SupabaseClientFactory.createSuiteApi() ?: return@withContext local
            return@withContext try {
                val resp = api.getAppSettings(keyFilter = "eq.${requestKey(userId)}", limit = 1)
                if (resp.isSuccessful) {
                    val raw = resp.body().orEmpty().firstOrNull()?.value.orEmpty()
                    if (raw.isNotBlank()) {
                        val parsed = parseRequest(raw)
                        if (parsed != null) {
                            saveLocalRequest(context, parsed)
                            return@withContext parsed
                        }
                    }
                }
                local
            } catch (_: Exception) {
                local
            }
        }

    suspend fun loadAllRequestsForAdmin(context: Context): List<UpgradePaymentRequest> =
        withContext(Dispatchers.IO) {
            val local = loadLocalRequests(context)
            val api = SupabaseClientFactory.createSuiteApi() ?: return@withContext local.sortedByDescending { it.createdAtMs }
            return@withContext try {
                val resp = api.getAppSettings(keyFilter = "like.${CLOUD_REQUEST_PREFIX}%", limit = 200)
                if (resp.isSuccessful) {
                    val cloudList = resp.body().orEmpty()
                        .mapNotNull { dto -> runCatching { parseRequest(dto.value) }.getOrNull() }
                    val merged = (cloudList + local)
                        .associateBy { it.userId }
                        .values
                        .sortedWith(
                            compareBy<UpgradePaymentRequest> {
                                when (it.status) {
                                    UpgradeRequestStatus.PENDING -> 0
                                    UpgradeRequestStatus.APPROVED -> 1
                                    UpgradeRequestStatus.REJECTED -> 2
                                }
                            }.thenByDescending { it.createdAtMs }
                        )
                    saveAllLocalRequests(context, merged)
                    return@withContext merged
                }
                local.sortedByDescending { it.createdAtMs }
            } catch (_: Exception) {
                local.sortedByDescending { it.createdAtMs }
            }
        }

    suspend fun reviewRequestByAdmin(
        context: Context,
        actor: UserAccount,
        request: UpgradePaymentRequest,
        newStatus: UpgradeRequestStatus
    ): Result<UpgradePaymentRequest> = withContext(Dispatchers.IO) {
        if (actor.role != UserRole.ADMIN || actor.status != AccountStatus.APPROVED) {
            return@withContext Result.failure(IllegalAccessException("Hanya Admin aktif yang berwenang."))
        }
        val updated = request.copy(
            status = newStatus,
            reviewedBy = actor.fullName.take(80),
            reviewedAtMs = System.currentTimeMillis()
        )
        saveLocalRequest(context, updated)
        val api = SupabaseClientFactory.createSuiteApi()
            ?: return@withContext Result.success(updated)
        return@withContext try {
            val resp = api.upsertAppSettings(
                payload = listOf(
                    SupabaseAppSettingDto(
                        key = requestKey(updated.userId),
                        value = serializeRequest(updated),
                        updatedBy = actor.fullName.take(80),
                        updatedAtMs = updated.reviewedAtMs
                    )
                )
            )
            if (resp.isSuccessful) Result.success(updated)
            else Result.failure(IllegalStateException("Gagal sinkron status ke cloud (HTTP ${resp.code()})."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Gagal sinkron ke cloud: ${e.message}"))
        }
    }

    /**
     * Compresses a selected QRIS image URI into a lightweight Base64 data string (max ~640px).
     */
    fun encodeQrisUriToBase64(context: Context, uri: Uri): String? {
        return runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val maxDim = 640
            val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
            val targetW = (original.width * scale).toInt().coerceAtLeast(1)
            val targetH = (original.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(original, targetW, targetH, true) else original
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            if (scaled !== original) original.recycle()
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$b64"
        }.getOrNull()
    }

    fun decodeBase64Bitmap(dataUriOrRaw: String): Bitmap? {
        if (dataUriOrRaw.isBlank()) return null
        return runCatching {
            val raw = dataUriOrRaw.substringAfter("base64,", dataUriOrRaw)
            val decoded = Base64.decode(raw, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
        }.getOrNull()
    }

    private fun serializeConfig(config: UpgradePaymentConfig): String = JSONObject().apply {
        put("bankName", config.bankName)
        put("accountNumber", config.accountNumber)
        put("accountHolder", config.accountHolder)
        put("adminWhatsapp", config.adminWhatsapp)
        put("qrisImageBase64", config.qrisImageBase64)
        put("memberGroupUrl", config.effectiveMemberGroupUrl)
        put("note", config.note)
        put("updatedBy", config.updatedBy)
        put("updatedAtMs", config.updatedAtMs)
        val pkgArr = JSONArray()
        config.packages.forEach { p ->
            pkgArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("dailyLimit", p.dailyLimit)
                    put("priceRupiah", p.priceRupiah)
                    put("durationLabel", p.durationLabel)
                    put("description", p.description)
                }
            )
        }
        put("packages", pkgArr)
    }.toString()

    private fun parseConfig(raw: String): UpgradePaymentConfig {
        val obj = JSONObject(raw)
        val pkgs = mutableListOf<UpgradePackage>()
        val arr = obj.optJSONArray("packages")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                pkgs += UpgradePackage(
                    id = p.optString("id", "PKG_$i"),
                    name = p.optString("name", "Paket Upgrade"),
                    dailyLimit = p.optInt("dailyLimit", 15),
                    priceRupiah = p.optInt("priceRupiah", 15_000),
                    durationLabel = p.optString("durationLabel", "30 Hari"),
                    description = p.optString("description", "")
                )
            }
        }
        return UpgradePaymentConfig(
            bankName = obj.optString("bankName", "BRI").ifBlank { "BRI" },
            accountNumber = obj.optString("accountNumber", ""),
            accountHolder = obj.optString("accountHolder", ""),
            adminWhatsapp = obj.optString("adminWhatsapp", ""),
            qrisImageBase64 = obj.optString("qrisImageBase64", ""),
            memberGroupUrl = obj.optString("memberGroupUrl", "").ifBlank { UpgradePaymentConfig.DEFAULT_MEMBER_GROUP_URL },
            note = obj.optString("note", UpgradePaymentConfig().note),
            packages = if (pkgs.isNotEmpty()) pkgs else UpgradePackage.defaults,
            updatedBy = obj.optString("updatedBy", ""),
            updatedAtMs = obj.optLong("updatedAtMs", 0L)
        )
    }

    private fun serializeRequest(r: UpgradePaymentRequest): String = JSONObject().apply {
        put("id", r.id)
        put("userId", r.userId)
        put("userName", r.userName)
        put("userEmail", r.userEmail)
        put("schoolName", r.schoolName)
        put("packageId", r.packageId)
        put("packageName", r.packageName)
        put("dailyLimit", r.dailyLimit)
        put("basePriceRupiah", r.basePriceRupiah)
        put("uniqueCode", r.uniqueCode)
        put("totalAmountRupiah", r.totalAmountRupiah)
        put("method", r.method.code)
        put("senderName", r.senderName)
        put("note", r.note)
        put("status", r.status.code)
        put("createdAtMs", r.createdAtMs)
        put("reviewedBy", r.reviewedBy)
        put("reviewedAtMs", r.reviewedAtMs)
    }.toString()

    private fun parseRequest(raw: String): UpgradePaymentRequest? {
        val obj = JSONObject(raw)
        val uid = obj.optString("userId", "")
        if (uid.isBlank()) return null
        return UpgradePaymentRequest(
            id = obj.optString("id", uid),
            userId = uid,
            userName = obj.optString("userName", "Guru"),
            userEmail = obj.optString("userEmail", ""),
            schoolName = obj.optString("schoolName", ""),
            packageId = obj.optString("packageId", "HEMAT_15"),
            packageName = obj.optString("packageName", "Paket Hemat"),
            dailyLimit = obj.optInt("dailyLimit", 15),
            basePriceRupiah = obj.optInt("basePriceRupiah", 15_000),
            uniqueCode = obj.optInt("uniqueCode", 0),
            totalAmountRupiah = obj.optInt("totalAmountRupiah", 15_000),
            method = UpgradePaymentMethod.fromCode(obj.optString("method")),
            senderName = obj.optString("senderName", ""),
            note = obj.optString("note", ""),
            status = UpgradeRequestStatus.fromCode(obj.optString("status")),
            createdAtMs = obj.optLong("createdAtMs", 0L),
            reviewedBy = obj.optString("reviewedBy", ""),
            reviewedAtMs = obj.optLong("reviewedAtMs", 0L)
        )
    }

    private fun saveLocalConfig(context: Context, config: UpgradePaymentConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOCAL_CONFIG, serializeConfig(config))
            .apply()
    }

    private fun loadLocalConfig(context: Context): UpgradePaymentConfig {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LOCAL_CONFIG, null).orEmpty()
        if (raw.isBlank()) return UpgradePaymentConfig()
        return runCatching { parseConfig(raw) }.getOrDefault(UpgradePaymentConfig())
    }

    private fun saveLocalRequest(context: Context, req: UpgradePaymentRequest) {
        val current = loadLocalRequests(context).filterNot { it.userId == req.userId }
        saveAllLocalRequests(context, listOf(req) + current)
    }

    private fun saveAllLocalRequests(context: Context, list: List<UpgradePaymentRequest>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject(serializeRequest(it))) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOCAL_REQUESTS, arr.toString())
            .apply()
    }

    private fun loadLocalRequests(context: Context): List<UpgradePaymentRequest> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LOCAL_REQUESTS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.toString()?.let { s ->
                        parseRequest(s)?.let { add(it) }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
