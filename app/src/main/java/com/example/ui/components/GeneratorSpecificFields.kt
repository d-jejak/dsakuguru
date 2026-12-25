package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CurriculumData
import com.example.model.FeatureType
import com.example.model.PerangkatSpecificOptions
import com.example.ui.GeneratorFormState
import com.example.ui.theme.VioletPrimary

/**
 * Tailored label for Section 5 (Topik / Materi Kurikulum Merdeka Otomatis) according to each FeatureType.
 */
fun topikFieldLabelFor(featureType: FeatureType): String = when {
    featureType == FeatureType.BK_SOP -> "Pilih Dokumen SOP BK (18 Standar)"
    featureType == FeatureType.BK_ADMINISTRASI_SURAT -> "Pilih Keperluan / Jenis Surat BK"
    featureType == FeatureType.BK_HOME_VISIT -> "Pilih Fokus Kunjungan Rumah"
    featureType == FeatureType.BK_JURNAL_AGENDA -> "Pilih Fokus Jurnal & Agenda Kerja"
    featureType == FeatureType.BK_LAPORAN_LAYANAN -> "Pilih Judul / Fokus Laporan Layanan"
    featureType == FeatureType.BK_PROTA_PROSEM -> "Pilih Fokus Program Tahunan / Semester"
    featureType == FeatureType.BK_AKPD_ASESMEN -> "Pilih Fokus Asesmen / Angket Kebutuhan"
    featureType == FeatureType.BK_PEMINATAN_KARIER -> "Pilih Topik Peminatan & Karier"
    featureType == FeatureType.BK_EVALUASI_UCA -> "Pilih Topik Evaluasi Layanan (UCA)"
    featureType.isBkFeature -> "Pilih Topik / Fokus Layanan BK"
    featureType == FeatureType.KS_SOP_SEKOLAH -> "5. Pilih Dokumen SOP Sekolah (10 Standar)"
    featureType == FeatureType.KS_SURAT_DINAS -> "5. Pilih Perihal / Keperluan Surat Dinas"
    featureType == FeatureType.KS_SK_PEMBAGIAN_TUGAS -> "5. Pilih Judul / Lingkup SK Kepala Sekolah"
    featureType == FeatureType.KS_NOTULEN_RAPAT -> "5. Pilih Agenda Rapat Sekolah"
    featureType == FeatureType.KS_RKAS_BOS -> "5. Pilih Fokus Anggaran / Laporan BOSP"
    featureType == FeatureType.KS_PIDATO_SAMBUTAN -> "5. Pilih Tema Pidato / Sambutan Resmi"
    featureType.isPrincipalFeature -> "5. Pilih Judul / Agenda Dokumen Sekolah"
    featureType == FeatureType.SOAL -> "5. Pilih Materi / Bab Soal (Kurikulum Merdeka)"
    featureType == FeatureType.LKPD -> "5. Pilih Materi / Topik LKPD (Kurikulum Merdeka)"
    featureType == FeatureType.PROTA -> "5. Pilih Cakupan Materi Tahunan (Kurikulum Merdeka)"
    featureType == FeatureType.PROSEM -> "5. Pilih Materi Semester (Kurikulum Merdeka)"
    featureType == FeatureType.CP -> "5. Pilih Elemen / Lingkup Materi CP (Kurikulum Merdeka)"
    featureType == FeatureType.TP -> "5. Pilih Materi Perumusan TP (Kurikulum Merdeka)"
    featureType == FeatureType.ATP -> "5. Pilih Lingkup Materi Alur ATP (Kurikulum Merdeka)"
    featureType == FeatureType.CP_TP_ATP -> "5. Pilih Lingkup Materi CP–TP–ATP (Kurikulum Merdeka)"
    featureType == FeatureType.KKTP -> "5. Pilih Materi / TP yang Dinilai (Kurikulum Merdeka)"
    featureType == FeatureType.SILABUS -> "5. Pilih Unit / Bab Silabus (Kurikulum Merdeka)"
    featureType == FeatureType.MODUL_P5 -> "5. Pilih Tema & Judul Projek P5 / Kokurikuler"
    featureType == FeatureType.BAHAN_AJAR -> "5. Pilih Bab Bahan Ajar Siswa (Kurikulum Merdeka)"
    featureType == FeatureType.RUBRIK_ASESMEN -> "5. Pilih Materi yang Dinilai (Kurikulum Merdeka)"
    featureType == FeatureType.REMEDIAL_PENGAYAAN -> "5. Pilih Materi Remedial & Pengayaan (Kurikulum Merdeka)"
    featureType == FeatureType.DESKRIPSI_RAPOR -> "5. Pilih Lingkup Materi Rapor (Kurikulum Merdeka)"
    else -> "5. Pilih Topik / Bab Materi (Kurikulum Merdeka)"
}

