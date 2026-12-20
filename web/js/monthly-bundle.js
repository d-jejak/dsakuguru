/**
 * D'SAKU GURU Web — Bundel Laporan Bulanan Kinerja Guru (1-Klik PDF A4 / Word)
 * Menggabungkan Rekap Presensi Bulanan, Jurnal Mengajar, Penilaian KM, dan Jadwal
 * ke dalam 1 dokumen administrasi resmi lengkap Kop Sekolah & Blok Pengesahan.
 */
import {
  DAYS_MAP,
  downloadWordDoc,
  esc,
  getLocalProfileExtras,
  openModal,
  printOfficialDocA4,
  showToast
} from "./helpers.js";

const MONTHS_ID = [
  { num: 1, label: "Januari" },
  { num: 2, label: "Februari" },
  { num: 3, label: "Maret" },
  { num: 4, label: "April" },
  { num: 5, label: "Mei" },
  { num: 6, label: "Juni" },
  { num: 7, label: "Juli" },
  { num: 8, label: "Agustus" },
  { num: 9, label: "September" },
  { num: 10, label: "Oktober" },
  { num: 11, label: "November" },
  { num: 12, label: "Desember" }
];

function computeBundleDataset(state, { month, year, classFilter }) {
  const monthPrefix = `${year}-${String(month).padStart(2, "0")}`;
  const monthLabel = MONTHS_ID.find((m) => m.num === Number(month))?.label || "Bulan";
  const periodLabel = `${monthLabel} ${year}`;

  const scopedClasses = (classFilter === "ALL"
    ? [...(state.classrooms || [])]
    : (state.classrooms || []).filter((c) => c.id === classFilter)
  ).sort((a, b) => String(a.name || "").localeCompare(String(b.name || "")));

  const classIdSet = new Set(scopedClasses.map((c) => c.id));
  const scopedStudents = (state.students || []).filter((s) => classIdSet.has(s.classroom_id));
  const monthAtt = (state.attendance || []).filter(
    (a) => classIdSet.has(a.classroom_id) && String(a.date_iso || "").startsWith(monthPrefix)
  );
  const monthJournals = (state.journals || [])
    .filter(
      (j) =>
        String(j.date_iso || "").startsWith(monthPrefix) &&
        (classFilter === "ALL" || j.classroom_id === classFilter)
    )
    .sort((a, b) => String(a.date_iso || "").localeCompare(String(b.date_iso || "")));

  const scopedFormatives = (state.formativeAssessments || []).filter((f) => classIdSet.has(f.classroom_id));
  const scopedSummatives = (state.summativeAssessments || []).filter((s) => classIdSet.has(s.classroom_id));
  const scopedSchedules = (state.schedules || [])
    .filter((s) => classFilter === "ALL" || s.classroom_id === classFilter)
    .sort(
      (a, b) =>
        (Number(a.day_order) || 1) - (Number(b.day_order) || 1) ||
        String(a.start_time || "").localeCompare(String(b.start_time || ""))
    );

  const hadir = monthAtt.filter((a) => a.status_code === "HADIR").length;
  const sakit = monthAtt.filter((a) => a.status_code === "SAKIT").length;
  const izin = monthAtt.filter((a) => a.status_code === "IZIN").length;
  const alpa = monthAtt.filter((a) => a.status_code === "ALPA").length;
  const attPct = monthAtt.length ? Math.round((hadir * 100) / monthAtt.length) : 0;

  return {
    monthPrefix,
    monthLabel,
    periodLabel,
    classFilterLabel:
      classFilter === "ALL"
        ? `Semua Kelas (${scopedClasses.length} Kelas)`
        : scopedClasses[0]?.name || "Kelas Terpilih",
    scopedClasses,
    scopedStudents,
    monthAtt,
    hadir,
    sakit,
    izin,
    alpa,
    attPct,
    monthJournals,
    scopedFormatives,
    scopedSummatives,
    scopedSchedules
  };
}

