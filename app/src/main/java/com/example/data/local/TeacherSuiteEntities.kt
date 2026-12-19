package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.AcademicCalendarEvent
import com.example.model.AccountStatus
import com.example.model.AnnouncementCategory
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.CalendarEventCategory
import com.example.model.Classroom
import com.example.model.DayOfWeekId
import com.example.model.FormativeAssessment
import com.example.model.FormativeEntry
import com.example.model.FormativeMode
import com.example.model.JenjangPendidikan
import com.example.model.KktpLevel
import com.example.model.SchoolAnnouncement
import com.example.model.Student
import com.example.model.StudentDevelopmentNote
import com.example.model.StudentNoteCategory
import com.example.model.SummativeAssessment
import com.example.model.SummativeCategory
import com.example.model.SummativeEntry
import com.example.model.TeachingJournal
import com.example.model.TeachingSchedule
import com.example.model.UserAccount
import com.example.model.UserRole

@Entity(
    tableName = "user_accounts",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserAccountEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val nip: String,
    val schoolName: String,
    val jenjangCode: String,
    val roleCode: String,
    val statusCode: String,
    val createdAt: Long
) {
    fun toDomain(): UserAccount = UserAccount(
        id = id,
        fullName = fullName,
        email = email,
        nip = nip,
        schoolName = schoolName,
        jenjang = JenjangPendidikan.fromCode(jenjangCode),
        role = UserRole.fromCode(roleCode),
        status = AccountStatus.fromCode(statusCode),
        createdAt = createdAt
    )
}

@Entity(tableName = "classrooms")
data class ClassroomEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val name: String,
    val jenjangCode: String,
    val gradeLevel: String,
    val subjectFocus: String,
    val academicYear: String,
    val homeroomTeacher: String,
    val createdAt: Long,
    val waGroupLink: String = ""
) {
    fun toDomain(): Classroom = Classroom(
        id = id,
        ownerUserId = ownerUserId,
        name = name,
        jenjang = JenjangPendidikan.fromCode(jenjangCode),
        gradeLevel = gradeLevel,
        subjectFocus = subjectFocus,
        academicYear = academicYear,
        homeroomTeacher = homeroomTeacher,
        createdAt = createdAt,
        waGroupLink = waGroupLink
    )

    companion object {
        fun fromDomain(c: Classroom): ClassroomEntity = ClassroomEntity(
            id = c.id,
            ownerUserId = c.ownerUserId,
            name = c.name,
            jenjangCode = c.jenjang.code,
            gradeLevel = c.gradeLevel,
            subjectFocus = c.subjectFocus,
            academicYear = c.academicYear,
            homeroomTeacher = c.homeroomTeacher,
            createdAt = c.createdAt,
            waGroupLink = c.waGroupLink
        )
    }
}

@Entity(
    tableName = "students",
    indices = [Index(value = ["classroomId"])]
)
data class StudentEntity(
    @PrimaryKey val id: String,
    val classroomId: String,
    val nisn: String,
    val fullName: String,
    val gender: String,
    val parentPhone: String,
    val notes: String,
    val createdAt: Long
) {
    fun toDomain(): Student = Student(
        id = id,
        classroomId = classroomId,
        nisn = nisn,
        fullName = fullName,
        gender = gender,
        parentPhone = parentPhone,
        notes = notes,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(s: Student): StudentEntity = StudentEntity(
            id = s.id,
            classroomId = s.classroomId,
            nisn = s.nisn,
            fullName = s.fullName,
            gender = s.gender,
            parentPhone = s.parentPhone,
            notes = s.notes,
            createdAt = s.createdAt
        )
    }
}

@Entity(
    tableName = "teaching_schedules",
    indices = [Index(value = ["dayOrder"])]
)
data class TeachingScheduleEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val classroomId: String,
    val classroomName: String,
    val dayOrder: Int,
    val startTime: String,
    val endTime: String,
    val subject: String,
    val room: String,
    val notes: String
) {
    fun toDomain(): TeachingSchedule = TeachingSchedule(
        id = id,
        ownerUserId = ownerUserId,
        classroomId = classroomId,
        classroomName = classroomName,
        dayOfWeek = DayOfWeekId.fromOrder(dayOrder),
        startTime = startTime,
        endTime = endTime,
        subject = subject,
        room = room,
        notes = notes
    )

    companion object {
        fun fromDomain(s: TeachingSchedule): TeachingScheduleEntity = TeachingScheduleEntity(
            id = s.id,
            ownerUserId = s.ownerUserId,
            classroomId = s.classroomId,
            classroomName = s.classroomName,
            dayOrder = s.dayOfWeek.order,
            startTime = s.startTime,
            endTime = s.endTime,
            subject = s.subject,
            room = s.room,
            notes = s.notes
        )
    }
}

