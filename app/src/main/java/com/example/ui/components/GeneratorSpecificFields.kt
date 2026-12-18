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
 * Tailored label & placeholder for Section 4 (Topik/Materi) according to each FeatureType.
 */
fun topikFieldLabelFor(featureType: FeatureType): String = when (featureType) {
    FeatureType.SOAL -> "4. Lingkup Materi / Topik Soal"
    FeatureType.LKPD -> "4. Topik / Judul Aktivitas LKPD"
    FeatureType.PROTA -> "4. Fokus Materi Utama / Tema Besar"
    FeatureType.PROSEM -> "4. Fokus Materi / Unit Utama Semester"
    FeatureType.CP_TP_ATP -> "4. Elemen / Topik Capaian Pembelajaran"
    FeatureType.KKTP -> "4. Tujuan Pembelajaran / Topik yang Dinilai"
    FeatureType.SILABUS -> "4. Unit / Lingkup Materi Silabus"
    FeatureType.MODUL_P5 -> "4. Judul / Fokus Projek Kokurikuler P5"
    FeatureType.BAHAN_AJAR -> "4. Topik / Bab Bahan Ajar Siswa"
    FeatureType.RUBRIK_ASESMEN -> "4. Materi / Kegiatan yang Dinilai"
    FeatureType.REMEDIAL_PENGAYAAN -> "4. Materi / TP yang Diremedial & Diperkaya"
    FeatureType.DESKRIPSI_RAPOR -> "4. Lingkup Materi / TP Utama Semester"
    else -> "4. Topik / Materi Pembelajaran"
}

fun catatanPlaceholderFor(featureType: FeatureType): String = when (featureType) {
    FeatureType.SOAL -> "Misal: sertakan soal cerita kontekstual, tabel data, atau fokus bab tertentu..."
    FeatureType.LKPD -> "Misal: gunakan bahan ramah lingkungan di sekitar sekolah atau proyek poster..."
    FeatureType.PROTA -> "Misal: sesuaikan libur hari besar, jeda tengah semester, atau tema P5 sekolah..."
    FeatureType.PROSEM -> "Misal: cantumkan jadwal pekan projek P5 atau libur efektif daerah..."
    FeatureType.KKTP -> "Misal: tekankan indikator keterampilan praktik dan presentasi lisan..."
    FeatureType.CP_TP_ATP -> "Misal: susun berurutan dari konsep konkret ke abstrak sesuai kesiapan kelas..."
    FeatureType.SILABUS -> "Misal: prioritaskan media luring/offline atau alat peraga sederhana..."
    FeatureType.MODUL_P5 -> "Misal: libatkan orang tua/komunitas lokal atau fokus daur ulang sampah sekolah..."
    FeatureType.BAHAN_AJAR -> "Misal: gunakan ilustrasi kehidupan sehari-hari siswa dan bahasa yang ringan..."
    FeatureType.RUBRIK_ASESMEN -> "Misal: fokus menilai kreativitas, ketepatan konsep, dan kerja sama tim..."
    FeatureType.REMEDIAL_PENGAYAAN -> "Misal: banyak siswa kesulitan pada soal cerita atau operasi hitung bertingkat..."
    FeatureType.DESKRIPSI_RAPOR -> "Misal: sebutkan kekuatan menonjol pada diskusi/praktik dan saran peningkatan..."
    else -> "Misal: sertakan studi kasus, praktikum, atau diferensiasi siswa..."
}

