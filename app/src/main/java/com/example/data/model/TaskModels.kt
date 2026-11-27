package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TaskCategory {
    QUIZ,
    ASSIGNMENT,
    EXAM,
    OTHER
}

enum class TaskSource {
    MOODLE,
    MANUAL
}

enum class AppLanguage {
    FOLLOW_SYSTEM,
    ZH_CN,
    ZH_TW,
    EN,
    JA,
    KO,
    ES,
    FR,
    DE
}

enum class UiStyle {
    MATERIAL,
    GLASS
}

enum class ColorMode {
    LIGHT,
    DARK,
    FOLLOW_SYSTEM
}

enum class ColorPalette {
    ACADEMIC,
    MACARON,
    CUSTOM
}

enum class BackgroundPreset {
    AURORA,
    SUNSET,
    FOREST,
    MIDNIGHT,
    MINIMAL,
    CUSTOM_PHOTO
}

enum class SyncState {
    IDLE,
    SYNCING,
    SUCCESS,
    ERROR
}

enum class TaskUrgency {
    OVERDUE,
    DUE_SOON,
    UPCOMING,
    DATE_PENDING,
    COMPLETED
}

enum class CompletionFilter {
    ALL,
    INCOMPLETE,
    COMPLETED
}

data class SourceSyncStatus(
    val source: TaskSource = TaskSource.MOODLE,
    val state: SyncState = SyncState.IDLE,
    val lastSyncEpochMillis: Long? = null,
    val syncedCount: Int = 0,
    val mergedCount: Int = 0,
    val errorMessage: String? = null,
    val isConnected: Boolean = false,
    val accountLabel: String? = null
)

@Entity(tableName = "todo_tasks")
data class TodoTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: TaskCategory,
    val courseName: String?,
    val courseCode: String?,
    val dueEpochMillis: Long?,
    val isDatePending: Boolean = false,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val hasMoodleSource: Boolean = false,
    val hasManualSource: Boolean = false,
    val moodleEventId: String? = null,
    val moodleUrl: String? = null,
    val moodleModuleType: String? = null,
    val notes: String? = null,
    val dedupKey: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun sourcesList(): List<TaskSource> = buildList {
        if (hasMoodleSource) add(TaskSource.MOODLE)
        if (hasManualSource) add(TaskSource.MANUAL)
    }

    fun matchesSourceFilter(filter: TaskSource?): Boolean {
        return when (filter) {
            null -> true
            TaskSource.MOODLE -> hasMoodleSource
            TaskSource.MANUAL -> hasManualSource
        }
    }
}

@Entity(tableName = "course_materials")
data class CourseMaterialEntity(
    @PrimaryKey val id: String,
    val title: String,
    val courseName: String?,
    val courseCode: String?,
    val sectionName: String?,
    val moduleType: String,
    val fileName: String? = null,
    val fileSizeBytes: Long? = null,
    val mimeType: String? = null,
    val url: String? = null,
    val summary: String? = null,
    val uploadedAtMillis: Long,
    val isDemo: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
