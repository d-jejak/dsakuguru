package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CurriculumData
import com.example.model.FeatureType
import com.example.model.PerangkatSpecificOptions
import com.example.ui.GeneratorFormState
import com.example.ui.theme.VioletPrimary

/**
 * Tailored generator form fields specifically crafted for each of the 18 Kepala Sekolah features.
 * All single-select and multi-select choices use compact Material 3 dropdowns so the form stays spacious.
 */
@Composable
fun KsGeneratorSpecificFields(
    formState: GeneratorFormState,
    onUpdateSpecificOptions: ((PerangkatSpecificOptions) -> PerangkatSpecificOptions) -> Unit
) {
    val opts = formState.specificOptions

    when (formState.featureType) {
        FeatureType.KS_RKT_RKJM -> {
            KsDropdownSelector(
                label = "Jenis Dokumen Perencanaan",
                items = CurriculumData.ksJenisRktList,
                selected = opts.ksJenisRkt,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisRkt = v) } },
                testTag = "ks_rkt_jenis_dropdown"
            )
            KsDropdownSelector(
                label = "Sumber Anggaran Utama",
                items = CurriculumData.ksSumberDanaList,
                selected = opts.ksSumberDana,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSumberDana = v) } },
                testTag = "ks_rkt_dana_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Fokus Prioritas Rapor Pendidikan",
                items = CurriculumData.ksFokusPrioritasRktList,
                selected = opts.ksFokusPrioritasRkt,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksFokusPrioritasRkt = ksToggle(cur.ksFokusPrioritasRkt, item, 1))
                    }
                },
                testTag = "ks_rkt_fokus_dropdown"
            )
        }

        FeatureType.KS_KOSP -> {
            KsDropdownSelector(
                label = "Bagian Dokumen KOSP / KSP",
                items = CurriculumData.ksBagianKospList,
                selected = opts.ksBagianKosp,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksBagianKosp = v) } },
                testTag = "ks_kosp_bagian_dropdown"
            )
            KsDropdownSelector(
                label = "Pendekatan / Ciri Khas Satuan Pendidikan",
                items = CurriculumData.ksFokusKospList,
                selected = opts.ksFokusKosp,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksFokusKosp = v) } },
                testTag = "ks_kosp_fokus_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Komponen yang Disertakan",
                items = CurriculumData.ksKomponenKospList,
                selected = opts.ksKomponenKosp,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKomponenKosp = ksToggle(cur.ksKomponenKosp, item, 1))
                    }
                },
                testTag = "ks_kosp_komp_dropdown"
            )
        }

        FeatureType.KS_RKAS_BOS -> {
            KsDropdownSelector(
                label = "Jenis Dokumen Keuangan / BOSP",
                items = CurriculumData.ksJenisRkasList,
                selected = opts.ksJenisRkas,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisRkas = v) } },
                testTag = "ks_rkas_jenis_dropdown"
            )
            KsDropdownSelector(
                label = "Sumber Dana",
                items = CurriculumData.ksSumberDanaList,
                selected = opts.ksSumberDana,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSumberDana = v) } },
                testTag = "ks_rkas_dana_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Prioritas Standar / Komponen BOSP",
                items = CurriculumData.ksStandarSnpList,
                selected = opts.ksStandarSnp,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksStandarSnp = ksToggle(cur.ksStandarSnp, item, 1))
                    }
                },
                testTag = "ks_rkas_snp_dropdown"
            )
        }

        FeatureType.KS_SUPERVISI_AKADEMIK -> {
            KsDropdownSelector(
                label = "Tahapan Dokumen Supervisi",
                items = CurriculumData.ksTahapSupervisiList,
                selected = opts.ksTahapSupervisi,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksTahapSupervisi = v) } },
                testTag = "ks_sup_tahap_dropdown"
            )
            KsDropdownSelector(
                label = "Fokus Pengamatan Kelas",
                items = CurriculumData.ksFokusSupervisiList,
                selected = opts.ksFokusSupervisi,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksFokusSupervisi = v) } },
                testTag = "ks_sup_fokus_dropdown"
            )
            KsDropdownSelector(
                label = "Format / Skala Penilaian",
                items = CurriculumData.ksSkalaPenilaianList,
                selected = opts.ksSkalaPenilaian,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSkalaPenilaian = v) } },
                testTag = "ks_sup_skala_dropdown"
            )
        }

        FeatureType.KS_SUPERVISI_TENDIK -> {
            KsDropdownSelector(
                label = "Unit Tenaga Kependidikan",
                items = CurriculumData.ksUnitTendikList,
                selected = opts.ksUnitTendik,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksUnitTendik = v) } },
                testTag = "ks_tendik_unit_dropdown"
            )
            KsDropdownSelector(
                label = "Format / Skala Penilaian",
                items = CurriculumData.ksSkalaPenilaianList,
                selected = opts.ksSkalaPenilaian,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSkalaPenilaian = v) } },
                testTag = "ks_tendik_skala_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Aspek Evaluasi Utama",
                items = CurriculumData.ksFokusTendikList,
                selected = opts.ksFokusTendik,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksFokusTendik = ksToggle(cur.ksFokusTendik, item, 1))
                    }
                },
                testTag = "ks_tendik_fokus_dropdown"
            )
        }

        FeatureType.KS_EVALUASI_PKG -> {
            KsDropdownSelector(
                label = "Jenis Dokumen Kinerja",
                items = CurriculumData.ksJenisPkgList,
                selected = opts.ksJenisPkg,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisPkg = v) } },
                testTag = "ks_pkg_jenis_dropdown"
            )
            KsDropdownSelector(
                label = "Periode Penilaian",
                items = CurriculumData.ksPeriodeEvaluasiList,
                selected = opts.ksPeriodeEvaluasi,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksPeriodeEvaluasi = v) } },
                testTag = "ks_pkg_periode_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Komponen Evaluasi",
                items = CurriculumData.ksKomponenPkgList,
                selected = opts.ksKomponenPkg,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKomponenPkg = ksToggle(cur.ksKomponenPkg, item, 1))
                    }
                },
                testTag = "ks_pkg_komp_dropdown"
            )
        }

        FeatureType.KS_SK_PEMBAGIAN_TUGAS -> {
            KsDropdownSelector(
                label = "Jenis SK Administrasi Sekolah (22 SK)",
                items = CurriculumData.ksJenisSkList,
                selected = opts.ksJenisSk,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisSk = v) } },
                testTag = "ks_sk_jenis_dropdown",
                numbered = true
            )
            KsMultiSelectDropdown(
                label = "Kelengkapan Format SK",
                items = CurriculumData.ksKelengkapanSkList,
                selected = opts.ksKelengkapanSk,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanSk = ksToggle(cur.ksKelengkapanSk, item, 1))
                    }
                },
                testTag = "ks_sk_komp_dropdown"
            )
        }

        FeatureType.KS_SURAT_DINAS -> {
            KsDropdownSelector(
                label = "Jenis Surat Dinas Sekolah (22 Surat)",
                items = CurriculumData.ksJenisSuratList,
                selected = opts.ksJenisSurat,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisSurat = v) } },
                testTag = "ks_surat_jenis_dropdown",
                numbered = true
            )
            KsDropdownSelector(
                label = "Sifat Surat",
                items = CurriculumData.ksSifatSuratList,
                selected = opts.ksSifatSurat,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSifatSurat = v) } },
                testTag = "ks_surat_sifat_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Kelengkapan Surat",
                items = CurriculumData.ksKelengkapanSuratList,
                selected = opts.ksKelengkapanSurat,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanSurat = ksToggle(cur.ksKelengkapanSurat, item, 1))
                    }
                },
                testTag = "ks_surat_komp_dropdown"
            )
        }

        FeatureType.KS_NOTULEN_RAPAT -> {
            KsDropdownSelector(
                label = "Jenis Rapat",
                items = CurriculumData.ksJenisRapatList,
                selected = opts.ksJenisRapat,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisRapat = v) } },
                testTag = "ks_not_jenis_dropdown"
            )
            KsDropdownSelector(
                label = "Format Dokumen",
                items = CurriculumData.ksFormatNotulenList,
                selected = opts.ksFormatNotulen,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksFormatNotulen = v) } },
                testTag = "ks_not_format_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Bagian yang Disertakan",
                items = CurriculumData.ksKelengkapanNotulenList,
                selected = opts.ksKelengkapanNotulen,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanNotulen = ksToggle(cur.ksKelengkapanNotulen, item, 1))
                    }
                },
                testTag = "ks_not_komp_dropdown"
            )
        }

        FeatureType.KS_SOP_SEKOLAH -> {
            KsMultiSelectDropdown(
                label = "Komponen Kelengkapan Dokumen SOP",
                items = CurriculumData.ksKelengkapanSopList,
                selected = opts.ksKelengkapanSop,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanSop = ksToggle(cur.ksKelengkapanSop, item, 1))
                    }
                },
                testTag = "ks_sop_komp_dropdown"
            )
        }

        FeatureType.KS_PERATURAN_SEKOLAH -> {
            KsDropdownSelector(
                label = "Jenis Dokumen Regulasi",
                items = CurriculumData.ksJenisPeraturanList,
                selected = opts.ksJenisPeraturan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisPeraturan = v) } },
                testTag = "ks_per_jenis_dropdown"
            )
            KsDropdownSelector(
                label = "Pendekatan Pembinaan",
                items = CurriculumData.ksPendekatanPeraturanList,
                selected = opts.ksPendekatanPeraturan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksPendekatanPeraturan = v) } },
                testTag = "ks_per_pendekatan_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Kelengkapan Isi",
                items = CurriculumData.ksKelengkapanPeraturanList,
                selected = opts.ksKelengkapanPeraturan,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanPeraturan = ksToggle(cur.ksKelengkapanPeraturan, item, 1))
                    }
                },
                testTag = "ks_per_komp_dropdown"
            )
        }

        FeatureType.KS_AKREDITASI_EDS -> {
            KsDropdownSelector(
                label = "Jenis Dokumen Mutu / Akreditasi",
                items = CurriculumData.ksJenisAkreditasiList,
                selected = opts.ksJenisAkreditasi,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisAkreditasi = v) } },
                testTag = "ks_akr_jenis_dropdown"
            )
            KsDropdownSelector(
                label = "Komponen Mutu Utama",
                items = CurriculumData.ksKomponenAkreditasiList,
                selected = opts.ksKomponenAkreditasi,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksKomponenAkreditasi = v) } },
                testTag = "ks_akr_komp_utama_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Kelengkapan Analisis",
                items = CurriculumData.ksKelengkapanAkreditasiList,
                selected = opts.ksKelengkapanAkreditasi,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanAkreditasi = ksToggle(cur.ksKelengkapanAkreditasi, item, 1))
                    }
                },
                testTag = "ks_akr_komp_dropdown"
            )
        }

        FeatureType.KS_KALENDER_AGENDA -> {
            KsDropdownSelector(
                label = "Jenis Dokumen Jadwal",
                items = CurriculumData.ksJenisKalenderList,
                selected = opts.ksJenisKalender,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisKalender = v) } },
                testTag = "ks_kal_jenis_dropdown"
            )
            KsDropdownSelector(
                label = "Cakupan Periode",
                items = CurriculumData.ksCakupanKalenderList,
                selected = opts.ksCakupanKalender,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksCakupanKalender = v) } },
                testTag = "ks_kal_cakupan_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Agenda yang Wajib Masuk",
                items = CurriculumData.ksKelengkapanKalenderList,
                selected = opts.ksKelengkapanKalender,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanKalender = ksToggle(cur.ksKelengkapanKalender, item, 1))
                    }
                },
                testTag = "ks_kal_komp_dropdown"
            )
        }

        FeatureType.KS_SARPRAS_ASET -> {
            KsDropdownSelector(
                label = "Jenis Dokumen Sarpras / Aset",
                items = CurriculumData.ksJenisSarprasList,
                selected = opts.ksJenisSarpras,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisSarpras = v) } },
                testTag = "ks_sar_jenis_dropdown"
            )
            KsDropdownSelector(
                label = "Kategori Aset",
                items = CurriculumData.ksKategoriAsetList,
                selected = opts.ksKategoriAset,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksKategoriAset = v) } },
                testTag = "ks_sar_kat_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Kelengkapan Tabel & Format",
                items = CurriculumData.ksKelengkapanSarprasList,
                selected = opts.ksKelengkapanSarpras,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanSarpras = ksToggle(cur.ksKelengkapanSarpras, item, 1))
                    }
                },
                testTag = "ks_sar_komp_dropdown"
            )
        }

        FeatureType.KS_KEPEGAWAIAN_GTK -> {
            KsDropdownSelector(
                label = "Jenis Dokumen Pengelolaan GTK",
                items = CurriculumData.ksJenisGtkList,
                selected = opts.ksJenisGtk,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisGtk = v) } },
                testTag = "ks_gtk_jenis_dropdown"
            )
            KsDropdownSelector(
                label = "Fokus Pembinaan / Tata Kelola",
                items = CurriculumData.ksFokusGtkList,
                selected = opts.ksFokusGtk,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksFokusGtk = v) } },
                testTag = "ks_gtk_fokus_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Komponen Dokumen",
                items = CurriculumData.ksKelengkapanGtkList,
                selected = opts.ksKelengkapanGtk,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanGtk = ksToggle(cur.ksKelengkapanGtk, item, 1))
                    }
                },
                testTag = "ks_gtk_komp_dropdown"
            )
        }

        FeatureType.KS_PROPOSAL_LPJ -> {
            KsDropdownSelector(
                label = "Jenis Dokumen Kegiatan",
                items = CurriculumData.ksJenisProposalList,
                selected = opts.ksJenisProposal,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisProposal = v) } },
                testTag = "ks_prop_jenis_dropdown"
            )
            KsDropdownSelector(
                label = "Skala Kegiatan",
                items = CurriculumData.ksSkalaKegiatanList,
                selected = opts.ksSkalaKegiatan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSkalaKegiatan = v) } },
                testTag = "ks_prop_skala_dropdown"
            )
            KsDropdownSelector(
                label = "Pengaturan Tabel RAB",
                items = CurriculumData.ksSertakanRabList,
                selected = opts.ksSertakanRab,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSertakanRab = v) } },
                testTag = "ks_prop_rab_dropdown"
            )
        }

        FeatureType.KS_MOU_KEMITRAAN -> {
            KsDropdownSelector(
                label = "Jenis Dokumen Kemitraan",
                items = CurriculumData.ksJenisMouList,
                selected = opts.ksJenisMou,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisMou = v) } },
                testTag = "ks_mou_jenis_dropdown"
            )
            KsDropdownSelector(
                label = "Pihak Mitra",
                items = CurriculumData.ksMitraList,
                selected = opts.ksMitra,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksMitra = v) } },
                testTag = "ks_mou_mitra_dropdown"
            )
            KsMultiSelectDropdown(
                label = "Klausul / Kelengkapan",
                items = CurriculumData.ksKelengkapanMouList,
                selected = opts.ksKelengkapanMou,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanMou = ksToggle(cur.ksKelengkapanMou, item, 1))
                    }
                },
                testTag = "ks_mou_komp_dropdown"
            )
        }

        FeatureType.KS_PIDATO_SAMBUTAN -> {
            KsDropdownSelector(
                label = "Jenis Acara",
                items = CurriculumData.ksJenisPidatoList,
                selected = opts.ksJenisPidato,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisPidato = v) } },
                testTag = "ks_pid_jenis_dropdown"
            )
            KsDropdownSelector(
                label = "Gaya Bahasa",
                items = CurriculumData.ksGayaPidatoList,
                selected = opts.ksGayaPidato,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksGayaPidato = v) } },
                testTag = "ks_pid_gaya_dropdown"
            )
            KsDropdownSelector(
                label = "Estimasi Durasi Baca",
                items = CurriculumData.ksDurasiPidatoList,
                selected = opts.ksDurasiPidato,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksDurasiPidato = v) } },
                testTag = "ks_pid_durasi_dropdown"
            )
        }

        else -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KsDropdownSelector(
    label: String,
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    testTag: String,
    numbered: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    val displayValue = if (selected in items) selected else items.firstOrNull().orEmpty()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = displayValue,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEachIndexed { idx, option ->
                DropdownMenuItem(
                    text = { Text(if (numbered) "${idx + 1}. $option" else option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KsMultiSelectDropdown(
    label: String,
    items: List<String>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }
    val chosenList = items.filter { it in selected }
    val summaryText = when {
        chosenList.isEmpty() -> "Pilih minimal 1 opsi"
        chosenList.size == items.size -> "Semua dipilih (${chosenList.size})"
        chosenList.size <= 2 -> chosenList.joinToString(", ")
        else -> "${chosenList.size} dipilih • ${chosenList.take(2).joinToString(", ")}, ..."
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = summaryText,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach { option ->
                val isChecked = option in selected
                DropdownMenuItem(
                    text = { Text(option) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isChecked) {
                                Icons.Rounded.CheckBox
                            } else {
                                Icons.Rounded.CheckBoxOutlineBlank
                            },
                            contentDescription = if (isChecked) "Dipilih" else "Tidak dipilih",
                            tint = if (isChecked) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = { onToggle(option) }
                )
            }
        }
    }
}

private fun ksToggle(current: Set<String>, item: String, minSelected: Int): Set<String> {
    return if (item in current) {
        if (current.size <= minSelected) current else current - item
    } else {
        current + item
    }
}