function buildMonthlyBundleBodyHtml(state, opts) {
  const d = computeBundleDataset(state, opts);
  let secCharCode = 65; // 'A'
  const nextSec = () => String.fromCharCode(secCharCode++);

  const summaryHtml = `
    <table style="margin-bottom:12pt;">
      <thead>
        <tr>
          <th style="text-align:center;">Kelas Diampu</th>
          <th style="text-align:center;">Total Siswa</th>
          <th style="text-align:center;">Kehadiran (${esc(d.periodLabel)})</th>
          <th style="text-align:center;">Jurnal Bulan Ini</th>
          <th style="text-align:center;">Asesmen KM</th>
        </tr>
      </thead>
      <tbody>
        <tr>
          <td style="text-align:center;font-weight:bold;">${d.scopedClasses.length}</td>
          <td style="text-align:center;font-weight:bold;">${d.scopedStudents.length}</td>
          <td style="text-align:center;font-weight:bold;">${d.monthAtt.length ? `${d.attPct}% (${d.hadir}H / ${d.sakit}S / ${d.izin}I / ${d.alpa}A)` : "-"}</td>
          <td style="text-align:center;font-weight:bold;">${d.monthJournals.length} Pertemuan</td>
          <td style="text-align:center;font-weight:bold;">${d.scopedFormatives.length} Formatif • ${d.scopedSummatives.length} Sumatif</td>
        </tr>
      </tbody>
    </table>
  `;

  const blocks = [summaryHtml];

  // Section A: Presensi Bulanan
  if (opts.includePresensi) {
    const letter = nextSec();
    let html = `<h2>${letter}. Rekap Presensi Bulanan (${esc(d.periodLabel)})</h2>`;
    if (d.scopedClasses.length === 0) {
      html += `<p>Belum ada data kelas tercatat.</p>`;
    } else {
      if (d.scopedClasses.length > 1) {
        html += `
          <table>
            <thead>
              <tr><th style="width:5%;">No</th><th>Nama Kelas</th><th style="width:9%;">Siswa</th><th style="width:8%;">H</th><th style="width:8%;">S</th><th style="width:8%;">I</th><th style="width:8%;">A</th><th style="width:11%;">% Hadir</th></tr>
            </thead>
            <tbody>
              ${d.scopedClasses.map((cls, idx) => {
                const stuCount = d.scopedStudents.filter((s) => s.classroom_id === cls.id).length;
                const recs = d.monthAtt.filter((a) => a.classroom_id === cls.id);
                const h = recs.filter((a) => a.status_code === "HADIR").length;
                const s = recs.filter((a) => a.status_code === "SAKIT").length;
                const i = recs.filter((a) => a.status_code === "IZIN").length;
                const a = recs.filter((a) => a.status_code === "ALPA").length;
                const pct = recs.length ? `${Math.round((h * 100) / recs.length)}%` : "-";
                return `<tr><td>${idx + 1}</td><td>${esc(cls.name)}</td><td>${stuCount}</td><td>${h}</td><td>${s}</td><td>${i}</td><td>${a}</td><td><strong>${pct}</strong></td></tr>`;
              }).join("")}
              <tr style="background:#f3f0ff;font-weight:bold;">
                <td></td><td>TOTAL SEMUA KELAS</td><td>${d.scopedStudents.length}</td><td>${d.hadir}</td><td>${d.sakit}</td><td>${d.izin}</td><td>${d.alpa}</td><td>${d.monthAtt.length ? `${d.attPct}%` : "-"}</td>
              </tr>
            </tbody>
          </table>
        `;
      }

      d.scopedClasses.forEach((cls) => {
        const stuList = d.scopedStudents
          .filter((s) => s.classroom_id === cls.id)
          .sort((a, b) => String(a.full_name || "").localeCompare(String(b.full_name || "")));
        const clsAtt = d.monthAtt.filter((a) => a.classroom_id === cls.id);
        let cH = 0, cS = 0, cI = 0, cA = 0;
        if (d.scopedClasses.length > 1) {
          html += `<h3>Rincian Presensi ${esc(cls.name)} (${stuList.length} Siswa)</h3>`;
        }
        html += `
          <table>
            <thead>
              <tr><th style="width:5%;">No</th><th>Nama Lengkap Siswa</th><th style="width:7%;">L/P</th><th style="width:8%;">H</th><th style="width:8%;">S</th><th style="width:8%;">I</th><th style="width:8%;">A</th><th style="width:11%;">% Hadir</th></tr>
            </thead>
            <tbody>
              ${stuList.length === 0
                ? `<tr><td colspan="8">Belum ada siswa di kelas ${esc(cls.name)}.</td></tr>`
                : stuList.map((stu, i) => {
                    const recs = clsAtt.filter((a) => a.student_id === stu.id);
                    const h = recs.filter((a) => a.status_code === "HADIR").length;
                    const s = recs.filter((a) => a.status_code === "SAKIT").length;
                    const iz = recs.filter((a) => a.status_code === "IZIN").length;
                    const al = recs.filter((a) => a.status_code === "ALPA").length;
                    cH += h; cS += s; cI += iz; cA += al;
                    const tot = h + s + iz + al;
                    const pct = tot ? `${Math.round((h * 100) / tot)}%` : "-";
                    return `<tr><td>${i + 1}</td><td>${esc(stu.full_name)}</td><td>${esc(stu.gender || "-")}</td><td>${h}</td><td>${s}</td><td>${iz}</td><td>${al}</td><td>${pct}</td></tr>`;
                  }).join("") +
                  `<tr style="background:#f3f0ff;font-weight:bold;">
                    <td></td><td>TOTAL ${esc(cls.name)} (${stuList.length} Siswa)</td><td></td><td>${cH}</td><td>${cS}</td><td>${cI}</td><td>${cA}</td><td>${cH + cS + cI + cA ? `${Math.round((cH * 100) / (cH + cS + cI + cA))}%` : "-"}</td>
                  </tr>`
              }
            </tbody>
          </table>
        `;
      });
    }
    blocks.push(html);
  }

  // Section B: Jurnal Mengajar Bulanan
  if (opts.includeJurnal) {
    const letter = nextSec();
    let html = `<h2>${letter}. Rekap Jurnal Mengajar (${esc(d.periodLabel)} • ${d.monthJournals.length} Pertemuan)</h2>`;
    html += `
      <table>
        <thead>
          <tr><th style="width:5%;">No</th><th style="width:14%;">Tanggal &amp; JP</th><th style="width:18%;">Kelas &amp; Mapel</th><th>Materi / Kegiatan</th><th style="width:24%;">Refleksi &amp; Tindak Lanjut</th><th style="width:9%;">H / A</th></tr>
        </thead>
        <tbody>
          ${d.monthJournals.length === 0
            ? `<tr><td colspan="6">Belum ada jurnal mengajar tercatat pada periode ${esc(d.periodLabel)}.</td></tr>`
            : d.monthJournals.map((j, i) => `
                <tr>
                  <td>${i + 1}</td>
                  <td>${esc(j.date_iso)}<br><small>${esc(j.lesson_period || "-")}</small></td>
                  <td><strong>${esc(j.classroom_name || "-")}</strong><br>${esc(j.subject || "-")}</td>
                  <td><strong>${esc(j.topic || "-")}</strong>${j.learning_activities ? `<br>Kegiatan: ${esc(j.learning_activities)}` : ""}</td>
                  <td>${esc(j.reflection || "-")}${j.follow_up ? `<br>TL: ${esc(j.follow_up)}` : ""}</td>
                  <td>H:${Number(j.present_count) || 0}<br>A:${Number(j.absent_count) || 0}</td>
                </tr>
              `).join("")
          }
        </tbody>
      </table>
    `;
    blocks.push(html);
  }

  // Section C: Penilaian Kurikulum Merdeka
  if (opts.includePenilaian) {
    const letter = nextSec();
    let html = `<h2>${letter}. Rekap Penilaian Kurikulum Merdeka (${d.scopedSummatives.length} Sumatif • ${d.scopedFormatives.length} Formatif)</h2>`;
    if (d.scopedClasses.length === 0) {
      html += `<p>Belum ada data penilaian tercatat.</p>`;
    } else {
      d.scopedClasses.forEach((cls) => {
        const stuList = d.scopedStudents
          .filter((s) => s.classroom_id === cls.id)
          .sort((a, b) => String(a.full_name || "").localeCompare(String(b.full_name || "")));
        const clsSum = d.scopedSummatives.filter((a) => a.classroom_id === cls.id);
        const sumMap = new Map(clsSum.map((a) => [a.id, a]));
        const clsFormIds = new Set(d.scopedFormatives.filter((a) => a.classroom_id === cls.id).map((a) => a.id));

        if (d.scopedClasses.length > 1) {
          html += `<h3>Nilai Kelas ${esc(cls.name)} (${clsSum.length} Sumatif • ${clsFormIds.size} Formatif)</h3>`;
        }
        html += `
          <table>
            <thead>
              <tr><th style="width:5%;">No</th><th>Nama Lengkap Siswa</th><th style="width:10%;">Sumatif</th><th style="width:10%;">Rapor</th><th style="width:18%;">Predikat</th><th style="width:24%;">Profil Formatif (KKTP)</th></tr>
            </thead>
            <tbody>
              ${stuList.length === 0
                ? `<tr><td colspan="6">Belum ada siswa di kelas ${esc(cls.name)}.</td></tr>`
                : stuList.map((stu, i) => {
                    const sEntries = (state.summativeEntries || []).filter(
                      (e) => e.student_id === stu.id && sumMap.has(e.assessment_id)
                    );
                    let wSum = 0, wTot = 0;
                    sEntries.forEach((e) => {
                      const meta = sumMap.get(e.assessment_id);
                      const w = Number(meta?.weight_percent) || 100;
                      wSum += (Number(e.score) || 0) * w;
                      wTot += w;
                    });
                    const avg = wTot > 0 ? Math.round(wSum / wTot) : null;
                    const pred = avg === null
                      ? "Belum Dinilai"
                      : avg >= 90 ? "Sangat Baik"
                      : avg >= 80 ? "Baik"
                      : avg >= 70 ? "Cukup"
                      : "Perlu Bimbingan";

                    const fEntries = (state.formativeEntries || []).filter(
                      (e) => e.student_id === stu.id && clsFormIds.has(e.assessment_id)
                    );
                    const fText = fEntries.length
                      ? `SB:${fEntries.filter((e) => e.level_code === "SB").length} BSH:${fEntries.filter((e) => e.level_code === "BSH").length} MB:${fEntries.filter((e) => e.level_code === "MB").length} BB:${fEntries.filter((e) => e.level_code === "BB").length}`
                      : "-";
                    return `<tr><td>${i + 1}</td><td>${esc(stu.full_name)}</td><td>${sEntries.length}/${clsSum.length}</td><td><strong>${avg ?? "-"}</strong></td><td>${esc(pred)}</td><td>${esc(fText)}</td></tr>`;
                  }).join("")
              }
            </tbody>
          </table>
        `;
      });
    }
    blocks.push(html);
  }

  // Section D: Jadwal Mengajar Mingguan
  if (opts.includeJadwal) {
    const letter = nextSec();
    let html = `<h2>${letter}. Jadwal Mengajar Mingguan (${d.scopedSchedules.length} Sesi / Minggu)</h2>`;
    html += `
      <table>
        <thead>
          <tr><th style="width:5%;">No</th><th style="width:12%;">Hari</th><th style="width:16%;">Jam</th><th style="width:18%;">Kelas</th><th>Mata Pelajaran</th><th style="width:18%;">Ruang</th></tr>
        </thead>
        <tbody>
          ${d.scopedSchedules.length === 0
            ? `<tr><td colspan="6">Belum ada jadwal mengajar tercatat.</td></tr>`
            : d.scopedSchedules.map((s, i) => `
                <tr>
                  <td>${i + 1}</td>
                  <td>${esc(DAYS_MAP[s.day_order] || "Senin")}</td>
                  <td>${esc(s.start_time || "-")} - ${esc(s.end_time || "-")}</td>
                  <td>${esc(s.classroom_name || "-")}</td>
                  <td>${esc(s.subject || "-")}</td>
                  <td>${esc(s.room || "Ruang Kelas")}</td>
                </tr>
              `).join("")
          }
        </tbody>
      </table>
    `;
    blocks.push(html);
  }

  return { bodyHtml: blocks.join("\n"), dataset: d };
}

