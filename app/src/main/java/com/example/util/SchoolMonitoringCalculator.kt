package com.example.util

import com.example.model.DayOfWeekId
import com.example.model.PrincipalTeacherSummary
import java.util.Calendar

data class SchoolScheduleRow(
    val teacherName: String,
    val teacherUserId: String,
    val subject: String,
    val classroomName: String,
    val startTime: String,
    val endTime: String,
    val room: String,
    val dayOrder: Int
)

data class SchoolClassroomStatus(
    val name: String,
    val gradeLevel: String,
    val studentsCount: Int,
    val reportedBy: List<String>,
    val scheduleCountOnDay: Int,
    val isEmptyOnDay: Boolean
)

data class SchoolOperationalSnapshot(
    val totalTeachers: Int,
    val totalAccounts: Int,
    val totalStudents: Int,
    val totalClassrooms: Int,
    val totalDocuments: Int,
    val totalJournals: Int,
    val todayJournalsCount: Int,
    val todayAttendanceCount: Int,
    val todayAttendanceTotals: com.example.model.SchoolAttendanceCounts = com.example.model.SchoolAttendanceCounts(),
    val publishedPortfolios: Int,
    val selectedDayOrder: Int,
    val schedulesOnDay: List<SchoolScheduleRow>,
    val classroomsStatus: List<SchoolClassroomStatus>,
    val emptyClassroomsOnDay: List<SchoolClassroomStatus>,
    val teachersWithoutJournalToday: List<PrincipalTeacherSummary>
)

/**
 * Computes deduplicated, non-PII operational school KPIs for the Principal dashboard
 * across all accounts sharing the exact same 8-digit NPSN.
 */
object SchoolMonitoringCalculator {

    fun defaultTodayDayOrder(): Int {
        val cal = Calendar.getInstance()
        return DayOfWeekId.fromCalendarDayOfWeek(cal.get(Calendar.DAY_OF_WEEK)).order
    }

    fun isTeacherRole(summary: PrincipalTeacherSummary): Boolean {
        return !summary.roleCode.equals("KEPALA_SEKOLAH", ignoreCase = true) &&
            !summary.teacherRoleType.equals("KEPALA_SEKOLAH", ignoreCase = true)
    }

    fun compute(
        members: List<PrincipalTeacherSummary>,
        selectedDayOrder: Int = defaultTodayDayOrder(),
        todayIso: String
    ): SchoolOperationalSnapshot {
        val teacherMembers = members.filter(::isTeacherRole)
        val safeDay = selectedDayOrder.coerceIn(1, 6)

        // Deduplicate classrooms by normalized name so co-teachers don't double-count students
        data class MutableClassAgg(
            var displayName: String,
            var gradeLevel: String,
            var maxStudents: Int,
            val teachers: LinkedHashSet<String> = LinkedHashSet()
        )
        val classMap = LinkedHashMap<String, MutableClassAgg>()
        var ungroupedStudents = 0

        for (t in teacherMembers) {
            if (t.classrooms.isEmpty()) {
                ungroupedStudents += t.studentsCount.coerceAtLeast(0)
            } else {
                for (c in t.classrooms) {
                    val key = c.name.trim().lowercase()
                    if (key.isBlank()) continue
                    val agg = classMap.getOrPut(key) {
                        MutableClassAgg(
                            displayName = c.name.trim(),
                            gradeLevel = c.gradeLevel.trim(),
                            maxStudents = c.studentsCount.coerceAtLeast(0)
                        )
                    }
                    if (c.studentsCount > agg.maxStudents) agg.maxStudents = c.studentsCount
                    if (agg.gradeLevel.isBlank() && c.gradeLevel.isNotBlank()) agg.gradeLevel = c.gradeLevel.trim()
                    agg.teachers += t.fullName
                }
            }
        }

        // Gather schedules on selected day across all teachers
        val schedulesOnDay = mutableListOf<SchoolScheduleRow>()
        val scheduledCountByClassKey = mutableMapOf<String, Int>()
        for (t in teacherMembers) {
            for (s in t.schedules) {
                if (s.dayOrder != safeDay) continue
                schedulesOnDay += SchoolScheduleRow(
                    teacherName = t.fullName,
                    teacherUserId = t.userId,
                    subject = s.subject.ifBlank { t.subjectsSummary.ifBlank { "Pembelajaran" } },
                    classroomName = s.classroomName.ifBlank { "Umum" },
                    startTime = s.startTime,
                    endTime = s.endTime,
                    room = s.room,
                    dayOrder = s.dayOrder
                )
                val classKey = s.classroomName.trim().lowercase()
                if (classKey.isNotBlank()) {
                    scheduledCountByClassKey[classKey] = (scheduledCountByClassKey[classKey] ?: 0) + 1
                    // Ensure class appears even if schedule references a class not yet in classrooms[]
                    if (classKey !in classMap) {
                        classMap[classKey] = MutableClassAgg(
                            displayName = s.classroomName.trim(),
                            gradeLevel = "",
                            maxStudents = 0,
                            teachers = linkedSetOf(t.fullName)
                        )
                    }
                }
            }
        }

        val sortedSchedules = schedulesOnDay.sortedWith(
            compareBy(
                { it.startTime.ifBlank { "99:99" } },
                { it.classroomName.lowercase() },
                { it.teacherName.lowercase() }
            )
        )

        val classroomsStatus = classMap.entries
            .map { (key, agg) ->
                val count = scheduledCountByClassKey[key] ?: 0
                SchoolClassroomStatus(
                    name = agg.displayName,
                    gradeLevel = agg.gradeLevel,
                    studentsCount = agg.maxStudents,
                    reportedBy = agg.teachers.toList(),
                    scheduleCountOnDay = count,
                    isEmptyOnDay = count == 0
                )
            }
            .sortedBy { it.name.lowercase() }

        val emptyClasses = classroomsStatus.filter { it.isEmptyOnDay }
        val totalStudents = classroomsStatus.sumOf { it.studentsCount } + ungroupedStudents
        val totalClassrooms = maxOf(
            classroomsStatus.size,
            teacherMembers.sumOf { if (it.classrooms.isEmpty()) it.classroomsCount else 0 }
        )
        val totalTodayJournals = teacherMembers.sumOf {
            if (it.lastUpdatedDateIso == todayIso) it.todayJournalsCount else 0
        }
        val totalTodayAttendance = teacherMembers.sumOf {
            if (it.lastUpdatedDateIso == todayIso) it.todayAttendanceCount else 0
        }
        val teachersWithScheduleToday = teacherMembers.filter { t ->
            t.schedules.any { it.dayOrder == safeDay }
        }
        val withoutJournalToday = teachersWithScheduleToday.filter { t ->
            t.lastUpdatedDateIso != todayIso || t.todayJournalsCount == 0
        }

        val todayAttendanceTotals = com.example.model.SchoolAttendanceCounts(
            hadir = teacherMembers.sumOf { if (it.lastUpdatedDateIso == todayIso) it.todayAttendanceCounts.hadir else 0 },
            sakit = teacherMembers.sumOf { if (it.lastUpdatedDateIso == todayIso) it.todayAttendanceCounts.sakit else 0 },
            izin = teacherMembers.sumOf { if (it.lastUpdatedDateIso == todayIso) it.todayAttendanceCounts.izin else 0 },
            alpa = teacherMembers.sumOf { if (it.lastUpdatedDateIso == todayIso) it.todayAttendanceCounts.alpa else 0 }
        )

        return SchoolOperationalSnapshot(
            totalTeachers = teacherMembers.size,
            totalAccounts = members.size,
            totalStudents = totalStudents,
            totalClassrooms = totalClassrooms,
            totalDocuments = teacherMembers.sumOf { it.documentsCount },
            totalJournals = teacherMembers.sumOf { it.journalsCount },
            todayJournalsCount = totalTodayJournals,
            todayAttendanceCount = totalTodayAttendance,
            todayAttendanceTotals = todayAttendanceTotals,
            publishedPortfolios = teacherMembers.count { it.portfolioPublished },
            selectedDayOrder = safeDay,
            schedulesOnDay = sortedSchedules,
            classroomsStatus = classroomsStatus,
            emptyClassroomsOnDay = emptyClasses,
            teachersWithoutJournalToday = withoutJournalToday
        )
    }

