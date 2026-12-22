package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TeacherSuiteDao {

    // --- User Accounts & Admin Approval ---
    @Query("SELECT * FROM user_accounts ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserAccountEntity>>

    @Query("SELECT COUNT(*) FROM user_accounts WHERE roleCode = 'ADMIN'")
    fun observeAdminCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM user_accounts WHERE roleCode = 'ADMIN'")
    suspend fun getAdminCount(): Int

    @Query("SELECT * FROM user_accounts WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun findUserByEmail(email: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE id = :id LIMIT 1")
    suspend fun findUserById(id: String): UserAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserAccountEntity)

    @Query("UPDATE user_accounts SET statusCode = :statusCode WHERE id = :userId")
    suspend fun updateUserStatus(userId: String, statusCode: String)

    @Query("UPDATE user_accounts SET roleCode = :roleCode WHERE id = :userId")
    suspend fun updateUserRole(userId: String, roleCode: String)

    @Query("UPDATE user_accounts SET passwordHash = :passwordHash WHERE id = :userId")
    suspend fun updateUserPasswordHash(userId: String, passwordHash: String)

    @Query("UPDATE user_accounts SET fullName = :fullName, nip = :nip, schoolName = :schoolName, jenjangCode = :jenjangCode WHERE id = :userId")
    suspend fun updateUserIdentity(
        userId: String,
        fullName: String,
        nip: String,
        schoolName: String,
        jenjangCode: String
    )

    @Query("DELETE FROM user_accounts WHERE id = :userId")
    suspend fun deleteUserById(userId: String)

    @Query("DELETE FROM user_accounts WHERE roleCode != 'ADMIN'")
    suspend fun deleteAllNonAdminUsers()

    // --- Classrooms ---
    @Query("SELECT * FROM classrooms ORDER BY createdAt DESC")
    fun observeClassrooms(): Flow<List<ClassroomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClassroom(classroom: ClassroomEntity)

    @Query("DELETE FROM classrooms WHERE id = :id")
    suspend fun deleteClassroomById(id: String)

    // --- Students ---
    @Query("SELECT * FROM students ORDER BY fullName ASC")
    fun observeStudents(): Flow<List<StudentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentEntity)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudentById(id: String)

    @Query("DELETE FROM students WHERE classroomId = :classroomId")
    suspend fun deleteStudentsByClassroom(classroomId: String)

    // --- Teaching Schedules ---
    @Query("SELECT * FROM teaching_schedules ORDER BY dayOrder ASC, startTime ASC")
    fun observeSchedules(): Flow<List<TeachingScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(schedule: TeachingScheduleEntity)

    @Query("DELETE FROM teaching_schedules WHERE id = :id")
    suspend fun deleteScheduleById(id: String)

    // --- Daily Attendance ---
    @Query("SELECT * FROM attendance_records ORDER BY dateIso DESC, updatedAt DESC")
    fun observeAttendanceRecords(): Flow<List<AttendanceRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(record: AttendanceRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendanceBatch(records: List<AttendanceRecordEntity>)

    @Query("DELETE FROM attendance_records WHERE classroomId = :classroomId")
    suspend fun deleteAttendanceByClassroom(classroomId: String)

    @Query("DELETE FROM attendance_records WHERE id = :id")
    suspend fun deleteAttendanceById(id: String)

    @Query("DELETE FROM attendance_records WHERE classroomId = :classroomId AND dateIso = :dateIso")
    suspend fun deleteAttendanceByClassroomAndDate(classroomId: String, dateIso: String)

    // --- Teaching Journals ---
    @Query("SELECT * FROM teaching_journals ORDER BY dateIso DESC, createdAt DESC")
    fun observeJournals(): Flow<List<TeachingJournalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournal(journal: TeachingJournalEntity)

    @Query("DELETE FROM teaching_journals WHERE id = :id")
    suspend fun deleteJournalById(id: String)

    // --- Formative Assessments (Kurikulum Merdeka) ---
    @Query("SELECT * FROM formative_assessments ORDER BY dateIso DESC, createdAt DESC")
    fun observeFormativeAssessments(): Flow<List<FormativeAssessmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFormativeAssessment(assessment: FormativeAssessmentEntity)

    @Query("DELETE FROM formative_assessments WHERE id = :id")
    suspend fun deleteFormativeAssessmentById(id: String)

    @Query("SELECT * FROM formative_entries")
    fun observeFormativeEntries(): Flow<List<FormativeEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFormativeEntry(entry: FormativeEntryEntity)

    @Query("DELETE FROM formative_entries WHERE assessmentId = :assessmentId")
    suspend fun deleteFormativeEntriesByAssessment(assessmentId: String)

    // --- Summative Assessments (Kurikulum Merdeka) ---
    @Query("SELECT * FROM summative_assessments ORDER BY dateIso DESC, createdAt DESC")
    fun observeSummativeAssessments(): Flow<List<SummativeAssessmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSummativeAssessment(assessment: SummativeAssessmentEntity)

    @Query("DELETE FROM summative_assessments WHERE id = :id")
    suspend fun deleteSummativeAssessmentById(id: String)

    @Query("SELECT * FROM summative_entries")
    fun observeSummativeEntries(): Flow<List<SummativeEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSummativeEntry(entry: SummativeEntryEntity)

    @Query("DELETE FROM summative_entries WHERE assessmentId = :assessmentId")
    suspend fun deleteSummativeEntriesByAssessment(assessmentId: String)

    // --- Cloud Sync Snapshots & Batch Upserts ---
    @Query("SELECT * FROM user_accounts")
    suspend fun getAllUsersOnce(): List<UserAccountEntity>

    @Query("SELECT * FROM classrooms")
    suspend fun getAllClassroomsOnce(): List<ClassroomEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClassroomsBatch(items: List<ClassroomEntity>)

    @Query("SELECT * FROM students")
    suspend fun getAllStudentsOnce(): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudentsBatch(items: List<StudentEntity>)

    @Query("SELECT * FROM teaching_schedules")
    suspend fun getAllSchedulesOnce(): List<TeachingScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedulesBatch(items: List<TeachingScheduleEntity>)

    @Query("SELECT * FROM attendance_records")
    suspend fun getAllAttendanceOnce(): List<AttendanceRecordEntity>

    @Query("SELECT * FROM teaching_journals")
    suspend fun getAllJournalsOnce(): List<TeachingJournalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalsBatch(items: List<TeachingJournalEntity>)

    @Query("SELECT * FROM formative_assessments")
    suspend fun getAllFormativeAssessmentsOnce(): List<FormativeAssessmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFormativeAssessmentsBatch(items: List<FormativeAssessmentEntity>)

    @Query("SELECT * FROM formative_entries")
    suspend fun getAllFormativeEntriesOnce(): List<FormativeEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFormativeEntriesBatch(items: List<FormativeEntryEntity>)

    @Query("SELECT * FROM summative_assessments")
    suspend fun getAllSummativeAssessmentsOnce(): List<SummativeAssessmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSummativeAssessmentsBatch(items: List<SummativeAssessmentEntity>)

    @Query("SELECT * FROM summative_entries")
    suspend fun getAllSummativeEntriesOnce(): List<SummativeEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSummativeEntriesBatch(items: List<SummativeEntryEntity>)

    // --- School Announcements & Supervision ---
    @Query("SELECT * FROM school_announcements ORDER BY pinned DESC, createdAt DESC")
    fun observeAnnouncements(): Flow<List<SchoolAnnouncementEntity>>

    @Query("SELECT * FROM school_announcements")
    suspend fun getAllAnnouncementsOnce(): List<SchoolAnnouncementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnouncement(item: SchoolAnnouncementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnouncementsBatch(items: List<SchoolAnnouncementEntity>)

    @Query("DELETE FROM school_announcements WHERE id = :id")
    suspend fun deleteAnnouncementById(id: String)

    // --- Student Development Notes ---
    @Query("SELECT * FROM student_notes ORDER BY dateIso DESC, createdAt DESC")
    fun observeStudentNotes(): Flow<List<StudentNoteEntity>>

    @Query("SELECT * FROM student_notes")
    suspend fun getAllStudentNotesOnce(): List<StudentNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudentNote(item: StudentNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudentNotesBatch(items: List<StudentNoteEntity>)

    @Query("DELETE FROM student_notes WHERE id = :id")
    suspend fun deleteStudentNoteById(id: String)

    @Query("DELETE FROM student_notes WHERE studentId = :studentId")
    suspend fun deleteStudentNotesByStudent(studentId: String)

    @Query("DELETE FROM student_notes WHERE classroomId = :classroomId")
    suspend fun deleteStudentNotesByClassroom(classroomId: String)

    // --- Academic Calendar & Holidays ---
    @Query("SELECT * FROM academic_calendar_events ORDER BY dateIso ASC, createdAt ASC")
    fun observeCalendarEvents(): Flow<List<AcademicCalendarEventEntity>>

    @Query("SELECT * FROM academic_calendar_events")
    suspend fun getAllCalendarEventsOnce(): List<AcademicCalendarEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendarEvent(item: AcademicCalendarEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendarEventsBatch(items: List<AcademicCalendarEventEntity>)

    @Query("DELETE FROM academic_calendar_events WHERE id = :id")
    suspend fun deleteCalendarEventById(id: String)
}