fun catatanPlaceholderFor(featureType: FeatureType): String = when {
    featureType == FeatureType.BK_ADMINISTRASI_SURAT -> "Misal: jadwal pertemuan, nomor surat, atau konteks umum tanpa nama asli siswa..."
    featureType == FeatureType.BK_HOME_VISIT -> "Misal: tujuan kolaborasi dengan orang tua, hari/waktu rencana kunjungan..."
    featureType == FeatureType.BK_SOP -> "Misal: penyesuaian alur koordinasi TPPK/wali kelas atau kode arsip mutu sekolah..."
    featureType == FeatureType.BK_KONSELING_INDIVIDU -> "Misal: gambaran umum masalah (tanpa nama asli konseli) & pendekatan yang diharapkan..."
    featureType == FeatureType.BK_JURNAL_AGENDA -> "Misal: kegiatan khusus bulan berjalan, agenda MPLS, atau rapat koordinasi..."
    featureType.isBkFeature -> "Misal: kondisi umum kelas tanpa menyebut nama asli siswa, pendekatan konseling yang diinginkan..."
    featureType == FeatureType.KS_SURAT_DINAS -> "Misal: nomor surat, hari/tanggal, waktu, tempat, atau kontak konfirmasi TU..."
    featureType == FeatureType.KS_SK_PEMBAGIAN_TUGAS -> "Misal: nomor SK, tanggal berlaku, jumlah rombel/guru, atau daftar tim panitia..."
    featureType == FeatureType.KS_RKAS_BOS -> "Misal: estimasi jumlah siswa, pagu anggaran BOSP, atau kebutuhan prioritas sekolah..."
    featureType == FeatureType.KS_PIDATO_SAMBUTAN -> "Misal: pesan khusus yang ingin ditekankan, nama kegiatan, atau nuansa acara..."
    featureType.isPrincipalFeature -> "Misal: poin keputusan rapat, tanggal pelaksanaan, nomor surat/SK, atau prioritas mutu sekolah..."
    featureType == FeatureType.SOAL -> "Misal: sertakan soal cerita kontekstual, tabel data, atau fokus sub-bab tertentu..."
    featureType == FeatureType.LKPD -> "Misal: gunakan bahan ramah lingkungan di sekitar sekolah atau proyek poster..."
    featureType == FeatureType.PROTA -> "Misal: sesuaikan libur hari besar, jeda tengah semester, atau tema P5 sekolah..."
    featureType == FeatureType.PROSEM -> "Misal: cantumkan jadwal pekan projek P5 atau libur efektif daerah..."
    featureType == FeatureType.KKTP -> "Misal: tekankan indikator keterampilan praktik dan presentasi lisan..."
    featureType == FeatureType.CP -> "Misal: soroti elemen literasi/numerasi atau kompetensi esensial kelas..."
    featureType == FeatureType.TP -> "Misal: rumuskan TP bertahap dari level pemahaman hingga praktik proyek..."
    featureType == FeatureType.ATP -> "Misal: urutkan pertemuan dari konsep konkret ke abstrak dengan estimasi JP..."
    featureType == FeatureType.CP_TP_ATP -> "Misal: susun berurutan dari konsep konkret ke abstrak sesuai kesiapan kelas..."
    featureType == FeatureType.SILABUS -> "Misal: prioritaskan media luring/offline atau alat peraga sederhana..."
    featureType == FeatureType.MODUL_P5 -> "Misal: libatkan orang tua/komunitas lokal atau fokus daur ulang sampah sekolah..."
    featureType == FeatureType.BAHAN_AJAR -> "Misal: gunakan ilustrasi kehidupan sehari-hari siswa dan bahasa yang ringan..."
    featureType == FeatureType.RUBRIK_ASESMEN -> "Misal: fokus menilai kreativitas, ketepatan konsep, dan kerja sama tim..."
    featureType == FeatureType.REMEDIAL_PENGAYAAN -> "Misal: banyak siswa kesulitan pada soal cerita atau operasi hitung bertingkat..."
    featureType == FeatureType.DESKRIPSI_RAPOR -> "Misal: sebutkan kekuatan menonjol pada diskusi/praktik dan saran peningkatan..."
    else -> "Misal: sertakan studi kasus, praktikum, atau diferensiasi siswa..."
}