export function openMonthlyBundleModal(state) {
  const now = new Date();
  const curMonth = now.getMonth() + 1;
  const curYear = now.getFullYear();
  const years = [curYear - 1, curYear, curYear + 1];

  const classes = [...(state.classrooms || [])].sort((a, b) =>
    String(a.name || "").localeCompare(String(b.name || ""))
  );

  const modal = openModal({
    title: "📋 Bundel Laporan Bulanan Kinerja Guru (1-Klik)",
    bodyHtml: `
      <div class="stack" style="gap:12px;">
        <div class="card-soft" style="font-size:12.5px;line-height:1.5;">
          Gabungkan <strong>Rekap Presensi Bulanan, Jurnal Mengajar, Penilaian KM, dan Jadwal</strong> menjadi 1 dokumen administrasi resmi A4 lengkap dengan Kop Sekolah &amp; tanda tangan Kepala Sekolah.
        </div>

        <div class="grid-3">
          <div class="field">
            <label>Bulan Laporan</label>
            <select class="select" id="mb-month">
              ${MONTHS_ID.map((m) => `<option value="${m.num}" ${m.num === curMonth ? "selected" : ""}>${esc(m.label)}</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Tahun</label>
            <select class="select" id="mb-year">
              ${years.map((y) => `<option value="${y}" ${y === curYear ? "selected" : ""}>${y}</option>`).join("")}
            </select>
          </div>
          <div class="field">
            <label>Cakupan Kelas</label>
            <select class="select" id="mb-class">
              <option value="ALL">Semua Kelas (${classes.length})</option>
              ${classes.map((c) => `<option value="${esc(c.id)}">${esc(c.name)}</option>`).join("")}
            </select>
          </div>
        </div>

        <div class="field">
          <label>Bagian Dokumen yang Disertakan</label>
          <div class="slim-list">
            <label class="slim-row" style="cursor:pointer;">
              <input type="checkbox" id="mb-inc-presensi" checked />
              <div class="slim-row-body">
                <div class="slim-row-title">Bagian A • Rekap Presensi Bulanan</div>
                <div class="slim-row-sub">Ringkasan per kelas &amp; tabel H/S/I/A/% Hadir tiap siswa</div>
              </div>
              <span class="pill pill-primary" id="mb-cnt-presensi">0 catatan</span>
            </label>
            <label class="slim-row" style="cursor:pointer;">
              <input type="checkbox" id="mb-inc-jurnal" checked />
              <div class="slim-row-body">
                <div class="slim-row-title">Bagian B • Rekap Jurnal Mengajar</div>
                <div class="slim-row-sub">Daftar pertemuan, materi, kegiatan &amp; refleksi bulan terpilih</div>
              </div>
              <span class="pill pill-primary" id="mb-cnt-jurnal">0 jurnal</span>
            </label>
            <label class="slim-row" style="cursor:pointer;">
              <input type="checkbox" id="mb-inc-penilaian" checked />
              <div class="slim-row-body">
                <div class="slim-row-title">Bagian C • Rekap Penilaian Kurikulum Merdeka</div>
                <div class="slim-row-sub">Nilai rapor berbobot Sumatif &amp; profil KKTP Formatif</div>
              </div>
              <span class="pill pill-primary" id="mb-cnt-penilaian">0F • 0S</span>
            </label>
            <label class="slim-row" style="cursor:pointer;">
              <input type="checkbox" id="mb-inc-jadwal" checked />
              <div class="slim-row-body">
                <div class="slim-row-title">Bagian D • Jadwal Mengajar Mingguan</div>
                <div class="slim-row-sub">Susunan sesi mengajar Senin s.d. Sabtu</div>
              </div>
              <span class="pill pill-primary" id="mb-cnt-jadwal">0 sesi</span>
            </label>
          </div>
        </div>

        <div class="row-between" style="flex-wrap:wrap;gap:8px;margin-top:4px;">
          <button type="button" class="btn btn-outline" id="mb-download-word">📄 Unduh Word (.doc)</button>
          <button type="button" class="btn btn-primary" id="mb-print-pdf">🖨 Cetak / Simpan PDF A4</button>
        </div>
      </div>
    `
  });

  function readOpts() {
    return {
      month: Number(document.getElementById("mb-month")?.value || curMonth),
      year: Number(document.getElementById("mb-year")?.value || curYear),
      classFilter: document.getElementById("mb-class")?.value || "ALL",
      includePresensi: Boolean(document.getElementById("mb-inc-presensi")?.checked),
      includeJurnal: Boolean(document.getElementById("mb-inc-jurnal")?.checked),
      includePenilaian: Boolean(document.getElementById("mb-inc-penilaian")?.checked),
      includeJadwal: Boolean(document.getElementById("mb-inc-jadwal")?.checked)
    };
  }

  function updateCounts() {
    const d = computeBundleDataset(state, readOpts());
    const set = (id, text) => {
      const el = document.getElementById(id);
      if (el) el.textContent = text;
    };
    set("mb-cnt-presensi", `${d.monthAtt.length} catatan`);
    set("mb-cnt-jurnal", `${d.monthJournals.length} jurnal`);
    set("mb-cnt-penilaian", `${d.scopedFormatives.length}F • ${d.scopedSummatives.length}S`);
    set("mb-cnt-jadwal", `${d.scopedSchedules.length} sesi`);
  }

  ["mb-month", "mb-year", "mb-class"].forEach((id) => {
    document.getElementById(id)?.addEventListener("change", updateCounts);
  });
  updateCounts();

  function exportBundle(mode) {
    const opts = readOpts();
    if (!opts.includePresensi && !opts.includeJurnal && !opts.includePenilaian && !opts.includeJadwal) {
      showToast("Pilih minimal satu bagian laporan untuk dicetak.", "error");
      return;
    }
    const { bodyHtml, dataset } = buildMonthlyBundleBodyHtml(state, opts);
    const extras = getLocalProfileExtras(state.user.id);
    const title = `LAPORAN BULANAN KINERJA & ADMINISTRASI GURU (${dataset.periodLabel.toUpperCase()})`;
    const meta = {
      nama_sekolah: state.user.school_name || "Sekolah",
      mapel: "Bundel Administrasi Guru (Presensi, Jurnal, Penilaian & Jadwal)",
      kelas: dataset.classFilterLabel,
      semester: extras.semester || "Semester 1 (Ganjil)",
      topik: `Periode ${dataset.periodLabel}`,
      nama_guru: state.user.full_name
    };

    if (mode === "word") {
      downloadWordDoc(`Bundel_Laporan_${dataset.monthLabel}_${opts.year}`, title, "", {
        bodyHtml,
        meta,
        user: state.user,
        extras
      });
      showToast(`Bundel Word (${dataset.periodLabel}) berhasil diunduh!`, "success");
    } else {
      printOfficialDocA4({
        title,
        bodyHtml,
        meta,
        user: state.user,
        extras
      });
      showToast(`Membuka pratinjau cetak PDF A4 (${dataset.periodLabel})...`, "success");
    }
    modal.close();
  }

  document.getElementById("mb-print-pdf")?.addEventListener("click", () => exportBundle("pdf"));
  document.getElementById("mb-download-word")?.addEventListener("click", () => exportBundle("word"));
}
