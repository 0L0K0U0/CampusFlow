package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.CourseMaterialEntity
import com.example.data.model.MoodleCourseEntity
import com.example.data.model.MoodleCourseItemEntity
import com.example.data.model.MoodleCourseSectionEntity
import com.example.data.model.MoodleForumPostEntity
import com.example.data.model.TaskCategory
import com.example.data.model.TodoTaskEntity

class TaskTypeConverters {
    @TypeConverter
    fun fromCategory(category: TaskCategory): String = category.name

    @TypeConverter
    fun toCategory(value: String): TaskCategory =
        runCatching { TaskCategory.valueOf(value) }.getOrDefault(TaskCategory.OTHER)
}

@Database(
    entities = [
        TodoTaskEntity::class,
        CourseMaterialEntity::class,
        MoodleCourseEntity::class,
        MoodleCourseSectionEntity::class,
        MoodleCourseItemEntity::class,
        MoodleForumPostEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(TaskTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
    abstract fun courseMaterialDao(): CourseMaterialDao
    abstract fun moodleCoursePortalDao(): MoodleCoursePortalDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS todo_tasks_v2 (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        courseName TEXT,
                        courseCode TEXT,
                        dueEpochMillis INTEGER,
                        isDatePending INTEGER NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        completedAtMillis INTEGER,
                        hasMoodleSource INTEGER NOT NULL,
                        hasManualSource INTEGER NOT NULL,
                        moodleEventId TEXT,
                        moodleUrl TEXT,
                        moodleModuleType TEXT,
                        notes TEXT,
                        dedupKey TEXT,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO todo_tasks_v2 (
                        id, title, category, courseName, courseCode, dueEpochMillis,
                        isDatePending, isCompleted, completedAtMillis, hasMoodleSource,
                        hasManualSource, moodleEventId, moodleUrl, moodleModuleType,
                        notes, dedupKey, createdAtMillis, updatedAtMillis
                    )
                    SELECT
                        id, title, category, courseName, courseCode, dueEpochMillis,
                        isDatePending, isCompleted, completedAtMillis, hasMoodleSource,
                        hasManualSource, moodleEventId, moodleUrl, moodleModuleType,
                        notes, dedupKey, createdAtMillis, updatedAtMillis
                    FROM todo_tasks
                    WHERE hasMoodleSource = 1 OR hasManualSource = 1
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE todo_tasks")
                db.execSQL("ALTER TABLE todo_tasks_v2 RENAME TO todo_tasks")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS course_materials (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        courseName TEXT,
                        courseCode TEXT,
                        sectionName TEXT,
                        moduleType TEXT NOT NULL,
                        fileName TEXT,
                        fileSizeBytes INTEGER,
                        mimeType TEXT,
                        url TEXT,
                        summary TEXT,
                        uploadedAtMillis INTEGER NOT NULL,
                        isDemo INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS moodle_courses (
                        courseKey TEXT NOT NULL PRIMARY KEY,
                        moodleCourseId INTEGER NOT NULL,
                        shortName TEXT,
                        fullName TEXT NOT NULL,
                        summaryText TEXT,
                        courseUrl TEXT NOT NULL,
                        startDateMillis INTEGER,
                        endDateMillis INTEGER,
                        syncedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS moodle_course_sections (
                        id TEXT NOT NULL PRIMARY KEY,
                        courseKey TEXT NOT NULL,
                        moodleCourseId INTEGER NOT NULL,
                        sectionIndex INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        summaryText TEXT,
                        syncedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS moodle_course_items (
                        id TEXT NOT NULL PRIMARY KEY,
                        sectionId TEXT NOT NULL,
                        courseKey TEXT NOT NULL,
                        moodleCourseId INTEGER NOT NULL,
                        moodleModuleId INTEGER NOT NULL,
                        sectionIndex INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        moduleType TEXT NOT NULL,
                        descriptionText TEXT,
                        pageContentText TEXT,
                        url TEXT,
                        primaryFileUrl TEXT,
                        primaryFileName TEXT,
                        fileSizeBytes INTEGER,
                        mimeType TEXT,
                        attachmentsJson TEXT,
                        postedAtMillis INTEGER,
                        dueAtMillis INTEGER,
                        linkedTaskId TEXT,
                        isCompleted INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS moodle_forum_posts (
                        id TEXT NOT NULL PRIMARY KEY,
                        courseKey TEXT NOT NULL,
                        moodleCourseId INTEGER NOT NULL,
                        forumId INTEGER NOT NULL,
                        forumName TEXT NOT NULL,
                        isAnnouncementForum INTEGER NOT NULL,
                        discussionId INTEGER NOT NULL,
                        subject TEXT NOT NULL,
                        messageText TEXT,
                        authorName TEXT,
                        pinned INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL,
                        url TEXT
                    )
                    """.trimIndent()
                )
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "campusflow_tasks.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