@Entity(
    tableName = "attendance_records",
    indices = [Index(value = ["classroomId", "dateIso"]), Index(value = ["studentId"])]
)
data class AttendanceRecordEntity(
    @PrimaryKey val id: String,
    val classroomId: String,
    val studentId: String,
    val dateIso: String,
    val statusCode: String,
    val note: String,
    val updatedAt: Long
) {
    fun toDomain(): AttendanceRecord = AttendanceRecord(
        id = id,
        classroomId = classroomId,
        studentId = studentId,
        dateIso = dateIso,
        status = AttendanceStatus.fromCode(statusCode),
        note = note,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(r: AttendanceRecord): AttendanceRecordEntity = AttendanceRecordEntity(
            id = r.id,
            classroomId = r.classroomId,
            studentId = r.studentId,
            dateIso = r.dateIso,
            statusCode = r.status.code,
            note = r.note,
            updatedAt = r.updatedAt
        )
    }
}

@Entity(
    tableName = "teaching_journals",
    indices = [Index(value = ["classroomId"]), Index(value = ["dateIso"])]
)
data class TeachingJournalEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val classroomId: String,
    val classroomName: String,
    val dateIso: String,
    val lessonPeriod: String,
    val subject: String,
    val topic: String,
    val learningActivities: String,
    val reflection: String,
    val followUp: String,
    val presentCount: Int,
    val absentCount: Int,
    val createdAt: Long,
    val photoPath: String = ""
) {
    fun toDomain(): TeachingJournal = TeachingJournal(
        id = id,
        ownerUserId = ownerUserId,
        classroomId = classroomId,
        classroomName = classroomName,
        dateIso = dateIso,
        lessonPeriod = lessonPeriod,
        subject = subject,
        topic = topic,
        learningActivities = learningActivities,
        reflection = reflection,
        followUp = followUp,
        presentCount = presentCount,
        absentCount = absentCount,
        createdAt = createdAt,
        photoPath = photoPath
    )

    companion object {
        fun fromDomain(j: TeachingJournal): TeachingJournalEntity = TeachingJournalEntity(
            id = j.id,
            ownerUserId = j.ownerUserId,
            classroomId = j.classroomId,
            classroomName = j.classroomName,
            dateIso = j.dateIso,
            lessonPeriod = j.lessonPeriod,
            subject = j.subject,
            topic = j.topic,
            learningActivities = j.learningActivities,
            reflection = j.reflection,
            followUp = j.followUp,
            presentCount = j.presentCount,
            absentCount = j.absentCount,
            createdAt = j.createdAt,
            photoPath = j.photoPath
        )
    }
}

@Entity(
    tableName = "formative_assessments",
    indices = [Index(value = ["classroomId"])]
)
data class FormativeAssessmentEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val classroomId: String,
    val classroomName: String,
    val subject: String,
    val title: String,
    val learningObjective: String,
    val modeCode: String,
    val dateIso: String,
    val createdAt: Long
) {
    fun toDomain(): FormativeAssessment = FormativeAssessment(
        id = id,
        ownerUserId = ownerUserId,
        classroomId = classroomId,
        classroomName = classroomName,
        subject = subject,
        title = title,
        learningObjective = learningObjective,
        mode = FormativeMode.fromCode(modeCode),
        dateIso = dateIso,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(a: FormativeAssessment): FormativeAssessmentEntity = FormativeAssessmentEntity(
            id = a.id,
            ownerUserId = a.ownerUserId,
            classroomId = a.classroomId,
            classroomName = a.classroomName,
            subject = a.subject,
            title = a.title,
            learningObjective = a.learningObjective,
            modeCode = a.mode.code,
            dateIso = a.dateIso,
            createdAt = a.createdAt
        )
    }
}

@Entity(
    tableName = "formative_entries",
    indices = [Index(value = ["assessmentId"]), Index(value = ["studentId"])]
)
data class FormativeEntryEntity(
    @PrimaryKey val id: String,
    val assessmentId: String,
    val studentId: String,
    val levelCode: String,
    val optionalScore: Int?,
    val feedbackNote: String,
    val updatedAt: Long
) {
    fun toDomain(): FormativeEntry = FormativeEntry(
        id = id,
        assessmentId = assessmentId,
        studentId = studentId,
        level = KktpLevel.fromCode(levelCode),
        optionalScore = optionalScore,
        feedbackNote = feedbackNote,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(e: FormativeEntry): FormativeEntryEntity = FormativeEntryEntity(
            id = e.id,
            assessmentId = e.assessmentId,
            studentId = e.studentId,
            levelCode = e.level.code,
            optionalScore = e.optionalScore,
            feedbackNote = e.feedbackNote,
            updatedAt = e.updatedAt
        )
    }
}

