package com.example.util

import com.example.model.TeachingSchedule
import java.util.Calendar
import kotlin.math.abs

/**
 * Evaluates today's live teaching schedule state (before first class, in-progress,
 * auto-advancing between classes, all-done, or holiday/weekend) and provides varied
 * daily Indonesian teacher motivational quotes including dedicated Holiday, Saturday,
 * and Sunday collections.
 */
sealed class TodaySchedulePhase {
    data class HolidayOrWeekend(
        val badgeTitle: String,
        val occasionSubtitle: String,
        val quote: String,
        val isHoliday: Boolean
    ) : TodaySchedulePhase()

    data class BeforeFirstClass(
        val firstClass: TeachingSchedule,
        val totalToday: Int,
        val minutesUntilStart: Int,
        val morningQuote: String
    ) : TodaySchedulePhase()

    data class InProgress(
        val currentClass: TeachingSchedule,
        val nextClass: TeachingSchedule?,
        val completedCount: Int,
        val totalToday: Int,
        val minutesRemaining: Int
    ) : TodaySchedulePhase()

    data class BetweenClasses(
        val nextClass: TeachingSchedule,
        val completedCount: Int,
        val totalToday: Int,
        val minutesUntilNext: Int
    ) : TodaySchedulePhase()

    data class AllDone(
        val totalCompleted: Int,
        val closingQuote: String
    ) : TodaySchedulePhase()

    data class NoClassesToday(
        val dailyQuote: String,
        val isMorning: Boolean
    ) : TodaySchedulePhase()
}

object TeacherMotivationAndScheduleHelper {

    private val TIME_REGEX = Regex("(\\d{1,2})[:.](\\d{2})")

    private val morningQuotes = listOf(
        "Selamat pagi, Guru Hebat! Satu senyuman tulus Anda hari ini mampu menyalakan semangat belajar puluhan anak bangsa.",
        "Mengajar adalah menyentuh masa depan. Awali hari ini dengan hati tenang, niat mulia, dan energi positif.",
        "Ilmu yang disampaikan dengan kasih sayang akan menetap selamanya di hati siswa. Selamat menebar inspirasi hari ini!",
        "Setiap pagi di ruang kelas adalah kesempatan baru untuk menumbuhkan rasa ingin tahu dan percaya diri murid kita.",
        "Guru bukan sekadar pengajar materi, melainkan lentera yang membimbing langkah kecil menuju cita-cita besar.",
        "Mulailah pagi ini dengan keyakinan: kesabaran dan ketulusan Anda adalah bekal terindah bagi generasi masa depan.",
        "Anak-anak mungkin lupa detail pelajaran hari ini, tetapi mereka tak pernah lupa bagaimana guru membuat mereka merasa berharga.",
        "Hari baru, semangat baru! Semoga setiap kata yang Anda ajarkan hari ini menjadi amal jariyah yang tak terputus.",
        "Satu kalimat penyemangat dari guru bisa mengubah anak yang ragu menjadi anak yang berani bermimpi besar.",
        "Jadilah alasan siswa tersenyum saat melangkah masuk ke kelas hari ini. Selamat bertugas, Pahlawan Pendidikan!",
        "Pendidikan terbaik lahir dari guru yang terus belajar dan mencintai profesinya. Selamat berkarya hari ini!",
        "Langkah kecil yang konsisten setiap pagi di depan kelas sedang membentuk peradaban besar di masa depan.",
        "Tetap semangat mendidik dengan hati! Ketekunan Anda hari ini adalah cahaya bagi masa depan para siswa.",
        "Ketika guru mengajar dengan penuh sukacita, ruang kelas berubah menjadi tempat paling dirindukan siswa.",
        "Selamat pagi! Mari hadirkan pembelajaran yang bermakna, menyenangkan, dan memerdekakan potensi setiap anak.",
        "Kehebatan seorang guru terlihat saat ia mampu melihat potensi tersembunyi di balik setiap karakter muridnya.",
        "Semoga hari ini berjalan lancar, kelas kondusif, dan setiap usaha mendidik Anda berbuah keberkahan melimpah.",
        "Tidak ada profesi seindah guru: setiap hari menanam benih kebaikan dan menyaksikan tunas harapan bertumbuh."
    )

