package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PerangkatEntity::class,
        UserAccountEntity::class,
        ClassroomEntity::class,
        StudentEntity::class,
        TeachingScheduleEntity::class,
        AttendanceRecordEntity::class,
        TeachingJournalEntity::class,
        FormativeAssessmentEntity::class,
        FormativeEntryEntity::class,
        SummativeAssessmentEntity::class,
        SummativeEntryEntity::class,
        SchoolAnnouncementEntity::class,
        StudentNoteEntity::class,
        AcademicCalendarEventEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun perangkatDao(): PerangkatDao
    abstract fun teacherSuiteDao(): TeacherSuiteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_accounts` (
                        `id` TEXT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `passwordHash` TEXT NOT NULL,
                        `nip` TEXT NOT NULL,
                        `schoolName` TEXT NOT NULL,
                        `jenjangCode` TEXT NOT NULL,
                        `roleCode` TEXT NOT NULL,
                        `statusCode` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_user_accounts_email` ON `user_accounts` (`email`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `classrooms` (
                        `id` TEXT NOT NULL,
                        `ownerUserId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `jenjangCode` TEXT NOT NULL,
                        `gradeLevel` TEXT NOT NULL,
                        `subjectFocus` TEXT NOT NULL,
                        `academicYear` TEXT NOT NULL,
                        `homeroomTeacher` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `students` (
                        `id` TEXT NOT NULL,
                        `classroomId` TEXT NOT NULL,
                        `nisn` TEXT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `gender` TEXT NOT NULL,
                        `parentPhone` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_students_classroomId` ON `students` (`classroomId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `teaching_schedules` (
                        `id` TEXT NOT NULL,
                        `ownerUserId` TEXT NOT NULL,
                        `classroomId` TEXT NOT NULL,
                        `classroomName` TEXT NOT NULL,
                        `dayOrder` INTEGER NOT NULL,
                        `startTime` TEXT NOT NULL,
                        `endTime` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `room` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_teaching_schedules_dayOrder` ON `teaching_schedules` (`dayOrder`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `attendance_records` (
                        `id` TEXT NOT NULL,
                        `classroomId` TEXT NOT NULL,
                        `studentId` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `statusCode` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_records_classroomId_dateIso` ON `attendance_records` (`classroomId`, `dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_records_studentId` ON `attendance_records` (`studentId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `teaching_journals` (
                        `id` TEXT NOT NULL,
                        `ownerUserId` TEXT NOT NULL,
                        `classroomId` TEXT NOT NULL,
                        `classroomName` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `lessonPeriod` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `topic` TEXT NOT NULL,
                        `learningActivities` TEXT NOT NULL,
                        `reflection` TEXT NOT NULL,
                        `followUp` TEXT NOT NULL,
                        `presentCount` INTEGER NOT NULL,
                        `absentCount` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_teaching_journals_classroomId` ON `teaching_journals` (`classroomId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_teaching_journals_dateIso` ON `teaching_journals` (`dateIso`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `formative_assessments` (
                        `id` TEXT NOT NULL,
                        `ownerUserId` TEXT NOT NULL,
                        `classroomId` TEXT NOT NULL,
                        `classroomName` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `learningObjective` TEXT NOT NULL,
                        `modeCode` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_formative_assessments_classroomId` ON `formative_assessments` (`classroomId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `formative_entries` (
                        `id` TEXT NOT NULL,
                        `assessmentId` TEXT NOT NULL,
                        `studentId` TEXT NOT NULL,
                        `levelCode` TEXT NOT NULL,
                        `optionalScore` INTEGER,
                        `feedbackNote` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_formative_entries_assessmentId` ON `formative_entries` (`assessmentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_formative_entries_studentId` ON `formative_entries` (`studentId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `summative_assessments` (
                        `id` TEXT NOT NULL,
                        `ownerUserId` TEXT NOT NULL,
                        `classroomId` TEXT NOT NULL,
                        `classroomName` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `categoryCode` TEXT NOT NULL,
                        `kktpThreshold` INTEGER NOT NULL,
                        `weightPercent` INTEGER NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_summative_assessments_classroomId` ON `summative_assessments` (`classroomId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `summative_entries` (
                        `id` TEXT NOT NULL,
                        `assessmentId` TEXT NOT NULL,
                        `studentId` TEXT NOT NULL,
                        `score` INTEGER NOT NULL,
                        `descriptionNote` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_summative_entries_assessmentId` ON `summative_entries` (`assessmentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_summative_entries_studentId` ON `summative_entries` (`studentId`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `school_announcements` (
                        `id` TEXT NOT NULL,
                        `schoolName` TEXT NOT NULL,
                        `authorUserId` TEXT NOT NULL,
                        `authorName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `message` TEXT NOT NULL,
                        `categoryCode` TEXT NOT NULL,
                        `pinned` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_school_announcements_schoolName` ON `school_announcements` (`schoolName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_school_announcements_createdAt` ON `school_announcements` (`createdAt`)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `teaching_journals` ADD COLUMN `photoPath` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `student_notes` (
                        `id` TEXT NOT NULL,
                        `ownerUserId` TEXT NOT NULL,
                        `studentId` TEXT NOT NULL,
                        `classroomId` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `categoryCode` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `followUp` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_student_notes_studentId` ON `student_notes` (`studentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_student_notes_classroomId` ON `student_notes` (`classroomId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_student_notes_dateIso` ON `student_notes` (`dateIso`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `academic_calendar_events` (
                        `id` TEXT NOT NULL,
                        `ownerUserId` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `endDateIso` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `categoryCode` TEXT NOT NULL,
                        `isHoliday` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_academic_calendar_events_ownerUserId` ON `academic_calendar_events` (`ownerUserId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_academic_calendar_events_dateIso` ON `academic_calendar_events` (`dateIso`)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `classrooms` ADD COLUMN `waGroupLink` TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `perangkat_ajar` ADD COLUMN `ownerUserId` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_perangkat_ajar_ownerUserId` ON `perangkat_ajar` (`ownerUserId`)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "perangkat_sd.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