@Entity(
    tableName = "summative_assessments",
    indices = [Index(value = ["classroomId"])]
)
data class SummativeAssessmentEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val classroomId: String,
    val classroomName: String,
    val subject: String,
    val title: String,
    val categoryCode: String,
    val kktpThreshold: Int,
    val weightPercent: Int,
    val dateIso: String,
    val createdAt: Long
) {
    fun toDomain(): SummativeAssessment = SummativeAssessment(
        id = id,
        ownerUserId = ownerUserId,
        classroomId = classroomId,
        classroomName = classroomName,
        subject = subject,
        title = title,
        category = SummativeCategory.fromCode(categoryCode),
        kktpThreshold = kktpThreshold,
        weightPercent = weightPercent,
        dateIso = dateIso,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(a: SummativeAssessment): SummativeAssessmentEntity = SummativeAssessmentEntity(
            id = a.id,
            ownerUserId = a.ownerUserId,
            classroomId = a.classroomId,
            classroomName = a.classroomName,
            subject = a.subject,
            title = a.title,
            categoryCode = a.category.code,
            kktpThreshold = a.kktpThreshold,
            weightPercent = a.weightPercent,
            dateIso = a.dateIso,
            createdAt = a.createdAt
        )
    }
}

@Entity(
    tableName = "summative_entries",
    indices = [Index(value = ["assessmentId"]), Index(value = ["studentId"])]
)
data class SummativeEntryEntity(
    @PrimaryKey val id: String,
    val assessmentId: String,
    val studentId: String,
    val score: Int,
    val descriptionNote: String,
    val updatedAt: Long
) {
    fun toDomain(): SummativeEntry = SummativeEntry(
        id = id,
        assessmentId = assessmentId,
        studentId = studentId,
        score = score,
        descriptionNote = descriptionNote,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(e: SummativeEntry): SummativeEntryEntity = SummativeEntryEntity(
            id = e.id,
            assessmentId = e.assessmentId,
            studentId = e.studentId,
            score = e.score,
            descriptionNote = e.descriptionNote,
            updatedAt = e.updatedAt
        )
    }
}

@Entity(
    tableName = "school_announcements",
    indices = [Index(value = ["schoolName"]), Index(value = ["createdAt"])]
)
data class SchoolAnnouncementEntity(
    @PrimaryKey val id: String,
    val schoolName: String,
    val authorUserId: String,
    val authorName: String,
    val title: String,
    val message: String,
    val categoryCode: String,
    val pinned: Boolean,
    val createdAt: Long
) {
    fun toDomain(): SchoolAnnouncement = SchoolAnnouncement(
        id = id,
        schoolName = schoolName,
        authorUserId = authorUserId,
        authorName = authorName,
        title = title,
        message = message,
        category = AnnouncementCategory.fromCode(categoryCode),
        pinned = pinned,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(a: SchoolAnnouncement): SchoolAnnouncementEntity = SchoolAnnouncementEntity(
            id = a.id,
            schoolName = a.schoolName,
            authorUserId = a.authorUserId,
            authorName = a.authorName,
            title = a.title,
            message = a.message,
            categoryCode = a.category.code,
            pinned = a.pinned,
            createdAt = a.createdAt
        )
    }
}

@Entity(
    tableName = "student_notes",
    indices = [Index(value = ["studentId"]), Index(value = ["classroomId"]), Index(value = ["dateIso"])]
)
data class StudentNoteEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val studentId: String,
    val classroomId: String,
    val dateIso: String,
    val categoryCode: String,
    val title: String,
    val content: String,
    val followUp: String,
    val createdAt: Long
) {
    fun toDomain(): StudentDevelopmentNote = StudentDevelopmentNote(
        id = id,
        ownerUserId = ownerUserId,
        studentId = studentId,
        classroomId = classroomId,
        dateIso = dateIso,
        category = StudentNoteCategory.fromCode(categoryCode),
        title = title,
        content = content,
        followUp = followUp,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(n: StudentDevelopmentNote): StudentNoteEntity = StudentNoteEntity(
            id = n.id,
            ownerUserId = n.ownerUserId,
            studentId = n.studentId,
            classroomId = n.classroomId,
            dateIso = n.dateIso,
            categoryCode = n.category.code,
            title = n.title,
            content = n.content,
            followUp = n.followUp,
            createdAt = n.createdAt
        )
    }
}

@Entity(
    tableName = "academic_calendar_events",
    indices = [Index(value = ["ownerUserId"]), Index(value = ["dateIso"])]
)
data class AcademicCalendarEventEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val dateIso: String,
    val endDateIso: String,
    val title: String,
    val categoryCode: String,
    val isHoliday: Boolean,
    val notes: String,
    val createdAt: Long
) {
    fun toDomain(): AcademicCalendarEvent = AcademicCalendarEvent(
        id = id,
        ownerUserId = ownerUserId,
        dateIso = dateIso,
        endDateIso = endDateIso,
        title = title,
        category = CalendarEventCategory.fromCode(categoryCode),
        isHoliday = isHoliday,
        notes = notes,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(e: AcademicCalendarEvent): AcademicCalendarEventEntity = AcademicCalendarEventEntity(
            id = e.id,
            ownerUserId = e.ownerUserId,
            dateIso = e.dateIso,
            endDateIso = e.endDateIso,
            title = e.title,
            categoryCode = e.category.code,
            isHoliday = e.isHoliday,
            notes = e.notes,
            createdAt = e.createdAt
        )
    }
}

