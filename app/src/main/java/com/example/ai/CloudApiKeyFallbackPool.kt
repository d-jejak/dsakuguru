package com.example.ai

import android.util.Log
import com.example.data.remote.SupabaseClientFactory
import com.example.model.AiModelProbeState
import com.example.model.AiModelProbeStatus
import com.example.util.MarkdownDocumentParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Shared Cloud-synced Gemini API Key pool (reads `dsaku_app_settings.web_ai_service_config`)
 * used ONLY as an automatic backup when Firebase AI Logic hits quota/rate-limit/transient outage.
 * Supports both `AQ.` and legacy `AIza...` keys as well as optional `AI_PROXY_URL`.
 * Never logs raw API key values.
 */
object CloudApiKeyFallbackPool {

    private const val TAG = "CloudApiKeyPool"
    private const val SETTINGS_KEY = "web_ai_service_config"
    const val CLOUD_POOL_MODEL_ID = "cloud-api-pool"

    private const val CACHE_TTL_MS = 5 * 60 * 1000L // 5 minutes
    private const val QUOTA_COOLDOWN_MS = 3 * 60 * 1000L // 3 minutes
    private const val INVALID_KEY_COOLDOWN_MS = 15 * 60 * 1000L // 15 minutes
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 22_000
    private const val PROBE_TIMEOUT_MS = 8_000

    private val FALLBACK_MODELS = listOf(
        "gemini-3.5-flash-lite",
        "gemini-2.5-flash",
        "gemini-4-hydrogen",
        "gemini-3.8-flash"
    )

    data class PoolConfig(
        val apiKeys: List<String> = emptyList(),
        val proxyUrl: String = "",
        val fetchedAtMs: Long = 0L
    ) {
        val isConfigured: Boolean
            get() = apiKeys.isNotEmpty() || proxyUrl.isNotBlank()
    }

    data class PoolProbeResult(
        val status: AiModelProbeStatus,
        val isConfigured: Boolean,
        val isAvailable: Boolean,
        val keyCount: Int,
        val hasProxy: Boolean,
        val latencyMs: Long?
    )

    private val lock = Any()
    private var cachedConfig: PoolConfig = PoolConfig()
    private val keyCooldownUntilMs = mutableMapOf<Int, Long>()
    private var lastHealthyKeyIndex: Int = 0

    private fun cleanSecret(raw: String, prefix: String): String {
        val trimmed = raw.trim()
        val stripped = if (trimmed.startsWith("$prefix=", ignoreCase = true)) {
            trimmed.substring(prefix.length + 1).trim()
        } else {
            trimmed
        }
        return stripped.trim('"', '\'')
    }

    private fun parseKeyList(raw: String): List<String> =
        raw.split(Regex("[\\r\\n,;]+"))
            .map { cleanSecret(it, "GEMINI_API_KEY") }
            .filter { it.isNotBlank() }

    private fun parsePoolJson(jsonString: String): PoolConfig {
        return runCatching {
            val obj = JSONObject(jsonString)
            val collected = LinkedHashSet<String>()

            fun addFromField(name: String) {
                val value = obj.opt(name) ?: return
                when (value) {
                    is JSONArray -> {
                        for (i in 0 until value.length()) {
                            val item = value.optString(i, "")
                            collected.addAll(parseKeyList(item))
                        }
                    }
                    is String -> collected.addAll(parseKeyList(value))
                }
            }

            addFromField("GEMINI_API_KEYS")
            addFromField("GEMINI_API_KEY")
            addFromField("apiKeys")
            addFromField("apiKey")

            val rawProxy = obj.optString("AI_PROXY_URL", "")
                .ifBlank { obj.optString("proxyUrl", "") }
            val proxyUrl = cleanSecret(rawProxy, "AI_PROXY_URL").trimEnd('/')

            PoolConfig(
                apiKeys = collected.toList(),
                proxyUrl = proxyUrl,
                fetchedAtMs = System.currentTimeMillis()
            )
        }.getOrElse {
            Log.w(TAG, "Failed to parse cloud AI config JSON: ${it.message}")
            PoolConfig(fetchedAtMs = System.currentTimeMillis())
        }
    }