    fun parseMinutes(hhmm: String): Int? {
        val clean = hhmm.trim().replace('.', ':')
        val parts = clean.split(':')
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].take(2).toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun overlaps(startA: String, endA: String, startB: String, endB: String): Boolean {
        val sA = parseMinutes(startA) ?: return false
        val eA = parseMinutes(endA) ?: (sA + 45)
        val sB = parseMinutes(startB) ?: return false
        val eB = parseMinutes(endB) ?: (sB + 45)
        return sA < eB && sB < eA
    }

    /**
     * Real-time check: returns schedules running RIGHT NOW where the teacher has neither
     * logged today's journal nor today's attendance yet (or is reported on leave today).
     */
    fun findOngoingClassesNeedingCheck(
        snapshot: SchoolOperationalSnapshot,
        teachers: List<PrincipalTeacherSummary>,
        leavesToday: List<com.example.model.SchoolTeacherLeave>,
        todayIso: String,
        nowMinutes: Int = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
    ): List<SchoolScheduleRow> {
        val todayOrder = defaultTodayDayOrder()
        if (snapshot.selectedDayOrder != todayOrder) return emptyList()
        val teacherById = teachers.associateBy { it.userId }
        val leaveIds = leavesToday.filter { it.dateIso == todayIso }.mapTo(HashSet()) { it.userId }
        return snapshot.schedulesOnDay.filter { row ->
            val start = parseMinutes(row.startTime) ?: return@filter false
            val end = parseMinutes(row.endTime) ?: (start + 45)
            val isNow = nowMinutes in start..end
            if (!isNow) return@filter false
            val t = teacherById[row.teacherUserId]
            val logged = t != null && t.lastUpdatedDateIso == todayIso && (t.todayJournalsCount > 0 || t.todayAttendanceCount > 0)
            !logged || row.teacherUserId in leaveIds
        }
    }

    /**
     * Suggests teachers in the same school who have NO schedule conflict at the target time slot
     * and are NOT reported on leave on `dateIso`.
     */
    fun findAvailableSubstitutes(
        teachers: List<PrincipalTeacherSummary>,
        excludeUserId: String,
        dayOrder: Int,
        startTime: String,
        endTime: String,
        leavesOnDate: List<com.example.model.SchoolTeacherLeave>
    ): List<PrincipalTeacherSummary> {
        val onLeaveIds = leavesOnDate.mapTo(HashSet()) { it.userId }
        return teachers.filter { t ->
            isTeacherRole(t) &&
                t.userId != excludeUserId &&
                t.userId !in onLeaveIds &&
                t.schedules.none { s -> s.dayOrder == dayOrder && overlaps(s.startTime, s.endTime, startTime, endTime) }
        }.sortedBy { it.fullName.lowercase() }
    }
}
