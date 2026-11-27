package com.example.data

import com.example.data.local.CourseMaterialDao
import com.example.data.local.MoodleConfig
import com.example.data.local.PreferencesRepository
import com.example.data.local.TodoDao
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundPreset
import com.example.data.model.ColorMode
import com.example.data.model.ColorPalette
import com.example.data.model.CourseMaterialEntity
import com.example.data.model.SourceSyncStatus
import com.example.data.model.TaskCategory
import com.example.data.model.TaskSource
import com.example.data.model.TodoTaskEntity
import com.example.data.model.UiStyle
import com.example.domain.MergeSyncStats
import com.example.domain.TaskSyncEngine
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class TodoRepository(
    private val todoDao: TodoDao,
    private val materialDao: CourseMaterialDao,
    private val prefs: PreferencesRepository,
    private val syncEngine: TaskSyncEngine
) {
    val allTasks: Flow<List<TodoTaskEntity>> = todoDao.observeAllTasks()
    val allMaterials: Flow<List<CourseMaterialEntity>> = materialDao.observeAllMaterials()
    val userSettings: Flow<UserSettings> = prefs.userSettings
    val knownMoodleCourses: Flow<Set<String>> = prefs.knownMoodleCourses
    val moodleConfig: Flow<MoodleConfig> = prefs.moodleConfig
    val moodleSyncStatus: Flow<SourceSyncStatus> = prefs.moodleSyncStatus

    suspend fun purgeLegacyDemoData() {
        todoDao.deleteDemoTasks()
        materialDao.deleteDemoMaterials()
        prefs.clearLegacyDemoStateIfUnconfigured()
    }

    suspend fun toggleTaskCompletion(taskId: String, completed: Boolean) {
        val now = System.currentTimeMillis()
        todoDao.updateCompletion(
            id = taskId,
            isCompleted = completed,
            completedAtMillis = if (completed) now else null,
            updatedAtMillis = now
        )
    }

    suspend fun addManualTask(
        title: String,
        category: TaskCategory,
        courseName: String?,
        dueEpochMillis: Long?,
        isDatePending: Boolean,
        notes: String?
    ) {
        val now = System.currentTimeMillis()
        val task = TodoTaskEntity(
            id = "manual_${UUID.randomUUID()}",
            title = title.trim(),
            category = category,
            courseName = courseName?.trim()?.takeIf { it.isNotBlank() },
            courseCode = extractOptionalCourseCode(courseName),
            dueEpochMillis = if (isDatePending) null else dueEpochMillis,
            isDatePending = isDatePending || dueEpochMillis == null,
            isCompleted = false,
            hasManualSource = true,
            notes = notes?.trim()?.takeIf { it.isNotBlank() },
            createdAtMillis = now,
            updatedAtMillis = now
        )
        todoDao.upsert(task)
    }

    suspend fun updateManualTask(
        existing: TodoTaskEntity,
        title: String,
        category: TaskCategory,
        courseName: String?,
        dueEpochMillis: Long?,
        isDatePending: Boolean,
        notes: String?
    ) {
        todoDao.upsert(
            existing.copy(
                title = title.trim(),
                category = category,
                courseName = courseName?.trim()?.takeIf { it.isNotBlank() },
                courseCode = extractOptionalCourseCode(courseName) ?: existing.courseCode,
                dueEpochMillis = if (isDatePending) null else dueEpochMillis,
                isDatePending = isDatePending || dueEpochMillis == null,
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteTask(taskId: String) {
        todoDao.deleteById(taskId)
    }

    suspend fun clearCompletedTasks(): Int = todoDao.deleteCompletedTasks()

    suspend fun syncMoodle(): Result<MergeSyncStats> = syncEngine.syncMoodle()

    suspend fun syncAll(): Result<MergeSyncStats>? = syncEngine.syncAllConfigured()

    suspend fun setLanguage(language: AppLanguage) = prefs.setLanguage(language)

    suspend fun setUiStyle(style: UiStyle) = prefs.setUiStyle(style)

    suspend fun setColorMode(mode: ColorMode) = prefs.setColorMode(mode)

    suspend fun setColorPalette(palette: ColorPalette) = prefs.setColorPalette(palette)

    suspend fun setCustomButtonColor(argb: Long) = prefs.setCustomButtonColor(argb)

    suspend fun setGlassAutoAdjust(auto: Boolean) = prefs.setGlassAutoAdjust(auto)

    suspend fun setGlassIntensity(intensity: Float) = prefs.setGlassIntensity(intensity)

    suspend fun setBackgroundPreset(preset: BackgroundPreset) = prefs.setBackgroundPreset(preset)

    suspend fun setCustomBackgroundImage(path: String?) = prefs.setCustomBackgroundImage(path)

    suspend fun setCustomBackgroundDim(dim: Float) = prefs.setCustomBackgroundDim(dim)

    suspend fun setCornerRadiusDp(radiusDp: Float) = prefs.setCornerRadiusDp(radiusDp)

    suspend fun setCompactMode(compact: Boolean) = prefs.setCompactMode(compact)

    suspend fun setCollapseNavOnScroll(collapse: Boolean) = prefs.setCollapseNavOnScroll(collapse)

    suspend fun setShowTaskNotesPreview(show: Boolean) = prefs.setShowTaskNotesPreview(show)

    suspend fun setAutoSync(enabled: Boolean, intervalHours: Int) = prefs.setAutoSync(enabled, intervalHours)

    suspend fun setSyncOnWifiOnly(wifiOnly: Boolean) = prefs.setSyncOnWifiOnly(wifiOnly)

    suspend fun setDueSoonHours(hours: Int) = prefs.setDueSoonHours(hours)

    suspend fun setHideCompletedTasks(hide: Boolean) = prefs.setHideCompletedTasks(hide)

    suspend fun setCourseVisibleInSemester(courseLabel: String, visible: Boolean) =
        prefs.setCourseVisibleInSemester(courseLabel, visible)

    suspend fun showAllSemesterCourses() = prefs.showAllSemesterCourses()

    private fun extractOptionalCourseCode(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val match = Regex("\\b[A-Za-z]{2,5}[\\s-]?\\d{3,4}[A-Za-z]?\\b").find(raw)
        return match?.value?.uppercase()
    }
}