    suspend fun getPoolConfig(forceRefresh: Boolean = false): PoolConfig = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cached = synchronized(lock) { cachedConfig }
        if (!forceRefresh && cached.fetchedAtMs > 0L && (now - cached.fetchedAtMs) < CACHE_TTL_MS) {
            return@withContext cached
        }
        val api = SupabaseClientFactory.createSuiteApi() ?: return@withContext cached
        try {
            val resp = api.getAppSettings(keyFilter = "eq.$SETTINGS_KEY", limit = 1)
            if (resp.isSuccessful) {
                val row = resp.body().orEmpty().firstOrNull()
                val parsed = if (row != null && row.value.isNotBlank()) {
                    parsePoolJson(row.value)
                } else {
                    PoolConfig(fetchedAtMs = now)
                }
                synchronized(lock) {
                    cachedConfig = parsed
                    if (lastHealthyKeyIndex >= parsed.apiKeys.size) {
                        lastHealthyKeyIndex = 0
                    }
                }
                Log.i(TAG, "Cloud backup pool synced (keys=${parsed.apiKeys.size}, proxy=${parsed.proxyUrl.isNotBlank()})")
                parsed
            } else {
                cached
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Cloud backup pool fetch skipped: ${e.message}")
            cached
        }
    }

    private fun orderedKeyIndices(total: Int): List<Int> {
        if (total <= 0) return emptyList()
        val now = System.currentTimeMillis()
        val start = synchronized(lock) { lastHealthyKeyIndex.coerceIn(0, total - 1) }
        val rotated = (0 until total).map { offset -> (start + offset) % total }
        val healthy = mutableListOf<Int>()
        val cooling = mutableListOf<Int>()
        synchronized(lock) {
            for (idx in rotated) {
                val until = keyCooldownUntilMs[idx] ?: 0L
                if (until > now) cooling.add(idx) else healthy.add(idx)
            }
        }
        return healthy + cooling
    }

    private fun markKeyHealthy(index: Int) {
        synchronized(lock) {
            lastHealthyKeyIndex = index
            keyCooldownUntilMs.remove(index)
        }
    }

    private fun markKeyCooldown(index: Int, cooldownMs: Long) {
        synchronized(lock) {
            keyCooldownUntilMs[index] = System.currentTimeMillis() + cooldownMs
        }
    }