/**
 * Renders device-specific form sections (starting from section 6) tailored to each FeatureType.
 * Jenjang (1), Kelas (2), Mapel (3), Semester (4), and Kurikulum Merdeka Topic (5) are handled above.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeneratorSpecificFields(
    formState: GeneratorFormState,
    alokasiOptions: List<String>,
    onSelectAlokasi: (String) -> Unit,
    onSelectModel: (String) -> Unit,
    onUpdateSpecificOptions: ((PerangkatSpecificOptions) -> PerangkatSpecificOptions) -> Unit
) {
    val opts = formState.specificOptions
    val jpMinutes = formState.jenjang.jpMinutes

    when (formState.featureType) {
        FeatureType.SOAL -> {
            val hasPgSelected = opts.bentukSoal.any {
                it.contains("Pilihan Ganda", ignoreCase = true) || it.contains("PG", ignoreCase = true)
            }

            SectionLabel("Paket Cepat 1-Klik (UH / STS / SAS)")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StyledFilterChip(
                    selected = opts.jenisAsesmen.startsWith("Ulangan Harian") && opts.jumlahSoal == 15,
                    label = "UH Cepat • 15 Soal",
                    onClick = {
                        onUpdateSpecificOptions {
                            it.copy(
                                jenisAsesmen = "Ulangan Harian / Formatif",
                                bentukSoal = setOf("Pilihan Ganda (PG)", "Isian Singkat", "Uraian / Esai"),
                                jumlahSoal = 15,
                                durasiUjian = "60 Menit",
                                tingkatKesulitan = "Campuran Proporsional (LOTS–HOTS)",
                                pisahkanKunciJawaban = true,
                                kelengkapanSoal = setOf(
                                    "Kop Naskah & Identitas Siswa",
                                    "Kisi-Kisi Soal",
                                    "Kunci Jawaban Terpisah",
                                    "Pembahasan & Rubrik Skor"
                                )
                            )
                        }
                    },
                    modifier = Modifier.testTag("soal_preset_uh")
                )
                StyledFilterChip(
                    selected = opts.jenisAsesmen.startsWith("STS") && opts.jumlahSoal == 25,
                    label = "STS / PTS • 25 Soal",
                    onClick = {
                        onUpdateSpecificOptions {
                            it.copy(
                                jenisAsesmen = "STS / PTS (Tengah Semester)",
                                bentukSoal = setOf("Pilihan Ganda (PG)", "Isian Singkat", "Uraian / Esai"),
                                jumlahSoal = 25,
                                durasiUjian = "90 Menit",
                                tingkatKesulitan = "Campuran Proporsional (LOTS–HOTS)",
                                pisahkanKunciJawaban = true,
                                kelengkapanSoal = setOf(
                                    "Kop Naskah & Identitas Siswa",
                                    "Kisi-Kisi Soal",
                                    "Kunci Jawaban Terpisah",
                                    "Pembahasan & Rubrik Skor"
                                )
                            )
                        }
                    },
                    modifier = Modifier.testTag("soal_preset_sts")
                )
                StyledFilterChip(
                    selected = opts.jenisAsesmen.startsWith("SAS") && opts.jumlahSoal == 35,
                    label = "SAS / PAS • 35 Soal",
                    onClick = {
                        onUpdateSpecificOptions {
                            it.copy(
                                jenisAsesmen = "SAS / PAS (Akhir Semester)",
                                bentukSoal = setOf("Pilihan Ganda (PG)", "Isian Singkat", "Uraian / Esai"),
                                jumlahSoal = 35,
                                durasiUjian = "120 Menit",
                                tingkatKesulitan = "Campuran Proporsional (LOTS–HOTS)",
                                pisahkanKunciJawaban = true,
                                kelengkapanSoal = setOf(
                                    "Kop Naskah & Identitas Siswa",
                                    "Kisi-Kisi Soal",
                                    "Kunci Jawaban Terpisah",
                                    "Pembahasan & Rubrik Skor"
                                )
                            )
                        }
                    },
                    modifier = Modifier.testTag("soal_preset_sas")
                )
            }

            SectionLabel("6. Jenis Asesmen / Ujian")
            SingleSelectChipRow(
                items = CurriculumData.jenisAsesmenList,
                selected = opts.jenisAsesmen,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(jenisAsesmen = sel) } },
                tagPrefix = "soal_asesmen"
            )

            SectionLabel("7. Bentuk Soal (Bisa Pilih Lebih dari Satu)")
            MultiSelectFlowChips(
                items = CurriculumData.bentukSoalList,
                selected = opts.bentukSoal,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        val next = toggleSelection(cur.bentukSoal, item, minSelected = 1)
                        cur.copy(bentukSoal = next)
                    }
                },
                tagPrefix = "soal_bentuk"
            )

            SectionLabel("8. Total Jumlah Soal & Durasi Pengerjaan")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.jumlahSoalList.forEach { count ->
                    StyledFilterChip(
                        selected = opts.jumlahSoal == count,
                        label = "$count Soal",
                        onClick = { onUpdateSpecificOptions { it.copy(jumlahSoal = count) } },
                        modifier = Modifier.testTag("soal_jumlah_$count")
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.durasiUjianList.forEach { durasi ->
                    StyledFilterChip(
                        selected = opts.durasiUjian == durasi,
                        label = "⏱ $durasi",
                        onClick = { onUpdateSpecificOptions { it.copy(durasiUjian = durasi) } },
                        modifier = Modifier.testTag("soal_durasi_${durasi.filter { it.isDigit() }}")
                    )
                }
            }

            if (hasPgSelected) {
                SectionLabel("9. Jumlah Opsi Pilihan Ganda")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CurriculumData.jumlahOpsiPgList.forEach { opsi ->
                        StyledFilterChip(
                            selected = opts.jumlahOpsiPg == opsi,
                            label = opsi,
                            onClick = { onUpdateSpecificOptions { it.copy(jumlahOpsiPg = opsi) } },
                            modifier = Modifier.testTag("soal_opsi_${opsi.take(1)}")
                        )
                    }
                }
            }

            val levelStep = if (hasPgSelected) 10 else 9
            SectionLabel("$levelStep. Tingkat Kesulitan & Kognitif")
            SingleSelectChipRow(
                items = CurriculumData.tingkatKesulitanSoalList,
                selected = opts.tingkatKesulitan,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(tingkatKesulitan = sel) } },
                tagPrefix = "soal_level"
            )

            SectionLabel("${levelStep + 1}. Kelengkapan Paket Ujian Siap Cetak")
            MultiSelectFlowChips(
                items = CurriculumData.kelengkapanSoalList,
                selected = opts.kelengkapanSoal,
                minSelected = 0,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        val next = toggleSelection(cur.kelengkapanSoal, item, minSelected = 0)
                        cur.copy(
                            kelengkapanSoal = next,
                            pisahkanKunciJawaban = next.any { it.contains("Kunci Jawaban", ignoreCase = true) }
                        )
                    }
                },
                tagPrefix = "soal_kelengkapan"
            )
            StyledFilterChip(
                selected = opts.pisahkanKunciJawaban,
                label = if (opts.pisahkanKunciJawaban) {
                    "✓ Kunci & Pembahasan Dipisah di Bagian Akhir (Siap Fotokopi Siswa)"
                } else {
                    "Kunci Jawaban Digabung di Akhir Naskah"
                },
                onClick = {
                    onUpdateSpecificOptions { cur -> cur.copy(pisahkanKunciJawaban = !cur.pisahkanKunciJawaban) }
                },
                modifier = Modifier.testTag("soal_pisahkan_kunci_toggle")
            )
        }

        FeatureType.LKPD -> {
            SectionLabel("6. Format Pengerjaan LKPD")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.formatLkpdList.forEach { format ->
                    StyledFilterChip(
                        selected = opts.formatLkpd == format,
                        label = format,
                        onClick = { onUpdateSpecificOptions { it.copy(formatLkpd = format) } }
                    )
                }
            }

            SectionLabel("7. Jenis Aktivitas LKPD")
            SingleSelectChipRow(
                items = CurriculumData.jenisAktivitasLkpdList,
                selected = opts.jenisAktivitasLkpd,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(jenisAktivitasLkpd = sel) } },
                tagPrefix = "lkpd_aktivitas"
            )

            AlokasiWaktuSection(
                stepNumber = 8,
                jpMinutes = jpMinutes,
                selectedAlokasi = formState.alokasiWaktu,
                alokasiOptions = alokasiOptions,
                onSelectAlokasi = onSelectAlokasi
            )

            SectionLabel("9. Kelengkapan LKPD")
            MultiSelectFlowChips(
                items = CurriculumData.kelengkapanLkpdList,
                selected = opts.kelengkapanLkpd,
                minSelected = 0,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(kelengkapanLkpd = toggleSelection(cur.kelengkapanLkpd, item, minSelected = 0))
                    }
                },
                tagPrefix = "lkpd_kelengkapan"
            )
        }

        FeatureType.RPP -> {
            AlokasiWaktuSection(
                stepNumber = 6,
                jpMinutes = jpMinutes,
                selectedAlokasi = formState.alokasiWaktu,
                alokasiOptions = alokasiOptions,
                onSelectAlokasi = onSelectAlokasi
            )

            SectionLabel("7. Model / Pendekatan Pembelajaran")
            SingleSelectChipRow(
                items = CurriculumData.modelPembelajaranList,
                selected = formState.modelPembelajaran,
                onSelect = onSelectModel,
                tagPrefix = "rpp_model"
            )

            SectionLabel("8. Fokus Strategi Utama RPP")
            SingleSelectChipRow(
                items = CurriculumData.fokusStrategiRppList,
                selected = opts.fokusStrategiRpp,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(fokusStrategiRpp = sel) } },
                tagPrefix = "rpp_strategi"
            )
        }

        FeatureType.MODUL_AJAR -> {
            AlokasiWaktuSection(
                stepNumber = 6,
                jpMinutes = jpMinutes,
                selectedAlokasi = formState.alokasiWaktu,
                alokasiOptions = alokasiOptions,
                onSelectAlokasi = onSelectAlokasi
            )

            SectionLabel("7. Model / Pendekatan Pembelajaran")
            SingleSelectChipRow(
                items = CurriculumData.modelPembelajaranList,
                selected = formState.modelPembelajaran,
                onSelect = onSelectModel,
                tagPrefix = "modul_model"
            )

            SectionLabel("8. Komponen Modul Ajar (Pilih Sesuai Kebutuhan)")
            MultiSelectFlowChips(
                items = CurriculumData.kelengkapanModulList,
                selected = opts.kelengkapanModul,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(kelengkapanModul = toggleSelection(cur.kelengkapanModul, item, minSelected = 1))
                    }
                },
                tagPrefix = "modul_komponen"
            )
        }

        FeatureType.PROTA -> {
            SectionLabel("6. Beban Jam Pelajaran ($jpMinutes mnt/JP)")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.jpPerMingguList.forEach { jp ->
                    StyledFilterChip(
                        selected = opts.jpPerMinggu == jp,
                        label = jp,
                        onClick = { onUpdateSpecificOptions { it.copy(jpPerMinggu = jp) } }
                    )
                }
            }

            SectionLabel("7. Jumlah Minggu Efektif (1 Tahun Ajaran)")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.mingguEfektifTahunanList.forEach { minggu ->
                    StyledFilterChip(
                        selected = opts.mingguEfektifTahunan == minggu,
                        label = minggu,
                        onClick = { onUpdateSpecificOptions { it.copy(mingguEfektifTahunan = minggu) } }
                    )
                }
            }

            SectionLabel("8. Integrasi Kokurikuler / Projek P5")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StyledFilterChip(
                    selected = opts.sertakanKokurikulerP5,
                    label = "Sertakan Alokasi P5 / Kokurikuler",
                    onClick = { onUpdateSpecificOptions { it.copy(sertakanKokurikulerP5 = true) } }
                )
                StyledFilterChip(
                    selected = !opts.sertakanKokurikulerP5,
                    label = "Intrakurikuler Saja",
                    onClick = { onUpdateSpecificOptions { it.copy(sertakanKokurikulerP5 = false) } }
                )
            }
        }

        FeatureType.PROSEM -> {
            SectionLabel("6. Jam Pelajaran & Minggu Efektif Semester")
            SingleSelectChipRow(
                items = CurriculumData.jpPerMingguList,
                selected = opts.jpPerMinggu,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(jpPerMinggu = sel) } },
                tagPrefix = "prosem_jp"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.mingguEfektifSemesterList.forEach { minggu ->
                    StyledFilterChip(
                        selected = opts.mingguEfektifSemester == minggu,
                        label = minggu,
                        onClick = { onUpdateSpecificOptions { it.copy(mingguEfektifSemester = minggu) } }
                    )
                }
            }

            SectionLabel("7. Agenda Evaluasi yang Disertakan")
            MultiSelectFlowChips(
                items = CurriculumData.agendaEvaluasiProsemList,
                selected = opts.agendaEvaluasiProsem,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(agendaEvaluasiProsem = toggleSelection(cur.agendaEvaluasiProsem, item, minSelected = 1))
                    }
                },
                tagPrefix = "prosem_eval"
            )
        }

        FeatureType.CP -> {
            SectionLabel("6. Cakupan Analisis Capaian Pembelajaran (CP)")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.cakupanCpList.forEach { cakupan ->
                    StyledFilterChip(
                        selected = opts.cakupanCp == cakupan,
                        label = cakupan,
                        onClick = { onUpdateSpecificOptions { it.copy(cakupanCp = cakupan) } }
                    )
                }
            }

            SectionLabel("7. Fokus Bedah CP (Bisa Pilih Lebih dari Satu)")
            MultiSelectFlowChips(
                items = CurriculumData.fokusAnalisisCpList,
                selected = opts.fokusAnalisisCp,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(fokusAnalisisCp = toggleSelection(cur.fokusAnalisisCp, item, minSelected = 1))
                    }
                },
                tagPrefix = "cp_fokus"
            )
        }

        FeatureType.TP -> {
            SectionLabel("6. Target Jumlah Tujuan Pembelajaran (TP)")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.jumlahTpTargetList.forEach { target ->
                    StyledFilterChip(
                        selected = opts.jumlahTpTarget == target,
                        label = target,
                        onClick = { onUpdateSpecificOptions { it.copy(jumlahTpTarget = target) } }
                    )
                }
            }

            SectionLabel("7. Pendekatan / Orientasi Perumusan TP")
            SingleSelectChipRow(
                items = CurriculumData.orientasiTpList,
                selected = opts.orientasiTp,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(orientasiTp = sel) } },
                tagPrefix = "tp_orientasi"
            )

            SectionLabel("8. Kelengkapan Dokumen TP")
            MultiSelectFlowChips(
                items = CurriculumData.kelengkapanTpList,
                selected = opts.kelengkapanTp,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(kelengkapanTp = toggleSelection(cur.kelengkapanTp, item, minSelected = 1))
                    }
                },
                tagPrefix = "tp_kelengkapan"
            )
        }

        FeatureType.ATP -> {
            SectionLabel("6. Cakupan Alur Tujuan Pembelajaran (ATP)")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.cakupanAtpList.forEach { cakupan ->
                    StyledFilterChip(
                        selected = opts.cakupanAtp == cakupan,
                        label = cakupan,
                        onClick = { onUpdateSpecificOptions { it.copy(cakupanAtp = cakupan) } }
                    )
                }
            }

            SectionLabel("7. Beban Jam Pelajaran ($jpMinutes mnt/JP)")
            SingleSelectChipRow(
                items = CurriculumData.jpPerMingguList,
                selected = opts.jpPerMinggu,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(jpPerMinggu = sel) } },
                tagPrefix = "atp_jp"
            )

            SectionLabel("8. Pola Pengurutan Alur (Sequencing)")
            SingleSelectChipRow(
                items = CurriculumData.polaPengurutanAtpList,
                selected = opts.polaPengurutanAtp,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(polaPengurutanAtp = sel) } },
                tagPrefix = "atp_pola"
            )
        }

        FeatureType.CP_TP_ATP -> {
            SectionLabel("6. Cakupan Analisis CP, TP & ATP")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.cakupanAtpList.forEach { cakupan ->
                    StyledFilterChip(
                        selected = opts.cakupanAtp == cakupan,
                        label = cakupan,
                        onClick = { onUpdateSpecificOptions { it.copy(cakupanAtp = cakupan) } }
                    )
                }
            }

            SectionLabel("7. Target Jumlah Tujuan Pembelajaran (TP)")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.jumlahTpTargetList.forEach { target ->
                    StyledFilterChip(
                        selected = opts.jumlahTpTarget == target,
                        label = target,
                        onClick = { onUpdateSpecificOptions { it.copy(jumlahTpTarget = target) } }
                    )
                }
            }

            SectionLabel("8. Orientasi Perumusan TP")
            SingleSelectChipRow(
                items = CurriculumData.orientasiTpList,
                selected = opts.orientasiTp,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(orientasiTp = sel) } },
                tagPrefix = "atp_orientasi"
            )
        }

        FeatureType.KKTP -> {
            SectionLabel("6. Pendekatan KKTP Kurikulum Merdeka")
            SingleSelectChipRow(
                items = CurriculumData.pendekatanKktpList,
                selected = opts.pendekatanKktp,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(pendekatanKktp = sel) } },
                tagPrefix = "kktp_pendekatan"
            )

            SectionLabel("7. Batas Kriteria Ketuntasan (Tuntas)")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.batasTuntasKktpList.forEach { batas ->
                    StyledFilterChip(
                        selected = opts.batasTuntasKktp == batas,
                        label = batas,
                        onClick = { onUpdateSpecificOptions { it.copy(batasTuntasKktp = batas) } }
                    )
                }
            }

            SectionLabel("8. Format Tindak Lanjut & Rekap")
            MultiSelectFlowChips(
                items = CurriculumData.tindakLanjutKktpList,
                selected = opts.tindakLanjutKktp,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(tindakLanjutKktp = toggleSelection(cur.tindakLanjutKktp, item, minSelected = 1))
                    }
                },
                tagPrefix = "kktp_tindak"
            )
        }

        FeatureType.SILABUS -> {
            SectionLabel("6. Cakupan Silabus")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.cakupanSilabusList.forEach { cakupan ->
                    StyledFilterChip(
                        selected = opts.cakupanSilabus == cakupan,
                        label = cakupan,
                        onClick = { onUpdateSpecificOptions { it.copy(cakupanSilabus = cakupan) } }
                    )
                }
            }

            SectionLabel("7. Model Pembelajaran Utama")
            SingleSelectChipRow(
                items = CurriculumData.modelPembelajaranList,
                selected = formState.modelPembelajaran,
                onSelect = onSelectModel,
                tagPrefix = "silabus_model"
            )

            SectionLabel("8. Fokus Rekomendasi Media Kreatif")
            SingleSelectChipRow(
                items = CurriculumData.fokusMediaSilabusList,
                selected = opts.fokusMediaSilabus,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(fokusMediaSilabus = sel) } },
                tagPrefix = "silabus_media"
            )
        }

        FeatureType.PAKET_LENGKAP -> {
            AlokasiWaktuSection(
                stepNumber = 6,
                jpMinutes = jpMinutes,
                selectedAlokasi = formState.alokasiWaktu,
                alokasiOptions = alokasiOptions,
                onSelectAlokasi = onSelectAlokasi
            )

            SectionLabel("7. Model / Pendekatan Pembelajaran")
            SingleSelectChipRow(
                items = CurriculumData.modelPembelajaranList,
                selected = formState.modelPembelajaran,
                onSelect = onSelectModel,
                tagPrefix = "paket_model"
            )

            SectionLabel("8. Komponen Paket yang Disusun")
            MultiSelectFlowChips(
                items = CurriculumData.komponenPaketList,
                selected = opts.komponenPaket,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(komponenPaket = toggleSelection(cur.komponenPaket, item, minSelected = 1))
                    }
                },
                tagPrefix = "paket_komponen"
            )
        }

        FeatureType.MODUL_P5 -> {
            SectionLabel("6. Dimensi Profil Pelajar Pancasila (Pilih 1–3)")
            MultiSelectFlowChips(
                items = CurriculumData.dimensiP5List,
                selected = opts.dimensiP5,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(dimensiP5 = toggleSelection(cur.dimensiP5, item, minSelected = 1))
                    }
                },
                tagPrefix = "p5_dimensi"
            )

            SectionLabel("7. Durasi & Alokasi Waktu Projek")
            SingleSelectChipRow(
                items = CurriculumData.durasiP5List,
                selected = opts.durasiP5,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(durasiP5 = sel) } },
                tagPrefix = "p5_durasi"
            )

            SectionLabel("8. Produk / Aksi Nyata Akhir Siswa")
            SingleSelectChipRow(
                items = CurriculumData.produkP5List,
                selected = opts.produkP5,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(produkP5 = sel) } },
                tagPrefix = "p5_produk"
            )
        }

        FeatureType.BAHAN_AJAR -> {
            SectionLabel("6. Gaya Penyajian Bahan Ajar")
            SingleSelectChipRow(
                items = CurriculumData.gayaBahanAjarList,
                selected = opts.gayaBahanAjar,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(gayaBahanAjar = sel) } },
                tagPrefix = "bahan_gaya"
            )

            SectionLabel("7. Tingkat Kedalaman Materi")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.kedalamanBahanAjarList.forEach { level ->
                    StyledFilterChip(
                        selected = opts.kedalamanBahanAjar == level,
                        label = level,
                        onClick = { onUpdateSpecificOptions { it.copy(kedalamanBahanAjar = level) } }
                    )
                }
            }

            SectionLabel("8. Komponen Bahan Ajar yang Disertakan")
            MultiSelectFlowChips(
                items = CurriculumData.komponenBahanAjarList,
                selected = opts.komponenBahanAjar,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(komponenBahanAjar = toggleSelection(cur.komponenBahanAjar, item, minSelected = 1))
                    }
                },
                tagPrefix = "bahan_komponen"
            )
        }

        FeatureType.RUBRIK_ASESMEN -> {
            SectionLabel("6. Jenis Instrumen & Rubrik Penilaian")
            SingleSelectChipRow(
                items = CurriculumData.jenisRubrikList,
                selected = opts.jenisRubrik,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(jenisRubrik = sel) } },
                tagPrefix = "rubrik_jenis"
            )

            SectionLabel("7. Skala Penilaian")
            SingleSelectChipRow(
                items = CurriculumData.skalaRubrikList,
                selected = opts.skalaRubrik,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(skalaRubrik = sel) } },
                tagPrefix = "rubrik_skala"
            )

            SectionLabel("8. Kelengkapan Instrumen Penilaian")
            MultiSelectFlowChips(
                items = CurriculumData.kelengkapanRubrikList,
                selected = opts.kelengkapanRubrik,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(kelengkapanRubrik = toggleSelection(cur.kelengkapanRubrik, item, minSelected = 1))
                    }
                },
                tagPrefix = "rubrik_kelengkapan"
            )
        }

        FeatureType.REMEDIAL_PENGAYAAN -> {
            val includeRemedial = !opts.fokusRemedial.contains("Pengayaan Saja", ignoreCase = true)
            val includePengayaan = !opts.fokusRemedial.contains("Remedial Saja", ignoreCase = true)

            SectionLabel("6. Fokus Program Tindak Lanjut")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.fokusRemedialList.forEach { fokus ->
                    StyledFilterChip(
                        selected = opts.fokusRemedial == fokus,
                        label = fokus,
                        onClick = { onUpdateSpecificOptions { it.copy(fokusRemedial = fokus) } }
                    )
                }
            }

            if (includeRemedial) {
                SectionLabel("7. Strategi Pendampingan Remedial")
                SingleSelectChipRow(
                    items = CurriculumData.strategiRemedialList,
                    selected = opts.strategiRemedial,
                    onSelect = { sel -> onUpdateSpecificOptions { it.copy(strategiRemedial = sel) } },
                    tagPrefix = "remedial_strategi"
                )
            }

            if (includePengayaan) {
                val pengayaanStep = if (includeRemedial) 8 else 7
                SectionLabel("$pengayaanStep. Bentuk Tantangan Pengayaan")
                SingleSelectChipRow(
                    items = CurriculumData.tantanganPengayaanList,
                    selected = opts.tantanganPengayaan,
                    onSelect = { sel -> onUpdateSpecificOptions { it.copy(tantanganPengayaan = sel) } },
                    tagPrefix = "remedial_pengayaan"
                )
            }

            val formatStep = if (includeRemedial && includePengayaan) 9 else 8
            SectionLabel("$formatStep. Format Administrasi & Lampiran")
            MultiSelectFlowChips(
                items = CurriculumData.formatRemedialList,
                selected = opts.formatRemedial,
                minSelected = 0,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(formatRemedial = toggleSelection(cur.formatRemedial, item, minSelected = 0))
                    }
                },
                tagPrefix = "remedial_format"
            )
        }

        FeatureType.DESKRIPSI_RAPOR -> {
            SectionLabel("6. Kategori Capaian Siswa (Bisa Pilih Semua)")
            MultiSelectFlowChips(
                items = CurriculumData.kategoriCapaianRaporList,
                selected = opts.kategoriCapaianRapor,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(kategoriCapaianRapor = toggleSelection(cur.kategoriCapaianRapor, item, minSelected = 1))
                    }
                },
                tagPrefix = "rapor_kategori"
            )

            SectionLabel("7. Gaya Bahasa Deskripsi Rapor")
            SingleSelectChipRow(
                items = CurriculumData.gayaBahasaRaporList,
                selected = opts.gayaBahasaRapor,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(gayaBahasaRapor = sel) } },
                tagPrefix = "rapor_gaya"
            )

            SectionLabel("8. Jumlah Variasi Kalimat per Kategori")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.variasiRaporList.forEach { variasi ->
                    StyledFilterChip(
                        selected = opts.variasiRapor == variasi,
                        label = variasi,
                        onClick = { onUpdateSpecificOptions { it.copy(variasiRapor = variasi) } }
                    )
                }
            }
        }

        else -> {
            when {
                formState.featureType.isBkFeature -> BkGeneratorSpecificFields(
                    formState = formState,
                    onUpdateSpecificOptions = onUpdateSpecificOptions
                )
                formState.featureType.isPrincipalFeature -> KsGeneratorSpecificFields(
                    formState = formState,
                    onUpdateSpecificOptions = onUpdateSpecificOptions
                )
            }
        }
    }
}

@Composable
private fun AlokasiWaktuSection(
    stepNumber: Int,
    jpMinutes: Int,
    selectedAlokasi: String,
    alokasiOptions: List<String>,
    onSelectAlokasi: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("$stepNumber. Alokasi Waktu ($jpMinutes mnt/JP)")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(alokasiOptions) { alokasi ->
                StyledFilterChip(
                    selected = alokasi == selectedAlokasi,
                    label = alokasi,
                    onClick = { onSelectAlokasi(alokasi) }
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun SingleSelectChipRow(
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    tagPrefix: String
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items) { item ->
            StyledFilterChip(
                selected = item == selected,
                label = item,
                onClick = { onSelect(item) },
                modifier = Modifier.testTag("${tagPrefix}_${item.hashCode()}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiSelectFlowChips(
    items: List<String>,
    selected: Set<String>,
    minSelected: Int,
    onToggle: (String) -> Unit,
    tagPrefix: String
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items.forEach { item ->
            val isSelected = item in selected
            FilterChip(
                selected = isSelected,
                onClick = { onToggle(item) },
                label = { Text(item) },
                leadingIcon = if (isSelected) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VioletPrimary,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                ),
                modifier = Modifier.testTag("${tagPrefix}_${item.lowercase().replace(Regex("[^a-z0-9]+"), "_")}")
            )
        }
    }
}

@Composable
private fun StyledFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = VioletPrimary,
            selectedLabelColor = Color.White
        ),
        modifier = modifier
    )
}

private fun toggleSelection(
    current: Set<String>,
    item: String,
    minSelected: Int
): Set<String> {
    return if (item in current) {
        if (current.size <= minSelected) current else current - item
    } else {
        current + item
    }
}