    private val closingQuotes = listOf(
        "Terima kasih atas dedikasi luar biasa hari ini! Semua sesi telah selesai — saatnya beristirahat dan mengisi ulang energi.",
        "Tugas mulia hari ini telah tuntas dengan baik. Apresiasi diri Anda atas setiap kesabaran dan ilmu yang dibagikan!",
        "Lelah yang terasa sore ini adalah bukti nyata pengabdian untuk mencerdaskan anak bangsa. Selamat beristirahat, Guru Hebat!",
        "Semua jadwal mengajar hari ini sudah rampung. Jangan lupa simpan jurnal singkat, lalu nikmati waktu berkualitas bersama keluarga.",
        "Hari yang produktif! Setiap penjelasan, bimbingan, dan perhatian Anda hari ini sangat berarti bagi masa depan siswa.",
        "Selesai sudah seluruh kelas hari ini. Semoga segala lelah menjadi berkah dan membawa kebahagiaan bagi Anda sekeluarga.",
        "Anda telah melakukan yang terbaik untuk siswa hari ini. Tarik napas lega, tersenyum, dan beri ruang untuk diri sendiri beristirahat.",
        "Satu hari lagi penuh inspirasi telah tuntas. Terima kasih telah menjadi teladan kesabaran dan ketulusan di sekolah!",
        "Pembelajaran hari ini telah berakhir dengan indah. Esok menanti cerita baru yang tak kalah bermakna bersama murid-murid.",
        "Tuntas semua sesi hari ini! Guru yang bahagia dan cukup istirahat akan melahirkan kelas yang penuh semangat esok hari.",
        "Apresiasi setinggi-tingginya untuk kerja keras Anda hari ini. Semoga ilmu yang ditanam tumbuh subur di hati para siswa.",
        "Semua kelas hari ini selesai! Rehat sejenak, syukuri setiap kemajuan kecil siswa, dan sambut hari esok dengan segar.",
        "Dedikasi Anda hari ini tidak pernah sia-sia. Selamat menikmati waktu santai setelah menuntaskan seluruh jadwal mengajar.",
        "Hebat! Seluruh agenda mengajar hari ini berhasil dituntaskan. Tetap jaga kesehatan ya, Bapak/Ibu Guru kebanggaan sekolah.",
        "Setiap akhir jam pelajaran adalah awal tumbuhnya pemahaman baru di benak siswa. Terima kasih telah mengajar dengan hati!",
        "Jadwal hari ini selesai dengan gemilang. Semoga ketulusan mendidik hari ini dibalas dengan kesehatan dan kelapangan rezeki.",
        "Saatnya menutup buku ajar hari ini dengan rasa syukur. Anda telah menjadi cahaya bagi banyak anak hari ini.",
        "Terima kasih sudah bertahan, bersabar, dan memberi yang terbaik hari ini. Selamat beristirahat, Guru Inspiratif!"
    )

    private val saturdayQuotes = listOf(
        "Selamat Hari Sabtu, Guru Hebat! Apresiasi diri Anda atas perjuangan sepekan penuh mendidik dengan hati. Saatnya bernapas lega dan menikmati akhir pekan!",
        "Sabtu ceria! Rehat sejenak dari rutinitas papan tulis, nikmati secangkir teh hangat, dan syukuri setiap ilmu yang telah Anda bagikan pekan ini.",
        "Selamat berakhir pekan! Guru yang memberi waktu istirahat untuk dirinya sendiri akan kembali ke kelas dengan energi dan inspirasi yang jauh lebih segar.",
        "Hari Sabtu tiba! Tutup pekan ini dengan rasa bangga — setiap kesabaran dan bimbingan Anda pekan ini telah menumbuhkan harapan di hati siswa.",
        "Selamat menikmati Hari Sabtu, Bapak/Ibu Guru! Luangkan waktu untuk hobi, keluarga, dan hal-hal kecil yang membuat hati kembali bahagia.",
        "Sabtu adalah hadiah kecil setelah sepekan penuh pengabdian. Tetap jaga kesehatan, istirahat cukup, dan nikmati akhir pekan yang menyenangkan!",
        "Satu pekan pembelajaran berhasil dilalui dengan baik! Selamat Hari Sabtu — semoga akhir pekan Anda dipenuhi ketenangan dan kebersamaan yang hangat.",
        "Selamat Sabtu pagi! Izinkan pikiran beristirahat sejenak, karena ide mengajar paling kreatif sering lahir saat hati sedang tenang dan bahagia."
    )

    private val sundayQuotes = listOf(
        "Selamat Hari Minggu, Pahlawan Pendidikan! Nikmati waktu berkualitas bersama keluarga tercinta dan isi ulang semangat untuk pekan baru yang penuh berkah.",
        "Minggu tenang, hati lapang! Lepaskan sejenak kepenatan administrasi dan nikmati hari istirahat ini sepenuhnya — Anda pantas mendapatkannya.",
        "Selamat berakhir pekan di Hari Minggu! Semoga kedamaian hari ini memulihkan tenaga, menjernihkan pikiran, dan menumbuhkan inspirasi baru untuk esok hari.",
        "Hari Minggu adalah waktu terbaik untuk merawat diri dan menyapa orang-orang tersayang. Guru yang bahagia akan menghadirkan kelas yang penuh cinta!",
        "Selamat Hari Minggu, Guru Inspiratif! Syukuri segala kebaikan pekan lalu dan sambut hari Senin esok dengan senyum tulus serta energi baru.",
        "Rehat yang cukup di Hari Minggu adalah bagian dari persiapan mengajar terbaik. Selamat menikmati hari yang hangat dan menenangkan bersama keluarga!",
        "Selamat Minggu ceria! Biarkan hari ini menjadi jeda yang menyegarkan jiwa sebelum kembali menjadi lentera bagi siswa-siswa hebat kita esok hari.",
        "Nikmati setiap detik ketenangan di Hari Minggu ini, Bapak/Ibu Guru. Semoga esok kita melangkah ke sekolah dengan tubuh bugar dan hati gembira!"
    )

