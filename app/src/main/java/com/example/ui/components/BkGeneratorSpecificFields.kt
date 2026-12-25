package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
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
 * Tailored generator form fields specifically crafted for each of the 16 Guru BK features.
 * Keeps step numbering clean and aligned with the role-aware header inside GeneratorScreen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BkGeneratorSpecificFields(
    formState: GeneratorFormState,
    onUpdateSpecificOptions: ((PerangkatSpecificOptions) -> PerangkatSpecificOptions) -> Unit
) {
    val opts = formState.specificOptions

    when (formState.featureType) {
        FeatureType.BK_RPL_KLASIKAL -> {
            BkSectionLabel("Alokasi Waktu Layanan")
            BkSingleChipRow(
                items = CurriculumData.bkAlokasiLayananList,
                selected = opts.bkAlokasiLayanan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkAlokasiLayanan = v) } },
                tagPrefix = "bk_rpl_alokasi"
            )
            BkSectionLabel("Fungsi Layanan BK")
            BkSingleChipRow(
                items = CurriculumData.bkFungsiLayananList,
                selected = opts.bkFungsiLayanan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkFungsiLayanan = v) } },
                tagPrefix = "bk_rpl_fungsi"
            )
            BkSectionLabel("Metode & Teknik Utama")
            BkSingleChipRow(
                items = CurriculumData.bkMetodeLayananList,
                selected = opts.bkMetodeLayanan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkMetodeLayanan = v) } },
                tagPrefix = "bk_rpl_metode"
            )
            BkSectionLabel("Instrumen Evaluasi yang Disertakan")
            BkMultiFlowChips(
                items = CurriculumData.bkKelengkapanEvaluasiUcaList,
                selected = opts.bkKelengkapanEvaluasiUca,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkKelengkapanEvaluasiUca = bkToggle(cur.bkKelengkapanEvaluasiUca, item, 1))
                    }
                },
                tagPrefix = "bk_rpl_eval"
            )
        }

        FeatureType.BK_BIMBINGAN_KELOMPOK -> {
            BkSectionLabel("Format & Skala Peserta")
            BkSingleChipRow(
                items = CurriculumData.bkFormatKelompokList,
                selected = opts.bkFormatKelompok,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkFormatKelompok = v) } },
                tagPrefix = "bk_bkel_format"
            )
            BkSectionLabel("Alokasi Waktu")
            BkSingleChipRow(
                items = CurriculumData.bkAlokasiLayananList,
                selected = opts.bkAlokasiLayanan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkAlokasiLayanan = v) } },
                tagPrefix = "bk_bkel_alokasi"
            )
            BkSectionLabel("Teknik Dinamika Kelompok")
            BkSingleChipRow(
                items = CurriculumData.bkMetodeLayananList,
                selected = opts.bkMetodeLayanan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkMetodeLayanan = v) } },
                tagPrefix = "bk_bkel_metode"
            )
            BkSectionLabel("Fungsi Layanan")
            BkSingleChipRow(
                items = CurriculumData.bkFungsiLayananList,
                selected = opts.bkFungsiLayanan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkFungsiLayanan = v) } },
                tagPrefix = "bk_bkel_fungsi"
            )
        }

        FeatureType.BK_KONSELING_INDIVIDU -> {
            BkSectionLabel("Pendekatan / Teknik Konseling")
            BkSingleChipRow(
                items = CurriculumData.bkPendekatanKonselingList,
                selected = opts.bkPendekatanKonseling,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkPendekatanKonseling = v) } },
                tagPrefix = "bk_ki_pendekatan"
            )
            BkSectionLabel("Urgensi / Prioritas Kasus")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.bkUrgensiKasusList.forEach { urg ->
                    BkFilterChip(
                        selected = opts.bkUrgensiKasus == urg,
                        label = urg,
                        onClick = { onUpdateSpecificOptions { it.copy(bkUrgensiKasus = urg) } },
                        modifier = Modifier.testTag("bk_ki_urgensi_${urg.hashCode()}")
                    )
                }
            }
            BkSectionLabel("Sumber Rujukan Konseli")
            BkSingleChipRow(
                items = CurriculumData.bkSumberRujukanList,
                selected = opts.bkSumberRujukan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkSumberRujukan = v) } },
                tagPrefix = "bk_ki_rujukan"
            )
            BkSectionLabel("Durasi Sesi")
            BkSingleChipRow(
                items = CurriculumData.bkAlokasiLayananList,
                selected = opts.bkAlokasiLayanan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkAlokasiLayanan = v) } },
                tagPrefix = "bk_ki_durasi"
            )
            BkSectionLabel("Kelengkapan Dokumen Konseling")
            BkMultiFlowChips(
                items = CurriculumData.bkTargetDokumenKonselingList,
                selected = opts.bkTargetDokumenKonseling,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkTargetDokumenKonseling = bkToggle(cur.bkTargetDokumenKonseling, item, 1))
                    }
                },
                tagPrefix = "bk_ki_dok"
            )
        }

        FeatureType.BK_KONSELING_KELOMPOK -> {
            BkSectionLabel("Jumlah Anggota Kelompok")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.bkJumlahAnggotaKelompokList.forEach { jml ->
                    BkFilterChip(
                        selected = opts.bkJumlahAnggotaKelompok == jml,
                        label = jml,
                        onClick = { onUpdateSpecificOptions { it.copy(bkJumlahAnggotaKelompok = jml) } }
                    )
                }
            }
            BkSectionLabel("Pendekatan Konseling")
            BkSingleChipRow(
                items = CurriculumData.bkPendekatanKonselingList,
                selected = opts.bkPendekatanKonseling,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkPendekatanKonseling = v) } },
                tagPrefix = "bk_kk_pendekatan"
            )
            BkSectionLabel("Teknik Intervensi")
            BkSingleChipRow(
                items = CurriculumData.bkMetodeLayananList,
                selected = opts.bkMetodeLayanan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkMetodeLayanan = v) } },
                tagPrefix = "bk_kk_metode"
            )
            BkSectionLabel("Durasi Sesi")
            BkSingleChipRow(
                items = CurriculumData.bkAlokasiLayananList,
                selected = opts.bkAlokasiLayanan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkAlokasiLayanan = v) } },
                tagPrefix = "bk_kk_durasi"
            )
        }

        FeatureType.BK_AKPD_ASESMEN -> {
            BkSectionLabel("Jenis Instrumen Asesmen")
            BkSingleChipRow(
                items = CurriculumData.bkJenisInstrumenAsesmenList,
                selected = opts.bkJenisInstrumenAsesmen,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkJenisInstrumenAsesmen = v) } },
                tagPrefix = "bk_akpd_jenis"
            )
            BkSectionLabel("Jumlah Butir Pernyataan")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.bkJumlahButirAsesmenList.forEach { n ->
                    BkFilterChip(
                        selected = opts.bkJumlahButirAsesmen == n,
                        label = "$n Butir",
                        onClick = { onUpdateSpecificOptions { it.copy(bkJumlahButirAsesmen = n) } },
                        modifier = Modifier.testTag("bk_akpd_jml_$n")
                    )
                }
            }
            BkSectionLabel("Format Skala Jawaban")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.bkSkalaAsesmenList.forEach { sk ->
                    BkFilterChip(
                        selected = opts.bkSkalaAsesmen == sk,
                        label = sk,
                        onClick = { onUpdateSpecificOptions { it.copy(bkSkalaAsesmen = sk) } }
                    )
                }
            }
            BkSectionLabel("Kelengkapan Instrumen")
            BkMultiFlowChips(
                items = CurriculumData.bkKelengkapanAsesmenList,
                selected = opts.bkKelengkapanAsesmen,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkKelengkapanAsesmen = bkToggle(cur.bkKelengkapanAsesmen, item, 1))
                    }
                },
                tagPrefix = "bk_akpd_kel"
            )
        }

        FeatureType.BK_PEMINATAN_KARIER -> {
            BkSectionLabel("Fokus Peminatan & Karier")
            BkSingleChipRow(
                items = CurriculumData.bkFokusPeminatanList,
                selected = opts.bkFokusPeminatan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkFokusPeminatan = v) } },
                tagPrefix = "bk_karier_fokus"
            )
            BkSectionLabel("Pihak yang Dilibatkan")
            BkMultiFlowChips(
                items = CurriculumData.bkPihakTerlibatList,
                selected = opts.bkPihakTerlibat,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkPihakTerlibat = bkToggle(cur.bkPihakTerlibat, item, 1))
                    }
                },
                tagPrefix = "bk_karier_pihak"
            )
            BkSectionLabel("Output Dokumen Peminatan")
            BkMultiFlowChips(
                items = CurriculumData.bkOutputPeminatanList,
                selected = opts.bkOutputPeminatan,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkOutputPeminatan = bkToggle(cur.bkOutputPeminatan, item, 1))
                    }
                },
                tagPrefix = "bk_karier_out"
            )
        }

        FeatureType.BK_PROTA_PROSEM -> {
            BkSectionLabel("Cakupan Program BK")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.bkCakupanProgramList.forEach { cak ->
                    BkFilterChip(
                        selected = opts.bkCakupanProgram == cak,
                        label = cak,
                        onClick = { onUpdateSpecificOptions { it.copy(bkCakupanProgram = cak) } }
                    )
                }
            }
            BkSectionLabel("Komponen Layanan BK (Pilih Minimal 1)")
            BkMultiFlowChips(
                items = CurriculumData.bkKomponenLayananList,
                selected = opts.bkKomponenLayanan,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkKomponenLayanan = bkToggle(cur.bkKomponenLayanan, item, 1))
                    }
                },
                tagPrefix = "bk_prota_komp"
            )
        }

        FeatureType.BK_MATERI_LAYANAN -> {
            BkSectionLabel("Format Materi / Media BK")
            BkSingleChipRow(
                items = CurriculumData.bkFormatMateriList,
                selected = opts.bkFormatMateri,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkFormatMateri = v) } },
                tagPrefix = "bk_materi_fmt"
            )
            BkSectionLabel("Gaya Bahasa Penyampaian")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.bkGayaMateriList.forEach { gaya ->
                    BkFilterChip(
                        selected = opts.bkGayaMateri == gaya,
                        label = gaya,
                        onClick = { onUpdateSpecificOptions { it.copy(bkGayaMateri = gaya) } }
                    )
                }
            }
            BkSectionLabel("Alokasi Sesi Penyampaian")
            BkSingleChipRow(
                items = CurriculumData.bkAlokasiLayananList,
                selected = opts.bkAlokasiLayanan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkAlokasiLayanan = v) } },
                tagPrefix = "bk_materi_durasi"
            )
        }

        FeatureType.BK_LKPD_ICE_BREAKING -> {
            BkSectionLabel("Isi Paket yang Dibuat")
            BkSingleChipRow(
                items = CurriculumData.bkFokusLkpdIceList,
                selected = opts.bkFokusLkpdIce,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkFokusLkpdIce = v) } },
                tagPrefix = "bk_lkpd_fokus"
            )
            if (!opts.bkFokusLkpdIce.contains("Ice Breaking", ignoreCase = false) ||
                opts.bkFokusLkpdIce.contains("Lengkap")
            ) {
                BkSectionLabel("Format Pengerjaan LKPD")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CurriculumData.formatLkpdList.forEach { fmt ->
                        BkFilterChip(
                            selected = opts.formatLkpd == fmt,
                            label = fmt,
                            onClick = { onUpdateSpecificOptions { it.copy(formatLkpd = fmt) } }
                        )
                    }
                }
            }
            if (!opts.bkFokusLkpdIce.contains("Khusus LKPD")) {
                BkSectionLabel("Jumlah Permainan Ice Breaking")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CurriculumData.bkJumlahIceBreakingList.forEach { n ->
                        BkFilterChip(
                            selected = opts.bkJumlahIceBreaking == n,
                            label = "$n Permainan",
                            onClick = { onUpdateSpecificOptions { it.copy(bkJumlahIceBreaking = n) } }
                        )
                    }
                }
                BkSectionLabel("Tujuan Dinamika Kelas")
                BkSingleChipRow(
                    items = CurriculumData.bkTujuanDinamikaList,
                    selected = opts.bkTujuanDinamika,
                    onSelect = { v -> onUpdateSpecificOptions { it.copy(bkTujuanDinamika = v) } },
                    tagPrefix = "bk_ice_tujuan"
                )
            }
        }

        FeatureType.BK_JURNAL_AGENDA -> {
            BkSectionLabel("Jenis Pencatatan BK")
            BkSingleChipRow(
                items = CurriculumData.bkJenisJurnalList,
                selected = opts.bkJenisJurnal,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkJenisJurnal = v) } },
                tagPrefix = "bk_jurnal_jenis"
            )
            BkSectionLabel("Periode Rekapitulasi")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.bkPeriodeRekapList.forEach { per ->
                    BkFilterChip(
                        selected = opts.bkPeriodeRekap == per,
                        label = per,
                        onClick = { onUpdateSpecificOptions { it.copy(bkPeriodeRekap = per) } }
                    )
                }
            }
            BkSectionLabel("Komponen Layanan yang Dicatat")
            BkMultiFlowChips(
                items = CurriculumData.bkKomponenLayananList,
                selected = opts.bkKomponenLayanan,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkKomponenLayanan = bkToggle(cur.bkKomponenLayanan, item, 1))
                    }
                },
                tagPrefix = "bk_jurnal_komp"
            )
        }

        FeatureType.BK_HOME_VISIT -> {
            BkSectionLabel("Alasan / Fokus Kunjungan Rumah")
            BkSingleChipRow(
                items = CurriculumData.bkAlasanHomeVisitList,
                selected = opts.bkAlasanHomeVisit,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkAlasanHomeVisit = v) } },
                tagPrefix = "bk_hv_alasan"
            )
            BkSectionLabel("Paket Dokumen yang Disertakan")
            BkMultiFlowChips(
                items = CurriculumData.bkPaketHomeVisitList,
                selected = opts.bkPaketHomeVisit,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkPaketHomeVisit = bkToggle(cur.bkPaketHomeVisit, item, 1))
                    }
                },
                tagPrefix = "bk_hv_paket"
            )
            BkSectionLabel("Pihak yang Terlibat / Hadir")
            BkMultiFlowChips(
                items = CurriculumData.bkPihakTerlibatList,
                selected = opts.bkPihakTerlibat,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkPihakTerlibat = bkToggle(cur.bkPihakTerlibat, item, 1))
                    }
                },
                tagPrefix = "bk_hv_pihak"
            )
        }

        FeatureType.BK_CATATAN_ANEKDOT -> {
            BkSectionLabel("Lokasi / Konteks Observasi")
            BkSingleChipRow(
                items = CurriculumData.bkLokasiAnekdotList,
                selected = opts.bkLokasiAnekdot,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkLokasiAnekdot = v) } },
                tagPrefix = "bk_anekdot_lokasi"
            )
            BkSectionLabel("Fokus Perilaku Teramati")
            BkSingleChipRow(
                items = CurriculumData.bkFokusPerilakuAnekdotList,
                selected = opts.bkFokusPerilakuAnekdot,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkFokusPerilakuAnekdot = v) } },
                tagPrefix = "bk_anekdot_fokus"
            )
            BkSectionLabel("Periode Pemantauan")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.bkPeriodeRekapList.forEach { per ->
                    BkFilterChip(
                        selected = opts.bkPeriodeRekap == per,
                        label = per,
                        onClick = { onUpdateSpecificOptions { it.copy(bkPeriodeRekap = per) } }
                    )
                }
            }
        }

        FeatureType.BK_ADMINISTRASI_SURAT -> {
            BkSectionLabel("Jenis Surat Resmi BK")
            BkSingleChipRow(
                items = CurriculumData.bkJenisSuratList,
                selected = opts.bkJenisSurat,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkJenisSurat = v) } },
                tagPrefix = "bk_surat_jenis"
            )
            BkSectionLabel("Sifat Surat")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.bkSifatSuratList.forEach { sifat ->
                    BkFilterChip(
                        selected = opts.bkSifatSurat == sifat,
                        label = sifat,
                        onClick = { onUpdateSpecificOptions { it.copy(bkSifatSurat = sifat) } }
                    )
                }
            }
            BkSectionLabel("Pihak Tujuan / Terlibat")
            BkMultiFlowChips(
                items = CurriculumData.bkPihakTerlibatList,
                selected = opts.bkPihakTerlibat,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkPihakTerlibat = bkToggle(cur.bkPihakTerlibat, item, 1))
                    }
                },
                tagPrefix = "bk_surat_pihak"
            )
        }

        FeatureType.BK_EVALUASI_UCA -> {
            BkSectionLabel("Sasaran Layanan yang Dievaluasi")
            BkSingleChipRow(
                items = CurriculumData.bkSasaranEvaluasiUcaList,
                selected = opts.bkSasaranEvaluasiUca,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkSasaranEvaluasiUca = v) } },
                tagPrefix = "bk_uca_sasaran"
            )
            BkSectionLabel("Jenis Evaluasi")
            BkSingleChipRow(
                items = CurriculumData.bkJenisEvaluasiUcaList,
                selected = opts.bkJenisEvaluasiUca,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkJenisEvaluasiUca = v) } },
                tagPrefix = "bk_uca_jenis"
            )
            BkSectionLabel("Skala Penilaian")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.bkSkalaAsesmenList.forEach { sk ->
                    BkFilterChip(
                        selected = opts.bkSkalaAsesmen == sk,
                        label = sk,
                        onClick = { onUpdateSpecificOptions { it.copy(bkSkalaAsesmen = sk) } }
                    )
                }
            }
            BkSectionLabel("Kelengkapan Instrumen UCA")
            BkMultiFlowChips(
                items = CurriculumData.bkKelengkapanEvaluasiUcaList,
                selected = opts.bkKelengkapanEvaluasiUca,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkKelengkapanEvaluasiUca = bkToggle(cur.bkKelengkapanEvaluasiUca, item, 1))
                    }
                },
                tagPrefix = "bk_uca_kel"
            )
        }

        FeatureType.BK_LAPORAN_LAYANAN -> {
            BkSectionLabel("Periode Laporan")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CurriculumData.bkPeriodeRekapList.forEach { per ->
                    BkFilterChip(
                        selected = opts.bkPeriodeRekap == per,
                        label = per,
                        onClick = { onUpdateSpecificOptions { it.copy(bkPeriodeRekap = per) } }
                    )
                }
            }
            BkSectionLabel("Format Penyajian Laporan")
            BkSingleChipRow(
                items = CurriculumData.bkFormatLaporanList,
                selected = opts.bkFormatLaporan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(bkFormatLaporan = v) } },
                tagPrefix = "bk_lap_fmt"
            )
            BkSectionLabel("Komponen Layanan yang Dilaporkan")
            BkMultiFlowChips(
                items = CurriculumData.bkKomponenLayananList,
                selected = opts.bkKomponenLayanan,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkKomponenLayanan = bkToggle(cur.bkKomponenLayanan, item, 1))
                    }
                },
                tagPrefix = "bk_lap_komp"
            )
        }

        FeatureType.BK_SOP -> {
            BkSectionLabel("Pihak Terkait dalam SOP")
            BkMultiFlowChips(
                items = CurriculumData.bkPihakTerlibatList,
                selected = opts.bkPihakTerlibat,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkPihakTerlibat = bkToggle(cur.bkPihakTerlibat, item, 1))
                    }
                },
                tagPrefix = "bk_sop_pihak"
            )
            BkSectionLabel("Komponen Kelengkapan Dokumen SOP")
            BkMultiFlowChips(
                items = CurriculumData.bkKelengkapanSopList,
                selected = opts.bkKelengkapanSop,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(bkKelengkapanSop = bkToggle(cur.bkKelengkapanSop, item, 1))
                    }
                },
                tagPrefix = "bk_sop_kel"
            )
        }

        else -> Unit
    }
}

@Composable
private fun BkSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun BkSingleChipRow(
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    tagPrefix: String
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items) { item ->
            BkFilterChip(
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
private fun BkMultiFlowChips(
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
                onClick = {
                    if (!(isSelected && selected.size <= minSelected)) {
                        onToggle(item)
                    }
                },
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
private fun BkFilterChip(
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

private fun bkToggle(current: Set<String>, item: String, minSelected: Int): Set<String> =
    if (item in current) {
        if (current.size <= minSelected) current else current - item
    } else {
        current + item
    }