/**
 * Renders device-specific form sections (starting from section 5) tailored to each FeatureType.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeneratorSpecificFields(
    formState: GeneratorFormState,
    alokasiOptions: List<String>,
    onSelectSemester: (String) -> Unit,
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

            SectionLabel("5. Jenis Asesmen / Ujian")
            SingleSelectChipRow(
                items = CurriculumData.jenisAsesmenList,
                selected = opts.jenisAsesmen,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(jenisAsesmen = sel) } },
                tagPrefix = "soal_asesmen"
            )

            SectionLabel("6. Bentuk Soal (Bisa Pilih Lebih dari Satu)")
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

            SectionLabel("7. Total Jumlah Soal")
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

            if (hasPgSelected) {
                SectionLabel("8. Jumlah Opsi Pilihan Ganda")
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

            val levelStep = if (hasPgSelected) 9 else 8
            SectionLabel("$levelStep. Tingkat Kesulitan & Kognitif")
            SingleSelectChipRow(
                items = CurriculumData.tingkatKesulitanSoalList,
                selected = opts.tingkatKesulitan,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(tingkatKesulitan = sel) } },
                tagPrefix = "soal_level"
            )

            SectionLabel("${levelStep + 1}. Kelengkapan Paket Soal")
            MultiSelectFlowChips(
                items = CurriculumData.kelengkapanSoalList,
                selected = opts.kelengkapanSoal,
                minSelected = 0,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(kelengkapanSoal = toggleSelection(cur.kelengkapanSoal, item, minSelected = 0))
                    }
                },
                tagPrefix = "soal_kelengkapan"
            )
        }

        FeatureType.LKPD -> {
            SectionLabel("5. Format Pengerjaan LKPD")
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

            SectionLabel("6. Jenis Aktivitas LKPD")
            SingleSelectChipRow(
                items = CurriculumData.jenisAktivitasLkpdList,
                selected = opts.jenisAktivitasLkpd,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(jenisAktivitasLkpd = sel) } },
                tagPrefix = "lkpd_aktivitas"
            )

            SectionLabel("7. Alokasi Waktu ($jpMinutes mnt/JP)")
            SingleSelectChipRow(
                items = alokasiOptions,
                selected = formState.alokasiWaktu,
                onSelect = onSelectAlokasi,
                tagPrefix = "lkpd_alokasi"
            )

            SectionLabel("8. Kelengkapan LKPD")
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
            SemesterAndAlokasiSection(
                stepNumber = 5,
                jpMinutes = jpMinutes,
                selectedSemester = formState.semester,
                selectedAlokasi = formState.alokasiWaktu,
                alokasiOptions = alokasiOptions,
                onSelectSemester = onSelectSemester,
                onSelectAlokasi = onSelectAlokasi
            )

            SectionLabel("6. Model / Pendekatan Pembelajaran")
            SingleSelectChipRow(
                items = CurriculumData.modelPembelajaranList,
                selected = formState.modelPembelajaran,
                onSelect = onSelectModel,
                tagPrefix = "rpp_model"
            )

            SectionLabel("7. Fokus Strategi Utama RPP")
            SingleSelectChipRow(
                items = CurriculumData.fokusStrategiRppList,
                selected = opts.fokusStrategiRpp,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(fokusStrategiRpp = sel) } },
                tagPrefix = "rpp_strategi"
            )
        }

        FeatureType.MODUL_AJAR -> {
            SemesterAndAlokasiSection(
                stepNumber = 5,
                jpMinutes = jpMinutes,
                selectedSemester = formState.semester,
                selectedAlokasi = formState.alokasiWaktu,
                alokasiOptions = alokasiOptions,
                onSelectSemester = onSelectSemester,
                onSelectAlokasi = onSelectAlokasi
            )

            SectionLabel("6. Model / Pendekatan Pembelajaran")
            SingleSelectChipRow(
                items = CurriculumData.modelPembelajaranList,
                selected = formState.modelPembelajaran,
                onSelect = onSelectModel,
                tagPrefix = "modul_model"
            )

            SectionLabel("7. Komponen Modul Ajar (Pilih Sesuai Kebutuhan)")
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
            SectionLabel("5. Beban Jam Pelajaran ($jpMinutes mnt/JP)")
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

            SectionLabel("6. Jumlah Minggu Efektif (1 Tahun Ajaran)")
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

            SectionLabel("7. Integrasi Kokurikuler / Projek P5")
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
            SectionLabel("5. Pilih Semester")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.semesterList.forEach { sem ->
                    StyledFilterChip(
                        selected = formState.semester == sem,
                        label = sem,
                        onClick = { onSelectSemester(sem) }
                    )
                }
            }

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

        FeatureType.CP_TP_ATP -> {
            SectionLabel("5. Cakupan Analisis CP, TP & ATP")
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

            SectionLabel("7. Orientasi Perumusan TP")
            SingleSelectChipRow(
                items = CurriculumData.orientasiTpList,
                selected = opts.orientasiTp,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(orientasiTp = sel) } },
                tagPrefix = "atp_orientasi"
            )
        }

        FeatureType.KKTP -> {
            SectionLabel("5. Pendekatan KKTP Kurikulum Merdeka")
            SingleSelectChipRow(
                items = CurriculumData.pendekatanKktpList,
                selected = opts.pendekatanKktp,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(pendekatanKktp = sel) } },
                tagPrefix = "kktp_pendekatan"
            )

            SectionLabel("6. Batas Kriteria Ketuntasan (Tuntas)")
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

            SectionLabel("7. Format Tindak Lanjut & Rekap")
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
            SectionLabel("5. Cakupan Silabus")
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

            SectionLabel("6. Model Pembelajaran Utama")
            SingleSelectChipRow(
                items = CurriculumData.modelPembelajaranList,
                selected = formState.modelPembelajaran,
                onSelect = onSelectModel,
                tagPrefix = "silabus_model"
            )

            SectionLabel("7. Fokus Rekomendasi Media Kreatif")
            SingleSelectChipRow(
                items = CurriculumData.fokusMediaSilabusList,
                selected = opts.fokusMediaSilabus,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(fokusMediaSilabus = sel) } },
                tagPrefix = "silabus_media"
            )
        }

        FeatureType.PAKET_LENGKAP -> {
            SemesterAndAlokasiSection(
                stepNumber = 5,
                jpMinutes = jpMinutes,
                selectedSemester = formState.semester,
                selectedAlokasi = formState.alokasiWaktu,
                alokasiOptions = alokasiOptions,
                onSelectSemester = onSelectSemester,
                onSelectAlokasi = onSelectAlokasi
            )

            SectionLabel("6. Model / Pendekatan Pembelajaran")
            SingleSelectChipRow(
                items = CurriculumData.modelPembelajaranList,
                selected = formState.modelPembelajaran,
                onSelect = onSelectModel,
                tagPrefix = "paket_model"
            )

            SectionLabel("7. Komponen Paket yang Disusun")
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
            SectionLabel("5. Tema Projek P5 / Kokurikuler")
            SingleSelectChipRow(
                items = CurriculumData.temaP5List,
                selected = opts.temaP5,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(temaP5 = sel) } },
                tagPrefix = "p5_tema"
            )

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
            SectionLabel("5. Gaya Penyajian Bahan Ajar")
            SingleSelectChipRow(
                items = CurriculumData.gayaBahanAjarList,
                selected = opts.gayaBahanAjar,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(gayaBahanAjar = sel) } },
                tagPrefix = "bahan_gaya"
            )

            SectionLabel("6. Tingkat Kedalaman Materi")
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

            SectionLabel("7. Komponen Bahan Ajar yang Disertakan")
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
            SectionLabel("5. Jenis Instrumen & Rubrik Penilaian")
            SingleSelectChipRow(
                items = CurriculumData.jenisRubrikList,
                selected = opts.jenisRubrik,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(jenisRubrik = sel) } },
                tagPrefix = "rubrik_jenis"
            )

            SectionLabel("6. Skala Penilaian")
            SingleSelectChipRow(
                items = CurriculumData.skalaRubrikList,
                selected = opts.skalaRubrik,
                onSelect = { sel -> onUpdateSpecificOptions { it.copy(skalaRubrik = sel) } },
                tagPrefix = "rubrik_skala"
            )

            SectionLabel("7. Kelengkapan Instrumen Penilaian")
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

            SectionLabel("5. Fokus Program Tindak Lanjut")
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
                SectionLabel("6. Strategi Pendampingan Remedial")
                SingleSelectChipRow(
                    items = CurriculumData.strategiRemedialList,
                    selected = opts.strategiRemedial,
                    onSelect = { sel -> onUpdateSpecificOptions { it.copy(strategiRemedial = sel) } },
                    tagPrefix = "remedial_strategi"
                )
            }

            if (includePengayaan) {
                val pengayaanStep = if (includeRemedial) 7 else 6
                SectionLabel("$pengayaanStep. Bentuk Tantangan Pengayaan")
                SingleSelectChipRow(
                    items = CurriculumData.tantanganPengayaanList,
                    selected = opts.tantanganPengayaan,
                    onSelect = { sel -> onUpdateSpecificOptions { it.copy(tantanganPengayaan = sel) } },
                    tagPrefix = "remedial_pengayaan"
                )
            }

            val formatStep = if (includeRemedial && includePengayaan) 8 else 7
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
            SectionLabel("5. Semester Rapor")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.semesterList.forEach { sem ->
                    StyledFilterChip(
                        selected = formState.semester == sem,
                        label = sem,
                        onClick = { onSelectSemester(sem) }
                    )
                }
            }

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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SemesterAndAlokasiSection(
    stepNumber: Int,
    jpMinutes: Int,
    selectedSemester: String,
    selectedAlokasi: String,
    alokasiOptions: List<String>,
    onSelectSemester: (String) -> Unit,
    onSelectAlokasi: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("$stepNumber. Semester & Alokasi Waktu ($jpMinutes mnt/JP)")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CurriculumData.semesterList.forEach { sem ->
                StyledFilterChip(
                    selected = sem == selectedSemester,
                    label = sem,
                    onClick = { onSelectSemester(sem) }
                )
            }
        }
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
