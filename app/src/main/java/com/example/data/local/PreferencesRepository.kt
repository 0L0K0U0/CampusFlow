package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundPreset
import com.example.data.model.ColorMode
import com.example.data.model.ColorPalette
import com.example.data.model.SourceSyncStatus
import com.example.data.model.SyncState
import com.example.data.model.TaskSource
import com.example.data.model.UiStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.WeakHashMap

private object DataStoreRegistry {
    private val stores = WeakHashMap<Context, DataStore<Preferences>>()

    fun getOrCreate(context: Context): DataStore<Preferences> {
        val appCtx = context.applicationContext ?: context
        return synchronized(this) {
            stores.getOrPut(appCtx) {
                PreferenceDataStoreFactory.create {
                    appCtx.preferencesDataStoreFile("campusflow_prefs")
                }
            }
        }
    }
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.FOLLOW_SYSTEM,
    val uiStyle: UiStyle = UiStyle.GLASS,
    val colorMode: ColorMode = ColorMode.LIGHT,
    val colorPalette: ColorPalette = ColorPalette.MACARON,
    val customButtonColorArgb: Long = 0xFF6366F1L,
    val glassAutoAdjust: Boolean = true,
    val glassIntensity: Float = 0.50f,
    val cornerRadiusDp: Float = 28f,
    val backgroundPreset: BackgroundPreset = BackgroundPreset.AURORA,
    val customBackgroundPath: String? = null,
    val customBackgroundDim: Float = 0.30f,
    val compactMode: Boolean = false,
    val collapseNavOnScroll: Boolean = true,
    val showTaskNotesPreview: Boolean = false,
    val autoSyncEnabled: Boolean = true,
    val syncIntervalHours: Int = 2,
    val syncOnWifiOnly: Boolean = false,
    val dueSoonHours: Int = 48,
    val hideCompletedTasks: Boolean = false,
    val hiddenCourses: Set<String> = emptySet(),
    val showCoursesTabInBottomNav: Boolean = true
)

data class MoodleConfig(
    val baseUrl: String = "",
    val token: String = "",
    val accountLabel: String = ""
) {
    val isConfigured: Boolean get() = baseUrl.isNotBlank() && token.isNotBlank()
}

class PreferencesRepository(private val context: Context) {
    private val dataStore: DataStore<Preferences>
        get() = DataStoreRegistry.getOrCreate(context)

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val UI_STYLE = stringPreferencesKey("ui_style")
        val COLOR_MODE = stringPreferencesKey("color_mode")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val CUSTOM_BUTTON_COLOR_ARGB = longPreferencesKey("custom_button_color_argb")
        val GLASS_AUTO_ADJUST = booleanPreferencesKey("glass_auto_adjust")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val CORNER_RADIUS_DP = floatPreferencesKey("corner_radius_dp")
        val BACKGROUND_PRESET = stringPreferencesKey("background_preset")
        val CUSTOM_BG_PATH = stringPreferencesKey("custom_bg_path")
        val CUSTOM_BG_DIM = floatPreferencesKey("custom_bg_dim")
        val COMPACT_MODE = booleanPreferencesKey("compact_mode")
        val COLLAPSE_NAV_ON_SCROLL = booleanPreferencesKey("collapse_nav_on_scroll")
        val SHOW_TASK_NOTES_PREVIEW = booleanPreferencesKey("show_task_notes_preview")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync_enabled")
        val SYNC_INTERVAL_HOURS = intPreferencesKey("sync_interval_hours")
        val SYNC_WIFI_ONLY = booleanPreferencesKey("sync_wifi_only")
        val DUE_SOON_HOURS = intPreferencesKey("due_soon_hours")
        val HIDE_COMPLETED_TASKS = booleanPreferencesKey("hide_completed_tasks")
        val HIDDEN_SEMESTER_COURSES = stringSetPreferencesKey("hidden_semester_courses")
        val SHOW_COURSES_TAB_IN_NAV = booleanPreferencesKey("show_courses_tab_in_nav")
        val KNOWN_MOODLE_COURSES = stringSetPreferencesKey("known_moodle_courses")
        val LEGACY_HAS_SEEDED_DEMO = booleanPreferencesKey("has_seeded_demo")

