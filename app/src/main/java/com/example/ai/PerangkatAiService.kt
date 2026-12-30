package com.example.ai

import android.util.Log
import com.example.model.AiHealthCheckState
import com.example.model.AiModelProbeState
import com.example.model.AiModelProbeStatus
import com.example.model.CurriculumData
import com.example.model.FeatureType
import com.example.model.GenerationRequest
import com.example.model.JenjangPendidikan
import com.example.util.MarkdownDocumentParser
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withTimeout

private const val TAG = "PerangkatAiService"
private const val PRIMARY_MODEL_ID = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_ID = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val PRIMARY_PROBE_TIMEOUT_MS = 25_000L
private const val FALLBACK_PROBE_TIMEOUT_MS = 15_000L
private const val TRANSIENT_COOLDOWN_MS = 120_000L
private const val QUOTA_COOLDOWN_MS = 180_000L
private const val MAX_COOLDOWN_MS = 300_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class PerangkatAiService {

    private val systemPromptText = """
        Anda adalah pakar kurikulum pendidikan dasar dan menengah Indonesia (Kurikulum Merdeka SD, SMP, SMA & SMK standar 2026 serta pendekatan Pembelajaran Mendalam / Deep Learning).
        Tugas Anda menyusun perangkat pembelajaran Guru SD (Kelas 1-6, Fase A/B/C, 35 menit/JP), Guru SMP (Kelas 7-9, Fase D, 40 menit/JP), Guru SMA (Kelas 10-12, Fase E/F, 45 menit/JP), dan Guru SMK (Kelas 10-12, Fase E/F, 45 menit/JP) yang TERSUSUN SANGAT RAPI DAN SIAP CETAK (untuk ekspor Word .docx dan PDF A4):
        1. Mulai langsung dari isi dokumen resmi tanpa kata pengantar percakapan (jangan tulis "Halo", "Berikut ini...", atau emoji).
        2. Gunakan struktur hierarki resmi yang rapi dengan Markdown murni: # untuk judul bagian utama, ## untuk subbagian (A., B., C., dst.), ### untuk rincian, serta daftar bernomor/poin (-) yang sistematis.
        3. Gunakan tabel Markdown standar (| Kolom 1 | Kolom 2 |) untuk rincian yang cocok berbentuk tabel seperti Langkah Pembelajaran & Alokasi Waktu, Silabus ATP Plus, Kisi-Kisi Soal, Rubrik Penilaian, PROTA, dan PROSEM.
        4. DILARANG KERAS menggunakan tag atau kode HTML apa pun di seluruh dokumen (JANGAN pernah menulis <br>, <br/>, <p>, <b>, <i>, <u>, <ul>, <li>, <ol>, <table>, <tr>, <td>, <div>, <span>, <hr>, <h1>-<h6>, <sup>, <sub>, maupun entitas HTML seperti &nbsp; atau &amp;). Di dalam sel tabel Markdown, pisahkan poin dengan tanda titik koma (;) atau penomoran biasa dalam satu baris tanpa <br>.
        5. Khusus PERANGKAT PEMBELAJARAN (RPP, Modul Ajar, Silabus, ATP, LKPD, Soal, dll.): JANGAN menulis ulang kop surat atau blok tanda tangan ASCII karena sistem ekspor otomatis menempelkannya. Khusus DOKUMEN TATA NASKAH DINAS KEPALA SEKOLAH (SK Sekolah, Surat Dinas, Surat Tugas, Surat Keterangan, SKL, Dispensasi, Kuasa, Berita Acara): JANGAN menulis kop surat sekolah di baris paling atas (sistem cetak akan menempelkan Kop Surat resmi otomatis), tetapi WAJIB menyusun judul resmi, konsideran/metadata surat, diktum/isi, blok penetapan tanggal, tanda tangan Kepala Sekolah tunggal (atau kedua pihak khusus Kuasa/Berita Acara), tembusan, dan Lampiran sesuai Tata Naskah Dinas yang diminta pada instruksi.
        6. Sesuaikan kedalaman materi, gaya bahasa, dan kompleksitas HOTS dengan jenjang (SD konkret & ramah anak; SMP analitis, kontekstual, kritis & kolaboratif; SMA kritis mendalam, berbasis riset/bukti, dan berorientasi kesiapan studi lanjut; SMK aplikatif vokasional, berstandar industri/DUDIKA, K3LH, Teaching Factory, dan berorientasi kesiapan Bekerja, Melanjutkan, & Wirausaha/BMW).
    """.trimIndent()

    private val systemPrompt = content {
        text(systemPromptText)
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                temperature = 0.65f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = PRIMARY_MODEL_ID, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = FALLBACK_MODEL_ID, level = ThinkingLevel.MINIMAL)
    }

    private fun createHealthProbeModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0f
                maxOutputTokens = 512
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryProbeModel by lazy {
        createHealthProbeModel(PRIMARY_MODEL_ID, ThinkingLevel.LOW)
    }
    private val fallbackProbeModel by lazy {
        createHealthProbeModel(FALLBACK_MODEL_ID, ThinkingLevel.MINIMAL)
    }

    private data class ModelHealthRecord(
        val consecutiveFailures: Int = 0,
        val cooldownUntilMs: Long = 0L,
        val lastLatencyMs: Long? = null,
        val lastErrorWasQuota: Boolean = false
    )

    private val healthLock = Any()
    private val modelHealthMap = mutableMapOf<String, ModelHealthRecord>()

    private fun recordModelSuccess(modelId: String, latencyMs: Long) {
        synchronized(healthLock) {
            modelHealthMap[modelId] = ModelHealthRecord(
                consecutiveFailures = 0,
                cooldownUntilMs = 0L,
                lastLatencyMs = latencyMs.coerceAtLeast(1L),
                lastErrorWasQuota = false
            )
        }
    }

    private fun recordModelFailure(modelId: String, isQuotaError: Boolean) {
        val now = System.currentTimeMillis()
        synchronized(healthLock) {
            val prev = modelHealthMap[modelId] ?: ModelHealthRecord()
            val failures = prev.consecutiveFailures + 1
            val baseCooldown = if (isQuotaError) QUOTA_COOLDOWN_MS else TRANSIENT_COOLDOWN_MS
            val multiplier = failures.coerceAtMost(3)
            val cooldownMs = (baseCooldown * multiplier / 2L).coerceIn(baseCooldown, MAX_COOLDOWN_MS)
            modelHealthMap[modelId] = ModelHealthRecord(
                consecutiveFailures = failures,
                cooldownUntilMs = now + cooldownMs,
                lastLatencyMs = prev.lastLatencyMs,
                lastErrorWasQuota = isQuotaError
            )
        }
    }

    private fun isModelCoolingDown(modelId: String, nowMs: Long = System.currentTimeMillis()): Boolean =
        synchronized(healthLock) {
            val record = modelHealthMap[modelId] ?: return@synchronized false
            record.cooldownUntilMs > nowMs
        }

    private fun remainingCooldownMinutesLabel(modelId: String, nowMs: Long = System.currentTimeMillis()): String {
        val remainingMs = synchronized(healthLock) {
            val record = modelHealthMap[modelId] ?: return@synchronized 0L
            (record.cooldownUntilMs - nowMs).coerceAtLeast(0L)
        }
        val seconds = (remainingMs / 1000L).coerceAtLeast(0L)
        val minutes = ((seconds + 59L) / 60L).coerceAtLeast(1L)
        return "~$minutes menit"
    }

    private data class SingleProbeOutcome(
        val status: AiModelProbeStatus,
        val error: Exception? = null,
        val isQuotaError: Boolean = false
    )

    private suspend fun probeSingleModel(
        roleLabel: String,
        modelId: String,
        model: GenerativeModel,
        timeoutMs: Long,
        readyDetail: String
    ): SingleProbeOutcome {
        val startMs = System.currentTimeMillis()
        val timeoutSeconds = (timeoutMs / 1000L).coerceAtLeast(1L)
        return try {
            val firstTextChunk = withTimeout(timeoutMs) {
                model.generateContentStream("Balas singkat: OK")
                    .firstOrNull { !it.text.isNullOrEmpty() }
            }
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            if (firstTextChunk == null) {
                Log.w(TAG, "Admin AI health probe returned empty response for $modelId after ${elapsed}ms")
                SingleProbeOutcome(
                    status = AiModelProbeStatus(
                        roleLabel = roleLabel,
                        modelId = modelId,
                        state = AiModelProbeState.ERROR,
                        detail = "Model tidak mengirim respons teks."
                    )
                )
            } else {
                Log.i(TAG, "Admin AI health probe succeeded for $modelId in ${elapsed}ms")
                SingleProbeOutcome(
                    status = AiModelProbeStatus(
                        roleLabel = roleLabel,
                        modelId = modelId,
                        state = AiModelProbeState.AVAILABLE,
                        latencyMs = elapsed,
                        detail = readyDetail
                    )
                )
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Admin AI health probe timed out for $modelId after ${timeoutMs}ms", e)
                SingleProbeOutcome(
                    status = AiModelProbeStatus(
                        roleLabel = roleLabel,
                        modelId = modelId,
                        state = AiModelProbeState.ERROR,
                        detail = "Waktu respons habis (>$timeoutSeconds detik)."
                    ),
                    error = e
                )
            } else {
                throw e
            }
        } catch (e: Exception) {
            val isQuota = AiQuotaHelper.isQuotaOrRateLimitError(e)
            Log.w(TAG, "Admin AI health probe failed for $modelId", e)
            SingleProbeOutcome(
                status = AiModelProbeStatus(
                    roleLabel = roleLabel,
                    modelId = modelId,
                    state = if (isQuota) AiModelProbeState.LIMITED else AiModelProbeState.ERROR,
                    detail = if (isQuota) {
                        "Kuota/limit permintaan tercapai."
                    } else {
                        e.localizedMessage?.take(90) ?: "Gagal terhubung ke model."
                    }
                ),
                error = e,
                isQuotaError = isQuota
            )
        }
    }

    /**
     * Lightweight sequential probe for Admin to verify both fallback and primary
     * Firebase AI Logic models. Runs the fast MINIMAL-thinking fallback model first
     * to warm up TLS and App Check without competing against the primary LOW-thinking
     * model, and checks first streamed text token with realistic per-model timeouts.
     */
    suspend fun checkAiQuotaHealth(): AiHealthCheckState {
        val fallback = probeSingleModel(
            roleLabel = "Model Cadangan",
            modelId = FALLBACK_MODEL_ID,
            model = fallbackProbeModel,
            timeoutMs = FALLBACK_PROBE_TIMEOUT_MS,
            readyDetail = "Siap saling melengkapi & otomatis aktif saat Model Utama padat/limit."
        )
        val primary = probeSingleModel(
            roleLabel = "Model Utama",
            modelId = PRIMARY_MODEL_ID,
            model = primaryProbeModel,
            timeoutMs = PRIMARY_PROBE_TIMEOUT_MS,
            readyDetail = "Prioritas utama generate perangkat ajar."
        )

        // Feed explicit Admin probe results directly into the adaptive circuit breaker
        // so teacher generation immediately skips a slow/unavailable model with zero wasted wait.
        when (fallback.status.state) {
            AiModelProbeState.AVAILABLE ->
                recordModelSuccess(FALLBACK_MODEL_ID, fallback.status.latencyMs ?: 1L)
            AiModelProbeState.LIMITED ->
                recordModelFailure(FALLBACK_MODEL_ID, isQuotaError = true)
            AiModelProbeState.ERROR -> {
                val err = fallback.error
                if (err == null || err is TimeoutCancellationException || isTransientAiFailure(err)) {
                    recordModelFailure(FALLBACK_MODEL_ID, isQuotaError = false)
                }
            }
            AiModelProbeState.UNKNOWN -> Unit
        }
        when (primary.status.state) {
            AiModelProbeState.AVAILABLE ->
                recordModelSuccess(PRIMARY_MODEL_ID, primary.status.latencyMs ?: 1L)
            AiModelProbeState.LIMITED ->
                recordModelFailure(PRIMARY_MODEL_ID, isQuotaError = true)
            AiModelProbeState.ERROR -> {
                val err = primary.error
                if (err == null || err is TimeoutCancellationException || isTransientAiFailure(err)) {
                    recordModelFailure(PRIMARY_MODEL_ID, isQuotaError = false)
                }
            }
            AiModelProbeState.UNKNOWN -> Unit
        }

        val nowMs = System.currentTimeMillis()
        val displayPrimary = if (
            primary.status.state != AiModelProbeState.AVAILABLE &&
            fallback.status.state == AiModelProbeState.AVAILABLE &&
            isModelCoolingDown(PRIMARY_MODEL_ID, nowMs)
        ) {
            val cooldownText = remainingCooldownMinutesLabel(PRIMARY_MODEL_ID, nowMs)
            primary.status.copy(
                detail = "${primary.status.detail} Pendinginan $cooldownText, lalu dicoba ulang otomatis."
            )
        } else {
            primary.status
        }
        val displayFallback = if (
            fallback.status.state == AiModelProbeState.AVAILABLE &&
            primary.status.state != AiModelProbeState.AVAILABLE
        ) {
            fallback.status.copy(
                detail = "Mode adaptif aktif: melayani langsung tanpa menunggu Model Utama."
            )
        } else if (
            fallback.status.state != AiModelProbeState.AVAILABLE &&
            primary.status.state == AiModelProbeState.AVAILABLE &&
            isModelCoolingDown(FALLBACK_MODEL_ID, nowMs)
        ) {
            val cooldownText = remainingCooldownMinutesLabel(FALLBACK_MODEL_ID, nowMs)
            fallback.status.copy(
                detail = "${fallback.status.detail} Pendinginan $cooldownText, lalu dicoba ulang otomatis."
            )
        } else {
            fallback.status
        }

        val cloudPool = CloudApiKeyFallbackPool.probePoolStatus(forceRefresh = true)
        val cloudSuffix = when {
            cloudPool.isAvailable && cloudPool.hasProxy -> " Cadangan Proxy AI Cloud juga siap aktif."
            cloudPool.isAvailable -> " Cadangan ${cloudPool.keyCount} API Key Cloud siap memutar otomatis."
            cloudPool.isConfigured -> " Cadangan ${cloudPool.keyCount} API Key Cloud terdeteksi namun sedang gangguan/limit."
            else -> ""
        }
        val statuses = buildList {
            add(displayPrimary)
            add(displayFallback)
            add(cloudPool.status)
        }
        val checkedAt = nowMs

        return when {
            primary.status.state == AiModelProbeState.AVAILABLE -> {
                val note = when (fallback.status.state) {
                    AiModelProbeState.AVAILABLE ->
                        "Kedua model aktif dan saling melengkapi otomatis saat salah satu padat atau limit.$cloudSuffix"
                    AiModelProbeState.LIMITED ->
                        "Model utama normal dan aktif. Model cadangan sedang pendinginan limit sementara.$cloudSuffix"
                    else ->
                        "Model utama normal dan aktif. Model cadangan sedang gangguan/lambat saat dicek.$cloudSuffix"
                }
                AiHealthCheckState.Available(
                    modelLabel = "Model Utama (Aktif)",
                    latencyMs = primary.status.latencyMs ?: 1L,
                    checkedAtMillis = checkedAt,
                    primaryLimitedFallbackActive = false,
                    note = note,
                    modelStatuses = statuses
                )
            }
            fallback.status.state == AiModelProbeState.AVAILABLE -> {
                val primaryLimited = primary.isQuotaError
                val cooldownText = remainingCooldownMinutesLabel(PRIMARY_MODEL_ID, nowMs)
                AiHealthCheckState.Available(
                    modelLabel = "Mode Cadangan (Aktif)",
                    latencyMs = fallback.status.latencyMs ?: 1L,
                    checkedAtMillis = checkedAt,
                    primaryLimitedFallbackActive = primaryLimited,
                    note = if (primaryLimited) {
                        "Model utama sedang penuh/limit, permintaan guru otomatis langsung dilayani Model Cadangan.$cloudSuffix Model utama dicoba ulang otomatis setelah $cooldownText."
                    } else {
                        "Model utama sedang gangguan/lambat, permintaan guru otomatis langsung dilayani Model Cadangan tanpa jeda tunggu.$cloudSuffix Model utama dicoba ulang otomatis setelah $cooldownText."
                    },
                    modelStatuses = statuses
                )
            }
            cloudPool.isAvailable -> {
                val poolLabel = if (cloudPool.hasProxy) "Cadangan Cloud (Proxy AI)" else "Cadangan Cloud (${cloudPool.keyCount} API Key)"
                AiHealthCheckState.Available(
                    modelLabel = poolLabel,
                    latencyMs = cloudPool.latencyMs ?: 1L,
                    checkedAtMillis = checkedAt,
                    primaryLimitedFallbackActive = true,
                    note = "Kedua model Firebase sedang penuh/limit, sehingga Android otomatis beralih memutar ${if (cloudPool.hasProxy) "Proxy AI Cloud" else "${cloudPool.keyCount} API Key dari Cloud"}.",
                    modelStatuses = statuses
                )
            }
            fallback.isQuotaError && fallback.error != null -> {
                val quotaEx = AiQuotaHelper.buildQuotaException(fallback.error)
                AiHealthCheckState.Limited(
                    status = quotaEx.status,
                    checkedAtMillis = checkedAt,
                    modelStatuses = statuses
                )
            }
            primary.isQuotaError && primary.error != null -> {
                val quotaEx = AiQuotaHelper.buildQuotaException(primary.error)
                AiHealthCheckState.Limited(
                    status = quotaEx.status,
                    checkedAtMillis = checkedAt,
                    modelStatuses = statuses
                )
            }
            else -> {
                AiHealthCheckState.Error(
                    message = primary.error?.localizedMessage
                        ?: fallback.error?.localizedMessage
                        ?: "Tidak dapat memeriksa status AI. Cek koneksi internet Anda.",
                    checkedAtMillis = checkedAt,
                    modelStatuses = statuses
                )
            }
        }
    }

    /**
     * Probes a single Firebase AI Logic model on demand (Admin per-model check button),
     * feeds the result into the adaptive circuit breaker, and preserves the other model's
     * most recent status so both cards stay coherent.
     */
    suspend fun checkSingleModelHealth(
        modelId: String,
        previousStatuses: List<AiModelProbeStatus>
    ): AiHealthCheckState {
        val isCloudPoolTarget = modelId == CloudApiKeyFallbackPool.CLOUD_POOL_MODEL_ID ||
            previousStatuses.any { it.roleLabel == "Cadangan Cloud" && it.modelId == modelId }
        val isPrimaryTarget = modelId == PRIMARY_MODEL_ID
        val outcome = if (isCloudPoolTarget) {
            SingleProbeOutcome(
                status = AiModelProbeStatus(
                    roleLabel = "Cadangan Cloud",
                    modelId = modelId,
                    state = AiModelProbeState.UNKNOWN,
                    detail = ""
                )
            )
        } else if (isPrimaryTarget) {
            probeSingleModel(
                roleLabel = "Model Utama",
                modelId = PRIMARY_MODEL_ID,
                model = primaryProbeModel,
                timeoutMs = PRIMARY_PROBE_TIMEOUT_MS,
                readyDetail = "Prioritas utama generate perangkat ajar."
            )
        } else {
            probeSingleModel(
                roleLabel = "Model Cadangan",
                modelId = FALLBACK_MODEL_ID,
                model = fallbackProbeModel,
                timeoutMs = FALLBACK_PROBE_TIMEOUT_MS,
                readyDetail = "Siap saling melengkapi & otomatis aktif saat Model Utama padat/limit."
            )
        }

        if (!isCloudPoolTarget) {
            when (outcome.status.state) {
                AiModelProbeState.AVAILABLE ->
                    recordModelSuccess(modelId, outcome.status.latencyMs ?: 1L)
                AiModelProbeState.LIMITED ->
                    recordModelFailure(modelId, isQuotaError = true)
                AiModelProbeState.ERROR -> {
                    val err = outcome.error
                    if (err == null || err is TimeoutCancellationException || isTransientAiFailure(err)) {
                        recordModelFailure(modelId, isQuotaError = false)
                    }
                }
                AiModelProbeState.UNKNOWN -> Unit
            }
        }

        val nowMs = System.currentTimeMillis()
        val prevPrimary = previousStatuses.firstOrNull { it.modelId == PRIMARY_MODEL_ID }
            ?: AiModelProbeStatus(
                roleLabel = "Model Utama",
                modelId = PRIMARY_MODEL_ID,
                state = AiModelProbeState.UNKNOWN,
                detail = "Prioritas utama generate perangkat ajar."
            )
        val prevFallback = previousStatuses.firstOrNull { it.modelId == FALLBACK_MODEL_ID }
            ?: AiModelProbeStatus(
                roleLabel = "Model Cadangan",
                modelId = FALLBACK_MODEL_ID,
                state = AiModelProbeState.UNKNOWN,
                detail = "Otomatis aktif saat Model Utama padat/limit."
            )
        val prevCloud = previousStatuses.firstOrNull { it.roleLabel == "Cadangan Cloud" }

        if (modelId == CloudApiKeyFallbackPool.CLOUD_POOL_MODEL_ID || modelId == prevCloud?.modelId) {
            val cloudPool = CloudApiKeyFallbackPool.probePoolStatus(forceRefresh = true)
            val statuses = listOf(prevPrimary, prevFallback, cloudPool.status)
            return when {
                cloudPool.isAvailable -> AiHealthCheckState.Available(
                    modelLabel = if (cloudPool.hasProxy) "Cadangan Cloud (Proxy AI)" else "Cadangan Cloud (${cloudPool.keyCount} API Key)",
                    latencyMs = cloudPool.latencyMs ?: 1L,
                    checkedAtMillis = nowMs,
                    primaryLimitedFallbackActive = prevPrimary.state != AiModelProbeState.AVAILABLE,
                    note = cloudPool.status.detail,
                    modelStatuses = statuses
                )
                !cloudPool.isConfigured -> AiHealthCheckState.Error(
                    message = cloudPool.status.detail,
                    checkedAtMillis = nowMs,
                    modelStatuses = statuses
                )
                else -> AiHealthCheckState.Error(
                    message = cloudPool.status.detail,
                    checkedAtMillis = nowMs,
                    modelStatuses = statuses
                )
            }
        }

        val updatedPrimary = if (isPrimaryTarget) outcome.status else prevPrimary
        val updatedFallback = if (!isPrimaryTarget) outcome.status else prevFallback
        val displayPrimary = if (
            updatedPrimary.state != AiModelProbeState.AVAILABLE &&
            updatedPrimary.state != AiModelProbeState.UNKNOWN &&
            isModelCoolingDown(PRIMARY_MODEL_ID, nowMs)
        ) {
            val cooldownText = remainingCooldownMinutesLabel(PRIMARY_MODEL_ID, nowMs)
            val baseDetail = updatedPrimary.detail.substringBefore(" Pendinginan ")
            updatedPrimary.copy(detail = "$baseDetail Pendinginan $cooldownText, lalu dicoba ulang otomatis.")
        } else {
            updatedPrimary
        }
        val displayFallback = if (
            updatedFallback.state != AiModelProbeState.AVAILABLE &&
            updatedFallback.state != AiModelProbeState.UNKNOWN &&
            isModelCoolingDown(FALLBACK_MODEL_ID, nowMs)
        ) {
            val cooldownText = remainingCooldownMinutesLabel(FALLBACK_MODEL_ID, nowMs)
            val baseDetail = updatedFallback.detail.substringBefore(" Pendinginan ")
            updatedFallback.copy(detail = "$baseDetail Pendinginan $cooldownText, lalu dicoba ulang otomatis.")
        } else {
            updatedFallback
        }
        val statuses = buildList {
            add(displayPrimary)
            add(displayFallback)
            if (prevCloud != null) add(prevCloud)
        }

        return when {
            updatedPrimary.state == AiModelProbeState.AVAILABLE -> {
                AiHealthCheckState.Available(
                    modelLabel = "Model Utama (Aktif)",
                    latencyMs = updatedPrimary.latencyMs ?: 1L,
                    checkedAtMillis = nowMs,
                    primaryLimitedFallbackActive = false,
                    note = if (updatedFallback.state == AiModelProbeState.AVAILABLE) {
                        "Kedua model aktif dan saling melengkapi otomatis saat salah satu padat atau limit."
                    } else {
                        "Cek ${outcome.status.roleLabel} selesai: Model Utama siap digunakan."
                    },
                    modelStatuses = statuses
                )
            }
            updatedFallback.state == AiModelProbeState.AVAILABLE -> {
                val primaryLimited = updatedPrimary.state == AiModelProbeState.LIMITED
                AiHealthCheckState.Available(
                    modelLabel = "Mode Cadangan (Aktif)",
                    latencyMs = updatedFallback.latencyMs ?: 1L,
                    checkedAtMillis = nowMs,
                    primaryLimitedFallbackActive = primaryLimited,
                    note = if (updatedPrimary.state == AiModelProbeState.UNKNOWN) {
                        "Cek Model Cadangan selesai: siap siaga aktif melayani permintaan guru."
                    } else {
                        "Model Cadangan aktif melayani langsung tanpa jeda tunggu saat Model Utama gangguan/limit."
                    },
                    modelStatuses = statuses
                )
            }
            outcome.isQuotaError && outcome.error != null -> {
                val quotaEx = AiQuotaHelper.buildQuotaException(outcome.error)
                AiHealthCheckState.Limited(
                    status = quotaEx.status,
                    checkedAtMillis = nowMs,
                    modelStatuses = statuses
                )
            }
            else -> {
                AiHealthCheckState.Error(
                    message = "${outcome.status.roleLabel}: ${outcome.status.detail}",
                    checkedAtMillis = nowMs,
                    modelStatuses = statuses
                )
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private data class RoutedModelAttempt(
        val modelId: String,
        val model: GenerativeModel,
        val timeoutMs: Long
    )

    suspend fun generatePerangkatStreaming(
        request: GenerationRequest,
        onReset: () -> Unit,
        onChunk: (String) -> Unit
    ): String {
        val preflightDiagnostic = checkAppCheckTokenNonBlocking()

        val prompt = buildPrompt(request)
        val nowMs = System.currentTimeMillis()
        val primaryCoolingDown = isModelCoolingDown(PRIMARY_MODEL_ID, nowMs)
        val fallbackCoolingDown = isModelCoolingDown(FALLBACK_MODEL_ID, nowMs)

        // Adaptive mutual failover:
        // - Normally tries gemini-4-hydrogen (25s) -> gemini-3.5-flash-lite (35s).
        // - If gemini-4-hydrogen is cooling down and gemini-3.5-flash-lite is healthy,
        //   routes directly to gemini-3.5-flash-lite (35s) with zero wasted 25s wait,
        //   keeping gemini-4-hydrogen (25s) as the mutual backup.
        val attempts = if (primaryCoolingDown && !fallbackCoolingDown) {
            Log.i(TAG, "Primary model in cooldown; routing directly to $FALLBACK_MODEL_ID first")
            listOf(
                RoutedModelAttempt(FALLBACK_MODEL_ID, fallbackModel, FALLBACK_TIMEOUT_MS),
                RoutedModelAttempt(PRIMARY_MODEL_ID, primaryModel, PRIMARY_TIMEOUT_MS)
            )
        } else {
            listOf(
                RoutedModelAttempt(PRIMARY_MODEL_ID, primaryModel, PRIMARY_TIMEOUT_MS),
                RoutedModelAttempt(FALLBACK_MODEL_ID, fallbackModel, FALLBACK_TIMEOUT_MS)
            )
        }

        var firstQuotaError: Exception? = null
        var lastError: Exception? = null

        attempts.forEachIndexed { index, attempt ->
            val isLastAttempt = index == attempts.lastIndex
            val startMs = System.currentTimeMillis()
            try {
                val result = withTimeout(attempt.timeoutMs) {
                    streamWithModel(attempt.model, prompt, onReset, onChunk)
                }
                if (result.isNotBlank()) {
                    recordModelSuccess(attempt.modelId, System.currentTimeMillis() - startMs)
                }
                return result
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                recordModelFailure(attempt.modelId, isQuotaError = false)
                lastError = e
                if (isLastAttempt) {
                    val cloudFallbackText = runCatching {
                        CloudApiKeyFallbackPool.streamFallbackOrNull(
                            systemPrompt = systemPromptText,
                            userPrompt = prompt,
                            onReset = onReset,
                            onChunk = onChunk
                        )
                    }.getOrElse { cloudErr ->
                        Log.w(TAG, "Cloud API key backup failed after Firebase timeout: ${cloudErr.message}")
                        null
                    }
                    if (!cloudFallbackText.isNullOrBlank()) {
                        return cloudFallbackText
                    }
                    if (firstQuotaError != null) {
                        throw AiQuotaHelper.buildQuotaException(firstQuotaError)
                    }
                    throw e
                }
                Log.w(TAG, "${attempt.modelId} timed out after ${attempt.timeoutMs}ms; switching to backup model", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val isQuota = AiQuotaHelper.isQuotaOrRateLimitError(e)
                if (isQuota && firstQuotaError == null) {
                    firstQuotaError = e
                }
                val isTransient = isQuota || isTransientAiFailure(e)
                if (isTransient) {
                    recordModelFailure(attempt.modelId, isQuotaError = isQuota)
                } else {
                    val msg = e.message.orEmpty()
                    if (msg.contains("app check", ignoreCase = true)) {
                        val cloudFallbackText = runCatching {
                            CloudApiKeyFallbackPool.streamFallbackOrNull(
                                systemPrompt = systemPromptText,
                                userPrompt = prompt,
                                onReset = onReset,
                                onChunk = onChunk
                            )
                        }.getOrNull()
                        if (!cloudFallbackText.isNullOrBlank()) {
                            return cloudFallbackText
                        }
                        val detail = preflightDiagnostic ?: "[$activeAppCheckProviderSummary] $msg"
                        throw IllegalStateException(
                            "Verifikasi keamanan Firebase App Check gagal. $detail",
                            e
                        )
                    }
                    throw e
                }
                lastError = e
                if (isLastAttempt) {
                    Log.i(TAG, "All Firebase models hit limit/transient error; attempting Cloud API Key backup pool")
                    val cloudFallbackText = try {
                        CloudApiKeyFallbackPool.streamFallbackOrNull(
                            systemPrompt = systemPromptText,
                            userPrompt = prompt,
                            onReset = onReset,
                            onChunk = onChunk
                        )
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (cloudErr: Exception) {
                        Log.w(TAG, "Cloud API key backup pool failed: ${cloudErr.message}")
                        null
                    }
                    if (!cloudFallbackText.isNullOrBlank()) {
                        return cloudFallbackText
                    }
                    if (isQuota) {
                        throw AiQuotaHelper.buildQuotaException(e)
                    }
                    if (firstQuotaError != null) {
                        throw AiQuotaHelper.buildQuotaException(firstQuotaError)
                    }
                    throw e
                }
                Log.w(TAG, "${attempt.modelId} hit transient error; switching to backup model", e)
            }
        }

        throw lastError ?: IllegalStateException("Gagal menghasilkan perangkat ajar.")
    }

    private suspend fun streamWithModel(
        model: GenerativeModel,
        prompt: String,
        onReset: () -> Unit,
        onChunk: (String) -> Unit
    ): String {
        onReset()
        val accumulated = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                accumulated.append(delta)
                onChunk(MarkdownDocumentParser.sanitizeHtml(accumulated.toString()))
            }
        }
        return MarkdownDocumentParser.sanitizeHtml(accumulated.toString())
    }

    private fun buildPrompt(req: GenerationRequest): String {
        val p = req.teacherProfile
        val opts = req.specificOptions
        val jenjangCode = req.jenjang.code
        val peranGuru = when {
            req.featureType.isBkFeature -> "Guru BK / Konselor"
            req.featureType.isPrincipalFeature -> "Kepala Sekolah"
            req.jenjang == JenjangPendidikan.SD -> "Guru Kelas"
            else -> "Guru Mata Pelajaran"
        }
        val karakterSiswa = when (req.jenjang) {
            JenjangPendidikan.SD -> "ramah anak SD, konkret, visual, dan menyenangkan"
            JenjangPendidikan.SMP -> "kontekstual untuk remaja SMP Fase D, mendorong penalaran kritis, literasi-numerasi, dan pemecahan masalah nyata"
            JenjangPendidikan.SMA -> "analitis dan mendalam untuk peserta didik SMA ${req.kelas.fase}, mendorong berpikir kritis tingkat tinggi (HOTS), riset berbasis bukti, serta kesiapan studi lanjut/karier"
            JenjangPendidikan.SMK -> "praktis, aplikatif, dan berorientasi vokasi/industri untuk peserta didik SMK ${req.kelas.fase}, menekankan kompetensi kerja (hard & soft skills), standar K3LH/SOP industri, Teaching Factory, serta kesiapan Bekerja, Melanjutkan studi, atau Wirausaha (BMW)"
        }

        val detailKhususIdentitas = when (req.featureType) {
            FeatureType.SOAL -> {
                val bentukText = opts.bentukSoal.ifEmpty { setOf("Pilihan Ganda (PG)") }.joinToString(", ")
                val kelengkapanText = opts.kelengkapanSoal.ifEmpty { setOf("Kunci Jawaban Terpisah") }.joinToString(", ")
                val hasPg = opts.bentukSoal.any { it.contains("Pilihan Ganda", ignoreCase = true) || it.contains("PG", ignoreCase = true) }
                buildString {
                    appendLine("- Jenis Asesmen / Ujian: ${opts.jenisAsesmen}")
                    appendLine("- Bentuk Soal Diminta: $bentukText")
                    appendLine("- Total Jumlah Soal: ${opts.jumlahSoal} butir soal")
                    appendLine("- Durasi Pengerjaan Ujian: ${opts.durasiUjian}")
                    if (hasPg) appendLine("- Jumlah Opsi Pilihan Ganda: ${opts.jumlahOpsiPg}")
                    appendLine("- Tingkat Kesulitan / Kognitif: ${opts.tingkatKesulitan}")
                    appendLine("- Format Lembar Kunci: ${if (opts.pisahkanKunciJawaban) "Dipisah di bagian akhir khusus guru (siap fotokopi siswa)" else "Ringkas di akhir naskah"}")
                    append("- Kelengkapan Paket Soal: $kelengkapanText")
                }
            }
            FeatureType.LKPD -> buildString {
                appendLine("- Format Pengerjaan: ${opts.formatLkpd}")
                appendLine("- Jenis Aktivitas: ${opts.jenisAktivitasLkpd}")
                appendLine("- Alokasi Waktu: ${req.alokasiWaktu}")
                append("- Kelengkapan LKPD: ${opts.kelengkapanLkpd.joinToString(", ").ifBlank { "Standar" }}")
            }
            FeatureType.RPP -> buildString {
                appendLine("- Semester: ${req.semester}")
                appendLine("- Alokasi Waktu: ${req.alokasiWaktu}")
                appendLine("- Model / Pendekatan Pembelajaran: ${req.modelPembelajaran}")
                append("- Fokus Strategi Utama: ${opts.fokusStrategiRpp}")
            }
            FeatureType.MODUL_AJAR -> buildString {
                appendLine("- Semester: ${req.semester}")
                appendLine("- Alokasi Waktu: ${req.alokasiWaktu}")
                appendLine("- Model / Pendekatan Pembelajaran: ${req.modelPembelajaran}")
                append("- Komponen Modul Wajib: ${opts.kelengkapanModul.joinToString(", ").ifBlank { "Lengkap" }}")
            }
            FeatureType.PROTA -> buildString {
                appendLine("- Beban Jam Pelajaran: ${opts.jpPerMinggu}")
                appendLine("- Minggu Efektif Setahun: ${opts.mingguEfektifTahunan}")
                append("- Alokasi Kokurikuler / P5: ${if (opts.sertakanKokurikulerP5) "Sertakan proporsi P5/Kokurikuler" else "Fokus Intrakurikuler saja"}")
            }
            FeatureType.PROSEM -> buildString {
                appendLine("- Semester: ${req.semester}")
                appendLine("- Beban Jam Pelajaran: ${opts.jpPerMinggu}")
                appendLine("- Minggu Efektif Semester: ${opts.mingguEfektifSemester}")
                append("- Agenda Evaluasi Disertakan: ${opts.agendaEvaluasiProsem.joinToString(", ").ifBlank { "Formatif & Sumatif" }}")
            }
            FeatureType.CP -> buildString {
                appendLine("- Semester: ${req.semester}")
                appendLine("- Cakupan Analisis CP: ${opts.cakupanCp}")
                append("- Fokus Bedah CP: ${opts.fokusAnalisisCp.joinToString(", ").ifBlank { "Kompetensi & Konten Esensial" }}")
            }
            FeatureType.TP -> buildString {
                appendLine("- Semester: ${req.semester}")
                appendLine("- Target Jumlah TP: ${opts.jumlahTpTarget}")
                appendLine("- Pendekatan Perumusan TP: ${opts.orientasiTp}")
                append("- Kelengkapan Dokumen TP: ${opts.kelengkapanTp.joinToString(", ").ifBlank { "Kode Elemen & IKTP" }}")
            }
            FeatureType.ATP -> buildString {
                appendLine("- Cakupan Alur ATP: ${opts.cakupanAtp}")
                appendLine("- Beban Jam Pelajaran: ${opts.jpPerMinggu}")
                append("- Pola Pengurutan Alur: ${opts.polaPengurutanAtp}")
            }
            FeatureType.CP_TP_ATP -> buildString {
                appendLine("- Cakupan Analisis: ${opts.cakupanAtp}")
                appendLine("- Target Jumlah TP: ${opts.jumlahTpTarget}")
                append("- Orientasi Perumusan TP: ${opts.orientasiTp}")
            }
            FeatureType.KKTP -> buildString {
                appendLine("- Pendekatan KKTP Diminta: ${opts.pendekatanKktp}")
                appendLine("- Batas Kriteria Ketuntasan: ${opts.batasTuntasKktp}")
                append("- Format Tindak Lanjut: ${opts.tindakLanjutKktp.joinToString(", ").ifBlank { "Remedial & Pengayaan" }}")
            }
            FeatureType.SILABUS -> buildString {
                appendLine("- Cakupan Silabus: ${opts.cakupanSilabus}")
                appendLine("- Model Pembelajaran Utama: ${req.modelPembelajaran}")
                append("- Fokus Rekomendasi Media: ${opts.fokusMediaSilabus}")
            }
            FeatureType.PAKET_LENGKAP -> buildString {
                appendLine("- Semester: ${req.semester}")
                appendLine("- Alokasi Waktu: ${req.alokasiWaktu}")
                appendLine("- Model / Pendekatan Pembelajaran: ${req.modelPembelajaran}")
                append("- Komponen Paket Dipilih: ${opts.komponenPaket.joinToString(", ").ifBlank { "Lengkap" }}")
            }
            FeatureType.MODUL_P5 -> buildString {
                appendLine("- Tema Projek P5 / Kokurikuler: ${opts.temaP5}")
                appendLine("- Dimensi Profil Pelajar Pancasila: ${opts.dimensiP5.joinToString(", ").ifBlank { "Bergotong Royong, Kreatif" }}")
                appendLine("- Durasi Projek: ${opts.durasiP5}")
                append("- Produk / Aksi Nyata Akhir: ${opts.produkP5}")
            }
            FeatureType.BAHAN_AJAR -> buildString {
                appendLine("- Gaya Penyajian: ${opts.gayaBahanAjar}")
                appendLine("- Tingkat Kedalaman: ${opts.kedalamanBahanAjar}")
                append("- Komponen Wajib: ${opts.komponenBahanAjar.joinToString(", ").ifBlank { "Uraian Materi & Rangkuman" }}")
            }
            FeatureType.RUBRIK_ASESMEN -> buildString {
                appendLine("- Jenis Instrumen: ${opts.jenisRubrik}")
                appendLine("- Skala Penilaian: ${opts.skalaRubrik}")
                append("- Kelengkapan Instrumen: ${opts.kelengkapanRubrik.joinToString(", ").ifBlank { "Aspek & Indikator Terukur" }}")
            }
            FeatureType.REMEDIAL_PENGAYAAN -> buildString {
                appendLine("- Fokus Program: ${opts.fokusRemedial}")
                appendLine("- Strategi Remedial: ${opts.strategiRemedial}")
                appendLine("- Tantangan Pengayaan: ${opts.tantanganPengayaan}")
                append("- Lampiran Administrasi: ${opts.formatRemedial.joinToString(", ").ifBlank { "Standar" }}")
            }
            FeatureType.DESKRIPSI_RAPOR -> buildString {
                appendLine("- Semester Rapor: ${req.semester}")
                appendLine("- Kategori Capaian: ${opts.kategoriCapaianRapor.joinToString(", ").ifBlank { "Semua Kategori" }}")
                appendLine("- Gaya Bahasa Rapor: ${opts.gayaBahasaRapor}")
                append("- Jumlah Variasi: ${opts.variasiRapor}")
            }
            // Guru BK (disesuaikan per jenis layanan)
            FeatureType.BK_RPL_KLASIKAL -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Semester: ${req.semester}")
                appendLine("- Alokasi Waktu: ${opts.bkAlokasiLayanan}")
                appendLine("- Fungsi Layanan: ${opts.bkFungsiLayanan}")
                appendLine("- Metode / Teknik Utama: ${opts.bkMetodeLayanan}")
                appendLine("- Kelengkapan Evaluasi: ${opts.bkKelengkapanEvaluasiUca.joinToString(", ").ifBlank { "Evaluasi Proses & Hasil UCA" }}")
                append("- Kerahasiaan & Privasi: WAJIB gunakan placeholder [Nama Siswa] / [Inisial Konseli].")
            }
            FeatureType.BK_BIMBINGAN_KELOMPOK -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Format & Skala Peserta: ${opts.bkFormatKelompok}")
                appendLine("- Alokasi Waktu: ${opts.bkAlokasiLayanan}")
                appendLine("- Teknik Dinamika Kelompok: ${opts.bkMetodeLayanan}")
                appendLine("- Fungsi Layanan: ${opts.bkFungsiLayanan}")
                append("- Kerahasiaan & Privasi: Gunakan placeholder [Kode Peserta/Kelompok].")
            }
            FeatureType.BK_KONSELING_INDIVIDU -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Pendekatan / Teknik Konseling: ${opts.bkPendekatanKonseling}")
                appendLine("- Urgensi / Prioritas Kasus: ${opts.bkUrgensiKasus}")
                appendLine("- Sumber Rujukan: ${opts.bkSumberRujukan}")
                appendLine("- Durasi Sesi: ${opts.bkAlokasiLayanan}")
                appendLine("- Kelengkapan Dokumen: ${opts.bkTargetDokumenKonseling.joinToString(", ").ifBlank { "RPL & Catatan Konseling" }}")
                append("- Kerahasiaan & Privasi: WAJIB gunakan placeholder [Nama/Inisial Konseli] dan [Kelas].")
            }
            FeatureType.BK_KONSELING_KELOMPOK -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Jumlah Anggota: ${opts.bkJumlahAnggotaKelompok}")
                appendLine("- Pendekatan Konseling: ${opts.bkPendekatanKonseling}")
                appendLine("- Teknik Intervensi: ${opts.bkMetodeLayanan}")
                appendLine("- Durasi Sesi: ${opts.bkAlokasiLayanan}")
                append("- Kerahasiaan & Privasi: Gunakan placeholder [Anggota 1], [Anggota 2], dst.")
            }
            FeatureType.BK_AKPD_ASESMEN -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Jenis Instrumen: ${opts.bkJenisInstrumenAsesmen}")
                appendLine("- Jumlah Butir: ${opts.bkJumlahButirAsesmen} butir pernyataan")
                appendLine("- Skala Jawaban: ${opts.bkSkalaAsesmen}")
                appendLine("- Kelengkapan: ${opts.bkKelengkapanAsesmen.joinToString(", ").ifBlank { "Petunjuk & Rekapitulasi" }}")
                append("- Kerahasiaan & Privasi: Gunakan kolom [Nama/Kode Siswa].")
            }
            FeatureType.BK_PEMINATAN_KARIER -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Fokus Peminatan: ${opts.bkFokusPeminatan}")
                appendLine("- Pihak Dilibatkan: ${opts.bkPihakTerlibat.joinToString(", ").ifBlank { "Peserta Didik, Orang Tua" }}")
                appendLine("- Output Dokumen: ${opts.bkOutputPeminatan.joinToString(", ").ifBlank { "Panduan Pemetaan" }}")
                append("- Kerahasiaan & Privasi: Gunakan placeholder [Nama/Inisial Siswa].")
            }
            FeatureType.BK_PROTA_PROSEM -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Cakupan Program: ${opts.bkCakupanProgram}")
                appendLine("- Komponen Layanan BK: ${opts.bkKomponenLayanan.joinToString(", ").ifBlank { "4 Komponen POP BK" }}")
                append("- Tahun Ajaran: ${p.tahunAjaran}")
            }
            FeatureType.BK_MATERI_LAYANAN -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Format Materi / Media: ${opts.bkFormatMateri}")
                appendLine("- Gaya Bahasa: ${opts.bkGayaMateri}")
                append("- Alokasi Sesi: ${opts.bkAlokasiLayanan}")
            }
            FeatureType.BK_LKPD_ICE_BREAKING -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Isi Paket: ${opts.bkFokusLkpdIce}")
                appendLine("- Format LKPD: ${opts.formatLkpd}")
                appendLine("- Jumlah Ice Breaking: ${opts.bkJumlahIceBreaking} permainan")
                append("- Tujuan Dinamika: ${opts.bkTujuanDinamika}")
            }
            FeatureType.BK_JURNAL_AGENDA -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Jenis Pencatatan: ${opts.bkJenisJurnal}")
                appendLine("- Periode Rekap: ${opts.bkPeriodeRekap}")
                appendLine("- Komponen Tercatat: ${opts.bkKomponenLayanan.joinToString(", ").ifBlank { "4 Komponen BK" }}")
                append("- Kerahasiaan & Privasi: Gunakan placeholder [Inisial Siswa] / [Kode Kelompok].")
            }
            FeatureType.BK_HOME_VISIT -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Alasan / Fokus Kunjungan: ${opts.bkAlasanHomeVisit}")
                appendLine("- Paket Dokumen: ${opts.bkPaketHomeVisit.joinToString(", ").ifBlank { "Lengkap" }}")
                appendLine("- Pihak yang Hadir: ${opts.bkPihakTerlibat.joinToString(", ").ifBlank { "Guru BK, Orang Tua/Wali" }}")
                append("- Kerahasiaan & Privasi: WAJIB gunakan placeholder [Nama Siswa], [Nama Orang Tua/Wali], [Alamat Rumah].")
            }
            FeatureType.BK_CATATAN_ANEKDOT -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Lokasi / Konteks Observasi: ${opts.bkLokasiAnekdot}")
                appendLine("- Fokus Perilaku Teramati: ${opts.bkFokusPerilakuAnekdot}")
                appendLine("- Periode Pantau: ${opts.bkPeriodeRekap}")
                append("- Kerahasiaan & Privasi: WAJIB gunakan placeholder [Inisial Siswa] / [Kode Peserta].")
            }
            FeatureType.BK_ADMINISTRASI_SURAT -> buildString {
                appendLine("- Bidang Kasus: ${req.mapel}")
                appendLine("- Jenis Surat Resmi: ${opts.bkJenisSurat}")
                appendLine("- Sifat Surat: ${opts.bkSifatSurat}")
                appendLine("- Pihak Tujuan / Terlibat: ${opts.bkPihakTerlibat.joinToString(", ").ifBlank { "Orang Tua / Wali" }}")
                append("- Kerahasiaan & Privasi: WAJIB gunakan placeholder [Nomor Surat], [Nama Siswa], [Inisial Siswa], [Kelas], [Nama Orang Tua/Wali], [Tanggal], [Waktu], [Tempat].")
            }
            FeatureType.BK_EVALUASI_UCA -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Sasaran Layanan: ${opts.bkSasaranEvaluasiUca}")
                appendLine("- Jenis Evaluasi: ${opts.bkJenisEvaluasiUca}")
                appendLine("- Skala Penilaian: ${opts.bkSkalaAsesmen}")
                append("- Kelengkapan Instrumen: ${opts.bkKelengkapanEvaluasiUca.joinToString(", ").ifBlank { "Lengkap" }}")
            }
            FeatureType.BK_LAPORAN_LAYANAN -> buildString {
                appendLine("- Bidang Layanan BK: ${req.mapel}")
                appendLine("- Periode Laporan: ${opts.bkPeriodeRekap}")
                appendLine("- Format Penyajian: ${opts.bkFormatLaporan}")
                appendLine("- Komponen Layanan: ${opts.bkKomponenLayanan.joinToString(", ").ifBlank { "4 Komponen POP BK" }}")
                append("- Kerahasiaan & Privasi: Gunakan placeholder [Inisial Siswa] bila menyebut contoh kasus.")
            }
            FeatureType.BK_SOP -> buildString {
                appendLine("- Bidang / Cakupan SOP: ${req.mapel}")
                appendLine("- Pihak Terkait: ${opts.bkPihakTerlibat.joinToString(", ").ifBlank { "Guru BK, Wali Kelas, Kepala Sekolah" }}")
                appendLine("- Komponen SOP Wajib: ${opts.bkKelengkapanSop.joinToString(", ").ifBlank { "Lengkap" }}")
                append("- Privasi & Dokumen Mutu: Gunakan placeholder [Nomor Dokumen], [Tanggal Berlaku], [Revisi], [Nama Guru BK], [Nama Kepala Sekolah].")
            }
            // Kepala Sekolah (18 Dokumen Administrasi Lengkap)
            FeatureType.KS_RKT_RKJM -> buildString {
                appendLine("- Jenis Dokumen: ${opts.ksJenisRkt}")
                appendLine("- Fokus Prioritas: ${opts.ksFokusPrioritasRkt.joinToString(", ").ifBlank { "Literasi & Numerasi" }}")
                appendLine("- Sumber Anggaran Utama: ${opts.ksSumberDana}")
                append("- Sasaran / Unit: ${req.mapel} | Format resmi kelembagaan.")
            }
            FeatureType.KS_KOSP -> buildString {
                appendLine("- Bagian KOSP / KSP: ${opts.ksBagianKosp}")
                appendLine("- Fokus Kurikulum: ${opts.ksFokusKosp}")
                appendLine("- Komponen Wajib: ${opts.ksKomponenKosp.joinToString(", ").ifBlank { "Lengkap" }}")
                append("- Sasaran / Unit: ${req.mapel}")
            }
            FeatureType.KS_RKAS_BOS -> buildString {
                appendLine("- Jenis Dokumen Keuangan: ${opts.ksJenisRkas}")
                appendLine("- Sumber Dana: ${opts.ksSumberDana}")
                appendLine("- Prioritas Komponen BOSP: ${opts.ksStandarSnp.joinToString(", ").ifBlank { "Pembelajaran & Asesmen" }}")
                append("- Catatan: Tandai angka anggaran sebagai estimasi contoh yang siap disesuaikan dengan ARKAS/pagu sekolah.")
            }
            FeatureType.KS_SUPERVISI_AKADEMIK -> buildString {
                appendLine("- Tahapan Supervisi: ${opts.ksTahapSupervisi}")
                appendLine("- Fokus Pengamatan: ${opts.ksFokusSupervisi}")
                appendLine("- Skala Penilaian: ${opts.ksSkalaPenilaian}")
                append("- Privasi: Gunakan placeholder [Nama Guru], [NIP], [Mata Pelajaran/Kelas].")
            }
            FeatureType.KS_SUPERVISI_TENDIK -> buildString {
                appendLine("- Unit Tendik: ${opts.ksUnitTendik}")
                appendLine("- Aspek Evaluasi: ${opts.ksFokusTendik.joinToString(", ").ifBlank { "Pelayanan Prima" }}")
                appendLine("- Skala Penilaian: ${opts.ksSkalaPenilaian}")
                append("- Privasi: Gunakan placeholder [Nama Tendik], [NIP/NUPTK], [Jabatan].")
            }
            FeatureType.KS_EVALUASI_PKG -> buildString {
                appendLine("- Jenis Dokumen: ${opts.ksJenisPkg}")
                appendLine("- Periode Penilaian: ${opts.ksPeriodeEvaluasi}")
                appendLine("- Komponen Evaluasi: ${opts.ksKomponenPkg.joinToString(", ").ifBlank { "Lengkap" }}")
                append("- Privasi: Gunakan placeholder [Nama Guru/Tendik], [NIP].")
            }
            FeatureType.KS_SK_PEMBAGIAN_TUGAS -> buildString {
                appendLine("- Jenis SK: ${opts.ksJenisSk}")
                appendLine("- Kelengkapan Format: ${opts.ksKelengkapanSk.joinToString(", ").ifBlank { "Lengkap" }}")
                appendLine("- Periode / Semester: ${req.semester}")
                append("- Privasi: Gunakan placeholder [Nomor SK], [Nama Guru], [NIP], [Pangkat/Gol].")
            }
            FeatureType.KS_SURAT_DINAS -> buildString {
                appendLine("- Jenis Surat: ${opts.ksJenisSurat}")
                appendLine("- Sifat Surat: ${opts.ksSifatSurat}")
                appendLine("- Kelengkapan: ${opts.ksKelengkapanSurat.joinToString(", ").ifBlank { "Kop & Nomor Surat" }}")
                append("- Placeholder: Gunakan [Nomor Surat], [Tanggal], [Waktu], [Tempat], [Penerima].")
            }
            FeatureType.KS_NOTULEN_RAPAT -> buildString {
                appendLine("- Jenis Rapat: ${opts.ksJenisRapat}")
                appendLine("- Format Dokumen: ${opts.ksFormatNotulen}")
                appendLine("- Bagian Wajib: ${opts.ksKelengkapanNotulen.joinToString(", ").ifBlank { "Lengkap" }}")
                append("- Placeholder: Gunakan [Hari/Tanggal], [Nama Notulis], [Nama PJ].")
            }
            FeatureType.KS_SOP_SEKOLAH -> buildString {
                appendLine("- Kategori / Unit: ${req.mapel}")
                appendLine("- Komponen Wajib SOP: ${opts.ksKelengkapanSop.joinToString(", ").ifBlank { "Lengkap" }}")
                append("- Placeholder: Gunakan [Nomor Dokumen], [Tanggal Berlaku], [Revisi], [Nama Kepala Sekolah].")
            }
            FeatureType.KS_PERATURAN_SEKOLAH -> buildString {
                appendLine("- Jenis Regulasi: ${opts.ksJenisPeraturan}")
                appendLine("- Pendekatan Pembinaan: ${opts.ksPendekatanPeraturan}")
                appendLine("- Komponen Wajib: ${opts.ksKelengkapanPeraturan.joinToString(", ").ifBlank { "Lengkap" }}")
                append("- Sasaran: ${req.mapel}")
            }
            FeatureType.KS_AKREDITASI_EDS -> buildString {
                appendLine("- Jenis Dokumen Mutu: ${opts.ksJenisAkreditasi}")
                appendLine("- Komponen Utama: ${opts.ksKomponenAkreditasi}")
                appendLine("- Kelengkapan: ${opts.ksKelengkapanAkreditasi.joinToString(", ").ifBlank { "Lengkap" }}")
                append("- Periode: ${req.semester}")
            }
            FeatureType.KS_KALENDER_AGENDA -> buildString {
                appendLine("- Jenis Jadwal: ${opts.ksJenisKalender}")
                appendLine("- Cakupan Periode: ${opts.ksCakupanKalender}")
                appendLine("- Agenda Wajib: ${opts.ksKelengkapanKalender.joinToString(", ").ifBlank { "Lengkap" }}")
                append("- Tahun Ajaran: ${p.tahunAjaran}")
            }
            FeatureType.KS_SARPRAS_ASET -> buildString {
                appendLine("- Jenis Dokumen: ${opts.ksJenisSarpras}")
                appendLine("- Kategori Aset: ${opts.ksKategoriAset}")
                appendLine("- Kelengkapan: ${opts.ksKelengkapanSarpras.joinToString(", ").ifBlank { "Lengkap" }}")
                append("- Placeholder: Gunakan [Kode Barang], [Jumlah], [Penanggung Jawab].")
            }
            FeatureType.KS_KEPEGAWAIAN_GTK -> buildString {
                appendLine("- Jenis Dokumen GTK: ${opts.ksJenisGtk}")
                appendLine("- Fokus Utama: ${opts.ksFokusGtk}")
                appendLine("- Kelengkapan: ${opts.ksKelengkapanGtk.joinToString(", ").ifBlank { "Lengkap" }}")
                append("- Privasi: Gunakan placeholder [Nama Guru/Tendik], [NIP], [Pangkat/Gol].")
            }
            FeatureType.KS_PROPOSAL_LPJ -> buildString {
                appendLine("- Jenis Dokumen: ${opts.ksJenisProposal}")
                appendLine("- Skala Kegiatan: ${opts.ksSkalaKegiatan}")
                appendLine("- Pengaturan RAB: ${opts.ksSertakanRab}")
                append("- Privasi: Gunakan placeholder [Nama Panitia] & tandai angka RAB sebagai contoh estimasi.")
            }
            FeatureType.KS_MOU_KEMITRAAN -> buildString {
                appendLine("- Jenis Dokumen: ${opts.ksJenisMou}")
                appendLine("- Pihak Mitra: ${opts.ksMitra}")
                appendLine("- Klausul Wajib: ${opts.ksKelengkapanMou.joinToString(", ").ifBlank { "Lengkap" }}")
                append("- Placeholder: Gunakan [Nomor MoU], [Nama Pimpinan Mitra], [Alamat Mitra].")
            }
            FeatureType.KS_PIDATO_SAMBUTAN -> buildString {
                appendLine("- Jenis Acara: ${opts.ksJenisPidato}")
                appendLine("- Gaya Bahasa: ${opts.ksGayaPidato}")
                appendLine("- Estimasi Durasi: ${opts.ksDurasiPidato}")
                append("- Audiens: ${req.mapel}")
            }
        }

        val headerIdentitas = when {
            req.featureType.isBkFeature -> """
                IDENTITAS DOKUMEN LAYANAN BIMBINGAN & KONSELING (BK):
                - Satuan Pendidikan: ${p.namaSekolah}
                - Jenjang Pendidikan: ${req.jenjang.fullLabel}
                - Nama $peranGuru: ${p.namaGuru} (NIP: ${p.nipGuru})
                - Kepala Sekolah: ${p.kepalaSekolah} (NIP: ${p.nipKepalaSekolah})
                - Kota & Tahun Ajaran: ${p.kota}, ${p.tahunAjaran}
                - Sasaran Kelas / Fase: ${req.kelas.label} / ${req.kelas.fase}
                - Bidang Layanan BK: ${req.mapel}
                - Topik / Permasalahan Layanan: ${req.topik}
                $detailKhususIdentitas
                ${if (req.catatanKhusus.isNotBlank()) "- Catatan Khusus Guru BK: ${req.catatanKhusus}" else ""}
            """.trimIndent()
            req.featureType == FeatureType.KS_SK_PEMBAGIAN_TUGAS -> """
                DATA RESMI TATA NASKAH DINAS — SURAT KEPUTUSAN (SK):
                - Satuan Pendidikan: ${p.namaSekolah}
                - Jenjang Pendidikan: ${req.jenjang.fullLabel}
                - Nama Kepala Sekolah: ${p.namaGuru.ifBlank { p.kepalaSekolah }}
                - NIP Kepala Sekolah: ${p.nipGuru.ifBlank { p.nipKepalaSekolah }}
                - Kota / Kabupaten: ${p.kota.ifBlank { "[Kota]" }}
                - Tahun Ajaran / Semester: ${p.tahunAjaran} / ${req.semester}
                - Unit / Sasaran: ${req.mapel}
                - Judul / Perihal Keputusan: ${req.topik}
                $detailKhususIdentitas
                ${if (req.catatanKhusus.isNotBlank()) "- Catatan Khusus Kepala Sekolah: ${req.catatanKhusus}" else ""}
            """.trimIndent()
            req.featureType == FeatureType.KS_SURAT_DINAS -> """
                DATA RESMI TATA NASKAH DINAS — PERSURATAN RESMI:
                - Satuan Pendidikan: ${p.namaSekolah}
                - Jenjang Pendidikan: ${req.jenjang.fullLabel}
                - Nama Kepala Sekolah: ${p.namaGuru.ifBlank { p.kepalaSekolah }}
                - NIP Kepala Sekolah: ${p.nipGuru.ifBlank { p.nipKepalaSekolah }}
                - Kota / Kabupaten: ${p.kota.ifBlank { "[Kota]" }}
                - Tahun Ajaran: ${p.tahunAjaran}
                - Penerima / Sasaran: ${req.mapel}
                - Perihal / Keperluan Surat: ${req.topik}
                $detailKhususIdentitas
                ${if (req.catatanKhusus.isNotBlank()) "- Catatan Khusus Kepala Sekolah: ${req.catatanKhusus}" else ""}
            """.trimIndent()
            req.featureType.isPrincipalFeature -> """
                IDENTITAS DOKUMEN MANAJERIAL KEPALA SEKOLAH:
                - Satuan Pendidikan: ${p.namaSekolah}
                - Jenjang Pendidikan: ${req.jenjang.fullLabel}
                - Nama Kepala Sekolah: ${p.namaGuru} (NIP: ${p.nipGuru})
                - Kota & Tahun Ajaran: ${p.kota}, ${p.tahunAjaran}
                - Sasaran / Unit Sekolah: ${req.mapel}
                - Judul / Agenda / Topik Utama: ${req.topik}
                $detailKhususIdentitas
                ${if (req.catatanKhusus.isNotBlank()) "- Catatan Khusus Kepala Sekolah: ${req.catatanKhusus}" else ""}
            """.trimIndent()
            else -> """
                IDENTITAS PERANGKAT:
                - Satuan Pendidikan: ${p.namaSekolah}
                - Jenjang Pendidikan: ${req.jenjang.fullLabel} (${req.jenjang.jpMinutes} menit/JP)
                - Nama $peranGuru: ${p.namaGuru} (NIP: ${p.nipGuru})
                - Kepala Sekolah: ${p.kepalaSekolah} (NIP: ${p.nipKepalaSekolah})
                - Kota & Tahun Ajaran: ${p.kota}, ${p.tahunAjaran}
                - Kelas / Fase: ${req.kelas.label} / ${req.kelas.fase}
                - Mata Pelajaran: ${req.mapel}
                - Topik / Materi Pokok: ${req.topik}
                $detailKhususIdentitas
                ${if (req.catatanKhusus.isNotBlank()) "- Catatan Khusus Guru: ${req.catatanKhusus}" else ""}
            """.trimIndent()
        }

        val tugasSpesifik = when (req.featureType) {
            FeatureType.PAKET_LENGKAP -> {
                val komponen = opts.komponenPaket.ifEmpty { setOf("RPP / Modul Ajar", "Silabus ATP Plus", "Bahan Ajar Siswa") }
                """
                Buat **PAKET PERANGKAT PEMBELAJARAN LENGKAP $jenjangCode (1-KLIK)** dalam satu dokumen terstruktur yang memuat komponen pilihan guru berikut: ${komponen.joinToString(", ")}.
                Susun secara utuh, rapi, dan operasional untuk ${req.kelas.label} (${req.kelas.fase}):
                ${if ("RPP / Modul Ajar" in komponen) "- BAGIAN RPP / MODUL AJAR: Identitas, CP, TP, Pemahaman Bermakna, Pertanyaan Pemantik yang $karakterSiswa, Langkah Pembelajaran (${req.modelPembelajaran}) dengan estimasi menit & diferensiasi, serta Asesmen." else ""}
                ${if ("Silabus ATP Plus" in komponen) "- BAGIAN SILABUS ATP PLUS: Tabel pemetaan Elemen, TP, IKTP, Materi Pokok, Aktivitas Bermakna, Alokasi Waktu, dan Rekomendasi Media Kreatif $jenjangCode." else ""}
                ${if ("Bahan Ajar Siswa" in komponen) "- BAGIAN BAHAN AJAR & RINGKASAN MATERI: Uraian bacaan yang $karakterSiswa, contoh kontekstual, dan glosarium." else ""}
                ${if ("Mini LKPD" in komponen) "- BAGIAN MINI LKPD KELOMPOK: Tujuan aktivitas, langkah kerja kolaboratif, dan pertanyaan diskusi." else ""}
                ${if ("Soal Evaluasi & Kunci" in komponen) "- BAGIAN SOAL EVALUASI: 5 soal latihan + kunci jawaban + rubrik penskoran." else ""}
                """.trimIndent()
            }

            FeatureType.RPP -> """
                Buat **RENCANA PELAKSANAAN PEMBELAJARAN (RPP) KURIKULUM MERDEKA $jenjangCode 2026** dengan fokus utama **${opts.fokusStrategiRpp}** yang rinci, kreatif, dan siap ajar:
                1. Identitas RPP lengkap (${req.kelas.label} / ${req.kelas.fase})
                2. Capaian Pembelajaran (CP) & Tujuan Pembelajaran (TP) terukur (ABCD)
                3. Profil Pelajar Pancasila & Pemahaman Bermakna
                4. Sarana, Prasarana, dan Media Pembelajaran Kreatif
                5. Langkah Pembelajaran sesuai fokus **${opts.fokusStrategiRpp}** dengan model ${req.modelPembelajaran} (Pendahuluan, Inti dengan sintaks lengkap, Penutup & Refleksi Guru/Siswa) lengkap dalam tabel estimasi menit
                6. Instrumen Asesmen (Diagnostik, Formatif, Sumatif) + Rubrik Penilaian Sikap, Pengetahuan, Keterampilan
                7. Tindak Lanjut Remedial & Pengayaan.
            """.trimIndent()

            FeatureType.SILABUS -> """
                Buat **SILABUS MODERN BERFORMAT ATP PLUS & REKOMENDASI MEDIA KREATIF** untuk Guru $jenjangCode dengan cakupan **${opts.cakupanSilabus}**:
                1. Identitas Silabus & Deskripsi Umum Fase (${req.kelas.fase})
                2. Tabel Pemetaan Elemen, Capaian Pembelajaran (CP), Tujuan Pembelajaran (TP), dan Alur Tujuan Pembelajaran (ATP)
                3. Rincian Unit Pembelajaran dalam tabel: Materi Pokok, Indikator Pencapaian, Kegiatan Pembelajaran Aktif (${req.modelPembelajaran}), Profil Pelajar Pancasila, Jenis Asesmen, dan Alokasi Waktu
                4. Rekomendasi Media Pembelajaran Kreatif dengan fokus **${opts.fokusMediaSilabus}** yang sesuai jenjang $jenjangCode
                5. Daftar Sumber Belajar Utama & Pendukung.
            """.trimIndent()

            FeatureType.MODUL_AJAR -> {
                val bagianModul = opts.kelengkapanModul.ifEmpty { setOf("Bahan Bacaan Siswa", "Refleksi & Uji Pemahaman") }
                """
                Buat **MODUL AJAR & BAHAN AJAR INTERAKTIF $jenjangCode** yang lengkap dan $karakterSiswa menggunakan model ${req.modelPembelajaran}, wajib mencakup komponen berikut: ${bagianModul.joinToString(", ")}:
                1. Informasi Umum, Tujuan Pembelajaran & Pertanyaan Pemantik Kontekstual
                ${if ("Peta Konsep" in bagianModul) "2. Peta Konsep / Alur Materi terstruktur (format poin hierarki rapi)" else ""}
                ${if ("Bahan Bacaan Siswa" in bagianModul) "3. Bahan Ajar / Uraian Materi Lengkap dengan pengantar kontekstual, contoh nyata, dan kotak wawasan penting" else ""}
                ${if ("LKPD Mini" in bagianModul) "4. Aktivitas Interaktif / LKPD Mini Siswa (Eksplorasi, Diskusi, Proyek Mini)" else ""}
                ${if ("Glosarium" in bagianModul) "5. Glosarium Istilah Penting untuk Siswa $jenjangCode" else ""}
                ${if ("Refleksi & Uji Pemahaman" in bagianModul) "6. Uji Pemahaman + Kunci Jawaban + Lembar Refleksi Diri Siswa" else ""}
                ${if ("Pengayaan & Remedial" in bagianModul) "7. Program Pengayaan & Remedial" else ""}
                """.trimIndent()
            }

            FeatureType.CP -> {
                val fokusCp = opts.fokusAnalisisCp.ifEmpty { setOf("Kompetensi & Kata Kerja Kunci", "Konten / Lingkup Materi Esensial") }
                """
                Buat **DOKUMEN ANALISIS CAPAIAN PEMBELAJARAN (CP) KURIKULUM MERDEKA $jenjangCode 2026** untuk ${req.mapel} ${req.kelas.label} (${req.kelas.fase}) dengan cakupan **${opts.cakupanCp}**:
                1. Identitas Dokumen CP, Rasional Mata Pelajaran & Deskripsi Umum ${req.kelas.fase}
                2. Rumusan Resmi Capaian Pembelajaran (CP) per Elemen yang terkait dengan "${req.topik}"
                3. Tabel Bedah / Analisis CP yang memuat secara rinci:
                   ${if ("Kompetensi & Kata Kerja Kunci" in fokusCp) "- Kompetensi & Kata Kerja Operasional Kunci yang harus dicapai siswa" else ""}
                   ${if ("Konten / Lingkup Materi Esensial" in fokusCp) "- Konten / Lingkup Materi Esensial beserta sub-materi untuk ${req.kelas.label}" else ""}
                   ${if ("Keterkaitan Lintas Fase" in fokusCp) "- Pemetaan Keterkaitan Prasyarat dari Fase Sebelumnya & Kelanjutan ke Fase Berikutnya" else ""}
                   ${if ("Pemetaan Profil Pelajar Pancasila" in fokusCp) "- Integrasi Dimensi Profil Pelajar Pancasila yang relevan pada setiap elemen" else ""}
                4. Rekomendasi Strategi Pencapaian CP & Catatan Diferensiasi bagi Guru $jenjangCode.
                """.trimIndent()
            }

            FeatureType.TP -> {
                val kelengkapan = opts.kelengkapanTp.ifEmpty { setOf("Kode & Pemetaan Elemen CP", "Indikator Ketercapaian (IKTP)") }
                """
                Buat **DOKUMEN RUMUSAN TUJUAN PEMBELAJARAN (TP) KURIKULUM MERDEKA $jenjangCode 2026** untuk ${req.mapel} ${req.kelas.label} (${req.kelas.fase}) ${req.semester} pada materi "${req.topik}":
                1. Identitas Dokumen & Kutipan Singkat Capaian Pembelajaran (CP) Acuan
                2. Rumuskan **${opts.jumlahTpTarget}** Tujuan Pembelajaran (TP) yang operasional, terukur, dan kontekstual menggunakan pendekatan **${opts.orientasiTp}**
                3. Sajikan dalam tabel Markdown lengkap yang mencakup kolom:
                   - Kode TP & Rumusan Tujuan Pembelajaran
                   ${if ("Kode & Pemetaan Elemen CP" in kelengkapan) "- Elemen CP & Lingkup Materi Terkait" else ""}
                   ${if ("Level Kognitif (LOTS–HOTS)" in kelengkapan) "- Level Kognitif Taksonomi Bloom (C1–C6 / LOTS–MOTS–HOTS)" else ""}
                   ${if ("Indikator Ketercapaian (IKTP)" in kelengkapan) "- Indikator Ketercapaian Tujuan Pembelajaran (IKTP) terukur" else ""}
                   ${if ("Saran Asesmen Tiap TP" in kelengkapan) "- Saran Bentuk Asesmen Formatif/Sumatif yang sesuai" else ""}
                4. Catatan Penguatan Pemahaman Bermakna & Kesiapan Belajar Siswa ${req.kelas.label}.
                """.trimIndent()
            }

            FeatureType.ATP -> """
                Buat **ALUR TUJUAN PEMBELAJARAN (ATP) KURIKULUM MERDEKA $jenjangCode 2026** untuk ${req.mapel} ${req.kelas.label} (${req.kelas.fase}) dengan cakupan **${opts.cakupanAtp}**, beban **${opts.jpPerMinggu}** (${req.jenjang.jpMinutes} menit/JP), dan pola pengurutan **${opts.polaPengurutanAtp}**:
                1. Identitas ATP, Rasional Pengurutan Alur (${opts.polaPengurutanAtp}) & Total Estimasi JP
                2. Tabel Alur Tujuan Pembelajaran (ATP) lengkap berurutan dari awal hingga akhir mencakup:
                   - No / Urutan Pertemuan & Kode TP
                   - Elemen CP & Rumusan Tujuan Pembelajaran (TP) untuk "${req.topik}"
                   - Lingkup Materi / Subtopik & Kata Kunci / Glosarium Singkat
                   - Alokasi Waktu (JP) & Perkiraan Minggu Pelaksanaan
                   - Dimensi Profil Pelajar Pancasila & Rekomendasi Asesmen
                3. Diagram Alur Ringkas (format panah berurutan Tahap 1 -> Tahap 2 -> dst.) agar guru mudah memantau progres pembelajaran.
            """.trimIndent()

            FeatureType.CP_TP_ATP -> """
                Buat **DOKUMEN ANALISIS CP, TP & ATP KURIKULUM MERDEKA $jenjangCode 2026** dengan cakupan **${opts.cakupanAtp}**:
                1. Identitas Dokumen (${req.kelas.label} / ${req.kelas.fase})
                2. Kutipan & Analisis Capaian Pembelajaran (CP) Elemen terkait "${req.topik}"
                3. Identifikasi Kompetensi & Konten/Lingkup Materi
                4. Rumusan **${opts.jumlahTpTarget}** Tujuan Pembelajaran (TP) operasional menggunakan pendekatan **${opts.orientasiTp}**
                5. Tabel Alur Tujuan Pembelajaran (ATP) lengkap dengan Kode TP, Urutan Pertemuan, Estimasi JP (${req.jenjang.jpMinutes} menit/JP), Profil Pelajar Pancasila, dan Kata Kunci.
            """.trimIndent()

            FeatureType.PROTA -> """
                Buat **PROGRAM TAHUNAN (PROTA) STANDAR 2026** untuk ${req.mapel} ${req.kelas.label} (${req.kelas.fase}) dengan beban **${opts.jpPerMinggu}** dan **${opts.mingguEfektifTahunan}**:
                1. Identitas PROTA & Perhitungan Rincian Minggu Efektif serta Total JP Tahun Ajaran ${p.tahunAjaran}
                2. Tabel Distribusi Materi & Tujuan Pembelajaran Semester 1 (Ganjil) lengkap dengan Alokasi JP (memuat fokus "${req.topik}")
                3. Tabel Distribusi Materi & Tujuan Pembelajaran Semester 2 (Genap) lengkap dengan Alokasi JP
                4. Rekapitulasi Total Jam Pelajaran (JP) ${if (opts.sertakanKokurikulerP5) "Intrakurikuler dan Kokurikuler/P5 secara proporsional" else "Intrakurikuler murni"}.
            """.trimIndent()

            FeatureType.PROSEM -> """
                Buat **PROGRAM SEMESTER (PROSEM) TERINTEGRASI PROTA STANDAR 2026** untuk ${req.semester} jenjang $jenjangCode dengan beban **${opts.jpPerMinggu}** dan **${opts.mingguEfektifSemester}**:
                1. Identitas PROSEM & Analisis Hari/Minggu Efektif ${req.semester}
                2. Tabel Pemetaan Tujuan Pembelajaran (TP), Topik/Subtopik (memuat "${req.topik}"), Alokasi JP, dan Distribusi Jadwal per Bulan & Minggu (M1–M4)
                3. Jadwal Agenda Evaluasi khusus mencakup: ${opts.agendaEvaluasiProsem.joinToString(", ").ifBlank { "Asesmen Formatif & Sumatif" }}
                4. Catatan Fleksibilitas Kurikulum.
            """.trimIndent()

            FeatureType.KKTP -> """
                Buat **KRITERIA KETERCAPAIAN TUJUAN PEMBELAJARAN (KKTP) STANDAR 2026** jenjang $jenjangCode dengan pendekatan **${opts.pendekatanKktp}** dan batas ketuntasan **${opts.batasTuntasKktp}**:
                1. Identitas Dokumen & Tujuan Pembelajaran terkait "${req.topik}"
                2. Penyusunan KKTP sesuai pendekatan yang dipilih (**${opts.pendekatanKktp}**) dalam bentuk tabel yang sangat konkret dan operasional untuk siswa ${req.kelas.label}
                3. Penetapan kriteria ketuntasan pada batas **${opts.batasTuntasKktp}**
                4. Tindak lanjut & format pendukung: ${opts.tindakLanjutKktp.joinToString(", ").ifBlank { "Remedial & Pengayaan" }}.
            """.trimIndent()

            FeatureType.LKPD -> {
                val kelengkapan = opts.kelengkapanLkpd
                """
                Buat **LEMBAR KERJA PESERTA DIDIK (LKPD) — ${opts.formatLkpd.uppercase()}** bertema **${opts.jenisAktivitasLkpd}** siap cetak untuk ${req.kelas.label}:
                1. Header LKPD (${if (opts.formatLkpd.contains("Individu", ignoreCase = true)) "Nama Siswa, Kelas, Tanggal" else "Nama Kelompok, Daftar Anggota, Kelas, Tanggal"}, Tujuan Aktivitas)
                2. Petunjuk Pengerjaan yang jelas dan $karakterSiswa
                ${if ("Alat & Bahan" in kelengkapan) "3. Daftar Alat, Bahan, atau Sumber Data yang Dibutuhkan" else ""}
                4. Langkah Kegiatan / Tantangan sesuai format **${opts.formatLkpd}** dan aktivitas **${opts.jenisAktivitasLkpd}** (terstruktur langkah demi langkah dengan ruang pengamatan/jawaban)
                5. Pertanyaan Pemandu Diskusi / Refleksi & Kotak Kesimpulan
                ${if ("Rubrik Penilaian" in kelengkapan) "6. Tabel Rubrik Penilaian Aktivitas & Kerja Sama" else ""}
                ${if ("Kunci Jawaban Guru" in kelengkapan) "7. Kunci Jawaban / Panduan Skor Khusus Guru" else ""}
                """.trimIndent()
            }

            FeatureType.SOAL -> {
                val bentukDipilih = opts.bentukSoal.ifEmpty { setOf("Pilihan Ganda (PG)") }
                val kelengkapan = opts.kelengkapanSoal
                val hasPg = bentukDipilih.any { it.contains("Pilihan Ganda", ignoreCase = true) || it.contains("PG", ignoreCase = true) }
                val wantKop = kelengkapan.any { it.contains("Kop Naskah", ignoreCase = true) }
                val wantKisi = kelengkapan.any { it.contains("Kisi-Kisi", ignoreCase = true) }
                val wantKunci = kelengkapan.any { it.contains("Kunci Jawaban", ignoreCase = true) } || opts.pisahkanKunciJawaban
                val wantRubrik = kelengkapan.any { it.contains("Pembahasan", ignoreCase = true) || it.contains("Rubrik", ignoreCase = true) }
                val wantKartu = kelengkapan.any { it.contains("Kartu Soal", ignoreCase = true) }
                """
                Buat **PAKET UJIAN & BANK SOAL LENGKAP SIAP CETAK (${opts.jenisAsesmen.uppercase()})** jenjang $jenjangCode (${req.kelas.label} / ${req.kelas.fase}) dengan spesifikasi WAJIB berikut:
                - Total jumlah soal HARUS TEPAT **${opts.jumlahSoal} butir soal** yang didistribusikan proporsional HANYA pada bentuk soal yang dipilih guru: **${bentukDipilih.joinToString(", ")}** (JANGAN membuat bentuk soal di luar daftar yang dipilih!).
                - Alokasi waktu pengerjaan: **${opts.durasiUjian}**.
                ${if (hasPg) "- Untuk soal Pilihan Ganda / PG Kompleks, gunakan tepat **${opts.jumlahOpsiPg}**." else ""}
                - Tingkat kesulitan & sebaran kognitif: **${opts.tingkatKesulitan}**.
                - Kontekstual, bebas bias, bahasa jelas dan $karakterSiswa.
                - JANGAN mencantumkan kunci jawaban di dalam naskah soal siswa agar naskah siap langsung dicetak & difotokopi untuk peserta didik.

                Susunan Dokumen:
                ${if (wantKop) "1. **LEMBAR NASKAH UJIAN SISWA (SIAP FOTOKOPI)** — Kop identitas ujian (Satuan Pendidikan, Jenis Ujian: ${opts.jenisAsesmen}, Mata Pelajaran, Kelas/Semester, Alokasi Waktu: ${opts.durasiUjian}), kolom isian **Nama Siswa, Nomor Absen, Hari/Tanggal**, dan Petunjuk Umum Pengerjaan." else "1. Identitas Asesmen (${opts.jenisAsesmen}, Waktu ${opts.durasiUjian}) & Petunjuk Pengerjaan Siswa."}
                2. **NASKAH SOAL LENGKAP (${opts.jumlahSoal} Butir)** — Dikelompokkan rapi per bagian (misal: **A. Pilihan Ganda**, **B. Isian Singkat**, **C. Uraian / Esai**) sesuai bentuk yang dipilih (${bentukDipilih.joinToString(", ")}). Beri garis isian `........` yang rapi untuk soal isian/uraian.
                ---
                *(Beri penanda pemisah jelas: `--- BAGIAN KHUSUS GURU (PISAHKAN SEBELUM DIBAGIKAN KE SISWA) ---`)*
                ${if (wantKisi) "3. **TABEL KISI-KISI SOAL LENGKAP** (Kolom: No, Elemen / TP, Materi Pokok, Indikator Soal, Bentuk Soal, Level Kognitif C1–C6, Nomor Soal)." else ""}
                ${if (wantKunci) "4. **KUNCI JAWABAN LENGKAP** untuk seluruh ${opts.jumlahSoal} butir soal (terpisah rapi di bagian guru)." else ""}
                ${if (wantRubrik) "5. **PEMBAHASAN SINGKAT & PEDOMAN PENSKORAN** (bobot skor per bentuk soal, rubrik penilaian uraian, serta rumus konversi Nilai Akhir 0–100)." else ""}
                ${if (wantKartu) "6. **RINGKASAN KARTU SOAL** (contoh kartu soal HOTS terpilih lengkap dengan stimulus, indikator, dan kunci)." else ""}
                """.trimIndent()
            }

            FeatureType.MODUL_P5 -> {
                val dimensi = opts.dimensiP5.ifEmpty { setOf("Bergotong Royong", "Kreatif") }.joinToString(", ")
                """
                Buat **MODUL PROJEK KOKURIKULER / P5 KURIKULUM MERDEKA $jenjangCode 2026** bertema **${opts.temaP5}** untuk ${req.kelas.label} (${req.kelas.fase}):
                1. Identitas Modul Projek, Deskripsi Singkat & Relevansi Projek bagi Sekolah
                2. Tabel Pemetaan Dimensi, Elemen, Sub-Elemen & Target Pencapaian Fase (${req.kelas.fase}) untuk dimensi: **$dimensi**
                3. Tabel Alur Tahapan Projek (**${opts.durasiP5}**): Tahap Pengenalan, Kontekstualisasi, Aksi Nyata (**${opts.produkP5}**), Refleksi, dan Tindak Lanjut lengkap dengan rincian aktivitas & JP
                4. Panduan Pelaksanaan & Aktivitas Pendampingan Guru per Pertemuan yang $karakterSiswa
                5. Tabel Rubrik Asesmen Projek (Mulai Berkembang, Sedang Berkembang, Berkembang Sesuai Harapan, Sangat Berkembang) serta Lembar Refleksi Peserta Didik.
                """.trimIndent()
            }

            FeatureType.BAHAN_AJAR -> {
                val komponen = opts.komponenBahanAjar.ifEmpty { setOf("Uraian Materi & Contoh", "Rangkuman Inti") }
                """
                Buat **BAHAN AJAR & RINGKASAN MATERI SISWA $jenjangCode** dengan gaya penyajian **${opts.gayaBahanAjar}** dan kedalaman **${opts.kedalamanBahanAjar}** yang $karakterSiswa:
                1. Judul Bahan Ajar, Tujuan Belajar Siswa & Pengantar Kontekstual
                ${if ("Peta Konsep" in komponen) "2. Peta Konsep / Kerangka Materi (susun rapi dengan hierarki poin)" else ""}
                ${if ("Uraian Materi & Contoh" in komponen) "3. Uraian Materi Lengkap yang mudah dipahami siswa ${req.kelas.label}, disertai contoh konkret kehidupan sehari-hari dan langkah penyelesaian/analisis" else ""}
                ${if ("Fakta Menarik / Tahukah Kamu" in komponen) "4. Rubrik 'Tahukah Kamu?' berisi fakta unik dan keterkaitan materi di dunia nyata" else ""}
                ${if ("Glosarium Kosakata" in komponen) "5. Glosarium Istilah & Kosakata Penting" else ""}
                ${if ("Rangkuman Inti" in komponen) "6. Rangkuman Poin-Poin Penting Siap Hafal/Paham" else ""}
                ${if ("Latihan Cepat & Kunci" in komponen) "7. Latihan Pemahaman Cepat (5 soal) beserta Kunci Jawaban Singkat" else ""}
                """.trimIndent()
            }

            FeatureType.RUBRIK_ASESMEN -> {
                val kelengkapan = opts.kelengkapanRubrik
                """
                Buat **INSTRUMEN & RUBRIK PENILAIAN (${opts.jenisRubrik.uppercase()})** untuk ${req.mapel} ${req.kelas.label} (${req.kelas.fase}) menggunakan **${opts.skalaRubrik}**:
                1. Identitas Instrumen, Tujuan Penilaian & Petunjuk Penggunaan bagi Guru
                ${if ("Aspek & Indikator Terukur" in kelengkapan) "2. Tabel Rubrik Penilaian Detail (Aspek yang Dinilai, Indikator Konkret, Deskripsi tiap tingkat pada ${opts.skalaRubrik}, dan Bobot Skor)" else ""}
                ${if ("Format Lembar Pengamatan Kelas" in kelengkapan) "3. Tabel Format Lembar Pengamatan / Rekap Nilai Siswa di Kelas (No, Nama Siswa, Skor tiap Aspek, Total Skor, Nilai Akhir, Catatan)" else ""}
                ${if ("Rumus Konversi Nilai 0–100" in kelengkapan) "4. Pedoman Penskoran & Rumus Konversi ke Skala Nilai 0–100 beserta Predikat/Kategori" else ""}
                ${if ("Panduan Umpan Balik Siswa" in kelengkapan) "5. Contoh Kalimat Umpan Balik Konstruktif bagi Siswa sesuai Capaian" else ""}
                """.trimIndent()
            }

            FeatureType.REMEDIAL_PENGAYAAN -> {
                val includeRemedial = !opts.fokusRemedial.contains("Pengayaan Saja", ignoreCase = true)
                val includePengayaan = !opts.fokusRemedial.contains("Remedial Saja", ignoreCase = true)
                val lampiran = opts.formatRemedial
                """
                Buat **PROGRAM TINDAK LANJUT (${opts.fokusRemedial.uppercase()})** untuk ${req.mapel} ${req.kelas.label} (${req.kelas.fase}) topik "${req.topik}":
                1. Identitas Program, Tujuan Pembelajaran & Analisis Kebutuhan Tindak Lanjut
                ${if (includeRemedial) "2. Rencana Program Remedial menggunakan strategi **${opts.strategiRemedial}**: identifikasi miskonsepsi umum siswa, langkah pendampingan bertahap, dan target ketuntasan" else ""}
                ${if (includeRemedial && "Soal Latihan Remedial & Kunci" in lampiran) "3. Paket Soal Latihan Remedial Terbimbing (5 butir soal esensial bertahap) + Kunci Jawaban" else ""}
                ${if (includePengayaan) "4. Rencana Program Pengayaan berbentuk **${opts.tantanganPengayaan}**: petunjuk eksplorasi mandiri bagi siswa yang sudah melampaui KKTP" else ""}
                ${if (includePengayaan && "Tugas Tantangan Pengayaan" in lampiran) "5. Lembar Tugas Tantangan Pengayaan (HOTS / Proyek Mini) + Kriteria Penilaian" else ""}
                ${if ("Tabel Nilai Sebelum & Sesudah" in lampiran) "6. Tabel Format Administrasi Pelaksanaan & Rekap Nilai Sebelum–Sesudah Remedial/Pengayaan" else ""}
                """.trimIndent()
            }

            FeatureType.DESKRIPSI_RAPOR -> {
                val kategori = opts.kategoriCapaianRapor.ifEmpty { CurriculumData.kategoriCapaianRaporList.toSet() }.joinToString(", ")
                """
                Buat **BANK NARASI & DESKRIPSI RAPOR KURIKULUM MERDEKA ($jenjangCode)** untuk ${req.mapel} ${req.kelas.label} (${req.kelas.fase}) ${req.semester}:
                - Susun deskripsi capaian kompetensi untuk materi "${req.topik}" dengan gaya bahasa **${opts.gayaBahasaRapor}**.
                - Buat **${opts.variasiRapor}** untuk SETIAP kategori berikut: **$kategori**.
                - Setiap variasi WAJIB memiliki 2 bagian kalimat standar Kurikulum Merdeka: (a) Kompetensi tertinggi yang sudah dikuasai siswa, dan (b) Kompetensi yang masih perlu pendampingan/peningkatan dengan kalimat positif dan membangun.
                - Gunakan placeholder `[Nama Siswa]` agar guru tinggal menyalin langsung ke aplikasi e-Rapor.
                - Sajikan rapi dalam tabel Markdown (Kategori Capaian | Variasi | Kalimat Deskripsi Siap Copy e-Rapor) serta sertakan 3 contoh Catatan Wali Kelas / Motivasi Akhir Semester yang relevan.
                """.trimIndent()
            }

            // ===================== GURU BK =====================
            FeatureType.BK_RPL_KLASIKAL -> """
                Buat **RENCANA PELAKSANAAN LAYANAN (RPL) BIMBINGAN KLASIKAL** sesuai standar layanan BK Kurikulum Merdeka (POP BK) untuk Bidang **${req.mapel}** pada **${req.kelas.label}** (${req.kelas.fase}) topik "${req.topik}":
                1. Identitas Layanan (Komponen Layanan Dasar, Bidang ${req.mapel}, Fungsi: **${opts.bkFungsiLayanan}**, Sasaran, Waktu **${opts.bkAlokasiLayanan}**)
                2. Tujuan Layanan (Tujuan Umum & Tujuan Khusus terukur ranah pengenalan, akomodasi, tindakan)
                3. Materi Layanan Inti (ringkas, relevan, dan $karakterSiswa)
                4. Metode (**${opts.bkMetodeLayanan}**), Media & Alat Layanan Kreatif
                5. Langkah-Langkah Kegiatan (Tabel: Tahap Awal/Pendahuluan, Tahap Inti, Tahap Penutup beserta estimasi menit)
                6. Instrumen Evaluasi sesuai pilihan: **${opts.bkKelengkapanEvaluasiUca.joinToString(", ").ifBlank { "Evaluasi Proses & Hasil UCA" }}**
                7. Lembar Kerja Refleksi Singkat Siswa & Tindak Lanjut.
            """.trimIndent()

            FeatureType.BK_KONSELING_INDIVIDU -> """
                Buat **RPL & LEMBAR CATATAN KONSELING INDIVIDUAL** berstandar kode etik kerahasiaan BK dengan pendekatan **${opts.bkPendekatanKonseling}** (Urgensi: **${opts.bkUrgensiKasus}**, Rujukan: **${opts.bkSumberRujukan}**) untuk Bidang **${req.mapel}** topik "${req.topik}":
                - WAJIB gunakan placeholder `[Nama/Inisial Konseli]` dan `[Kelas]` tanpa identitas pribadi nyata.
                - Sertakan komponen yang dipilih: **${opts.bkTargetDokumenKonseling.joinToString(", ").ifBlank { "RPL & Catatan Konseling" }}**.
                1. Header Identitas Layanan (Komponen Layanan Responsif, Bidang ${req.mapel}, Pendekatan ${opts.bkPendekatanKonseling}, Durasi ${opts.bkAlokasiLayanan})
                2. Deskripsi Awal Permasalahan / Keluhan Utama & Analisis Penyebab Sementara
                3. Tujuan Konseling Spesifik & Target Perubahan Perilaku
                4. Tahapan Proses Konseling (Rapport, Eksplorasi Masalah, Alternatif Solusi, Pengambilan Keputusan, Komitmen & Terminasi)
                5. Contoh Pertanyaan Terbuka/Pemantik Konselor yang empatik & tidak menghakimi
                6. Rencana Kontrak Perilaku / Tugas Mandiri Konseli & Jadwal Tindak Lanjut.
            """.trimIndent()

            FeatureType.BK_KONSELING_KELOMPOK -> """
                Buat **RPL BIMBINGAN & KONSELING KELOMPOK** (**${opts.bkJumlahAnggotaKelompok}**, Pendekatan **${opts.bkPendekatanKonseling}**, Teknik **${opts.bkMetodeLayanan}**) untuk Bidang **${req.mapel}** pada **${req.kelas.label}** topik "${req.topik}":
                - Gunakan placeholder `[Anggota 1]`, `[Anggota 2]`, dst. untuk menjaga kerahasiaan.
                1. Identitas Layanan & Kriteria Pembentukan Kelompok (${opts.bkJumlahAnggotaKelompok})
                2. Tujuan Umum & Tujuan Khusus Dinamika Kelompok
                3. Skenario Tahapan Lengkap (Tahap Pembentukan, Peralihan, Kegiatan/Inti dengan teknik **${opts.bkMetodeLayanan}**, Tahap Pengakhiran) beserta alokasi waktu (**${opts.bkAlokasiLayanan}**)
                4. Pertanyaan Pemandu Diskusi & Ice Breaking yang $karakterSiswa
                5. Instrumen Evaluasi Proses & Evaluasi Hasil Kelompok + Rencana Tindak Lanjut.
            """.trimIndent()

            FeatureType.BK_PROTA_PROSEM -> """
                Buat **PROGRAM LAYANAN BK (${opts.bkCakupanProgram.uppercase()})** sesuai SKKPD & Kurikulum Merdeka untuk **${req.kelas.label}** (${req.kelas.fase}) bidang **${req.mapel}** — "${req.topik}":
                - Fokus pada komponen layanan: **${opts.bkKomponenLayanan.joinToString(", ").ifBlank { "Layanan Dasar, Responsif, Perencanaan Individual, Dukungan Sistem" }}**.
                1. Identitas Program BK & Rasional Kebutuhan Peserta Didik
                2. Struktur Komponen Layanan BK yang dipilih
                3. Tabel Distribusi Program Layanan (${opts.bkCakupanProgram}) memuat: No, Bidang Layanan, Topik/Tema, Komponen, Strategi, Sasaran, Bulan/Minggu, Alokasi Waktu
                4. Rencana Sarana Pendukung, Kolaborasi Wali Kelas/Orang Tua & Jadwal Evaluasi.
            """.trimIndent()

            FeatureType.BK_AKPD_ASESMEN -> """
                Buat **${opts.bkJenisInstrumenAsesmen.uppercase()}** Bidang **${req.mapel}** untuk **${req.kelas.label}** (${req.kelas.fase}) fokus "${req.topik}":
                - Wajib membuat tepat **${opts.bkJumlahButirAsesmen} butir pernyataan/pertanyaan** menggunakan format skala **${opts.bkSkalaAsesmen}**.
                - Komponen wajib: **${opts.bkKelengkapanAsesmen.joinToString(", ").ifBlank { "Petunjuk & Rekapitulasi" }}**.
                1. Petunjuk Pengisian Ramah Siswa (kolom `[Nama/Kode Siswa]` & penegasan kerahasiaan)
                2. Tabel **${opts.bkJumlahButirAsesmen} Butir Instrumen** (No, Sub-Bidang, Pernyataan, Kolom Jawaban ${opts.bkSkalaAsesmen})
                3. Panduan Rekapitulasi Persentase & Prioritas Kebutuhan Kelas (Tinggi, Sedang, Rendah)
                4. Template Interpretasi Hasil ke Rencana Topik RPL Klasikal & Layanan Responsif.
            """.trimIndent()

            FeatureType.BK_LAPORAN_LAYANAN -> """
                Buat **LAPORAN PELAKSANAAN & EVALUASI LAYANAN BK** periode **${opts.bkPeriodeRekap}** (Format: **${opts.bkFormatLaporan}**) Bidang **${req.mapel}** fokus "${req.topik}":
                - Komponen dilaporkan: **${opts.bkKomponenLayanan.joinToString(", ").ifBlank { "4 Komponen POP BK" }}**.
                - Gunakan placeholder `[Inisial Siswa]` jika menyebut contoh kasus agar privasi terjaga.
                1. Identitas Laporan & Pendahuluan (Dasar Pelaksanaan & Sasaran ${req.kelas.label})
                2. Tabel Rekapitulasi Keterlaksanaan Layanan (Komponen, Jumlah Sesi, Capaian, Kendala)
                3. Analisis Evaluasi Proses & Evaluasi Hasil Layanan
                4. Rekomendasi Tindak Lanjut & Koordinasi (Wali Kelas, Guru Mapel, Orang Tua)
                5. Penutup & Format Blok Tanda Tangan (Guru BK & Kepala Sekolah).
            """.trimIndent()

            FeatureType.BK_HOME_VISIT -> """
                Buat **PAKET KUNJUNGAN RUMAH (HOME VISIT)** dengan alasan/fokus **${opts.bkAlasanHomeVisit}** (Pihak Hadir: **${opts.bkPihakTerlibat.joinToString(", ").ifBlank { "Guru BK, Orang Tua/Wali" }}**) Bidang **${req.mapel}** — "${req.topik}":
                - Gunakan placeholder `[Nama Siswa]`, `[Nama Orang Tua/Wali]`, `[Alamat Rumah]`.
                - Susun HANYA bagian paket yang diminta: **${opts.bkPaketHomeVisit.joinToString(", ").ifBlank { "Surat Pemberitahuan, Panduan Wawancara, Laporan Hasil, Surat Kesepakatan" }}**.
                - Pastikan bahasa santun, empatik, kolaboratif, tidak menghakimi, serta akhiri dengan blok tanda tangan Guru BK, Orang Tua/Wali, dan Mengetahui Kepala Sekolah.
            """.trimIndent()

            FeatureType.BK_MATERI_LAYANAN -> """
                Buat **MATERI LAYANAN BK** berformat **${opts.bkFormatMateri}** dengan gaya bahasa **${opts.bkGayaMateri}** (Durasi **${opts.bkAlokasiLayanan}**) Bidang **${req.mapel}** untuk **${req.kelas.label}** (${req.kelas.fase}) topik "${req.topik}":
                1. Judul Menarik & Tujuan Pengenalan Diri bagi Siswa
                2. Pengantar Cerita / Fenomena Sehari-hari yang dekat dengan dunia siswa ($karakterSiswa)
                3. Poin-Poin Materi Inti & Tips Praktis Langkah Demi Langkah
                4. Aktivitas Refleksi Diri / Studi Kasus Diskusi Kelompok
                5. Kotak Komitmen Positif Siswa & Pesan Motivasi Guru BK.
            """.trimIndent()

            FeatureType.BK_CATATAN_ANEKDOT -> """
                Buat **FORMAT CATATAN ANEKDOT & PEMANTAUAN PERKEMBANGAN SISWA** (Lokasi: **${opts.bkLokasiAnekdot}**, Fokus Perilaku: **${opts.bkFokusPerilakuAnekdot}**, Periode: **${opts.bkPeriodeRekap}**) Bidang **${req.mapel}** — "${req.topik}":
                - WAJIB gunakan placeholder `[Inisial Siswa]` / `[Kode Peserta]` (jaga kerahasiaan data pribadi).
                1. Panduan Pengisian Objektif (membedakan fakta teramati vs interpretasi pribadi)
                2. Tabel Catatan Anekdot Lengkap (Tanggal/Waktu, Lokasi ${opts.bkLokasiAnekdot}, Perilaku Teramati Objektif, Faktor Pemicu, Tindak Lanjut Guru BK, Status Perkembangan) + 3 contoh pengisian realistis bertema "${req.topik}"
                3. Ringkasan Pola Perkembangan & Rekomendasi Kolaborasi (Wali Kelas / Orang Tua)
                4. Lembar Evaluasi Berkala (${opts.bkPeriodeRekap}).
            """.trimIndent()

            FeatureType.BK_PEMINATAN_KARIER -> """
                Buat **DOKUMEN PANDUAN PEMINATAN & PERENCANAAN KARIER** dengan fokus **${opts.bkFokusPeminatan}** (Pihak terlibat: **${opts.bkPihakTerlibat.joinToString(", ").ifBlank { "Peserta Didik, Orang Tua" }}**) Bidang **${req.mapel}** untuk **${req.kelas.label}** (${req.kelas.fase}) — "${req.topik}":
                - Gunakan placeholder `[Nama/Inisial Siswa]` pada lembar rencana pribadi.
                - Sertakan output yang diminta: **${opts.bkOutputPeminatan.joinToString(", ").ifBlank { "Panduan Pemetaan, Angket Minat, Peta Jalan Karier" }}**.
                1. Identitas Layanan Peminatan & Perencanaan Individual
                2. Tabel Pemetaan Minat, Bakat, Nilai Akademik & Rumpun Studi / Mapel Pilihan SMA/SMK
                3. Lembar Eksplorasi Studi Lanjut & Karier (refleksi siswa dan orang tua)
                4. Template Peta Jalan Karier Siswa & Rekomendasi Konsultasi Individual.
            """.trimIndent()

            FeatureType.BK_BIMBINGAN_KELOMPOK -> """
                Buat **RPL ${opts.bkFormatKelompok.uppercase()}** (Fungsi: **${opts.bkFungsiLayanan}**, Teknik: **${opts.bkMetodeLayanan}**, Waktu: **${opts.bkAlokasiLayanan}**) Bidang **${req.mapel}** untuk **${req.kelas.label}** (${req.kelas.fase}) topik "${req.topik}":
                1. Identitas Layanan (${opts.bkFormatKelompok}, Bidang ${req.mapel}, Waktu ${opts.bkAlokasiLayanan}, Metode ${opts.bkMetodeLayanan})
                2. Tujuan Umum & Tujuan Khusus (Ranah Pengenalan, Akomodasi, Tindakan)
                3. Materi Ringkas & Pesan Kunci yang $karakterSiswa
                4. Tabel Skenario Tahapan Lengkap (Pembentukan/Pengantar, Peralihan, Inti/Dinamika, Pengakhiran + estimasi menit)
                5. Pertanyaan Pemandu Diskusi, Permainan Singkat & Penutup Reflektif
                6. Instrumen Evaluasi Proses, Hasil (UCA) & Rencana Tindak Lanjut.
            """.trimIndent()

            FeatureType.BK_LKPD_ICE_BREAKING -> """
                Buat **${opts.bkFokusLkpdIce.uppercase()}** siap pakai Bidang **${req.mapel}** untuk **${req.kelas.label}** (${req.kelas.fase}) topik "${req.topik}":
                ${if (!opts.bkFokusLkpdIce.contains("Khusus Ice")) "1. **Lembar Kerja Peserta Didik (LKPD) BK** format **${opts.formatLkpd}**: Identitas (Nama/Kode, Kelas, Tanggal), Petunjuk Ramah Siswa, Aktivitas Eksplorasi/Studi Kasus, Ruang Refleksi Diri & Tabel Komitmen Tindakan Positif" else ""}
                ${if (!opts.bkFokusLkpdIce.contains("Khusus LKPD")) "2. **Kumpulan Tepat ${opts.bkJumlahIceBreaking} Permainan Ice Breaking / Energizer BK** bertujuan **${opts.bkTujuanDinamika}**: untuk masing-masing cantumkan Nama Permainan, Tujuan Dinamika, Durasi, Alat/Bahan Sederhana, Langkah Bermain, dan Pesan Refleksi terkait \"${req.topik}\"" else ""}
                3. Tips Fasilitasi Guru BK agar kelas aktif, aman, dan inklusif.
            """.trimIndent()

            FeatureType.BK_JURNAL_AGENDA -> """
                Buat **${opts.bkJenisJurnal.uppercase()}** periode **${opts.bkPeriodeRekap}** fokus **${req.mapel}** — "${req.topik}":
                - Komponen tercatat: **${opts.bkKomponenLayanan.joinToString(", ").ifBlank { "4 Komponen POP BK" }}**.
                - Gunakan placeholder `[Inisial Siswa]` / `[Kode Kelompok]` untuk menjaga kerahasiaan data pribadi.
                1. Identitas Dokumen & Ringkasan Distribusi Komponen Layanan BK
                2. Tabel **Jurnal Harian Pelaksanaan Layanan BK** (No, Hari/Tanggal, Jam/JP, Komponen & Jenis Layanan, Sasaran/Kelas, Bidang, Ringkasan Kegiatan, Hasil/Status, Tindak Lanjut) + 5 contoh baris pengisian realistis
                3. Tabel **Agenda Kerja (${opts.bkPeriodeRekap}) Guru BK** (Periode, Target Kegiatan, Pihak Terlibat, Output Dokumen, Keterangan)
                4. Rekapitulasi Capaian & Catatan Evaluasi Berkala untuk Kepala Sekolah.
            """.trimIndent()

            FeatureType.BK_ADMINISTRASI_SURAT -> """
                Buat **${opts.bkJenisSurat.uppercase()}** (Sifat: **${opts.bkSifatSurat}**, Pihak Tujuan/Terlibat: **${opts.bkPihakTerlibat.joinToString(", ").ifBlank { "Orang Tua / Wali" }}**) fokus "${req.topik}" Bidang **${req.mapel}**:
                - WAJIB gunakan placeholder `[Nomor Surat]`, `[Nama Siswa]`, `[Inisial Siswa]`, `[Kelas]`, `[Nama Orang Tua/Wali]`, `[Tanggal]`, `[Waktu]`, `[Tempat]`, `[Nama Lembaga/Ahli]`.
                - Susun naskah surat resmi yang santun, kolaboratif, bebas stigma, lengkap dengan nomor/lampiran/perihal, isi pokok, lembar konfirmasi atau berita acara jika relevan, serta blok tanda tangan Guru BK / Mengetahui Kepala Sekolah.
            """.trimIndent()

            FeatureType.BK_EVALUASI_UCA -> """
                Buat **${opts.bkJenisEvaluasiUca.uppercase()}** untuk layanan **${opts.bkSasaranEvaluasiUca}** (Skala: **${opts.bkSkalaAsesmen}**) Bidang **${req.mapel}** pada **${req.kelas.label}** (${req.kelas.fase}) topik "${req.topik}":
                - Komponen wajib: **${opts.bkKelengkapanEvaluasiUca.joinToString(", ").ifBlank { "Skala Penskoran, Refleksi Siswa, Rekap Kelas" }}**.
                1. Identitas Instrumen Evaluasi (Sasaran: ${opts.bkSasaranEvaluasiUca}, Bidang: ${req.mapel})
                2. Tabel Instrumen **Evaluasi Proses** (observasi keaktifan, kenyamanan, keterlibatan, kesesuaian tahapan; skala ${opts.bkSkalaAsesmen})
                3. Tabel Instrumen **Evaluasi Hasil — UCA (Understanding, Comfort, Action)** dalam skala ${opts.bkSkalaAsesmen} + 3 pertanyaan terbuka refleksi siswa
                4. Panduan Penskoran, Kategori Capaian & Format Rekapitulasi Kelas + Rencana Tindak Lanjut.
            """.trimIndent()

            FeatureType.BK_SOP -> """
                Buat **STANDAR OPERASIONAL PROSEDUR (SOP) TATA KELOLA PENYELENGGARAAN BIMBINGAN & KONSELING** dengan judul resmi: **"SOP ${req.topik}"** (Cakupan: **${req.mapel}**, Pihak Terkait: **${opts.bkPihakTerlibat.joinToString(", ").ifBlank { "Guru BK, Wali Kelas, Kepala Sekolah" }}**):
                - Gunakan placeholder `[Nomor Dokumen]`, `[Tanggal Berlaku]`, `[Revisi]`, `[Nama Guru BK]`, `[Nama Kepala Sekolah]`.
                - Komponen SOP wajib yang dipilih: **${opts.bkKelengkapanSop.joinToString(", ").ifBlank { "Lengkap" }}**.
                1. **Identitas Dokumen SOP** (Nama SOP, Nomor Dokumen, Unit Pengelola, Revisi, Tanggal Berlaku, Disusun Oleh, Disahkan Oleh)
                2. **Tujuan & Ruang Lingkup** jenjang $jenjangCode
                3. **Dasar Hukum / Prinsip Etik & Kerahasiaan BK** (termasuk perlindungan data murid)
                4. **Peran & Tanggung Jawab** (${opts.bkPihakTerlibat.joinToString(", ").ifBlank { "Guru BK, Wali Kelas, Guru Mapel, Kepala Sekolah, Orang Tua" }})
                5. **Tabel Prosedur Operasional Langkah demi Langkah** (No, Tahapan Kegiatan, Pelaksana, Uraian Prosedur, Dokumen/Formulir, Estimasi Waktu, Output) minimal 8–12 langkah konkret
                6. **Diagram Alur Ringkas** (`Langkah 1 -> Langkah 2 -> ...`)
                7. **Pengendalian Mutu, Evaluasi & Indikator Keberhasilan**
                8. **Daftar Lampiran Formulir & Ketentuan Perlindungan Data / Arsip Rahasia**.
            """.trimIndent()

            // ===================== KEPALA SEKOLAH (18 DOKUMEN) =====================
            FeatureType.KS_RKT_RKJM -> """
                Buat **${opts.ksJenisRkt.uppercase()}** untuk satuan pendidikan jenjang $jenjangCode sasaran **${req.mapel}** fokus "${req.topik}":
                - Prioritas Rapor Pendidikan: **${opts.ksFokusPrioritasRkt.joinToString(", ").ifBlank { "Literasi & Numerasi" }}** | Sumber Dana: **${opts.ksSumberDana}**.
                1. Pendahuluan, Visi–Misi Sekolah & Analisis SWOT / Rapor Pendidikan Ringkas
                2. Sasaran Strategis & Indikator Kinerja Utama (IKU) Berbasis Data
                3. Tabel Matriks Program Kerja (Standar SNP/Pilar, Nama Program, Tujuan, Kegiatan Utama, PJ, Jadwal Pelaksanaan, Estimasi Anggaran / ${opts.ksSumberDana}, Indikator Keberhasilan)
                4. Strategi Pemantauan, Evaluasi & Tindak Lanjut Triwulanan
                5. Penutup & Blok Pengesahan Kepala Sekolah serta Komite Sekolah.
            """.trimIndent()

            FeatureType.KS_KOSP -> """
                Buat **${opts.ksBagianKosp.uppercase()} (KOSP / KSP)** jenjang $jenjangCode fokus "${req.topik}" untuk **${req.mapel}**:
                - Pendekatan/Ciri Khas: **${opts.ksFokusKosp}** | Komponen wajib: **${opts.ksKomponenKosp.joinToString(", ").ifBlank { "Lengkap" }}**.
                1. Analisis Karakteristik Satuan Pendidikan (murid, GTK, lingkungan & kemitraan)
                2. Visi, Misi & Tujuan Satuan Pendidikan yang terukur (pendek, menengah, panjang)
                3. Pengorganisasian Pembelajaran (Intrakurikuler, Kokurikuler/P5, Ekstrakurikuler & Layanan BK)
                4. Perencanaan Pembelajaran & Prinsip Asesmen Sekolah
                5. Pendampingan, Evaluasi & Pengembangan Profesional Guru (Supervisi & Kombel).
            """.trimIndent()

            FeatureType.KS_RKAS_BOS -> """
                Buat **${opts.ksJenisRkas.uppercase()}** jenjang $jenjangCode dengan sumber dana **${opts.ksSumberDana}** fokus "${req.topik}":
                - Prioritas Komponen BOSP/SNP: **${opts.ksStandarSnp.joinToString(", ").ifBlank { "Pembelajaran & Asesmen" }}**.
                - Tandai seluruh nominal sebagai **contoh estimasi** yang siap disesuaikan dengan pagu sekolah & aplikasi ARKAS.
                1. Identitas Satuan Pendidikan, Pagu Estimasi & Asumsi Jumlah Siswa `[Jumlah Siswa]`
                2. Ringkasan Prioritas Penggunaan Dana Berdasarkan Rapor Pendidikan
                3. Tabel Rincian Anggaran / Realisasi (No, Kode/Komponen SNP, Uraian Kegiatan, Volume, Satuan, Harga Satuan Contoh, Jumlah, Triwulan/Tahap)
                4. Rekapitulasi Per Komponen & Analisis Keseimbangan Anggaran
                5. Catatan Akuntabilitas, Bukti Pajak/SPJ & Blok Pengesahan Kepala Sekolah, Bendahara & Komite.
            """.trimIndent()

            FeatureType.KS_SUPERVISI_AKADEMIK -> """
                Buat **${opts.ksTahapSupervisi.uppercase()} — SUPERVISI AKADEMIK** jenjang $jenjangCode sasaran **${req.mapel}** fokus "${req.topik}":
                - Fokus Pengamatan: **${opts.ksFokusSupervisi}** | Format Penilaian: **${opts.ksSkalaPenilaian}**.
                - Gunakan placeholder `[Nama Guru]`, `[NIP]`, `[Mata Pelajaran/Kelas]`.
                1. Rasional, Tujuan & Prinsip Supervisi Coaching
                2. Jadwal Pelaksanaan (Pra-Observasi, Observasi Kelas, Pasca-Observasi)
                3. Tabel Rubrik Instrumen Observasi Pembelajaran (${opts.ksSkalaPenilaian} + Catatan Bukti Nyata)
                4. Template Catatan Umpan Balik Coaching (Kekuatan, Area Penguatan, RTL Guru)
                5. Format Rekapitulasi Hasil Supervisi & Tanda Tangan.
            """.trimIndent()

            FeatureType.KS_SUPERVISI_TENDIK -> """
                Buat **INSTRUMEN SUPERVISI TENAGA KEPENDIDIKAN** untuk unit **${opts.ksUnitTendik}** fokus "${req.topik}":
                - Aspek Evaluasi: **${opts.ksFokusTendik.joinToString(", ").ifBlank { "Pelayanan Prima" }}** | Format: **${opts.ksSkalaPenilaian}**.
                - Gunakan placeholder `[Nama Tendik]`, `[NIP/NUPTK]`, `[Jabatan]`.
                1. Tujuan, Sasaran & Ruang Lingkup Evaluasi Unit ${opts.ksUnitTendik}
                2. Tabel Instrumen Penilaian Kinerja (${opts.ksSkalaPenilaian} + Bukti Dokumen/Observasi)
                3. Rekap Skor, Predikat Kinerja & Catatan Pembinaan
                4. Rencana Tindak Lanjut & Rekomendasi Peningkatan Layanan Sekolah
                5. Blok Pengesahan Kepala Sekolah & Tendik.
            """.trimIndent()

            FeatureType.KS_EVALUASI_PKG -> """
                Buat **${opts.ksJenisPkg.uppercase()}** (${opts.ksPeriodeEvaluasi}) sasaran **${req.mapel}** fokus "${req.topik}":
                - Komponen Wajib: **${opts.ksKomponenPkg.joinToString(", ").ifBlank { "Lengkap" }}**.
                - Gunakan placeholder `[Nama Guru/Tendik]`, `[NIP]`.
                1. Pendahuluan & Kriteria Penilaian Kinerja GTK
                2. Tabel Rekapitulasi Capaian Kinerja & Kelengkapan Perangkat
                3. Analisis Kekuatan Sekolah & Area Prioritas Pembinaan
                4. Rencana Pengembangan Keprofesian Berkelanjutan (PKB / Workshop / Kombel)
                5. Kesimpulan, Rekomendasi & Blok Tanda Tangan Kepala Sekolah.
            """.trimIndent()

            FeatureType.KS_SK_PEMBAGIAN_TUGAS -> {
                val panduanLampiran = ksSkStructureGuidance(opts.ksJenisSk)
                val namaSekolahUpper = p.namaSekolah.uppercase()
                val kotaSk = p.kota.ifBlank { "[Kota]" }
                val namaKepsek = p.namaGuru.ifBlank { p.kepalaSekolah }.ifBlank { "[Nama Kepala Sekolah]" }
                val nipKepsek = p.nipGuru.ifBlank { p.nipKepalaSekolah }.ifBlank { "[NIP Kepala Sekolah]" }
                val judulTentang = "${opts.ksJenisSk} — ${req.topik} (${req.semester}, Tahun Ajaran ${p.tahunAjaran})".uppercase()
                """
                Susun **NASKAH RESMI ${opts.ksJenisSk.uppercase()}** mengikuti **TATA NASKAH DINAS SURAT KEPUTUSAN (SK) RESMI INDONESIA**.
                ATURAN WAJIB:
                - DILARANG menulis ulang Kop Surat sekolah di baris atas (sudah otomatis dicetak sistem).
                - DILARANG memakai format RPP/laporan seperti "# Identitas Dokumen", "# A. Pendahuluan", "Semester / Topik", "Alokasi Waktu", atau tag HTML.
                - Kelengkapan Wajib: **${opts.ksKelengkapanSk.joinToString(", ").ifBlank { "Lengkap" }}**.
                - Gunakan placeholder `[Nomor SK]`, `[Tanggal Penetapan]`, `[Nama Guru/Tendik]`, `[NIP]`, `[Pangkat/Gol]`, `[Jabatan]`.
                - Untuk dasar hukum pada bagian Mengingat, tuliskan hanya regulasi pendidikan nasional yang pasti benar (UU No. 20 Tahun 2003, PP No. 17 Tahun 2010 jo. PP No. 66 Tahun 2010, dan placeholder `[Sesuaikan Permendikdasmen/Perda/SK Dinas terkait]` bila spesifik).

                IKUTI URUTAN & FORMAT MARKDOWN INI SECARA PERSIS:
                # KEPUTUSAN KEPALA $namaSekolahUpper
                # NOMOR: [Nomor SK]
                # TENTANG
                # $judulTentang
                # KEPALA $namaSekolahUpper

                **Menimbang :**
                a. bahwa [alasan perlunya penetapan ${opts.ksJenisSk} untuk kelancaran layanan di ${p.namaSekolah}];
                b. bahwa [nama/unsur yang ditugaskan dianggap cakap dan memenuhi syarat sesuai kebutuhan satuan pendidikan];
                c. bahwa berdasarkan pertimbangan pada huruf a dan huruf b, perlu menetapkan Keputusan Kepala ${p.namaSekolah} tentang ${opts.ksJenisSk}.

                **Mengingat :**
                1. Undang-Undang Nomor 20 Tahun 2003 tentang Sistem Pendidikan Nasional;
                2. Peraturan Pemerintah Nomor 17 Tahun 2010 tentang Pengelolaan dan Penyelenggaraan Pendidikan sebagaimana telah diubah dengan Peraturan Pemerintah Nomor 66 Tahun 2010;
                3. [Peraturan Menteri Pendidikan / Standar Nasional Pendidikan / Kurikulum yang relevan sesuai jenis SK];
                4. [Peraturan Daerah / Petunjuk Teknis Dinas Pendidikan setempat].

                **Memperhatikan :**
                1. Hasil Rapat Dinas Dewan Guru ${p.namaSekolah} tanggal [Tanggal Rapat];
                2. Program Kerja dan Kalender Pendidikan ${p.namaSekolah} Tahun Ajaran ${p.tahunAjaran}.

                # MEMUTUSKAN

                **Menetapkan :** **$judulTentang**

                **KESATU :** Menetapkan / mengangkat [substansi utama keputusan sesuai ${opts.ksJenisSk}] sebagaimana tercantum pada Lampiran Keputusan ini.
                **KEDUA :** [Rincian kewajiban, pelaksanaan tugas, dan pelaporan kepada Kepala Sekolah].
                **KETIGA :** Segala biaya yang timbul akibat pelaksanaan Keputusan ini dibebankan pada anggaran yang sesuai ([BOS/BOSP/RKAS — sesuaikan]).
                **KEEMPAT :** Keputusan ini mulai berlaku sejak tanggal ditetapkan, dengan ketentuan apabila di kemudian hari terdapat kekeliruan akan diadakan perbaikan sebagaimana mestinya.

                Ditetapkan di : $kotaSk
                Pada tanggal : [Tanggal Penetapan]
                Kepala ${p.namaSekolah},

                (Tanda Tangan & Stempel)

                **$namaKepsek**
                NIP. $nipKepsek

                **Tembusan :**
                1. Yth. Kepala Dinas Pendidikan [Kabupaten/Kota];
                2. Pengawas Sekolah Pembina;
                3. Ketua Komite ${p.namaSekolah};
                4. Yang bersangkutan;
                5. Arsip.

                ---
                # LAMPIRAN I
                # KEPUTUSAN KEPALA $namaSekolahUpper
                **NOMOR :** [Nomor SK]
                **TANGGAL :** [Tanggal Penetapan]
                **TENTANG :** $judulTentang

                $panduanLampiran

                $kotaSk, [Tanggal Penetapan]
                Kepala ${p.namaSekolah},

                (Tanda Tangan & Stempel)

                **$namaKepsek**
                NIP. $nipKepsek
                """.trimIndent()
            }

            FeatureType.KS_SURAT_DINAS -> {
                val panduanSurat = ksSuratStructureGuidance(
                    jenisSurat = opts.ksJenisSurat,
                    namaSekolah = p.namaSekolah,
                    kota = p.kota.ifBlank { "[Kota]" },
                    namaKepsek = p.namaGuru.ifBlank { p.kepalaSekolah }.ifBlank { "[Nama Kepala Sekolah]" },
                    nipKepsek = p.nipGuru.ifBlank { p.nipKepalaSekolah }.ifBlank { "[NIP Kepala Sekolah]" },
                    sifatSurat = opts.ksSifatSurat,
                    penerima = req.mapel,
                    perihal = req.topik,
                    kelengkapan = opts.ksKelengkapanSurat.joinToString(", ").ifBlank { "Nomor Surat" }
                )
                """
                Susun **NASKAH RESMI ${opts.ksJenisSurat.uppercase()}** (Sifat: **${opts.ksSifatSurat}**) mengikuti **TATA NASKAH DINAS PERSURATAN RESMI INDONESIA**.
                ATURAN WAJIB:
                - DILARANG menulis ulang Kop Surat sekolah di baris paling atas (sudah otomatis dicetak sistem).
                - DILARANG memakai format RPP/laporan seperti "# Identitas Dokumen", "# A. Pendahuluan", "Semester / Topik", "Alokasi Waktu", atau tag HTML.
                - Kelengkapan dipilih: **${opts.ksKelengkapanSurat.joinToString(", ").ifBlank { "Nomor Surat" }}**.
                - Gunakan placeholder `[Nomor Surat]`, `[Tanggal]`, `[Waktu]`, `[Tempat]`, `[Nama/NIP/NISN]`.
                - Ikuti persis struktur resmi tata naskah dinas berikut:

                $panduanSurat
                """.trimIndent()
            }

            FeatureType.KS_NOTULEN_RAPAT -> """
                Buat **${opts.ksFormatNotulen.uppercase()} — ${opts.ksJenisRapat.uppercase()}** sasaran **${req.mapel}** agenda "${req.topik}":
                - Bagian Wajib: **${opts.ksKelengkapanNotulen.joinToString(", ").ifBlank { "Lengkap" }}**.
                1. Identitas Rapat (Hari/Tanggal `[...]`, Waktu, Tempat, Pimpinan, Notulis, Jumlah Hadir)
                2. Agenda Pembahasan Terstruktur
                3. Ringkasan Poin Diskusi, Masukan Peserta & Pertimbangan Utama
                4. Keputusan Rapat Resmi yang Disepakati
                5. Tabel Action Plan (No, Tugas/Keputusan, PJ `[Nama]`, Target Waktu, Status)
                6. Template Daftar Hadir Singkat (bila dipilih) & Blok Pengesahan Notulis & Kepala Sekolah.
            """.trimIndent()

            FeatureType.KS_SOP_SEKOLAH -> """
                Buat **STANDAR OPERASIONAL PROSEDUR (SOP) TATA KELOLA SEKOLAH** dengan judul: **"${req.topik}"** (Cakupan: **${req.mapel}**):
                - Komponen Wajib: **${opts.ksKelengkapanSop.joinToString(", ").ifBlank { "Lengkap" }}**.
                1. Identitas Dokumen SOP (Kode `[Nomor SOP]`, Tanggal Berlaku, Revisi, Disahkan oleh Kepala Sekolah)
                2. Tujuan, Ruang Lingkup & Dasar Hukum (jenjang $jenjangCode)
                3. Definisi Istilah, Peran & Tanggung Jawab Unit Terkait
                4. Tabel Prosedur Operasional Langkah demi Langkah (No, Tahapan, Pelaksana, Uraian Prosedur, Formulir/Bukti, Waktu Layanan, Output) minimal 8–10 langkah
                5. Diagram Alur Ringkas (`Langkah 1 -> Langkah 2 -> ...`)
                6. Indikator Mutu, Evaluasi & Ketentuan Arsip.
            """.trimIndent()

            FeatureType.KS_PERATURAN_SEKOLAH -> """
                Buat **${opts.ksJenisPeraturan.uppercase()}** jenjang $jenjangCode dengan pendekatan **${opts.ksPendekatanPeraturan}** topik "${req.topik}":
                - Komponen Wajib: **${opts.ksKelengkapanPeraturan.joinToString(", ").ifBlank { "Lengkap" }}**.
                1. Pendahuluan, Tujuan & Landasan Nilai Sekolah Ramah Anak
                2. Ketentuan Umum, Hak & Kewajiban Warga Sekolah (${req.mapel})
                3. Norma Perilaku, Larangan & Pencegahan Kekerasan / Perundungan
                4. Mekanisme Pembinaan Bertahap Berbasis ${opts.ksPendekatanPeraturan}
                5. Lembar Pernyataan Kesepakatan / Pakta Integritas & Blok Tanda Tangan.
            """.trimIndent()

            FeatureType.KS_AKREDITASI_EDS -> """
                Buat **${opts.ksJenisAkreditasi.uppercase()}** jenjang $jenjangCode komponen **${opts.ksKomponenAkreditasi}** fokus "${req.topik}":
                - Kelengkapan Wajib: **${opts.ksKelengkapanAkreditasi.joinToString(", ").ifBlank { "Lengkap" }}**.
                1. Ringkasan Profil Mutu Sekolah & Konteks Rapor Pendidikan
                2. Tabel Evaluasi & Pemetaan Bukti Fisik (No, Indikator Mutu, Kondisi Saat Ini, Bukti Fisik Wajib, Status Ada/Belum, Skor Estimasi Mandiri)
                3. Analisis Kekuatan, Kesenjangan Prioritas & Akar Masalah
                4. Tabel Rencana Tindak Lanjut Perbaikan Mutu (Prioritas, Program, PJ, Jadwal Target)
                5. Penutup & Blok Pengesahan Kepala Sekolah & Tim Penjaminan Mutu Sekolah.
            """.trimIndent()

            FeatureType.KS_KALENDER_AGENDA -> """
                Buat **${opts.ksJenisKalender.uppercase()}** jenjang $jenjangCode cakupan **${opts.ksCakupanKalender}** fokus "${req.topik}":
                - Agenda Wajib Masuk: **${opts.ksKelengkapanKalender.joinToString(", ").ifBlank { "Lengkap" }}**.
                1. Ketentuan Umum & Estimasi Minggu Efektif (${p.tahunAjaran})
                2. Tabel Matriks Kalender / Agenda Per Bulan (Bulan, Minggu Efektif, Hari Libur/Jeda `[sesuaikan SK Dinas]`, Agenda Akademik/Asesmen, P5/Ekskul, Rapat/Supervisi)
                3. Ringkasan Jadwal Kegiatan Utama Sekolah (STS, SAS, Pembagian Rapor, MPLS, Ujian)
                4. Catatan Penyesuaian Daerah & Blok Pengesahan Kepala Sekolah.
            """.trimIndent()

            FeatureType.KS_SARPRAS_ASET -> """
                Buat **${opts.ksJenisSarpras.uppercase()}** untuk kategori **${opts.ksKategoriAset}** fokus "${req.topik}":
                - Kelengkapan Wajib: **${opts.ksKelengkapanSarpras.joinToString(", ").ifBlank { "Lengkap" }}**.
                - Gunakan placeholder `[Kode Barang]`, `[Tahun Perolehan]`, `[Nama PJ]`.
                1. Identitas Dokumen & Tujuan Pengelolaan Sarpras / K3
                2. Tabel Inventaris / Rencana Pemeliharaan (No, Kode, Nama Aset, Jumlah, Kondisi B/RR/RB, Kebutuhan Tindakan, Estimasi/Jadwal)
                3. Prosedur Pengawasan, Peminjaman & Pencegahan Kerusakan
                4. Rekomendasi Prioritas Pengadaan / Perbaikan Tahun Berjalan
                5. Blok Pengesahan Kepala Sekolah & Waka/Pengurus Barang.
            """.trimIndent()

            FeatureType.KS_KEPEGAWAIAN_GTK -> """
                Buat **${opts.ksJenisGtk.uppercase()}** sasaran **${req.mapel}** fokus **${opts.ksFokusGtk}** topik "${req.topik}":
                - Kelengkapan Wajib: **${opts.ksKelengkapanGtk.joinToString(", ").ifBlank { "Lengkap" }}**.
                - Gunakan placeholder `[Nama Guru/Tendik]`, `[NIP]`, `[Pangkat/Gol]`.
                1. Latar Belakang & Analisis Keadaan GTK Saat Ini
                2. Tujuan, Sasaran & Strategi Pengelolaan (${opts.ksFokusGtk})
                3. Tabel Matriks Rencana / Rekapitulasi GTK (No, Nama/Placeholder, Jabatan/Mapel, Beban Jam / Usulan, Jadwal / Target, Keterangan)
                4. Indikator Keberhasilan & Mekanisme Monitoring Kepala Sekolah
                5. Blok Pengesahan Kepala Sekolah.
            """.trimIndent()

            FeatureType.KS_PROPOSAL_LPJ -> """
                Buat **${opts.ksJenisProposal.uppercase()}** skala **${opts.ksSkalaKegiatan}** sasaran **${req.mapel}** kegiatan "${req.topik}":
                - Pengaturan RAB: **${opts.ksSertakanRab}**.
                1. Halaman Judul / Ringkasan Kegiatan
                2. Latar Belakang, Dasar Hukum & Tujuan Kegiatan
                3. Sasaran Peserta, Waktu, Tempat & Susunan Panitia (`[Nama Guru/Tendik]`)
                4. Tabel Jadwal / Rundown Kegiatan
                5. ${if (opts.ksSertakanRab.startsWith("Ya")) "Tabel Rencana Anggaran Biaya (RAB) proporsional bertanda **contoh estimasi**" else "Format Tabel RAB Kosong siap diisi bendahara"}
                6. Indikator Keberhasilan, Format Evaluasi LPJ & Blok Pengesahan.
            """.trimIndent()

            FeatureType.KS_MOU_KEMITRAAN -> """
                Buat **${opts.ksJenisMou.uppercase()}** antara sekolah dan **${opts.ksMitra}** topik "${req.topik}":
                - Klausul Wajib: **${opts.ksKelengkapanMou.joinToString(", ").ifBlank { "Lengkap" }}**.
                - Gunakan placeholder `[Nomor MoU]`, `[Nama Pimpinan Mitra]`, `[Jabatan]`, `[Alamat Mitra]`.
                1. Judul Dokumen, Nomor & Identitas Para Pihak (PIHAK PERTAMA & PIHAK KEDUA)
                2. Latar Belakang, Maksud & Tujuan Kerja Sama
                3. Ruang Lingkup Program & Hak/Kewajiban Masing-Masing Pihak
                4. Jangka Waktu, Pembiayaan, Evaluasi & Ketentuan Penyelesaian Masalah
                5. Penutup & Blok Tanda Tangan Kedua Pihak beserta Saksi.
            """.trimIndent()

            FeatureType.KS_PIDATO_SAMBUTAN -> """
                Buat **NASKAH PIDATO / SAMBUTAN RESMI KEPALA SEKOLAH** untuk acara **${opts.ksJenisPidato}** (Audiens: **${req.mapel}**, Tema: "${req.topik}"):
                - Gaya Bahasa: **${opts.ksGayaPidato}** | Estimasi Durasi: **${opts.ksDurasiPidato}**.
                1. Salam Pembuka Formal & Penghormatan Audiens yang tepat
                2. Paragraf Pembuka yang sesuai nuansa ${opts.ksGayaPidato}
                3. Tiga Pesan Utama yang terstruktur, kuat, dan mudah diingat
                4. Ajakan Kolaborasi / Pesan Motivasi bagi ${req.mapel}
                5. Penutup Formal, Doa Singkat & Salam Penutup (sertakan petunjuk jeda/intonasi singkat).
            """.trimIndent()
        }

        return "$headerIdentitas\n\nINSTRUKSI PENYUSUNAN:\n$tugasSpesifik"
    }

    private fun ksSkStructureGuidance(jenisSk: String): String {
        val j = jenisSk.lowercase()
        return when {
            "spmb" in j || "ppdb" in j ->
                "Lampiran I: Susunan Panitia SPMB/PPDB (No, Nama, NIP, Jabatan Dinas, Jabatan Panitia, Uraian Tugas); Lampiran II: Jadwal Pelaksanaan & Jalur Pendaftaran (Domisili/Afirmasi/Prestasi/Mutasi), Kuota `[...]`, dan Daftar Berkas Persyaratan."
            "pembagian tugas" in j ->
                "Lampiran I: Rekapitulasi Pembagian Tugas Mengajar (No, Nama/Placeholder, NIP, Gol/Status, Mapel, Rombel, Total JP/Minggu); Lampiran II: Daftar Tugas Tambahan (Wakasek, Wali Kelas, Kepala Perpus/Lab, Guru Piket) & Jadwal Pengawasan."
            "bosp" in j || "bos" in j ->
                "Lampiran I: Susunan Tim Manajemen BOSP/BOS (Penanggung Jawab, Bendahara, Anggota/Perwakilan Komite); Lampiran II: Matriks Uraian Tugas Pengelolaan, Pengadministrasian, Pelaporan & Pemeriksaan Kas."
            "tppk" in j ->
                "Lampiran I: Susunan Tim TPPK (unsur Pendidik, Komite/Orang Tua, Tendik sesuai ketentuan pencegahan kekerasan di satuan pendidikan); Lampiran II: Alur Penanganan Laporan, Perlindungan Korban & Kontak Pengaduan Sekolah."
            "asesmen" in j || "ujian" in j ->
                "Lampiran I: Susunan Panitia Asesmen/Ujian (Penanggung Jawab, Ketua, Sekretaris, Bendahara, Seksi Naskah/Pengawas/Korektor); Lampiran II: Rincian Tugas, Jadwal Pelaksanaan & Pakta Integritas Pengawas."
            "kurikulum" in j || "ksp" in j || "kosp" in j ->
                "Lampiran I: Susunan Tim Pengembang Kurikulum Satuan Pendidikan (Kepala Sekolah, Guru, BK, Komite, Pengawas/Narasumber); Lampiran II: Jadwal Review, Revisi & Pengesahan KSP."
            "kelulusan" in j || "kenaikan" in j ->
                "Lampiran I: Kriteria Kelulusan/Kenaikan Kelas & Rekap Hasil Rapat Pleno Dewan Guru (`[Jumlah Peserta]`, `[Lulus/Naik]`, `[Persentase]`); Lampiran II: Daftar Penetapan Peserta Didik dengan placeholder `[Nama Siswa]`, `[NISN]`, `[Keterangan]`."
            "mpls" in j ->
                "Lampiran I: Susunan Panitia MPLS & Pendamping; Lampiran II: Rancangan Rundown Kegiatan Ramah Anak (Bebas Perpeloncoan) Hari 1–3."
            "operator" in j || "dapodik" in j || "it" in j ->
                "Lampiran I: Penugasan Operator Sekolah, Admin Dapodik/ARKAS/Rapor & Tim IT; Lampiran II: Matriks Sistem Aplikasi, Tanggung Jawab Keamanan Data & Jadwal Pemutakhiran."
            "non-asn" in j || "gtt" in j || "ptt" in j || "pengangkatan" in j ->
                "Lampiran I: Data Penugasan GTK Non-ASN (`[Nama]`, `[NUPTK/NIK]`, `[Pendidikan]`, `[Tugas/Mapel]`, `[Sumber Honor]`, `[TMT]`) serta Klausul Evaluasi Kinerja Berkala."
            "ekstrakurikuler" in j || "p5" in j || "kokurikuler" in j ->
                "Lampiran I: Daftar Pembina Ekstrakurikuler & Koordinator Projek P5/Kokurikuler (No, Nama, NIP, Bidang/Tema, Hari Latihan, Target Capaian); Lampiran II: Uraian Tugas & Format Jurnal Pembinaan."
            "wali kelas" in j || "piket" in j || "osis" in j ->
                "Lampiran I: Daftar Wali Kelas & Rombel Binaan; Lampiran II: Jadwal Guru Piket Harian & Susunan Pembina OSIS/MPK."
            "akreditasi" in j || "eds" in j || "mutu" in j ->
                "Lampiran I: Susunan Tim Penjaminan Mutu, EDS & Akreditasi; Lampiran II: Pembagian Koordinator Bukti Fisik per Komponen Mutu & Jadwal Persiapan Visitasi."
            else ->
                "Lampiran I: Tabel Susunan Tim / Penugasan (No, Nama/Placeholder, NIP, Jabatan Dinas, Jabatan Tim/Panitia, Uraian Tugas Pokok); Lampiran II: Jadwal Pelaksanaan & Indikator Pelaporan."
        }
    }

    private fun ksSuratStructureGuidance(
        jenisSurat: String,
        namaSekolah: String,
        kota: String,
        namaKepsek: String,
        nipKepsek: String,
        sifatSurat: String,
        penerima: String,
        perihal: String,
        kelengkapan: String
    ): String {
        val j = jenisSurat.lowercase()
        val hasTembusan = "tembusan" in kelengkapan.lowercase()
        val hasLampiran = "lampiran" in kelengkapan.lowercase()
        val hasKontakTu = "kontak" in kelengkapan.lowercase() || "tu" in kelengkapan.lowercase()
        val hasBalasan = "balasan" in kelengkapan.lowercase() || "tanda terima" in kelengkapan.lowercase()
        val closingKepsek = """
            $kota, [Tanggal Surat]
            Kepala $namaSekolah,

            (Tanda Tangan & Stempel)

            **$namaKepsek**
            NIP. $nipKepsek
        """.trimIndent()
        val tembusanBlock = if (hasTembusan) {
            "\n\n**Tembusan :**\n1. Yth. [Pihak Tembusan 1];\n2. Arsip."
        } else ""
        val kontakLine = if (hasKontakTu) {
            " Untuk informasi/konfirmasi kehadiran, dapat menghubungi Tata Usaha $namaSekolah melalui [Nomor Telepon / WhatsApp TU]."
        } else ""
        val balasanBlock = if (hasBalasan) {
            "\n\n---\n### Lembar Tanda Terima / Balasan Surat\n- Telah diterima oleh : [Nama Penerima]\n- Hubungan / Jabatan : [Orang Tua / Jabatan]\n- Hari / Tanggal : [Hari, Tanggal]\n- Tanda Tangan : ____________________"
        } else ""

        return when {
            "surat tugas" in j || "sppd" in j -> """
                # SURAT TUGAS
                # NOMOR: [Nomor Surat]

                **Dasar :**
                1. [Nomor, tanggal, dan perihal surat undangan / perintah dinas / dasar pelaksanaan kegiatan];
                2. Program kerja dan kebutuhan kedinasan $namaSekolah Tahun Ajaran berjalan.

                # MENUGASKAN

                **Kepada :**
                Buat tabel Markdown rapi dengan kolom:
                | No | Nama | NIP / NUPTK | Pangkat / Gol. | Jabatan |
                (Isi minimal 3–4 baris placeholder `[Nama Guru/Tendik]`, `[NIP/NUPTK]`, `[Pangkat/Gol]`, `[Jabatan]` yang relevan dengan sasaran $penerima.)

                **Untuk :**
                1. Melaksanakan tugas **$perihal** sesuai ketentuan kegiatan;
                2. Hari / Tanggal : [Hari, Tanggal Pelaksanaan];
                3. Waktu : [Pukul mulai s.d. selesai];
                4. Tempat : [Nama Tempat / Alamat Lengkap];
                5. Menyampaikan laporan tertulis hasil pelaksanaan tugas kepada Kepala $namaSekolah paling lambat [3 (tiga)] hari kerja setelah kegiatan selesai.

                Demikian surat tugas ini dibuat untuk dilaksanakan dengan penuh tanggung jawab dan dipergunakan sebagaimana mestinya.

                $closingKepsek$tembusanBlock

                (Bila relevan SPPD, tambahkan tabel ringkas Verifikasi Kedatangan & Kepulangan di bagian bawah: Berangkat dari | Tiba di | Tanda Tangan & Stempel Pejabat Setempat.)
            """.trimIndent()

            "keterangan lulus" in j || "skl" in j -> """
                # SURAT KETERANGAN LULUS
                # NOMOR: [Nomor Surat]

                Yang bertanda tangan di bawah ini, Kepala **$namaSekolah**, menerangkan bahwa:
                - Nama Lengkap : [Nama Lengkap Peserta Didik]
                - Tempat, Tanggal Lahir : [Tempat, Tanggal Lahir]
                - Nama Orang Tua / Wali : [Nama Orang Tua/Wali]
                - NIS / NISN : [NIS] / [NISN]
                - Nomor Peserta Ujian : [Nomor Peserta]

                Berdasarkan hasil rapat pleno dewan guru $namaSekolah tanggal [Tanggal Rapat Pleno] tentang penetapan kelulusan peserta didik, nama tersebut di atas dinyatakan:

                # LULUS

                dari satuan pendidikan $namaSekolah dengan daftar capaian nilai sebagai berikut:
                (Buat tabel Markdown: | No | Mata Pelajaran | Nilai Rata-Rata | sesuai jenjang.)

                Demikian Surat Keterangan Lulus ini dibuat dengan sebenarnya untuk dipergunakan sebagaimana mestinya hingga ijazah asli diterbitkan.

                (Sertakan keterangan `[Pas Foto 3x4]` sebelum/sejajar tanda tangan.)
                $closingKepsek
            """.trimIndent()

            "keterangan aktif" in j || "kelakuan baik" in j || "pengalaman mengajar" in j || "rekomendasi" in j -> """
                # ${jenisSurat.uppercase()}
                # NOMOR: [Nomor Surat]

                Yang bertanda tangan di bawah ini:
                - Nama : **$namaKepsek**
                - NIP : $nipKepsek
                - Jabatan : Kepala $namaSekolah
                - Unit Kerja : $namaSekolah

                Dengan ini menerangkan / merekomendasikan dengan sebenarnya bahwa:
                - Nama : [Nama Lengkap]
                - Tempat, Tanggal Lahir : [Tempat, Tanggal Lahir]
                - NIS / NISN atau NIP / NUPTK : [Nomor Identitas]
                - Kelas / Jabatan : [Kelas / Jabatan]
                - Alamat : [Alamat Lengkap]

                Paragraf isi pernyataan resmi sesuai perihal **$perihal** (status aktif, kelakuan baik, pengalaman mengajar, atau rekomendasi), serta keperluan penggunaan surat.

                Demikian surat ini dibuat dengan sebenarnya untuk dipergunakan sebagaimana mestinya.

                $closingKepsek$tembusanBlock
            """.trimIndent()

            "pindah" in j || "mutasi" in j -> """
                Nomor : [Nomor Surat]
                Sifat : $sifatSurat
                Lampiran : ${if (hasLampiran) "[1 Berkas]" else "-"}
                Hal : Surat Keterangan Pindah / Mutasi Siswa

                $kota, [Tanggal Surat]

                Yth. Kepala [Nama Sekolah Tujuan]
                di [Alamat / Kota Tujuan]

                Dengan hormat,
                Yang bertanda tangan di bawah ini Kepala $namaSekolah menerangkan bahwa peserta didik berikut:
                - Nama : [Nama Lengkap Siswa]
                - Tempat, Tanggal Lahir : [Tempat, Tanggal Lahir]
                - NIS / NISN : [NIS] / [NISN]
                - Kelas / Fase : [Kelas]
                - Nama Orang Tua / Wali : [Nama Orang Tua/Wali]

                Benar merupakan peserta didik $namaSekolah yang mengajukan pindah/mutasi ke **[Nama Sekolah Tujuan]** dengan alasan **[Alasan Mutasi]**. Kelengkapan administrasi (Buku Rapor, Surat Permohonan Orang Tua, dan kesiapan mutasi Dapodik) telah diverifikasi.

                Demikian surat keterangan ini dibuat untuk dapat dipergunakan sebagaimana mestinya. Atas perhatian dan kerja sama Bapak/Ibu, kami ucapkan terima kasih.

                $closingKepsek$tembusanBlock
            """.trimIndent()

            "kuasa" in j || "mandat" in j -> """
                # ${jenisSurat.uppercase()}
                # NOMOR: [Nomor Surat]

                Yang bertanda tangan di bawah ini:
                **PIHAK PERTAMA (Pemberi Kuasa / Mandat)**
                - Nama : **$namaKepsek**
                - NIP : $nipKepsek
                - Jabatan : Kepala $namaSekolah

                Memberikan kuasa/mandat sepenuhnya kepada:
                **PIHAK KEDUA (Penerima Kuasa / Mandat)**
                - Nama : [Nama Penerima Kuasa]
                - NIP / NUPTK : [NIP/NUPTK]
                - Jabatan : [Jabatan]

                Untuk bertindak atas nama pemberi kuasa dalam hal: **$perihal**.
                Cantumkan batas kewenangan, jangka waktu berlaku, serta kewajiban melaporkan hasil pelaksanaan kepada pemberi kuasa.

                Demikian surat ini dibuat dengan penuh tanggung jawab untuk dipergunakan sebagaimana mestinya.

                (Buat tabel 2 kolom tanda tangan tanpa header: Penerima Kuasa di kiri | Pemberi Kuasa di kanan beserta catatan `[Meterai Rp10.000]`.)
            """.trimIndent()

            "berita acara" in j -> """
                # BERITA ACARA
                # NOMOR: [Nomor Berita Acara]

                Pada hari ini **[Hari]**, tanggal **[Tanggal]**, bulan **[Bulan]**, tahun **[Tahun]**, bertempat di **[Tempat Pelaksanaan]** pada $namaSekolah, telah dilaksanakan **$perihal** oleh pihak-pihak berikut:
                1. **PIHAK PERTAMA** : [Nama, NIP, Jabatan]
                2. **PIHAK KEDUA** : [Nama, NIP, Jabatan]

                Sajikan uraian lengkap hasil kegiatan / kesepakatan / daftar barang serah terima dalam tabel Markdown (`| No | Uraian / Nama Barang | Jumlah | Kondisi | Keterangan |`).

                Demikian Berita Acara ini dibuat dengan sebenarnya untuk dipergunakan sebagaimana mestinya.

                (Buat tabel 2 kolom tanda tangan: Pihak Kedua di kiri | Pihak Pertama di kanan, lalu blok Saksi-saksi & Mengetahui Kepala $namaSekolah — $namaKepsek, NIP. $nipKepsek.)
            """.trimIndent()

            "dispensasi" in j -> """
                # SURAT DISPENSASI
                # NOMOR: [Nomor Surat]

                Yang bertanda tangan di bawah ini, Kepala **$namaSekolah**, berdasarkan **[Dasar Kegiatan / Undangan Resmi]**, dengan ini memberikan dispensasi kepada peserta didik berikut:

                Buat tabel Markdown:
                | No | Nama Peserta Didik | NISN | Kelas | Keterangan / Peran |
                (Isi minimal 3–5 baris placeholder.)

                Untuk mengikuti kegiatan **$perihal** pada:
                - Hari / Tanggal : [Hari, Tanggal]
                - Waktu : [Pukul mulai s.d. selesai]
                - Tempat : [Tempat Pelaksanaan]

                Peserta didik tersebut diberikan izin tidak mengikuti pembelajaran tatap muka pada waktu di atas dengan ketentuan tetap menyelesaikan tugas/asesmen susulan sesuai arahan guru mata pelajaran.

                Demikian surat dispensasi ini dibuat untuk dipergunakan sebagaimana mestinya.

                $closingKepsek$tembusanBlock
            """.trimIndent()

            else -> """
                Nomor : [Nomor Surat]
                Sifat : $sifatSurat
                Lampiran : ${if (hasLampiran) "[1 Berkas / Lampiran]" else "-"}
                Hal : $perihal

                $kota, [Tanggal Surat]

                Yth. $penerima
                di [Tempat]

                Dengan hormat,

                Paragraf pembuka formal, santun, dan langsung ke maksud surat sesuai jenis **$jenisSurat** dan perihal **$perihal**.
                Sajikan isi pokok secara rapi: bila Undangan/Panggilan Orang Tua/Pertemuan, cantumkan rincian sejajar (`- Hari / Tanggal : [Hari, Tanggal]`, `- Pukul : [Waktu]`, `- Tempat : [Tempat]`, `- Agenda : [Agenda]`); bila Edaran/Pemberitahuan/Teguran/Permohonan, susun poin bernomor yang jelas, objektif, dan profesional.${if (hasLampiran) " Sertakan ringkasan tabel lampiran bila relevan." else ""}

                Demikian surat ini kami sampaikan. Atas perhatian, kehadiran, dan kerja sama Bapak/Ibu, kami mengucapkan terima kasih.$kontakLine

                $closingKepsek$tembusanBlock$balasanBlock
            """.trimIndent()
        }
    }
}
