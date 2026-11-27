package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.CampusFlowApp
import com.example.data.TodoRepository
import com.example.data.local.MoodleConfig
import com.example.data.local.PreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundPreset
import com.example.data.model.ColorMode
import com.example.data.model.ColorPalette
import com.example.data.model.CompletionFilter
import com.example.data.model.CourseMaterialEntity
import com.example.data.model.MoodleCourseEntity
import com.example.data.model.MoodleCourseItemEntity
import com.example.data.model.MoodleCourseSectionEntity
import com.example.data.model.MoodleForumPostEntity
import com.example.data.model.SourceSyncStatus
import com.example.data.model.TaskCategory
import com.example.data.model.TaskSource
import com.example.data.model.TaskUrgency
import com.example.data.model.TodoTaskEntity
import com.example.data.model.UiStyle
import com.example.data.remote.MoodleApiClient
import com.example.domain.TaskFilterSorter
import com.example.domain.TaskFilterState
import com.example.domain.courseDisplayLabel
import com.example.worker.SyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class CourseSectionWithItems(
    val section: MoodleCourseSectionEntity,
    val items: List<MoodleCourseItemEntity>
)

data class CoursePortalSummary(
    val courseKey: String,
    val moodleCourseId: Long?,
    val shortName: String?,
    val fullName: String,
    val summaryText: String?,
    val courseUrl: String?,
    val startDateMillis: Long?,
    val endDateMillis: Long?,
    val syncedAtMillis: Long?,
    val sections: List<CourseSectionWithItems> = emptyList(),
    val forumPosts: List<MoodleForumPostEntity> = emptyList(),
    val tasks: List<TodoTaskEntity> = emptyList(),
    val materials: List<CourseMaterialEntity> = emptyList()
) {
    val pendingTaskCount: Int get() = tasks.count { !it.isCompleted }
    val announcementCount: Int get() = forumPosts.size
    val sectionCount: Int get() = sections.size
    val materialCount: Int
        get() = maxOf(
            sections.sumOf { s -> s.items.count { it.moduleType in PORTAL_MATERIAL_MODULES } },
            materials.size
        )
    val latestAnnouncement: MoodleForumPostEntity? get() = forumPosts.firstOrNull()

    companion object {
        val PORTAL_MATERIAL_MODULES = setOf(
            "resource", "folder", "url", "page", "book", "lesson", "lti", "glossary", "imscp"
        )
    }
}

private data class PortalSnapshot(
    val courses: List<MoodleCourseEntity> = emptyList(),
    val sections: List<MoodleCourseSectionEntity> = emptyList(),
    val items: List<MoodleCourseItemEntity> = emptyList(),
    val forumPosts: List<MoodleForumPostEntity> = emptyList()
)

data class MainUiState(
    val allTasks: List<TodoTaskEntity> = emptyList(),
    val filteredTasks: List<TodoTaskEntity> = emptyList(),
    val allMaterials: List<CourseMaterialEntity> = emptyList(),
    val semesterCoursePortals: List<CoursePortalSummary> = emptyList(),
    val availableCourses: List<String> = emptyList(),
    val allCoursesForSelection: List<String> = emptyList(),
    val filterState: TaskFilterState = TaskFilterState(),
    val pendingCount: Int = 0,
    val overdueCount: Int = 0,
    val dueSoonCount: Int = 0,
    val completedCount: Int = 0,
    val settings: UserSettings = UserSettings(),
    val moodleConfig: MoodleConfig = MoodleConfig(),
    val moodleSyncStatus: SourceSyncStatus = SourceSyncStatus(TaskSource.MOODLE),
    val isRefreshing: Boolean = false
)