    private val holidayQuotes = listOf(
        "Selamat Hari Libur, Bapak/Ibu Guru! Saatnya beristirahat penuh, berkumpul bersama keluarga tercinta, dan mengisi ulang energi positif Anda.",
        "Selamat menikmati Hari Libur! Terima kasih atas segala pengabdian tanpa lelah — nikmati waktu senggang ini dengan tenang dan penuh rasa syukur.",
        "Hari libur tiba! Rehat sejenak dari ruang kelas agar jiwa kembali segar, tubuh bugar, dan semangat mendidik menyala lebih terang saat kembali bertugas.",
        "Selamat berlibur, Guru Hebat! Semoga momen libur ini membawa kebahagiaan, kesehatan, dan kehangatan bersama orang-orang tercinta di rumah.",
        "Jeda di hari libur bukanlah berhenti berkarya, melainkan cara bijak merawat semangat agar terus mampu menginspirasi generasi masa depan.",
        "Selamat menikmati hari libur sekolah! Semoga setiap tawa dan istirahat hari ini mengganti segala lelah pengabdian Anda dengan keberkahan melimpah.",
        "Hari libur adalah kesempatan indah untuk menyegarkan hati dan pikiran. Selamat bersantai, Bapak/Ibu Guru kebanggaan bangsa!",
        "Selamat Hari Libur! Tetap jaga kesehatan dan nikmati waktu berkualitas tanpa terburu-buru — kelas dan murid-murid hebat akan menanti energi terbaik Anda."
    )

    fun parseTimeToMinutes(raw: String): Int? {
        val m = TIME_REGEX.find(raw.trim()) ?: return null
        val h = m.groupValues[1].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
        val min = m.groupValues[2].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
        return h * 60 + min
    }

    fun currentMinutesOfDay(cal: Calendar = Calendar.getInstance()): Int =
        cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

