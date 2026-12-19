package com.example.data.remote

import com.example.data.local.AcademicCalendarEventEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.ClassroomEntity
import com.example.data.local.FormativeAssessmentEntity
import com.example.data.local.FormativeEntryEntity
import com.example.data.local.SchoolAnnouncementEntity
import com.example.data.local.StudentEntity
import com.example.data.local.StudentNoteEntity
import com.example.data.local.SummativeAssessmentEntity
import com.example.data.local.SummativeEntryEntity
import com.example.data.local.TeachingJournalEntity
import com.example.data.local.TeachingScheduleEntity
import com.example.data.local.UserAccountEntity
import com.example.model.UserActivityItem
import com.example.model.UserActivityType
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class SupabaseUserDto(
    @Json(name = "id") val id: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "email") val email: String,
    @Json(name = "password_hash") val passwordHash: String,
    @Json(name = "nip") val nip: String = "-",
    @Json(name = "school_name") val schoolName: String = "",
    @Json(name = "jenjang_code") val jenjangCode: String = "SD",
    @Json(name = "role_code") val roleCode: String = "GURU",
    @Json(name = "status_code") val statusCode: String = "PENDING",
    @Json(name = "created_at_ms") val createdAtMs: Long = 0L
) {
    fun toEntity(): UserAccountEntity = UserAccountEntity(
        id = id,
        fullName = fullName,
        email = email.trim().lowercase(),
        passwordHash = passwordHash,
        nip = nip,
        schoolName = schoolName,
        jenjangCode = jenjangCode,
        roleCode = roleCode,
        statusCode = statusCode,
        createdAt = createdAtMs
    )

    companion object {
        fun fromEntity(e: UserAccountEntity): SupabaseUserDto = SupabaseUserDto(
            id = e.id,
            fullName = e.fullName,
            email = e.email.trim().lowercase(),
            passwordHash = e.passwordHash,
            nip = e.nip,
            schoolName = e.schoolName,
            jenjangCode = e.jenjangCode,
            roleCode = e.roleCode,
            statusCode = e.statusCode,
            createdAtMs = e.createdAt
        )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseClassroomDto(
    @Json(name = "id") val id: String,
    @Json(name = "owner_user_id") val ownerUserId: String,
    @Json(name = "name") val name: String,
    @Json(name = "jenjang_code") val jenjangCode: String,
    @Json(name = "grade_level") val gradeLevel: String,
    @Json(name = "subject_focus") val subjectFocus: String,
    @Json(name = "academic_year") val academicYear: String,
    @Json(name = "homeroom_teacher") val homeroomTeacher: String,
    @Json(name = "wa_group_link") val waGroupLink: String? = "",
    @Json(name = "created_at_ms") val createdAtMs: Long
) {
    fun toEntity(): ClassroomEntity = ClassroomEntity(
        id = id,
        ownerUserId = ownerUserId,
        name = name,
        jenjangCode = jenjangCode,
        gradeLevel = gradeLevel,
        subjectFocus = subjectFocus,
        academicYear = academicYear,
        homeroomTeacher = homeroomTeacher,
        waGroupLink = waGroupLink.orEmpty(),
        createdAt = createdAtMs
    )

    companion object {
        fun fromEntity(e: ClassroomEntity): SupabaseClassroomDto = SupabaseClassroomDto(
            id = e.id,
            ownerUserId = e.ownerUserId,
            name = e.name,
            jenjangCode = e.jenjangCode,
            gradeLevel = e.gradeLevel,
            subjectFocus = e.subjectFocus,
            academicYear = e.academicYear,
            homeroomTeacher = e.homeroomTeacher,
            waGroupLink = e.waGroupLink,
            createdAtMs = e.createdAt
        )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseStudentDto(
    @Json(name = "id") val id: String,
    @Json(name = "classroom_id") val classroomId: String,
    @Json(name = "nisn") val nisn: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "gender") val gender: String,
    @Json(name = "parent_phone") val parentPhone: String,
    @Json(name = "notes") val notes: String,
    @Json(name = "created_at_ms") val createdAtMs: Long
) {
    fun toEntity(): StudentEntity = StudentEntity(
        id = id,
        classroomId = classroomId,
        nisn = nisn,
        fullName = fullName,
        gender = gender,
        parentPhone = parentPhone,
        notes = notes,
        createdAt = createdAtMs
    )

    companion object {
        fun fromEntity(e: StudentEntity): SupabaseStudentDto = SupabaseStudentDto(
            id = e.id,
            classroomId = e.classroomId,
            nisn = e.nisn,
            fullName = e.fullName,
            gender = e.gender,
            parentPhone = e.parentPhone,
            notes = e.notes,
            createdAtMs = e.createdAt
        )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseScheduleDto(
    @Json(name = "id") val id: String,
    @Json(name = "owner_user_id") val ownerUserId: String,
    @Json(name = "classroom_id") val classroomId: String,
    @Json(name = "classroom_name") val classroomName: String,
    @Json(name = "day_order") val dayOrder: Int,
    @Json(name = "start_time") val startTime: String,
    @Json(name = "end_time") val endTime: String,
    @Json(name = "subject") val subject: String,
    @Json(name = "room") val room: String,
    @Json(name = "notes") val notes: String
) {
    fun toEntity(): TeachingScheduleEntity = TeachingScheduleEntity(
        id = id,
        ownerUserId = ownerUserId,
        classroomId = classroomId,
        classroomName = classroomName,
        dayOrder = dayOrder,
        startTime = startTime,
        endTime = endTime,
        subject = subject,
        room = room,
        notes = notes
    )

    companion object {
        fun fromEntity(e: TeachingScheduleEntity): SupabaseScheduleDto = SupabaseScheduleDto(
            id = e.id,
            ownerUserId = e.ownerUserId,
            classroomId = e.classroomId,
            classroomName = e.classroomName,
            dayOrder = e.dayOrder,
            startTime = e.startTime,
            endTime = e.endTime,
            subject = e.subject,
            room = e.room,
            notes = e.notes
        )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseAttendanceDto(
    @Json(name = "id") val id: String,
    @Json(name = "classroom_id") val classroomId: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "date_iso") val dateIso: String,
    @Json(name = "status_code") val statusCode: String,
    @Json(name = "note") val note: String,
    @Json(name = "updated_at_ms") val updatedAtMs: Long
) {
    fun toEntity(): AttendanceRecordEntity = AttendanceRecordEntity(
        id = id,
        classroomId = classroomId,
        studentId = studentId,
        dateIso = dateIso,
        statusCode = statusCode,
        note = note,
        updatedAt = updatedAtMs
    )

    companion object {
        fun fromEntity(e: AttendanceRecordEntity): SupabaseAttendanceDto = SupabaseAttendanceDto(
            id = e.id,
            classroomId = e.classroomId,
            studentId = e.studentId,
            dateIso = e.dateIso,
            statusCode = e.statusCode,
            note = e.note,
            updatedAtMs = e.updatedAt
        )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseJournalDto(
    @Json(name = "id") val id: String,
    @Json(name = "owner_user_id") val ownerUserId: String,
    @Json(name = "classroom_id") val classroomId: String,
    @Json(name = "classroom_name") val classroomName: String,
    @Json(name = "date_iso") val dateIso: String,
    @Json(name = "lesson_period") val lessonPeriod: String,
    @Json(name = "subject") val subject: String,
    @Json(name = "topic") val topic: String,
    @Json(name = "learning_activities") val learningActivities: String,
    @Json(name = "reflection") val reflection: String,
    @Json(name = "follow_up") val followUp: String,
    @Json(name = "present_count") val presentCount: Int,
    @Json(name = "absent_count") val absentCount: Int,
    @Json(name = "created_at_ms") val createdAtMs: Long
) {
    fun toEntity(): TeachingJournalEntity = TeachingJournalEntity(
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
        createdAt = createdAtMs
    )

    companion object {
        fun fromEntity(e: TeachingJournalEntity): SupabaseJournalDto = SupabaseJournalDto(
            id = e.id,
            ownerUserId = e.ownerUserId,
            classroomId = e.classroomId,
            classroomName = e.classroomName,
            dateIso = e.dateIso,
            lessonPeriod = e.lessonPeriod,
            subject = e.subject,
            topic = e.topic,
            learningActivities = e.learningActivities,
            reflection = e.reflection,
            followUp = e.followUp,
            presentCount = e.presentCount,
            absentCount = e.absentCount,
            createdAtMs = e.createdAt
        )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseFormativeAssessmentDto(
    @Json(name = "id") val id: String,
    @Json(name = "owner_user_id") val ownerUserId: String,
    @Json(name = "classroom_id") val classroomId: String,
    @Json(name = "classroom_name") val classroomName: String,
    @Json(name = "subject") val subject: String,
    @Json(name = "title") val title: String,
    @Json(name = "learning_objective") val learningObjective: String,
    @Json(name = "mode_code") val modeCode: String,
    @Json(name = "date_iso") val dateIso: String,
    @Json(name = "created_at_ms") val createdAtMs: Long
) {
    fun toEntity(): FormativeAssessmentEntity = FormativeAssessmentEntity(
        id = id,
        ownerUserId = ownerUserId,
        classroomId = classroomId,
        classroomName = classroomName,
        subject = subject,
        title = title,
        learningObjective = learningObjective,
        modeCode = modeCode,
        dateIso = dateIso,
        createdAt = createdAtMs
    )

    companion object {
        fun fromEntity(e: FormativeAssessmentEntity): SupabaseFormativeAssessmentDto =
            SupabaseFormativeAssessmentDto(
                id = e.id,
                ownerUserId = e.ownerUserId,
                classroomId = e.classroomId,
                classroomName = e.classroomName,
                subject = e.subject,
                title = e.title,
                learningObjective = e.learningObjective,
                modeCode = e.modeCode,
                dateIso = e.dateIso,
                createdAtMs = e.createdAt
            )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseFormativeEntryDto(
    @Json(name = "id") val id: String,
    @Json(name = "assessment_id") val assessmentId: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "level_code") val levelCode: String,
    @Json(name = "optional_score") val optionalScore: Int?,
    @Json(name = "feedback_note") val feedbackNote: String,
    @Json(name = "updated_at_ms") val updatedAtMs: Long
) {
    fun toEntity(): FormativeEntryEntity = FormativeEntryEntity(
        id = id,
        assessmentId = assessmentId,
        studentId = studentId,
        levelCode = levelCode,
        optionalScore = optionalScore,
        feedbackNote = feedbackNote,
        updatedAt = updatedAtMs
    )

    companion object {
        fun fromEntity(e: FormativeEntryEntity): SupabaseFormativeEntryDto =
            SupabaseFormativeEntryDto(
                id = e.id,
                assessmentId = e.assessmentId,
                studentId = e.studentId,
                levelCode = e.levelCode,
                optionalScore = e.optionalScore,
                feedbackNote = e.feedbackNote,
                updatedAtMs = e.updatedAt
            )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseSummativeAssessmentDto(
    @Json(name = "id") val id: String,
    @Json(name = "owner_user_id") val ownerUserId: String,
    @Json(name = "classroom_id") val classroomId: String,
    @Json(name = "classroom_name") val classroomName: String,
    @Json(name = "subject") val subject: String,
    @Json(name = "title") val title: String,
    @Json(name = "category_code") val categoryCode: String,
    @Json(name = "kktp_threshold") val kktpThreshold: Int,
    @Json(name = "weight_percent") val weightPercent: Int,
    @Json(name = "date_iso") val dateIso: String,
    @Json(name = "created_at_ms") val createdAtMs: Long
) {
    fun toEntity(): SummativeAssessmentEntity = SummativeAssessmentEntity(
        id = id,
        ownerUserId = ownerUserId,
        classroomId = classroomId,
        classroomName = classroomName,
        subject = subject,
        title = title,
        categoryCode = categoryCode,
        kktpThreshold = kktpThreshold,
        weightPercent = weightPercent,
        dateIso = dateIso,
        createdAt = createdAtMs
    )

    companion object {
        fun fromEntity(e: SummativeAssessmentEntity): SupabaseSummativeAssessmentDto =
            SupabaseSummativeAssessmentDto(
                id = e.id,
                ownerUserId = e.ownerUserId,
                classroomId = e.classroomId,
                classroomName = e.classroomName,
                subject = e.subject,
                title = e.title,
                categoryCode = e.categoryCode,
                kktpThreshold = e.kktpThreshold,
                weightPercent = e.weightPercent,
                dateIso = e.dateIso,
                createdAtMs = e.createdAt
            )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseSummativeEntryDto(
    @Json(name = "id") val id: String,
    @Json(name = "assessment_id") val assessmentId: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "score") val score: Int,
    @Json(name = "description_note") val descriptionNote: String,
    @Json(name = "updated_at_ms") val updatedAtMs: Long
) {
    fun toEntity(): SummativeEntryEntity = SummativeEntryEntity(
        id = id,
        assessmentId = assessmentId,
        studentId = studentId,
        score = score,
        descriptionNote = descriptionNote,
        updatedAt = updatedAtMs
    )

    companion object {
        fun fromEntity(e: SummativeEntryEntity): SupabaseSummativeEntryDto =
            SupabaseSummativeEntryDto(
                id = e.id,
                assessmentId = e.assessmentId,
                studentId = e.studentId,
                score = e.score,
                descriptionNote = e.descriptionNote,
                updatedAtMs = e.updatedAt
            )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseAnnouncementDto(
    @Json(name = "id") val id: String,
    @Json(name = "school_name") val schoolName: String,
    @Json(name = "author_user_id") val authorUserId: String,
    @Json(name = "author_name") val authorName: String,
    @Json(name = "title") val title: String,
    @Json(name = "message") val message: String,
    @Json(name = "category_code") val categoryCode: String = "PENGUMUMAN",
    @Json(name = "pinned") val pinned: Boolean = false,
    @Json(name = "created_at_ms") val createdAtMs: Long = 0L
) {
    fun toEntity(): SchoolAnnouncementEntity = SchoolAnnouncementEntity(
        id = id,
        schoolName = schoolName,
        authorUserId = authorUserId,
        authorName = authorName,
        title = title,
        message = message,
        categoryCode = categoryCode,
        pinned = pinned,
        createdAt = createdAtMs
    )

    companion object {
        fun fromEntity(e: SchoolAnnouncementEntity): SupabaseAnnouncementDto =
            SupabaseAnnouncementDto(
                id = e.id,
                schoolName = e.schoolName,
                authorUserId = e.authorUserId,
                authorName = e.authorName,
                title = e.title,
                message = e.message,
                categoryCode = e.categoryCode,
                pinned = e.pinned,
                createdAtMs = e.createdAt
            )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseActivityLogDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "user_name") val userName: String? = null,
    @Json(name = "user_email") val userEmail: String? = null,
    @Json(name = "school_name") val schoolName: String? = null,
    @Json(name = "action_type") val actionType: String? = null,
    @Json(name = "action_title") val actionTitle: String? = null,
    @Json(name = "detail") val detail: String? = null,
    @Json(name = "created_at_ms") val createdAtMs: Long? = null
) {
    fun toDomain(): UserActivityItem = UserActivityItem(
        id = id.orEmpty(),
        userId = userId.orEmpty(),
        userName = userName.orEmpty(),
        userEmail = userEmail.orEmpty(),
        schoolName = schoolName.orEmpty(),
        type = UserActivityType.fromCode(actionType.orEmpty().ifBlank { "GENERATE_AI" }),
        title = actionTitle.orEmpty(),
        detail = detail.orEmpty(),
        createdAt = createdAtMs ?: 0L
    )

    companion object {
        fun fromDomain(item: UserActivityItem): SupabaseActivityLogDto = SupabaseActivityLogDto(
            id = item.id,
            userId = item.userId,
            userName = item.userName,
            userEmail = item.userEmail,
            schoolName = item.schoolName,
            actionType = item.type.code,
            actionTitle = item.title,
            detail = item.detail,
            createdAtMs = item.createdAt
        )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseAppSettingDto(
    @Json(name = "key") val key: String,
    @Json(name = "value") val value: String,
    @Json(name = "updated_by") val updatedBy: String = "",
    @Json(name = "updated_at_ms") val updatedAtMs: Long = 0L
)

@JsonClass(generateAdapter = true)
data class SupabaseStudentNoteDto(
    @Json(name = "id") val id: String,
    @Json(name = "owner_user_id") val ownerUserId: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "classroom_id") val classroomId: String,
    @Json(name = "date_iso") val dateIso: String,
    @Json(name = "category_code") val categoryCode: String = "AKADEMIK",
    @Json(name = "title") val title: String,
    @Json(name = "content") val content: String = "",
    @Json(name = "follow_up") val followUp: String = "",
    @Json(name = "created_at_ms") val createdAtMs: Long = 0L
) {
    fun toEntity(): StudentNoteEntity = StudentNoteEntity(
        id = id,
        ownerUserId = ownerUserId,
        studentId = studentId,
        classroomId = classroomId,
        dateIso = dateIso,
        categoryCode = categoryCode,
        title = title,
        content = content,
        followUp = followUp,
        createdAt = createdAtMs
    )

    companion object {
        fun fromEntity(e: StudentNoteEntity): SupabaseStudentNoteDto = SupabaseStudentNoteDto(
            id = e.id,
            ownerUserId = e.ownerUserId,
            studentId = e.studentId,
            classroomId = e.classroomId,
            dateIso = e.dateIso,
            categoryCode = e.categoryCode,
            title = e.title,
            content = e.content,
            followUp = e.followUp,
            createdAtMs = e.createdAt
        )
    }
}

@JsonClass(generateAdapter = true)
data class SupabaseCalendarEventDto(
    @Json(name = "id") val id: String,
    @Json(name = "owner_user_id") val ownerUserId: String,
    @Json(name = "date_iso") val dateIso: String,
    @Json(name = "end_date_iso") val endDateIso: String = "",
    @Json(name = "title") val title: String,
    @Json(name = "category_code") val categoryCode: String = "LIBUR_NASIONAL",
    @Json(name = "is_holiday") val isHoliday: Boolean = true,
    @Json(name = "notes") val notes: String = "",
    @Json(name = "created_at_ms") val createdAtMs: Long = 0L
) {
    fun toEntity(): AcademicCalendarEventEntity = AcademicCalendarEventEntity(
        id = id,
        ownerUserId = ownerUserId,
        dateIso = dateIso,
        endDateIso = endDateIso,
        title = title,
        categoryCode = categoryCode,
        isHoliday = isHoliday,
        notes = notes,
        createdAt = createdAtMs
    )

    companion object {
        fun fromEntity(e: AcademicCalendarEventEntity): SupabaseCalendarEventDto = SupabaseCalendarEventDto(
            id = e.id,
            ownerUserId = e.ownerUserId,
            dateIso = e.dateIso,
            endDateIso = e.endDateIso,
            title = e.title,
            categoryCode = e.categoryCode,
            isHoliday = e.isHoliday,
            notes = e.notes,
            createdAtMs = e.createdAt
        )
    }
}

interface SupabaseSuitePostgrestApi {
    // Users
    @GET("rest/v1/dsaku_users")
    suspend fun getUsers(
        @Query("select") select: String = "*",
        @Query("id") idFilter: String? = null,
        @Query("email") emailFilter: String? = null,
        @Query("role_code") roleFilter: String? = null,
        @Query("limit") limit: Int = 500
    ): Response<List<SupabaseUserDto>>

    @POST("rest/v1/dsaku_users")
    suspend fun upsertUsers(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseUserDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_users")
    suspend fun deleteUser(@Query("id") idFilter: String): Response<Unit>

    @DELETE("rest/v1/dsaku_users")
    suspend fun deleteUsersByRole(@Query("role_code") roleFilter: String): Response<Unit>

    // Classrooms
    @GET("rest/v1/dsaku_classrooms")
    suspend fun getClassrooms(
        @Query("select") select: String = "*",
        @Query("owner_user_id") ownerFilter: String? = null,
        @Query("limit") limit: Int = 500
    ): Response<List<SupabaseClassroomDto>>

    @POST("rest/v1/dsaku_classrooms")
    suspend fun upsertClassrooms(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseClassroomDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_classrooms")
    suspend fun deleteClassroom(@Query("id") idFilter: String): Response<Unit>

    // Students
    @GET("rest/v1/dsaku_students")
    suspend fun getStudents(
        @Query("select") select: String = "*",
        @Query("classroom_id") classroomFilter: String? = null,
        @Query("limit") limit: Int = 2000
    ): Response<List<SupabaseStudentDto>>

    @POST("rest/v1/dsaku_students")
    suspend fun upsertStudents(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseStudentDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_students")
    suspend fun deleteStudent(@Query("id") idFilter: String): Response<Unit>

    @DELETE("rest/v1/dsaku_students")
    suspend fun deleteStudentsByClassroom(@Query("classroom_id") classroomFilter: String): Response<Unit>

    // Schedules
    @GET("rest/v1/dsaku_schedules")
    suspend fun getSchedules(
        @Query("select") select: String = "*",
        @Query("owner_user_id") ownerFilter: String? = null,
        @Query("limit") limit: Int = 1000
    ): Response<List<SupabaseScheduleDto>>

    @POST("rest/v1/dsaku_schedules")
    suspend fun upsertSchedules(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseScheduleDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_schedules")
    suspend fun deleteSchedule(@Query("id") idFilter: String): Response<Unit>

    // Attendance
    @GET("rest/v1/dsaku_attendance")
    suspend fun getAttendance(
        @Query("select") select: String = "*",
        @Query("classroom_id") classroomFilter: String? = null,
        @Query("limit") limit: Int = 5000
    ): Response<List<SupabaseAttendanceDto>>

    @POST("rest/v1/dsaku_attendance")
    suspend fun upsertAttendance(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseAttendanceDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_attendance")
    suspend fun deleteAttendanceByClassroom(@Query("classroom_id") classroomFilter: String): Response<Unit>

    @DELETE("rest/v1/dsaku_attendance")
    suspend fun deleteAttendanceById(@Query("id") idFilter: String): Response<Unit>

    @DELETE("rest/v1/dsaku_attendance")
    suspend fun deleteAttendanceByClassroomAndDate(
        @Query("classroom_id") classroomFilter: String,
        @Query("date_iso") dateFilter: String
    ): Response<Unit>

    // Journals
    @GET("rest/v1/dsaku_journals")
    suspend fun getJournals(
        @Query("select") select: String = "*",
        @Query("owner_user_id") ownerFilter: String? = null,
        @Query("limit") limit: Int = 2000
    ): Response<List<SupabaseJournalDto>>

    @POST("rest/v1/dsaku_journals")
    suspend fun upsertJournals(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseJournalDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_journals")
    suspend fun deleteJournal(@Query("id") idFilter: String): Response<Unit>

    // Formative Assessments & Entries
    @GET("rest/v1/dsaku_formative_assessments")
    suspend fun getFormativeAssessments(
        @Query("select") select: String = "*",
        @Query("owner_user_id") ownerFilter: String? = null,
        @Query("limit") limit: Int = 1000
    ): Response<List<SupabaseFormativeAssessmentDto>>

    @POST("rest/v1/dsaku_formative_assessments")
    suspend fun upsertFormativeAssessments(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseFormativeAssessmentDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_formative_assessments")
    suspend fun deleteFormativeAssessment(@Query("id") idFilter: String): Response<Unit>

    @GET("rest/v1/dsaku_formative_entries")
    suspend fun getFormativeEntries(
        @Query("select") select: String = "*",
        @Query("assessment_id") assessmentFilter: String? = null,
        @Query("limit") limit: Int = 5000
    ): Response<List<SupabaseFormativeEntryDto>>

    @POST("rest/v1/dsaku_formative_entries")
    suspend fun upsertFormativeEntries(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseFormativeEntryDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_formative_entries")
    suspend fun deleteFormativeEntriesByAssessment(@Query("assessment_id") assessmentFilter: String): Response<Unit>

    // Summative Assessments & Entries
    @GET("rest/v1/dsaku_summative_assessments")
    suspend fun getSummativeAssessments(
        @Query("select") select: String = "*",
        @Query("owner_user_id") ownerFilter: String? = null,
        @Query("limit") limit: Int = 1000
    ): Response<List<SupabaseSummativeAssessmentDto>>

    @POST("rest/v1/dsaku_summative_assessments")
    suspend fun upsertSummativeAssessments(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseSummativeAssessmentDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_summative_assessments")
    suspend fun deleteSummativeAssessment(@Query("id") idFilter: String): Response<Unit>

    @GET("rest/v1/dsaku_summative_entries")
    suspend fun getSummativeEntries(
        @Query("select") select: String = "*",
        @Query("assessment_id") assessmentFilter: String? = null,
        @Query("limit") limit: Int = 5000
    ): Response<List<SupabaseSummativeEntryDto>>

    @POST("rest/v1/dsaku_summative_entries")
    suspend fun upsertSummativeEntries(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseSummativeEntryDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_summative_entries")
    suspend fun deleteSummativeEntriesByAssessment(@Query("assessment_id") assessmentFilter: String): Response<Unit>

    // School Announcements & Supervision Broadcasts
    @GET("rest/v1/dsaku_announcements")
    suspend fun getAnnouncements(
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at_ms.desc",
        @Query("limit") limit: Int = 200
    ): Response<List<SupabaseAnnouncementDto>>

    @POST("rest/v1/dsaku_announcements")
    suspend fun upsertAnnouncements(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseAnnouncementDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_announcements")
    suspend fun deleteAnnouncement(@Query("id") idFilter: String): Response<Unit>

    // User Activity Audit Log (for Admin Monitor & Cross-Device Daily Quota Sync)
    @GET("rest/v1/dsaku_activity_logs")
    suspend fun getActivityLogs(
        @Query("select") select: String = "*",
        @Query("user_id") userIdFilter: String? = null,
        @Query("action_type") actionTypeFilter: String? = null,
        @Query("created_at_ms") createdAtFilter: String? = null,
        @Query("order") order: String = "created_at_ms.desc",
        @Query("limit") limit: Int = 200
    ): Response<List<SupabaseActivityLogDto>>

    @POST("rest/v1/dsaku_activity_logs")
    suspend fun upsertActivityLogs(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseActivityLogDto>
    ): Response<Unit>

    // App-Wide Admin Settings (e.g., Per-Teacher Daily AI Quota Policy)
    @GET("rest/v1/dsaku_app_settings")
    suspend fun getAppSettings(
        @Query("select") select: String = "*",
        @Query("key") keyFilter: String? = null,
        @Query("limit") limit: Int = 20
    ): Response<List<SupabaseAppSettingDto>>

    @POST("rest/v1/dsaku_app_settings")
    suspend fun upsertAppSettings(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseAppSettingDto>
    ): Response<Unit>

    // Student Development Notes (Catatan Perkembangan Siswa)
    @GET("rest/v1/dsaku_student_notes")
    suspend fun getStudentNotes(
        @Query("select") select: String = "*",
        @Query("owner_user_id") ownerFilter: String? = null,
        @Query("order") order: String = "date_iso.desc,created_at_ms.desc",
        @Query("limit") limit: Int = 500
    ): Response<List<SupabaseStudentNoteDto>>

    @POST("rest/v1/dsaku_student_notes")
    suspend fun upsertStudentNotes(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseStudentNoteDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_student_notes")
    suspend fun deleteStudentNote(@Query("id") idFilter: String): Response<Unit>

    @DELETE("rest/v1/dsaku_student_notes")
    suspend fun deleteStudentNotesByStudent(@Query("student_id") studentFilter: String): Response<Unit>

    @DELETE("rest/v1/dsaku_student_notes")
    suspend fun deleteStudentNotesByClassroom(@Query("classroom_id") classroomFilter: String): Response<Unit>

    // Academic Calendar & School Holidays (Kalender Pendidikan & Hari Libur)
    @GET("rest/v1/dsaku_calendar_events")
    suspend fun getCalendarEvents(
        @Query("select") select: String = "*",
        @Query("owner_user_id") ownerFilter: String? = null,
        @Query("order") order: String = "date_iso.asc,created_at_ms.asc",
        @Query("limit") limit: Int = 500
    ): Response<List<SupabaseCalendarEventDto>>

    @POST("rest/v1/dsaku_calendar_events")
    suspend fun upsertCalendarEvents(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payload: List<SupabaseCalendarEventDto>
    ): Response<Unit>

    @DELETE("rest/v1/dsaku_calendar_events")
    suspend fun deleteCalendarEvent(@Query("id") idFilter: String): Response<Unit>
}