    /**
     * Streams content through the Cloud API Key pool (or configured proxy) rotating
     * seamlessly through every available key until one succeeds.
     * Returns null if no Cloud backup keys/proxy are configured.
     */
    suspend fun streamFallbackOrNull(
        systemPrompt: String,
        userPrompt: String,
        onReset: () -> Unit,
        onChunk: (String) -> Unit
    ): String? = withContext(Dispatchers.IO) {
        val pool = getPoolConfig(forceRefresh = false)
        if (!pool.isConfigured) return@withContext null

        val useProxy = pool.proxyUrl.isNotBlank()
        val indices = if (useProxy) listOf(0) else orderedKeyIndices(pool.apiKeys.size)
        var lastErr: Exception? = null
        var anyQuotaHit = false

        for (keyIdx in indices) {
            currentCoroutineContext().ensureActive()
            val apiKey = if (useProxy) "" else pool.apiKeys[keyIdx]
            val keyLabel = if (useProxy) "Proxy AI" else "API #${keyIdx + 1}/${pool.apiKeys.size}"

            for (modelId in FALLBACK_MODELS) {
                currentCoroutineContext().ensureActive()
                try {
                    Log.i(TAG, "Trying cloud backup $keyLabel with model $modelId")
                    val text = streamSingleRestCall(
                        apiKey = apiKey,
                        proxyUrl = pool.proxyUrl,
                        modelId = modelId,
                        systemPrompt = systemPrompt,
                        userPrompt = userPrompt,
                        onReset = onReset,
                        onChunk = onChunk
                    )
                    if (text.isNotBlank()) {
                        if (!useProxy) markKeyHealthy(keyIdx)
                        Log.i(TAG, "Cloud backup succeeded via $keyLabel ($modelId)")
                        return@withContext text
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: HttpStatusException) {
                    lastErr = e
                    when (e.code) {
                        401, 403 -> {
                            Log.w(TAG, "Cloud backup $keyLabel rejected (${e.code}); rotating to next key")
                            if (!useProxy) markKeyCooldown(keyIdx, INVALID_KEY_COOLDOWN_MS)
                            break // try next key immediately
                        }
                        429 -> {
                            anyQuotaHit = true
                            Log.w(TAG, "Cloud backup $keyLabel quota limit on $modelId (429)")
                            if (!useProxy) markKeyCooldown(keyIdx, QUOTA_COOLDOWN_MS)
                            // try next model briefly or rotate to next key if proxy
                            if (useProxy) continue else break
                        }
                        else -> {
                            Log.w(TAG, "Cloud backup $keyLabel HTTP ${e.code} on $modelId")
                        }
                    }
                } catch (e: Exception) {
                    lastErr = e
                    Log.w(TAG, "Cloud backup $keyLabel error on $modelId: ${e.message}")
                }
            }
        }

        if (anyQuotaHit) {
            throw IllegalStateException(
                "Seluruh ${if (useProxy) "Proxy AI" else "${pool.apiKeys.size} API Key cadangan Cloud"} sedang limit kuota sementara. Coba lagi beberapa menit lagi.",
                lastErr
            )
        }
        throw IllegalStateException(
            lastErr?.message ?: "Cadangan Cloud API Key belum berhasil merespons.",
            lastErr
        )
    }

    private class HttpStatusException(val code: Int, message: String) : Exception(message)

    private suspend fun streamSingleRestCall(
        apiKey: String,
        proxyUrl: String,
        modelId: String,
        systemPrompt: String,
        userPrompt: String,
        onReset: () -> Unit,
        onChunk: (String) -> Unit
    ): String {
        val useProxy = proxyUrl.isNotBlank()
        val encodedModel = URLEncoder.encode(modelId, "UTF-8")
        val targetUrl = if (useProxy) {
            proxyUrl
        } else {
            "https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:streamGenerateContent?alt=sse"
        }

        val payload = JSONObject().apply {
            if (useProxy) put("model", modelId)
            put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                )
            )
            put("generationConfig", JSONObject().put("temperature", 0.65))
        }.toString()