        val MOODLE_BASE_URL = stringPreferencesKey("moodle_base_url")
        val MOODLE_TOKEN = stringPreferencesKey("moodle_token")
        val MOODLE_USER_NAME = stringPreferencesKey("moodle_user_name")

        val MOODLE_SYNC_STATE = stringPreferencesKey("moodle_sync_state")
        val MOODLE_LAST_SYNC = longPreferencesKey("moodle_last_sync")
        val MOODLE_SYNC_COUNT = intPreferencesKey("moodle_sync_count")
        val MOODLE_MERGED_COUNT = intPreferencesKey("moodle_merged_count")
        val MOODLE_SYNC_ERROR = stringPreferencesKey("moodle_sync_error")
    }

    val userSettings: Flow<UserSettings> = dataStore.data.map { prefs ->
        UserSettings(
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                ?: AppLanguage.FOLLOW_SYSTEM,
            uiStyle = prefs[Keys.UI_STYLE]?.let { runCatching { UiStyle.valueOf(it) }.getOrNull() }
                ?: UiStyle.GLASS,
            colorMode = prefs[Keys.COLOR_MODE]?.let { runCatching { ColorMode.valueOf(it) }.getOrNull() }
                ?: ColorMode.LIGHT,
            colorPalette = prefs[Keys.COLOR_PALETTE]?.let { runCatching { ColorPalette.valueOf(it) }.getOrNull() }
                ?: ColorPalette.MACARON,
            customButtonColorArgb = prefs[Keys.CUSTOM_BUTTON_COLOR_ARGB] ?: 0xFF6366F1L,
            glassAutoAdjust = prefs[Keys.GLASS_AUTO_ADJUST] ?: true,
            glassIntensity = (prefs[Keys.GLASS_INTENSITY] ?: 0.50f).coerceIn(0f, 1f),
            cornerRadiusDp = (prefs[Keys.CORNER_RADIUS_DP] ?: 28f).coerceIn(4f, 28f),
            backgroundPreset = prefs[Keys.BACKGROUND_PRESET]?.let {
                runCatching { BackgroundPreset.valueOf(it) }.getOrNull()
            } ?: BackgroundPreset.AURORA,
            customBackgroundPath = prefs[Keys.CUSTOM_BG_PATH]?.takeIf { it.isNotBlank() },
            customBackgroundDim = (prefs[Keys.CUSTOM_BG_DIM] ?: 0.30f).coerceIn(0f, 0.75f),
            compactMode = prefs[Keys.COMPACT_MODE] ?: false,
            collapseNavOnScroll = prefs[Keys.COLLAPSE_NAV_ON_SCROLL] ?: true,
            showTaskNotesPreview = prefs[Keys.SHOW_TASK_NOTES_PREVIEW] ?: false,
            autoSyncEnabled = prefs[Keys.AUTO_SYNC] ?: true,
            syncIntervalHours = prefs[Keys.SYNC_INTERVAL_HOURS] ?: 2,
            syncOnWifiOnly = prefs[Keys.SYNC_WIFI_ONLY] ?: false,
            dueSoonHours = prefs[Keys.DUE_SOON_HOURS] ?: 48,
            hideCompletedTasks = prefs[Keys.HIDE_COMPLETED_TASKS] ?: false,
            hiddenCourses = prefs[Keys.HIDDEN_SEMESTER_COURSES] ?: emptySet(),
            showCoursesTabInBottomNav = prefs[Keys.SHOW_COURSES_TAB_IN_NAV] ?: true
        )
    }

    val knownMoodleCourses: Flow<Set<String>> = dataStore.data.map { prefs ->
        prefs[Keys.KNOWN_MOODLE_COURSES] ?: emptySet()
    }

    val moodleConfig: Flow<MoodleConfig> = dataStore.data.map { prefs ->
        MoodleConfig(
            baseUrl = prefs[Keys.MOODLE_BASE_URL].orEmpty(),
            token = prefs[Keys.MOODLE_TOKEN].orEmpty(),
            accountLabel = prefs[Keys.MOODLE_USER_NAME].orEmpty()
        )
    }

    val moodleSyncStatus: Flow<SourceSyncStatus> = dataStore.data.map { prefs ->
        val token = prefs[Keys.MOODLE_TOKEN].orEmpty()
        val url = prefs[Keys.MOODLE_BASE_URL].orEmpty()
        SourceSyncStatus(
            source = TaskSource.MOODLE,
            state = prefs[Keys.MOODLE_SYNC_STATE]?.let { runCatching { SyncState.valueOf(it) }.getOrNull() }
                ?: SyncState.IDLE,
            lastSyncEpochMillis = prefs[Keys.MOODLE_LAST_SYNC],
            syncedCount = prefs[Keys.MOODLE_SYNC_COUNT] ?: 0,
            mergedCount = prefs[Keys.MOODLE_MERGED_COUNT] ?: 0,
            errorMessage = prefs[Keys.MOODLE_SYNC_ERROR],
            isConnected = token.isNotBlank() && url.isNotBlank(),
            accountLabel = prefs[Keys.MOODLE_USER_NAME]?.takeIf { it.isNotBlank() } ?: url.takeIf { it.isNotBlank() }
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setUiStyle(style: UiStyle) {
        dataStore.edit { it[Keys.UI_STYLE] = style.name }
    }

    suspend fun setColorMode(mode: ColorMode) {
        dataStore.edit { it[Keys.COLOR_MODE] = mode.name }
    }

    suspend fun setColorPalette(palette: ColorPalette) {
        dataStore.edit { it[Keys.COLOR_PALETTE] = palette.name }
    }

    suspend fun setCustomButtonColor(argb: Long) {
        dataStore.edit {
            it[Keys.CUSTOM_BUTTON_COLOR_ARGB] = argb
            it[Keys.COLOR_PALETTE] = ColorPalette.CUSTOM.name
        }
    }

    suspend fun setGlassAutoAdjust(auto: Boolean) {
        dataStore.edit { it[Keys.GLASS_AUTO_ADJUST] = auto }
    }

    suspend fun setGlassIntensity(intensity: Float) {
        dataStore.edit {
            it[Keys.GLASS_AUTO_ADJUST] = false
            it[Keys.GLASS_INTENSITY] = intensity.coerceIn(0f, 1f)
        }
    }

    suspend fun setBackgroundPreset(preset: BackgroundPreset) {
        dataStore.edit { it[Keys.BACKGROUND_PRESET] = preset.name }
    }

    suspend fun setCustomBackgroundImage(path: String?) {
        dataStore.edit {
            if (path.isNullOrBlank()) {
                it.remove(Keys.CUSTOM_BG_PATH)
                if (it[Keys.BACKGROUND_PRESET] == BackgroundPreset.CUSTOM_PHOTO.name) {
                    it[Keys.BACKGROUND_PRESET] = BackgroundPreset.AURORA.name
                }
            } else {
                it[Keys.CUSTOM_BG_PATH] = path
                it[Keys.BACKGROUND_PRESET] = BackgroundPreset.CUSTOM_PHOTO.name
            }
        }
    }

    suspend fun setCustomBackgroundDim(dim: Float) {
        dataStore.edit { it[Keys.CUSTOM_BG_DIM] = dim.coerceIn(0f, 0.75f) }
    }

    suspend fun setCornerRadiusDp(radiusDp: Float) {
        dataStore.edit { it[Keys.CORNER_RADIUS_DP] = radiusDp.coerceIn(4f, 28f) }
    }

    suspend fun setCompactMode(compact: Boolean) {
        dataStore.edit { it[Keys.COMPACT_MODE] = compact }
    }

    suspend fun setCollapseNavOnScroll(collapse: Boolean) {
        dataStore.edit { it[Keys.COLLAPSE_NAV_ON_SCROLL] = collapse }
    }

    suspend fun setShowTaskNotesPreview(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_TASK_NOTES_PREVIEW] = show }
    }

    suspend fun setAutoSync(enabled: Boolean, intervalHours: Int) {
        dataStore.edit {
            it[Keys.AUTO_SYNC] = enabled
            it[Keys.SYNC_INTERVAL_HOURS] = intervalHours
        }
    }

    suspend fun setSyncOnWifiOnly(wifiOnly: Boolean) {
        dataStore.edit { it[Keys.SYNC_WIFI_ONLY] = wifiOnly }
    }

    suspend fun setDueSoonHours(hours: Int) {
        dataStore.edit { it[Keys.DUE_SOON_HOURS] = hours }
    }

    suspend fun setHideCompletedTasks(hide: Boolean) {
        dataStore.edit { it[Keys.HIDE_COMPLETED_TASKS] = hide }
    }

    suspend fun setCourseVisibleInSemester(courseLabel: String, visible: Boolean) {
        val trimmed = courseLabel.trim()
        if (trimmed.isBlank()) return
        dataStore.edit { prefs ->
            val current = (prefs[Keys.HIDDEN_SEMESTER_COURSES] ?: emptySet())
                .filterNot { it.equals(trimmed, ignoreCase = true) }
                .toMutableSet()
            if (!visible) {
                current.add(trimmed)
            }
            prefs[Keys.HIDDEN_SEMESTER_COURSES] = current
        }
    }

    suspend fun showAllSemesterCourses() {
        dataStore.edit { it.remove(Keys.HIDDEN_SEMESTER_COURSES) }
    }

    suspend fun setShowCoursesTabInBottomNav(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_COURSES_TAB_IN_NAV] = show }
    }

    suspend fun saveKnownMoodleCourses(courses: Set<String>) {
        val cleaned = courses.mapNotNull { it.trim().takeIf { c -> c.isNotBlank() } }.toSet()
        dataStore.edit { it[Keys.KNOWN_MOODLE_COURSES] = cleaned }
    }

    suspend fun clearLegacyDemoStateIfUnconfigured() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_HAS_SEEDED_DEMO)
            val hasMoodleConfig = !prefs[Keys.MOODLE_BASE_URL].isNullOrBlank() &&
                !prefs[Keys.MOODLE_TOKEN].isNullOrBlank()
            if (!hasMoodleConfig) {
                prefs[Keys.MOODLE_SYNC_STATE] = SyncState.IDLE.name
                prefs.remove(Keys.MOODLE_LAST_SYNC)
                prefs.remove(Keys.MOODLE_SYNC_COUNT)
                prefs.remove(Keys.MOODLE_MERGED_COUNT)
                prefs.remove(Keys.MOODLE_SYNC_ERROR)
            }
        }
    }

    suspend fun saveMoodleConfig(baseUrl: String, token: String, accountLabel: String) {
        dataStore.edit {
            it[Keys.MOODLE_BASE_URL] = baseUrl.trim().trimEnd('/')
            it[Keys.MOODLE_TOKEN] = token.trim()
            it[Keys.MOODLE_USER_NAME] = accountLabel.trim()
        }
    }

    suspend fun disconnectMoodle() {
        dataStore.edit {
            it.remove(Keys.MOODLE_BASE_URL)
            it.remove(Keys.MOODLE_TOKEN)
            it.remove(Keys.MOODLE_USER_NAME)
            it[Keys.MOODLE_SYNC_STATE] = SyncState.IDLE.name
            it.remove(Keys.MOODLE_SYNC_ERROR)
        }
    }

    suspend fun updateMoodleSyncStatus(
        state: SyncState,
        lastSyncMillis: Long? = null,
        syncedCount: Int? = null,
        mergedCount: Int? = null,
        errorMessage: String? = null
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.MOODLE_SYNC_STATE] = state.name
            if (lastSyncMillis != null) prefs[Keys.MOODLE_LAST_SYNC] = lastSyncMillis
            if (syncedCount != null) prefs[Keys.MOODLE_SYNC_COUNT] = syncedCount
            if (mergedCount != null) prefs[Keys.MOODLE_MERGED_COUNT] = mergedCount
            if (errorMessage != null) {
                prefs[Keys.MOODLE_SYNC_ERROR] = errorMessage
            } else if (state == SyncState.SUCCESS || state == SyncState.SYNCING) {
                prefs.remove(Keys.MOODLE_SYNC_ERROR)
            }
        }
    }
}