    fun dailyMorningQuote(cal: Calendar = Calendar.getInstance()): String {
        val seed = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR)
        return morningQuotes[abs(seed) % morningQuotes.size]
    }

    fun dailyClosingQuote(cal: Calendar = Calendar.getInstance()): String {
        val seed = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR) + 7
        return closingQuotes[abs(seed) % closingQuotes.size]
    }

    fun dailySaturdayQuote(cal: Calendar = Calendar.getInstance()): String {
        val seed = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR) + 3
        return saturdayQuotes[abs(seed) % saturdayQuotes.size]
    }

    fun dailySundayQuote(cal: Calendar = Calendar.getInstance()): String {
        val seed = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR) + 5
        return sundayQuotes[abs(seed) % sundayQuotes.size]
    }

    fun dailyHolidayQuote(cal: Calendar = Calendar.getInstance()): String {
        val seed = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR) + 11
        return holidayQuotes[abs(seed) % holidayQuotes.size]
    }

    /**
     * Picks the most fitting morning/day quote automatically based on whether today is a
     * school holiday, Sunday, Saturday, or a regular school weekday.
     */
    fun dailyQuoteForCalendar(
        cal: Calendar = Calendar.getInstance(),
        isHoliday: Boolean = false
    ): String {
        if (isHoliday) return dailyHolidayQuote(cal)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> dailySundayQuote(cal)
            Calendar.SATURDAY -> dailySaturdayQuote(cal)
            else -> dailyMorningQuote(cal)
        }
    }

    fun evaluateTodayPhase(
        todaySchedules: List<TeachingSchedule>,
        cal: Calendar = Calendar.getInstance(),
        holidayTitle: String? = null
    ): TodaySchedulePhase {
        val dow = cal.get(Calendar.DAY_OF_WEEK)

        // 1. Registered School / National Holiday
        if (!holidayTitle.isNullOrBlank()) {
            return TodaySchedulePhase.HolidayOrWeekend(
                badgeTitle = "Hari Libur • $holidayTitle",
                occasionSubtitle = "Libur Kalender Pendidikan — pengingat jadwal dijeda otomatis",
                quote = dailyHolidayQuote(cal),
                isHoliday = true
            )
        }

        // 2. Sunday (Hari Minggu)
        if (dow == Calendar.SUNDAY) {
            return TodaySchedulePhase.HolidayOrWeekend(
                badgeTitle = "Selamat Hari Minggu • Akhir Pekan",
                occasionSubtitle = "Hari istirahat guru — nikmati waktu berkualitas bersama keluarga",
                quote = dailySundayQuote(cal),
                isHoliday = false
            )
        }

        val nowMin = currentMinutesOfDay(cal)
        val sorted = todaySchedules
            .mapNotNull { item ->
                val startMin = parseTimeToMinutes(item.startTime) ?: return@mapNotNull null
                val endMin = parseTimeToMinutes(item.endTime)
                    ?.takeIf { it > startMin }
                    ?: (startMin + 45)
                Triple(item, startMin, endMin)
            }
            .sortedBy { it.second }

        // 3. Saturday (Hari Sabtu) with no classes scheduled (5-day school week)
        if (dow == Calendar.SATURDAY && sorted.isEmpty()) {
            return TodaySchedulePhase.HolidayOrWeekend(
                badgeTitle = "Selamat Hari Sabtu • Akhir Pekan",
                occasionSubtitle = "Tidak ada jadwal kelas hari ini — saatnya rehat sejenak",
                quote = dailySaturdayQuote(cal),
                isHoliday = false
            )
        }

        if (sorted.isEmpty()) {
            val isMorning = nowMin < 12 * 60
            return TodaySchedulePhase.NoClassesToday(
                dailyQuote = if (isMorning) dailyMorningQuote(cal) else dailyClosingQuote(cal),
                isMorning = isMorning
            )
        }

        val first = sorted.first()
        if (nowMin < first.second) {
            val preQuote = if (dow == Calendar.SATURDAY) dailySaturdayQuote(cal) else dailyMorningQuote(cal)
            return TodaySchedulePhase.BeforeFirstClass(
                firstClass = first.first,
                totalToday = sorted.size,
                minutesUntilStart = (first.second - nowMin).coerceAtLeast(1),
                morningQuote = preQuote
            )
        }

        // Check if currently inside any scheduled class
        val activeIndex = sorted.indexOfFirst { nowMin in it.second until it.third }
        if (activeIndex >= 0) {
            val active = sorted[activeIndex]
            val next = sorted.getOrNull(activeIndex + 1)?.first
            val completedCount = sorted.count { nowMin >= it.third }
            return TodaySchedulePhase.InProgress(
                currentClass = active.first,
                nextClass = next,
                completedCount = completedCount,
                totalToday = sorted.size,
                minutesRemaining = (active.third - nowMin).coerceAtLeast(1)
            )
        }

        // Check if there is an upcoming class later today (auto-switch after previous finished)
        val nextUpcoming = sorted.firstOrNull { nowMin < it.second }
        if (nextUpcoming != null) {
            val completedCount = sorted.count { nowMin >= it.third }
            return TodaySchedulePhase.BetweenClasses(
                nextClass = nextUpcoming.first,
                completedCount = completedCount,
                totalToday = sorted.size,
                minutesUntilNext = (nextUpcoming.second - nowMin).coerceAtLeast(1)
            )
        }

        // All scheduled classes for today have finished!
        val doneQuote = if (dow == Calendar.SATURDAY) dailySaturdayQuote(cal) else dailyClosingQuote(cal)
        return TodaySchedulePhase.AllDone(
            totalCompleted = sorted.size,
            closingQuote = doneQuote
        )
    }

    /**
     * Picks the most relevant schedule for today's auto-filled journal (currently running,
     * most recently finished, or first upcoming today).
     */
    fun pickMostRelevantScheduleForJournal(
        todaySchedules: List<TeachingSchedule>,
        classroomIdFilter: String? = null,
        cal: Calendar = Calendar.getInstance()
    ): TeachingSchedule? {
        val pool = if (!classroomIdFilter.isNullOrBlank()) {
            todaySchedules.filter { it.classroomId == classroomIdFilter }.ifEmpty { todaySchedules }
        } else {
            todaySchedules
        }
        val nowMin = currentMinutesOfDay(cal)
        val parsed = pool.mapNotNull { item ->
            val s = parseTimeToMinutes(item.startTime) ?: return@mapNotNull null
            val e = parseTimeToMinutes(item.endTime)?.takeIf { it > s } ?: (s + 45)
            Triple(item, s, e)
        }.sortedBy { it.second }

        if (parsed.isEmpty()) return pool.firstOrNull()

        // 1. Currently running
        parsed.firstOrNull { nowMin in it.second until it.third }?.let { return it.first }
        // 2. Most recently finished (most likely what the teacher is journaling right after class!)
        parsed.lastOrNull { nowMin >= it.third }?.let { return it.first }
        // 3. First upcoming today
        return parsed.first().first
    }
}