        val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "text/event-stream, application/json")
            if (!useProxy && apiKey.isNotBlank()) {
                setRequestProperty("x-goog-api-key", apiKey)
            }
        }

        try {
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = runCatching {
                    conn.errorStream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
                }.getOrDefault("")
                throw HttpStatusException(
                    code = code,
                    message = "Cloud AI HTTP $code${if (errBody.isNotBlank()) ": ${errBody.take(180)}" else ""}"
                )
            }

            onReset()
            val accumulated = StringBuilder()
            val contentType = conn.contentType.orEmpty().lowercase()

            if (contentType.contains("application/json")) {
                val rawJson = BufferedReader(InputStreamReader(conn.inputStream, StandardCharsets.UTF_8))
                    .use { it.readText() }
                val delta = extractTextDelta(rawJson)
                if (delta.isNotEmpty()) {
                    accumulated.append(delta)
                    onChunk(MarkdownDocumentParser.sanitizeHtml(accumulated.toString()))
                }
            } else {
                BufferedReader(InputStreamReader(conn.inputStream, StandardCharsets.UTF_8)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        currentCoroutineContext().ensureActive()
                        val trimmed = line.orEmpty().trim()
                        if (!trimmed.startsWith("data:")) continue
                        val jsonStr = trimmed.removePrefix("data:").trim()
                        if (jsonStr.isEmpty() || jsonStr == "[DONE]") continue
                        val delta = extractTextDelta(jsonStr)
                        if (delta.isNotEmpty()) {
                            accumulated.append(delta)
                            onChunk(MarkdownDocumentParser.sanitizeHtml(accumulated.toString()))
                        }
                    }
                }
            }

            val finalClean = MarkdownDocumentParser.sanitizeHtml(accumulated.toString())
            if (finalClean.isBlank()) {
                throw IllegalStateException("Respons Cloud AI kosong.")
            }
            return finalClean
        } finally {
            conn.disconnect()
        }
    }

    private fun extractTextDelta(jsonStr: String): String = runCatching {
        val root = JSONObject(jsonStr)
        val candidates = root.optJSONArray("candidates") ?: return@runCatching ""
        val first = candidates.optJSONObject(0) ?: return@runCatching ""
        val parts = first.optJSONObject("content")?.optJSONArray("parts") ?: return@runCatching ""
        buildString {
            for (i in 0 until parts.length()) {
                val p = parts.optJSONObject(i) ?: continue
                if (p.optBoolean("thought", false)) continue
                val txt = p.optString("text", "")
                if (txt.isNotEmpty()) append(txt)
            }
        }
    }.getOrDefault("")

    /**
     * Zero-token readiness probe for the Admin AI status card.
     */
    suspend fun probePoolStatus(forceRefresh: Boolean = true): PoolProbeResult = withContext(Dispatchers.IO) {
        val pool = getPoolConfig(forceRefresh = forceRefresh)
        val keyCount = pool.apiKeys.size
        val hasProxy = pool.proxyUrl.isNotBlank()

        if (!pool.isConfigured) {
            return@withContext PoolProbeResult(
                status = AiModelProbeStatus(
                    roleLabel = "Cadangan Cloud",
                    modelId = CLOUD_POOL_MODEL_ID,
                    state = AiModelProbeState.UNKNOWN,
                    detail = "Belum ada API Key cadangan di Cloud. Tambahkan di Admin Web agar ikut memutar saat Firebase limit."
                ),
                isConfigured = false,
                isAvailable = false,
                keyCount = 0,
                hasProxy = false,
                latencyMs = null
            )
        }

        if (hasProxy) {
            return@withContext PoolProbeResult(
                status = AiModelProbeStatus(
                    roleLabel = "Cadangan Cloud",
                    modelId = "Proxy AI",
                    state = AiModelProbeState.AVAILABLE,
                    latencyMs = null,
                    detail = "Proxy AI Cloud terhubung dan otomatis aktif saat Firebase limit/gangguan."
                ),
                isConfigured = true,
                isAvailable = true,
                keyCount = keyCount,
                hasProxy = true,
                latencyMs = null
            )
        }

        val indices = orderedKeyIndices(keyCount).take(3)
        var lastCode = 0
        for (idx in indices) {
            currentCoroutineContext().ensureActive()
            val startMs = System.currentTimeMillis()
            val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=5").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = PROBE_TIMEOUT_MS
                readTimeout = PROBE_TIMEOUT_MS
                setRequestProperty("x-goog-api-key", pool.apiKeys[idx])
            }
            try {
                val code = conn.responseCode
                lastCode = code
                if (code in 200..299) {
                    val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                    markKeyHealthy(idx)
                    return@withContext PoolProbeResult(
                        status = AiModelProbeStatus(
                            roleLabel = "Cadangan Cloud",
                            modelId = "$keyCount API Key",
                            state = AiModelProbeState.AVAILABLE,
                            latencyMs = latency,
                            detail = "$keyCount API Key Cloud siap memutar otomatis saat kedua model Firebase limit/gangguan."
                        ),
                        isConfigured = true,
                        isAvailable = true,
                        keyCount = keyCount,
                        hasProxy = false,
                        latencyMs = latency
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.d(TAG, "Cloud backup probe error on API #${idx + 1}: ${e.message}")
            } finally {
                conn.disconnect()
            }
        }

        val isLimit = lastCode == 429
        PoolProbeResult(
            status = AiModelProbeStatus(
                roleLabel = "Cadangan Cloud",
                modelId = "$keyCount API Key",
                state = if (isLimit) AiModelProbeState.LIMITED else AiModelProbeState.ERROR,
                detail = if (isLimit) {
                    "$keyCount API Key Cloud sedang penuh/limit sementara."
                } else {
                    "$keyCount API Key Cloud tidak merespons (HTTP $lastCode). Periksa kunci di Admin Web."
                }
            ),
            isConfigured = true,
            isAvailable = false,
            keyCount = keyCount,
            hasProxy = false,
            latencyMs = null
        )
    }
}