sealed interface UiToastEvent {
    data class SyncSuccess(val sourceName: String, val fetched: Int, val merged: Int) : UiToastEvent
    data class SyncError(val sourceName: String, val reason: String) : UiToastEvent
    data object MoodleNotConfigured : UiToastEvent
    data class ClearedCompleted(val count: Int) : UiToastEvent
    data class Message(val text: String) : UiToastEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as CampusFlowApp).container
    private val repository: TodoRepository = container.todoRepository
    private val prefs: PreferencesRepository = container.preferencesRepository
    private val moodleClient: MoodleApiClient = container.moodleApiClient

    private val filterState = MutableStateFlow(TaskFilterState())
    private val isRefreshing = MutableStateFlow(false)

    private val _toastEvents = MutableSharedFlow<UiToastEvent>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<UiToastEvent> = _toastEvents.asSharedFlow()

    private val portalSnapshotFlow = combine(
        repository.allMoodleCourses,
        repository.allCourseSections,
        repository.allCourseItems,
        repository.allForumPosts
    ) { courses, sections, items, posts ->
        PortalSnapshot(courses, sections, items, posts)
    }

    val uiState: StateFlow<MainUiState> = combine(
        repository.allTasks,
        repository.allMaterials,
        filterState,
        repository.userSettings,
        repository.knownMoodleCourses,
        repository.moodleConfig,
        repository.moodleSyncStatus,
        isRefreshing,
        portalSnapshotFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val rawTasks = values[0] as List<TodoTaskEntity>
        @Suppress("UNCHECKED_CAST")
        val rawMaterials = values[1] as List<CourseMaterialEntity>
        val filter = values[2] as TaskFilterState
        val settings = values[3] as UserSettings
        @Suppress("UNCHECKED_CAST")
        val knownCourses = values[4] as Set<String>
        val moodleCfg = values[5] as MoodleConfig
        val moodleStatus = values[6] as SourceSyncStatus
        val refreshing = values[7] as Boolean
        val portalSnapshot = values[8] as PortalSnapshot

        val allCoursesForSelection = buildList {
            portalSnapshot.courses.mapTo(this) { it.courseKey }
            rawTasks.mapNotNullTo(this) { it.courseDisplayLabel() }
            rawMaterials.mapNotNullTo(this) { it.courseDisplayLabel() }
            knownCourses.mapTo(this) { it.trim() }
        }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sorted()

        val visibleTasks = TaskFilterSorter.filterVisibleTasksBySemester(rawTasks, settings.hiddenCourses)
        val visibleMaterials = TaskFilterSorter.filterVisibleMaterialsBySemester(rawMaterials, settings.hiddenCourses)

        val coursesByKey = portalSnapshot.courses.associateBy { it.courseKey.lowercase() }
        val sectionsByCourseKey = portalSnapshot.sections.groupBy { it.courseKey.lowercase() }
        val itemsBySectionId = portalSnapshot.items.groupBy { it.sectionId }
        val postsByCourseKey = portalSnapshot.forumPosts.groupBy { it.courseKey.lowercase() }
        val tasksByCourseKey = visibleTasks.groupBy { it.courseDisplayLabel()?.lowercase().orEmpty() }
        val materialsByCourseKey = visibleMaterials.groupBy { it.courseDisplayLabel()?.lowercase().orEmpty() }
        val tasksById = visibleTasks.associateBy { it.id }

        val selectedCourseKeys = allCoursesForSelection.filter { label ->
            TaskFilterSorter.isCourseVisible(label, settings.hiddenCourses)
        }
        val cleanBaseUrl = moodleCfg.baseUrl.trim().trimEnd('/')

        val semesterCoursePortals = selectedCourseKeys.map { courseKey ->
            val lowerKey = courseKey.lowercase()
            val courseEntity = coursesByKey[lowerKey]
            val courseTasks = tasksByCourseKey[lowerKey].orEmpty()
            val courseMaterials = materialsByCourseKey[lowerKey].orEmpty()
            val coursePosts = postsByCourseKey[lowerKey].orEmpty()
            val rawSections = sectionsByCourseKey[lowerKey].orEmpty().sortedBy { it.sectionIndex }

            val sectionWithItems = if (rawSections.isNotEmpty()) {
                rawSections.map { sec ->
                    val items = itemsBySectionId[sec.id].orEmpty()
                        .sortedBy { it.sortOrder }
                        .map { item ->
                            val liveTask = item.linkedTaskId?.let { tasksById[it] }
                            if (liveTask != null) {
                                item.copy(
                                    isCompleted = liveTask.isCompleted,
                                    dueAtMillis = liveTask.dueEpochMillis ?: item.dueAtMillis
                                )
                            } else {
                                item
                            }
                        }
                    CourseSectionWithItems(section = sec, items = items)
                }
            } else if (courseMaterials.isNotEmpty()) {
                courseMaterials
                    .groupBy { it.sectionName?.takeIf { s -> s.isNotBlank() } ?: "General" }
                    .entries
                    .mapIndexed { idx, (secTitle, mats) ->
                        val secId = "fallback_sec_${lowerKey.hashCode()}_$idx"
                        CourseSectionWithItems(
                            section = MoodleCourseSectionEntity(
                                id = secId,
                                courseKey = courseKey,
                                moodleCourseId = courseEntity?.moodleCourseId ?: 0L,
                                sectionIndex = idx,
                                title = secTitle,
                                summaryText = null,
                                syncedAtMillis = 0L
                            ),
                            items = mats.mapIndexed { itemIdx, mat ->
                                MoodleCourseItemEntity(
                                    id = mat.id,
                                    sectionId = secId,
                                    courseKey = courseKey,
                                    moodleCourseId = courseEntity?.moodleCourseId ?: 0L,
                                    moodleModuleId = 0L,
                                    sectionIndex = idx,
                                    sortOrder = itemIdx,
                                    title = mat.title,
                                    moduleType = mat.moduleType,
                                    descriptionText = mat.summary,
                                    pageContentText = null,
                                    url = mat.url,
                                    primaryFileUrl = mat.url,
                                    primaryFileName = mat.fileName,
                                    fileSizeBytes = mat.fileSizeBytes,
                                    mimeType = mat.mimeType,
                                    attachmentsJson = null,
                                    postedAtMillis = mat.uploadedAtMillis.takeIf { it > 0L },
                                    dueAtMillis = null,
                                    linkedTaskId = null,
                                    isCompleted = false
                                )
                            }
                        )
                    }
            } else {
                emptyList()
            }

            val fallbackCourseUrl = courseEntity?.courseUrl
                ?: courseEntity?.moodleCourseId?.takeIf { it > 0L && cleanBaseUrl.isNotBlank() }?.let {
                    "$cleanBaseUrl/course/view.php?id=$it"
                }
                ?: cleanBaseUrl.takeIf { it.isNotBlank() }?.let { "$it/my/" }

            CoursePortalSummary(
                courseKey = courseKey,
                moodleCourseId = courseEntity?.moodleCourseId,
                shortName = courseEntity?.shortName
                    ?: courseTasks.firstNotNullOfOrNull { it.courseCode }
                    ?: courseMaterials.firstNotNullOfOrNull { it.courseCode },
                fullName = courseEntity?.fullName
                    ?: courseTasks.firstNotNullOfOrNull { it.courseName }
                    ?: courseMaterials.firstNotNullOfOrNull { it.courseName }
                    ?: courseKey,
                summaryText = courseEntity?.summaryText,
                courseUrl = fallbackCourseUrl,
                startDateMillis = courseEntity?.startDateMillis,
                endDateMillis = courseEntity?.endDateMillis,
                syncedAtMillis = courseEntity?.syncedAtMillis,
                sections = sectionWithItems,
                forumPosts = coursePosts,
                tasks = courseTasks,
                materials = courseMaterials
            )
        }

        val now = System.currentTimeMillis()
        val filtered = TaskFilterSorter.filterAndSort(
            tasks = visibleTasks,
            filter = filter,
            nowMillis = now,
            dueSoonWindowHours = settings.dueSoonHours,
            hideCompleted = settings.hideCompletedTasks,
            hiddenCourses = settings.hiddenCourses
        )
        val courses = TaskFilterSorter.extractDistinctCourses(visibleTasks)
        var pending = 0
        var overdue = 0
        var dueSoon = 0
        var completed = 0
        visibleTasks.forEach { t ->
            when (TaskFilterSorter.computeUrgency(t, now, settings.dueSoonHours)) {
                TaskUrgency.COMPLETED -> completed++
                TaskUrgency.OVERDUE -> {
                    pending++
                    overdue++
                }
                TaskUrgency.DUE_SOON -> {
                    pending++
                    dueSoon++
                }
                TaskUrgency.UPCOMING, TaskUrgency.DATE_PENDING -> pending++
            }
        }

        MainUiState(
            allTasks = visibleTasks,
            filteredTasks = filtered,
            allMaterials = visibleMaterials,
            semesterCoursePortals = semesterCoursePortals,
            availableCourses = courses,
            allCoursesForSelection = allCoursesForSelection,
            filterState = filter,
            pendingCount = pending,
            overdueCount = overdue,
            dueSoonCount = dueSoon,
            completedCount = completed,
            settings = settings,
            moodleConfig = moodleCfg,
            moodleSyncStatus = moodleStatus,
            isRefreshing = refreshing
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MainUiState()
        )

    // --- Filter Actions ---
    fun setCourseFilter(course: String?) {
        filterState.update { it.copy(courseFilter = course) }
    }

    fun setCategoryFilter(category: TaskCategory?) {
        filterState.update { it.copy(categoryFilter = category) }
    }

    fun setSourceFilter(source: TaskSource?) {
        filterState.update { it.copy(sourceFilter = source) }
    }

    fun setCompletionFilter(completion: CompletionFilter) {
        filterState.update { it.copy(completionFilter = completion) }
    }

    fun setSearchQuery(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun clearFilters() {
        filterState.value = TaskFilterState()
    }

    // --- Task CRUD ---
    fun toggleTaskCompletion(task: TodoTaskEntity) {
        viewModelScope.launch {
            repository.toggleTaskCompletion(task.id, !task.isCompleted)
        }
    }

    fun addManualTask(
        title: String,
        category: TaskCategory,
        courseName: String?,
        dueEpochMillis: Long?,
        isDatePending: Boolean,
        notes: String?
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addManualTask(title, category, courseName, dueEpochMillis, isDatePending, notes)
        }
    }

    fun updateManualTask(
        existing: TodoTaskEntity,
        title: String,
        category: TaskCategory,
        courseName: String?,
        dueEpochMillis: Long?,
        isDatePending: Boolean,
        notes: String?
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.updateManualTask(existing, title, category, courseName, dueEpochMillis, isDatePending, notes)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
        }
    }

    // --- Moodle Sync & Account Actions ---
    fun syncNow() {
        viewModelScope.launch {
            isRefreshing.value = true
            try {
                val mCfg = prefs.moodleConfig.first()
                if (!mCfg.isConfigured) {
                    _toastEvents.emit(UiToastEvent.MoodleNotConfigured)
                } else {
                    repository.syncMoodle()
                        .onSuccess { s ->
                            _toastEvents.emit(UiToastEvent.SyncSuccess("Moodle", s.fetchedCount, s.mergedCount))
                        }
                        .onFailure { e ->
                            _toastEvents.emit(UiToastEvent.SyncError("Moodle", e.message ?: "Error"))
                        }
                }
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun syncMoodle() {
        viewModelScope.launch {
            isRefreshing.value = true
            try {
                repository.syncMoodle()
                    .onSuccess { s ->
                        _toastEvents.emit(UiToastEvent.SyncSuccess("Moodle", s.fetchedCount, s.mergedCount))
                    }
                    .onFailure { e ->
                        _toastEvents.emit(UiToastEvent.SyncError("Moodle", e.message ?: "Connection failed"))
                    }
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun configureMoodleWithToken(baseUrl: String, token: String) {
        viewModelScope.launch {
            isRefreshing.value = true
            try {
                val normalized = runCatching { MoodleApiClient.normalizeHttpsUrl(baseUrl) }
                    .getOrElse {
                        _toastEvents.emit(UiToastEvent.SyncError("Moodle", it.message ?: "Invalid URL"))
                        return@launch
                    }
                prefs.saveMoodleConfig(normalized, token, normalized)
                repository.syncMoodle()
                    .onSuccess { s ->
                        _toastEvents.emit(UiToastEvent.SyncSuccess("Moodle", s.fetchedCount, s.mergedCount))
                    }
                    .onFailure { e ->
                        _toastEvents.emit(UiToastEvent.SyncError("Moodle", e.message ?: "Verification failed"))
                    }
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun configureMoodleWithCredentials(baseUrl: String, username: String, password: String) {
        viewModelScope.launch {
            isRefreshing.value = true
            try {
                val tokenRes = moodleClient.requestTokenWithCredentials(baseUrl, username, password)
                tokenRes.onSuccess { token ->
                    val normalized = MoodleApiClient.normalizeHttpsUrl(baseUrl)
                    prefs.saveMoodleConfig(normalized, token, username)
                    repository.syncMoodle()
                        .onSuccess { s ->
                            _toastEvents.emit(UiToastEvent.SyncSuccess("Moodle", s.fetchedCount, s.mergedCount))
                        }
                        .onFailure { e ->
                            _toastEvents.emit(UiToastEvent.SyncError("Moodle", e.message ?: "Sync failed"))
                        }
                }.onFailure { e ->
                    _toastEvents.emit(UiToastEvent.SyncError("Moodle", e.message ?: "Login failed"))
                }
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun disconnectMoodle() {
        viewModelScope.launch {
            prefs.disconnectMoodle()
        }
    }

    private var pendingMoodleBaseUrl: String? = null

    fun setPendingMoodleUrl(rawUrl: String) {
        pendingMoodleBaseUrl = runCatching { MoodleApiClient.normalizeHttpsUrl(rawUrl) }.getOrNull()
    }

    fun handleOAuthRedirectUri(uri: Uri) {
        if (uri.scheme != "campusflow") return
        val fullUri = uri.toString()
        if (fullUri.contains("token=", ignoreCase = true)) {
            val extractedToken = MoodleApiClient.extractTokenFromLaunchRedirect(fullUri)
            val baseUrl = pendingMoodleBaseUrl ?: uiState.value.moodleConfig.baseUrl
            if (!extractedToken.isNullOrBlank() && baseUrl.isNotBlank()) {
                configureMoodleWithToken(baseUrl, extractedToken)
            }
        }
    }

    // --- Settings Actions ---
    fun toggleLightDarkMode(currentlyDark: Boolean) {
        viewModelScope.launch {
            repository.setColorMode(if (currentlyDark) ColorMode.LIGHT else ColorMode.DARK)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun setUiStyle(style: UiStyle) {
        viewModelScope.launch { repository.setUiStyle(style) }
    }

    fun setColorMode(mode: ColorMode) {
        viewModelScope.launch { repository.setColorMode(mode) }
    }

    fun setColorPalette(palette: ColorPalette) {
        viewModelScope.launch { repository.setColorPalette(palette) }
    }

    fun setCustomButtonColor(argb: Long) {
        viewModelScope.launch { repository.setCustomButtonColor(argb) }
    }

    fun setCourseVisibleInSemester(courseLabel: String, visible: Boolean) {
        viewModelScope.launch { repository.setCourseVisibleInSemester(courseLabel, visible) }
    }

    fun showAllSemesterCourses() {
        viewModelScope.launch { repository.showAllSemesterCourses() }
    }

    fun setGlassAutoAdjust(auto: Boolean) {
        viewModelScope.launch { repository.setGlassAutoAdjust(auto) }
    }

    fun setGlassIntensity(intensity: Float) {
        viewModelScope.launch { repository.setGlassIntensity(intensity) }
    }

    fun setBackgroundPreset(preset: BackgroundPreset) {
        viewModelScope.launch { repository.setBackgroundPreset(preset) }
    }

    fun setCustomBackgroundDim(dim: Float) {
        viewModelScope.launch { repository.setCustomBackgroundDim(dim) }
    }

    fun setCornerRadiusDp(radiusDp: Float) {
        viewModelScope.launch { repository.setCornerRadiusDp(radiusDp) }
    }

    fun setCompactMode(compact: Boolean) {
        viewModelScope.launch { repository.setCompactMode(compact) }
    }

    fun setCollapseNavOnScroll(collapse: Boolean) {
        viewModelScope.launch { repository.setCollapseNavOnScroll(collapse) }
    }

    fun setShowCoursesTabInBottomNav(show: Boolean) {
        viewModelScope.launch { repository.setShowCoursesTabInBottomNav(show) }
    }

    fun setShowTaskNotesPreview(show: Boolean) {
        viewModelScope.launch { repository.setShowTaskNotesPreview(show) }
    }

    fun importCustomBackgroundImage(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    val destFile = File(app.filesDir, "custom_background_${System.currentTimeMillis()}.jpg")
                    app.filesDir.listFiles()?.forEach { f ->
                        if (f.name.startsWith("custom_background_") && f.name != destFile.name) {
                            f.delete()
                        }
                    }
                    val maxDim = 1920
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        BitmapFactory.decodeStream(input, null, bounds)
                    }
                    var sampleSize = 1
                    val srcW = bounds.outWidth
                    val srcH = bounds.outHeight
                    if (srcW > maxDim || srcH > maxDim) {
                        var halfW = srcW / 2
                        var halfH = srcH / 2
                        while (halfW / sampleSize >= maxDim || halfH / sampleSize >= maxDim) {
                            sampleSize *= 2
                        }
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        val decoded = BitmapFactory.decodeStream(input, null, decodeOpts)
                        if (decoded != null) {
                            val w = decoded.width
                            val h = decoded.height
                            val scaled = if (w > maxDim || h > maxDim) {
                                val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
                                Bitmap.createScaledBitmap(
                                    decoded,
                                    (w * ratio).toInt().coerceAtLeast(1),
                                    (h * ratio).toInt().coerceAtLeast(1),
                                    true
                                ).also { if (it !== decoded) decoded.recycle() }
                            } else {
                                decoded
                            }
                            FileOutputStream(destFile).use { out ->
                                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                            }
                            scaled.recycle()
                            destFile.absolutePath
                        } else {
                            null
                        }
                    }
                }.getOrNull()
            }
            if (savedPath != null) {
                repository.setCustomBackgroundImage(savedPath)
            }
        }
    }

    fun clearCustomBackgroundImage() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                getApplication<Application>().filesDir.listFiles()?.forEach { f ->
                    if (f.name.startsWith("custom_background_")) f.delete()
                }
            }
            repository.setCustomBackgroundImage(null)
        }
    }

    fun setAutoSync(enabled: Boolean, intervalHours: Int) {
        viewModelScope.launch {
            repository.setAutoSync(enabled, intervalHours)
            val wifiOnly = uiState.value.settings.syncOnWifiOnly
            SyncWorker.schedule(getApplication(), enabled, intervalHours, wifiOnly)
        }
    }

    fun setSyncOnWifiOnly(wifiOnly: Boolean) {
        viewModelScope.launch {
            repository.setSyncOnWifiOnly(wifiOnly)
            val s = uiState.value.settings
            SyncWorker.schedule(getApplication(), s.autoSyncEnabled, s.syncIntervalHours, wifiOnly)
        }
    }

    fun setDueSoonHours(hours: Int) {
        viewModelScope.launch { repository.setDueSoonHours(hours) }
    }

    fun setHideCompletedTasks(hide: Boolean) {
        viewModelScope.launch { repository.setHideCompletedTasks(hide) }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            val removed = repository.clearCompletedTasks()
            _toastEvents.emit(UiToastEvent.ClearedCompleted(removed))
        }
    }
}
