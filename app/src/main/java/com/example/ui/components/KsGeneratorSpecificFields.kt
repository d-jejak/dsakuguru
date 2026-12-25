package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
 * Tailored generator form fields specifically crafted for each of the 18 Kepala Sekolah features.
 */
@Composable
fun KsGeneratorSpecificFields(
    formState: GeneratorFormState,
    onUpdateSpecificOptions: ((PerangkatSpecificOptions) -> PerangkatSpecificOptions) -> Unit
) {
    val opts = formState.specificOptions

    when (formState.featureType) {
        FeatureType.KS_RKT_RKJM -> {
            KsSectionLabel("Jenis Dokumen Perencanaan")
            KsSingleChipRow(
                items = CurriculumData.ksJenisRktList,
                selected = opts.ksJenisRkt,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisRkt = v) } },
                tagPrefix = "ks_rkt_jenis"
            )
            KsSectionLabel("Sumber Anggaran Utama")
            KsSingleChipRow(
                items = CurriculumData.ksSumberDanaList,
                selected = opts.ksSumberDana,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSumberDana = v) } },
                tagPrefix = "ks_rkt_dana"
            )
            KsSectionLabel("Fokus Prioritas Rapor Pendidikan")
            KsMultiFlowChips(
                items = CurriculumData.ksFokusPrioritasRktList,
                selected = opts.ksFokusPrioritasRkt,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksFokusPrioritasRkt = ksToggle(cur.ksFokusPrioritasRkt, item, 1))
                    }
                },
                tagPrefix = "ks_rkt_fokus"
            )
        }

        FeatureType.KS_KOSP -> {
            KsSectionLabel("Bagian Dokumen KOSP / KSP")
            KsSingleChipRow(
                items = CurriculumData.ksBagianKospList,
                selected = opts.ksBagianKosp,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksBagianKosp = v) } },
                tagPrefix = "ks_kosp_bagian"
            )
            KsSectionLabel("Pendekatan / Ciri Khas Satuan Pendidikan")
            KsSingleChipRow(
                items = CurriculumData.ksFokusKospList,
                selected = opts.ksFokusKosp,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksFokusKosp = v) } },
                tagPrefix = "ks_kosp_fokus"
            )
            KsSectionLabel("Komponen yang Disertakan")
            KsMultiFlowChips(
                items = CurriculumData.ksKomponenKospList,
                selected = opts.ksKomponenKosp,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKomponenKosp = ksToggle(cur.ksKomponenKosp, item, 1))
                    }
                },
                tagPrefix = "ks_kosp_komp"
            )
        }

        FeatureType.KS_RKAS_BOS -> {
            KsSectionLabel("Jenis Dokumen Keuangan / BOSP")
            KsSingleChipRow(
                items = CurriculumData.ksJenisRkasList,
                selected = opts.ksJenisRkas,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisRkas = v) } },
                tagPrefix = "ks_rkas_jenis"
            )
            KsSectionLabel("Sumber Dana")
            KsSingleChipRow(
                items = CurriculumData.ksSumberDanaList,
                selected = opts.ksSumberDana,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSumberDana = v) } },
                tagPrefix = "ks_rkas_dana"
            )
            KsSectionLabel("Prioritas Standar / Komponen BOSP")
            KsMultiFlowChips(
                items = CurriculumData.ksStandarSnpList,
                selected = opts.ksStandarSnp,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksStandarSnp = ksToggle(cur.ksStandarSnp, item, 1))
                    }
                },
                tagPrefix = "ks_rkas_snp"
            )
        }

        FeatureType.KS_SUPERVISI_AKADEMIK -> {
            KsSectionLabel("Tahapan Dokumen Supervisi")
            KsSingleChipRow(
                items = CurriculumData.ksTahapSupervisiList,
                selected = opts.ksTahapSupervisi,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksTahapSupervisi = v) } },
                tagPrefix = "ks_sup_tahap"
            )
            KsSectionLabel("Fokus Pengamatan Kelas")
            KsSingleChipRow(
                items = CurriculumData.ksFokusSupervisiList,
                selected = opts.ksFokusSupervisi,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksFokusSupervisi = v) } },
                tagPrefix = "ks_sup_fokus"
            )
            KsSectionLabel("Format / Skala Penilaian")
            KsSingleChipRow(
                items = CurriculumData.ksSkalaPenilaianList,
                selected = opts.ksSkalaPenilaian,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSkalaPenilaian = v) } },
                tagPrefix = "ks_sup_skala"
            )
        }

        FeatureType.KS_SUPERVISI_TENDIK -> {
            KsSectionLabel("Unit Tenaga Kependidikan")
            KsSingleChipRow(
                items = CurriculumData.ksUnitTendikList,
                selected = opts.ksUnitTendik,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksUnitTendik = v) } },
                tagPrefix = "ks_tendik_unit"
            )
            KsSectionLabel("Format / Skala Penilaian")
            KsSingleChipRow(
                items = CurriculumData.ksSkalaPenilaianList,
                selected = opts.ksSkalaPenilaian,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSkalaPenilaian = v) } },
                tagPrefix = "ks_tendik_skala"
            )
            KsSectionLabel("Aspek Evaluasi Utama")
            KsMultiFlowChips(
                items = CurriculumData.ksFokusTendikList,
                selected = opts.ksFokusTendik,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksFokusTendik = ksToggle(cur.ksFokusTendik, item, 1))
                    }
                },
                tagPrefix = "ks_tendik_fokus"
            )
        }

        FeatureType.KS_EVALUASI_PKG -> {
            KsSectionLabel("Jenis Dokumen Kinerja")
            KsSingleChipRow(
                items = CurriculumData.ksJenisPkgList,
                selected = opts.ksJenisPkg,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisPkg = v) } },
                tagPrefix = "ks_pkg_jenis"
            )
            KsSectionLabel("Periode Penilaian")
            KsSingleChipRow(
                items = CurriculumData.ksPeriodeEvaluasiList,
                selected = opts.ksPeriodeEvaluasi,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksPeriodeEvaluasi = v) } },
                tagPrefix = "ks_pkg_periode"
            )
            KsSectionLabel("Komponen Evaluasi")
            KsMultiFlowChips(
                items = CurriculumData.ksKomponenPkgList,
                selected = opts.ksKomponenPkg,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKomponenPkg = ksToggle(cur.ksKomponenPkg, item, 1))
                    }
                },
                tagPrefix = "ks_pkg_komp"
            )
        }

        FeatureType.KS_SK_PEMBAGIAN_TUGAS -> {
            KsSectionLabel("Pilih Jenis SK Administrasi Sekolah (22 Jenis SK)")
            KsDropdownSelector(
                label = "Jenis Surat Keputusan (SK)",
                items = CurriculumData.ksJenisSkList,
                selected = opts.ksJenisSk,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisSk = v) } },
                testTag = "ks_sk_jenis_dropdown"
            )
            KsSectionLabel("Kelengkapan Format SK")
            KsMultiFlowChips(
                items = CurriculumData.ksKelengkapanSkList,
                selected = opts.ksKelengkapanSk,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanSk = ksToggle(cur.ksKelengkapanSk, item, 1))
                    }
                },
                tagPrefix = "ks_sk_komp"
            )
        }

        FeatureType.KS_SURAT_DINAS -> {
            KsSectionLabel("Pilih Jenis Surat Dinas Sekolah (22 Jenis Surat)")
            KsDropdownSelector(
                label = "Jenis Surat Resmi",
                items = CurriculumData.ksJenisSuratList,
                selected = opts.ksJenisSurat,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisSurat = v) } },
                testTag = "ks_surat_jenis_dropdown"
            )
            KsSectionLabel("Sifat Surat")
            KsSingleChipRow(
                items = CurriculumData.ksSifatSuratList,
                selected = opts.ksSifatSurat,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSifatSurat = v) } },
                tagPrefix = "ks_surat_sifat"
            )
            KsSectionLabel("Kelengkapan Surat")
            KsMultiFlowChips(
                items = CurriculumData.ksKelengkapanSuratList,
                selected = opts.ksKelengkapanSurat,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanSurat = ksToggle(cur.ksKelengkapanSurat, item, 1))
                    }
                },
                tagPrefix = "ks_surat_komp"
            )
        }

        FeatureType.KS_NOTULEN_RAPAT -> {
            KsSectionLabel("Jenis Rapat")
            KsSingleChipRow(
                items = CurriculumData.ksJenisRapatList,
                selected = opts.ksJenisRapat,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisRapat = v) } },
                tagPrefix = "ks_not_jenis"
            )
            KsSectionLabel("Format Dokumen")
            KsSingleChipRow(
                items = CurriculumData.ksFormatNotulenList,
                selected = opts.ksFormatNotulen,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksFormatNotulen = v) } },
                tagPrefix = "ks_not_format"
            )
            KsSectionLabel("Bagian yang Disertakan")
            KsMultiFlowChips(
                items = CurriculumData.ksKelengkapanNotulenList,
                selected = opts.ksKelengkapanNotulen,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanNotulen = ksToggle(cur.ksKelengkapanNotulen, item, 1))
                    }
                },
                tagPrefix = "ks_not_komp"
            )
        }

        FeatureType.KS_SOP_SEKOLAH -> {
            KsSectionLabel("Komponen Kelengkapan Dokumen SOP")
            KsMultiFlowChips(
                items = CurriculumData.ksKelengkapanSopList,
                selected = opts.ksKelengkapanSop,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanSop = ksToggle(cur.ksKelengkapanSop, item, 1))
                    }
                },
                tagPrefix = "ks_sop_komp"
            )
        }

        FeatureType.KS_PERATURAN_SEKOLAH -> {
            KsSectionLabel("Jenis Dokumen Regulasi")
            KsSingleChipRow(
                items = CurriculumData.ksJenisPeraturanList,
                selected = opts.ksJenisPeraturan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisPeraturan = v) } },
                tagPrefix = "ks_per_jenis"
            )
            KsSectionLabel("Pendekatan Pembinaan")
            KsSingleChipRow(
                items = CurriculumData.ksPendekatanPeraturanList,
                selected = opts.ksPendekatanPeraturan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksPendekatanPeraturan = v) } },
                tagPrefix = "ks_per_pendekatan"
            )
            KsSectionLabel("Kelengkapan Isi")
            KsMultiFlowChips(
                items = CurriculumData.ksKelengkapanPeraturanList,
                selected = opts.ksKelengkapanPeraturan,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanPeraturan = ksToggle(cur.ksKelengkapanPeraturan, item, 1))
                    }
                },
                tagPrefix = "ks_per_komp"
            )
        }

        FeatureType.KS_AKREDITASI_EDS -> {
            KsSectionLabel("Jenis Dokumen Mutu / Akreditasi")
            KsSingleChipRow(
                items = CurriculumData.ksJenisAkreditasiList,
                selected = opts.ksJenisAkreditasi,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisAkreditasi = v) } },
                tagPrefix = "ks_akr_jenis"
            )
            KsSectionLabel("Komponen Mutu")
            KsSingleChipRow(
                items = CurriculumData.ksKomponenAkreditasiList,
                selected = opts.ksKomponenAkreditasi,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksKomponenAkreditasi = v) } },
                tagPrefix = "ks_akr_komp_utama"
            )
            KsSectionLabel("Kelengkapan Analisis")
            KsMultiFlowChips(
                items = CurriculumData.ksKelengkapanAkreditasiList,
                selected = opts.ksKelengkapanAkreditasi,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanAkreditasi = ksToggle(cur.ksKelengkapanAkreditasi, item, 1))
                    }
                },
                tagPrefix = "ks_akr_komp"
            )
        }

        FeatureType.KS_KALENDER_AGENDA -> {
            KsSectionLabel("Jenis Dokumen Jadwal")
            KsSingleChipRow(
                items = CurriculumData.ksJenisKalenderList,
                selected = opts.ksJenisKalender,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisKalender = v) } },
                tagPrefix = "ks_kal_jenis"
            )
            KsSectionLabel("Cakupan Periode")
            KsSingleChipRow(
                items = CurriculumData.ksCakupanKalenderList,
                selected = opts.ksCakupanKalender,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksCakupanKalender = v) } },
                tagPrefix = "ks_kal_cakupan"
            )
            KsSectionLabel("Agenda yang Wajib Masuk")
            KsMultiFlowChips(
                items = CurriculumData.ksKelengkapanKalenderList,
                selected = opts.ksKelengkapanKalender,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanKalender = ksToggle(cur.ksKelengkapanKalender, item, 1))
                    }
                },
                tagPrefix = "ks_kal_komp"
            )
        }

        FeatureType.KS_SARPRAS_ASET -> {
            KsSectionLabel("Jenis Dokumen Sarpras / Aset")
            KsSingleChipRow(
                items = CurriculumData.ksJenisSarprasList,
                selected = opts.ksJenisSarpras,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisSarpras = v) } },
                tagPrefix = "ks_sar_jenis"
            )
            KsSectionLabel("Kategori Aset")
            KsSingleChipRow(
                items = CurriculumData.ksKategoriAsetList,
                selected = opts.ksKategoriAset,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksKategoriAset = v) } },
                tagPrefix = "ks_sar_kat"
            )
            KsSectionLabel("Kelengkapan Tabel & Format")
            KsMultiFlowChips(
                items = CurriculumData.ksKelengkapanSarprasList,
                selected = opts.ksKelengkapanSarpras,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanSarpras = ksToggle(cur.ksKelengkapanSarpras, item, 1))
                    }
                },
                tagPrefix = "ks_sar_komp"
            )
        }

        FeatureType.KS_KEPEGAWAIAN_GTK -> {
            KsSectionLabel("Jenis Dokumen Pengelolaan GTK")
            KsSingleChipRow(
                items = CurriculumData.ksJenisGtkList,
                selected = opts.ksJenisGtk,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisGtk = v) } },
                tagPrefix = "ks_gtk_jenis"
            )
            KsSectionLabel("Fokus Pembinaan / Tata Kelola")
            KsSingleChipRow(
                items = CurriculumData.ksFokusGtkList,
                selected = opts.ksFokusGtk,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksFokusGtk = v) } },
                tagPrefix = "ks_gtk_fokus"
            )
            KsSectionLabel("Komponen Dokumen")
            KsMultiFlowChips(
                items = CurriculumData.ksKelengkapanGtkList,
                selected = opts.ksKelengkapanGtk,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanGtk = ksToggle(cur.ksKelengkapanGtk, item, 1))
                    }
                },
                tagPrefix = "ks_gtk_komp"
            )
        }

        FeatureType.KS_PROPOSAL_LPJ -> {
            KsSectionLabel("Jenis Dokumen Kegiatan")
            KsSingleChipRow(
                items = CurriculumData.ksJenisProposalList,
                selected = opts.ksJenisProposal,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisProposal = v) } },
                tagPrefix = "ks_prop_jenis"
            )
            KsSectionLabel("Skala Kegiatan")
            KsSingleChipRow(
                items = CurriculumData.ksSkalaKegiatanList,
                selected = opts.ksSkalaKegiatan,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSkalaKegiatan = v) } },
                tagPrefix = "ks_prop_skala"
            )
            KsSectionLabel("Pengaturan Tabel RAB")
            KsSingleChipRow(
                items = CurriculumData.ksSertakanRabList,
                selected = opts.ksSertakanRab,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksSertakanRab = v) } },
                tagPrefix = "ks_prop_rab"
            )
        }

        FeatureType.KS_MOU_KEMITRAAN -> {
            KsSectionLabel("Jenis Dokumen Kemitraan")
            KsSingleChipRow(
                items = CurriculumData.ksJenisMouList,
                selected = opts.ksJenisMou,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisMou = v) } },
                tagPrefix = "ks_mou_jenis"
            )
            KsSectionLabel("Pihak Mitra")
            KsSingleChipRow(
                items = CurriculumData.ksMitraList,
                selected = opts.ksMitra,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksMitra = v) } },
                tagPrefix = "ks_mou_mitra"
            )
            KsSectionLabel("Klausul / Kelengkapan")
            KsMultiFlowChips(
                items = CurriculumData.ksKelengkapanMouList,
                selected = opts.ksKelengkapanMou,
                minSelected = 1,
                onToggle = { item ->
                    onUpdateSpecificOptions { cur ->
                        cur.copy(ksKelengkapanMou = ksToggle(cur.ksKelengkapanMou, item, 1))
                    }
                },
                tagPrefix = "ks_mou_komp"
            )
        }

        FeatureType.KS_PIDATO_SAMBUTAN -> {
            KsSectionLabel("Jenis Acara")
            KsSingleChipRow(
                items = CurriculumData.ksJenisPidatoList,
                selected = opts.ksJenisPidato,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksJenisPidato = v) } },
                tagPrefix = "ks_pid_jenis"
            )
            KsSectionLabel("Gaya Bahasa")
            KsSingleChipRow(
                items = CurriculumData.ksGayaPidatoList,
                selected = opts.ksGayaPidato,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksGayaPidato = v) } },
                tagPrefix = "ks_pid_gaya"
            )
            KsSectionLabel("Estimasi Durasi Baca")
            KsSingleChipRow(
                items = CurriculumData.ksDurasiPidatoList,
                selected = opts.ksDurasiPidato,
                onSelect = { v -> onUpdateSpecificOptions { it.copy(ksDurasiPidato = v) } },
                tagPrefix = "ks_pid_durasi"
            )
        }

        else -> Unit
    }
}

@Composable
private fun KsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun KsSingleChipRow(
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    tagPrefix: String
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items) { item ->
            FilterChip(
                selected = item == selected,
                onClick = { onSelect(item) },
                label = { Text(item) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VioletPrimary,
                    selectedLabelColor = Color.White
                ),
                modifier = Modifier.testTag("${tagPrefix}_${item.hashCode()}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KsMultiFlowChips(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KsDropdownSelector(
    label: String,
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    testTag: String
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
                    text = { Text("${idx + 1}. $option") },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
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
