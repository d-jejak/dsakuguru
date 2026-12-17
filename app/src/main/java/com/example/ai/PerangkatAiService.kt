package com.example.ai

import android.util.Log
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
import kotlinx.coroutines.withTimeout

private const val TAG = "PerangkatAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

    private val systemPrompt = content {
        text(
            """
            Anda adalah pakar kurikulum pendidikan dasar dan menengah pertama Indonesia (Kurikulum Merdeka SD & SMP standar 2026 serta pendekatan Pembelajaran Mendalam / Deep Learning).
            Tugas Anda menyusun perangkat pembelajaran Guru SD (Kelas 1-6, Fase A/B/C, 35 menit/JP) dan Guru SMP (Kelas 7-9, Fase D, 40 menit/JP) yang TERSUSUN SANGAT RAPI DAN SIAP CETAK (untuk ekspor Word .docx dan PDF A4):
            1. Mulai langsung dari isi dokumen resmi tanpa kata pengantar percakapan (jangan tulis "Halo", "Berikut ini...", atau emoji).
            2. Gunakan struktur hierarki resmi yang rapi dengan Markdown murni: # untuk judul bagian utama, ## untuk subbagian (A., B., C., dst.), ### untuk rincian, serta daftar bernomor/poin (-) yang sistematis.
            3. Gunakan tabel Markdown standar (| Kolom 1 | Kolom 2 |) untuk rincian yang cocok berbentuk tabel seperti Langkah Pembelajaran & Alokasi Waktu, Silabus ATP Plus, Kisi-Kisi Soal, Rubrik Penilaian, PROTA, dan PROSEM.
            4. DILARANG KERAS menggunakan tag atau kode HTML apa pun di seluruh dokumen (JANGAN pernah menulis <br>, <br/>, <p>, <b>, <i>, <u>, <ul>, <li>, <ol>, <table>, <tr>, <td>, <div>, <span>, <hr>, <h1>-<h6>, <sup>, <sub>, maupun entitas HTML seperti &nbsp; atau &amp;). Di dalam sel tabel Markdown, pisahkan poin dengan tanda titik koma (;) atau penomoran biasa dalam satu baris tanpa <br>.
            5. JANGAN menulis ulang kop surat atau blok tanda tangan ASCII di bagian akhir karena sistem ekspor Word dan PDF akan menempelkan Kop Surat Sekolah, Tabel Identitas resmi, dan Blok Pengesahan Kepala Sekolah & Guru 2 kolom secara otomatis.
            6. Sesuaikan kedalaman materi, gaya bahasa, dan kompleksitas HOTS dengan jenjang (SD konkret & ramah anak; SMP analitis, kontekstual, kritis & kolaboratif).
            """.trimIndent()
        )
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
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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

    suspend fun generatePerangkatStreaming(
        request: GenerationRequest,
        onReset: () -> Unit,
        onChunk: (String) -> Unit
    ): String {
        val appCheckError = ensureAppCheckTokenReady()
        if (appCheckError != null) {
            throw IllegalStateException(
                "Verifikasi keamanan Firebase App Check gagal. $appCheckError"
            )
        }

        val prompt = buildPrompt(request)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                streamWithModel(primaryModel, prompt, onReset, onChunk)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                val msg = e.message.orEmpty()
                if (msg.contains("app check", ignoreCase = true)) {
                    throw IllegalStateException(
                        "Verifikasi keamanan Firebase App Check ditolak server [$activeAppCheckProviderSummary]: $msg",
                        e
                    )
                }
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) {
            streamWithModel(fallbackModel, prompt, onReset, onChunk)
        }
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
        val jenjangCode = req.jenjang.code
        val peranGuru = if (req.jenjang == JenjangPendidikan.SD) "Guru Kelas" else "Guru Mata Pelajaran"
        val karakterSiswa = if (req.jenjang == JenjangPendidikan.SD) {
            "ramah anak SD, konkret, visual, dan menyenangkan"
        } else {
            "kontekstual untuk remaja SMP Fase D, mendorong penalaran kritis, literasi-numerasi, dan pemecahan masalah nyata"
        }

        val headerIdentitas = """
            IDENTITAS PERANGKAT:
            - Satuan Pendidikan: ${p.namaSekolah}
            - Jenjang Pendidikan: ${req.jenjang.fullLabel} (${req.jenjang.jpMinutes} menit/JP)
            - Nama $peranGuru: ${p.namaGuru} (NIP: ${p.nipGuru})
            - Kepala Sekolah: ${p.kepalaSekolah} (NIP: ${p.nipKepalaSekolah})
            - Kota & Tahun Ajaran: ${p.kota}, ${p.tahunAjaran}
            - Kelas / Fase: ${req.kelas.label} / ${req.kelas.fase}
            - Mata Pelajaran: ${req.mapel}
            - Semester: ${req.semester}
            - Topik / Materi Pokok: ${req.topik}
            - Alokasi Waktu: ${req.alokasiWaktu}
            - Model / Pendekatan Pembelajaran: ${req.modelPembelajaran}
            ${if (req.catatanKhusus.isNotBlank()) "- Catatan Khusus Guru: ${req.catatanKhusus}" else ""}
        """.trimIndent()

        val tugasSpesifik = when (req.featureType) {
            FeatureType.PAKET_LENGKAP -> """
                Buat **PAKET PERANGKAT PEMBELAJARAN LENGKAP $jenjangCode (1-KLIK)** dalam satu dokumen terstruktur yang mencakup 3 bagian utama secara utuh dan operasional:

                # BAGIAN 1: RPP / MODUL AJAR LENGKAP ($jenjangCode - ${req.kelas.fase})
                - Identitas Lengkap & Kompetensi Awal
                - Dimensi Profil Pelajar Pancasila & Target Peserta Didik
                - Capaian Pembelajaran (CP), Tujuan Pembelajaran (TP), dan Pemahaman Bermakna
                - Pertanyaan Pemantik yang $karakterSiswa
                - Langkah Kegiatan Pembelajaran detail (${req.modelPembelajaran}): Pendahuluan (menit), Kegiatan Inti (menit, terintegrasi diferensiasi konten/proses/produk), Penutup & Refleksi (menit)
                - Asesmen Formatif, Sumatif, Pengayaan & Remedial

                # BAGIAN 2: SILABUS MODERN (FORMAT ATP PLUS)
                - Rasional & Peta Alur Tujuan Pembelajaran (ATP) untuk topik ini
                - Elemen, Tujuan Pembelajaran, Indikator Ketercapaian (IKTP), Materi Pokok, Aktivitas Pembelajaran Bermakna, Alokasi Waktu, Sumber Belajar, serta Rekomendasi Media Kreatif & Sumber Digital/Alat Peraga di kelas $jenjangCode

                # BAGIAN 3: BAHAN AJAR & RINGKASAN MATERI SISWA
                - Uraian Materi Bacaan Interaktif yang $karakterSiswa untuk ${req.kelas.label}
                - Glosarium / Kosakata Penting & Studi Kasus / Contoh Kontekstual
                - Mini LKPD / Aktivitas Kelompok & 5 Soal Latihan beserta Kunci Jawaban & Rubrik Penilaian

                Akhiri dengan blok Pengesahan / Tanda Tangan Kepala Sekolah dan $peranGuru (${p.kota}, ${p.tahunAjaran}).
            """.trimIndent()

            FeatureType.RPP -> """
                Buat **RENCANA PELAKSANAAN PEMBELAJARAN (RPP) KURIKULUM MERDEKA $jenjangCode 2026** yang sangat rinci, kreatif, dan siap ajar:
                1. Identitas RPP lengkap (${req.kelas.label} / ${req.kelas.fase})
                2. Capaian Pembelajaran (CP) & Tujuan Pembelajaran (TP) terukur (ABCD)
                3. Profil Pelajar Pancasila & Pemahaman Bermakna
                4. Sarana, Prasarana, dan Media Pembelajaran Kreatif
                5. Langkah Pembelajaran Berdiferensiasi dengan model ${req.modelPembelajaran} (Pendahuluan, Inti dengan sintaks lengkap, Penutup & Refleksi Guru/Siswa) lengkap dengan estimasi menit
                6. Instrumen Asesmen (Diagnostik, Formatif, Sumatif) + Rubrik Penilaian Sikap, Pengetahuan, Keterampilan
                7. Tindak Lanjut Remedial & Pengayaan
                8. Blok Tanda Tangan $peranGuru dan Kepala Sekolah.
            """.trimIndent()

            FeatureType.SILABUS -> """
                Buat **SILABUS MODERN BERFORMAT ATP PLUS & REKOMENDASI MEDIA KREATIF** untuk Guru $jenjangCode:
                1. Identitas Silabus & Deskripsi Umum Fase (${req.kelas.fase})
                2. Pemetaan Elemen, Capaian Pembelajaran (CP), Tujuan Pembelajaran (TP), dan Alur Tujuan Pembelajaran (ATP)
                3. Rincian Unit Pembelajaran: Materi Pokok, Indikator Pencapaian, Kegiatan Pembelajaran Aktif (${req.modelPembelajaran}), Profil Pelajar Pancasila, Jenis Asesmen, dan Alokasi Waktu
                4. Rekomendasi Media Pembelajaran Kreatif (media konkret, visual, simulasi/digital yang sesuai jenjang $jenjangCode)
                5. Daftar Sumber Belajar Utama & Pendukung
                6. Blok Tanda Tangan Pengesahan.
            """.trimIndent()

            FeatureType.MODUL_AJAR -> """
                Buat **MODUL AJAR & BAHAN AJAR INTERAKTIF $jenjangCode** yang lengkap dan $karakterSiswa:
                1. Informasi Umum & Peta Konsep Materi
                2. Tujuan Pembelajaran & Pertanyaan Pemantik Kontekstual
                3. Bahan Ajar / Uraian Materi Lengkap dengan pengantar kontekstual, contoh nyata, ilustrasi deskriptif, dan kotak wawasan penting
                4. Aktivitas Interaktif Siswa (Eksplorasi, Diskusi, Eksperimen/Proyek Mini)
                5. Glosarium (Istilah Penting untuk Siswa $jenjangCode)
                6. Uji Pemahaman + Kunci Jawaban + Lembar Refleksi Diri Siswa
                7. Blok Tanda Tangan $peranGuru dan Kepala Sekolah.
            """.trimIndent()

            FeatureType.CP_TP_ATP -> """
                Buat **DOKUMEN ANALISIS CP, TP & ATP KURIKULUM MERDEKA $jenjangCode 2026**:
                1. Identitas Dokumen (${req.kelas.label} / ${req.kelas.fase})
                2. Kutipan & Analisis Capaian Pembelajaran (CP) Elemen terkait topik "${req.topik}"
                3. Identifikasi Kompetensi & Konten/Lingkup Materi
                4. Rumusan Tujuan Pembelajaran (TP) yang operasional dan berurutan
                5. Alur Tujuan Pembelajaran (ATP) lengkap dengan Kode TP, Urutan Pertemuan, Estimasi JP (${req.jenjang.jpMinutes} menit/JP), Profil Pelajar Pancasila, dan Kata Kunci
                6. Blok Tanda Tangan Pengesahan.
            """.trimIndent()

            FeatureType.PROTA -> """
                Buat **PROGRAM TAHUNAN (PROTA) STANDAR 2026** untuk ${req.mapel} ${req.kelas.label} (${req.kelas.fase}):
                1. Identitas PROTA & Perhitungan Minggu Efektif Tahun Ajaran ${p.tahunAjaran}
                2. Rincian Distribusi Materi & Tujuan Pembelajaran Semester 1 (Ganjil) lengkap dengan Alokasi JP (dengan penekanan detail pada topik "${req.topik}")
                3. Rincian Distribusi Materi & Tujuan Pembelajaran Semester 2 (Genap) lengkap dengan Alokasi JP
                4. Rekapitulasi Total Jam Pelajaran (JP) Intrakurikuler dan Kokurikuler/P5
                5. Blok Tanda Tangan Kepala Sekolah dan $peranGuru.
            """.trimIndent()

            FeatureType.PROSEM -> """
                Buat **PROGRAM SEMESTER (PROSEM) TERINTEGRASI PROTA STANDAR 2026** untuk ${req.semester} jenjang $jenjangCode:
                1. Identitas PROSEM & Analisis Hari/Minggu Efektif ${req.semester}
                2. Pemetaan Tujuan Pembelajaran (TP), Topik/Subtopik (memuat "${req.topik}"), Alokasi JP, dan Distribusi Jadwal per Bulan & Minggu (M1–M4)
                3. Jadwal Asesmen Formatif, Sumatif Lingkup Materi, Sumatif Tengah Semester (STS), dan Sumatif Akhir Semester (SAS)
                4. Catatan Fleksibilitas Kurikulum & Pengesahan Tanda Tangan.
            """.trimIndent()

            FeatureType.KKTP -> """
                Buat **KRITERIA KETERCAPAIAN TUJUAN PEMBELAJARAN (KKTP) STANDAR 2026** jenjang $jenjangCode:
                1. Identitas Dokumen & Tujuan Pembelajaran
                2. Pendekatan Deskripsi Kriteria (Memadai / Belum Memadai)
                3. Pendekatan Rubrik 4 Tingkat (Baru Berkembang, Layak, Cakap, Mahir) dengan deskripsi capaian siswa $jenjangCode yang sangat konkret
                4. Pendekatan Interval Nilai (0-40%, 41-65%, 66-85%, 86-100%) lengkap dengan rekomendasi tindak lanjut (Remedial & Pengayaan)
                5. Contoh Format Rekapitulasi KKTP Kelas & Pengesahan.
            """.trimIndent()

            FeatureType.LKPD -> """
                Buat **LEMBAR KERJA PESERTA DIDIK (LKPD) KELOMPOK KREATIF** siap cetak untuk ${req.kelas.label}:
                1. Header LKPD (Nama Kelompok, Anggota, Kelas, Tanggal, Tujuan Aktivitas)
                2. Petunjuk Pengerjaan yang jelas dan terstruktur
                3. Alat, Bahan, atau Sumber Data yang dibutuhkan
                4. Tantangan / Langkah Kerja Kelompok Kolaboratif (Tahap Amati/Analisis, Diskusikan, Eksperimen/Buat Karya, Presentasikan)
                5. Pertanyaan Pemandu Diskusi Kritis & Kotak Kesimpulan Kelompok
                6. Rubrik Penilaian Kerja Sama Kelompok & Kunci Jawaban Guru.
            """.trimIndent()

            FeatureType.SOAL -> """
                Buat **INSTRUMEN EVALUASI & BANK SOAL LENGKAP (HOTS & LITERASI/NUMERASI $jenjangCode)**:
                1. Identitas & Kisi-Kisi Soal (Nomor, TP, Indikator, Level Kognitif C1-C6, Bentuk Soal)
                2. 10 Soal Pilihan Ganda kontekstual untuk ${req.kelas.label} (opsi A, B, C, D)
                3. 5 Soal Isian Singkat
                4. 3 Soal Uraian / Pemecahan Masalah HOTS
                5. Kunci Jawaban Lengkap, Pembahasan Singkat, dan Pedoman Penskoran (Rumus Nilai 0-100)
                6. Blok Pengesahan $peranGuru.
            """.trimIndent()
        }

        return "$headerIdentitas\n\nINSTRUKSI PENYUSUNAN:\n$tugasSpesifik"
    }
}
