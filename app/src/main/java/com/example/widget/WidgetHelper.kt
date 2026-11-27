package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.util.Log
import androidx.core.graphics.ColorUtils
import com.example.CampusFlowApp
import com.example.MainActivity
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.model.ColorMode
import com.example.data.model.ColorPalette
import com.example.data.model.CompletionFilter
import com.example.data.model.CourseMaterialEntity
import com.example.data.model.TaskUrgency
import com.example.data.model.TodoTaskEntity
import com.example.domain.CalendarHelper
import com.example.domain.TaskFilterSorter
import com.example.domain.TaskFilterState
import com.example.domain.courseDisplayLabel
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.DateTimeFormatterUtil
import com.example.ui.i18n.resolveEffectiveLanguage
import com.example.ui.i18n.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

object WidgetIntents {
    const val EXTRA_WIDGET_DESTINATION = "extra_widget_destination"
    const val EXTRA_TASK_ID = "extra_widget_task_id"

    const val DEST_TASKS = "tasks"
    const val DEST_CALENDAR = "calendar"
    const val DEST_QUICK_ADD = "quick_add"
    const val DEST_TASK_DETAIL = "task_detail"
    const val DEST_SETTINGS_SYNC = "settings_sync"

    const val ACTION_TOGGLE_TASK = "com.example.widget.ACTION_TOGGLE_TASK"
    const val ACTION_WIDGET_SYNC = "com.example.widget.ACTION_WIDGET_SYNC"

    fun openMainPendingIntent(
        context: Context,
        destination: String,
        taskId: String? = null,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_DESTINATION, destination)
            if (!taskId.isNullOrBlank()) {
                putExtra(EXTRA_TASK_ID, taskId)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun toggleTaskPendingIntent(
        context: Context,
        taskId: String,
        completed: Boolean,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = ACTION_TOGGLE_TASK
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra("extra_target_completed", completed)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun syncPendingIntent(
        context: Context,
        isMoodleConfigured: Boolean,
        requestCode: Int
    ): PendingIntent {
        if (!isMoodleConfigured) {
            return openMainPendingIntent(context, DEST_SETTINGS_SYNC, requestCode = requestCode)
        }
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = ACTION_WIDGET_SYNC
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

data class WidgetThemeColors(
    val isDark: Boolean,
    val cardBackgroundArgb: Int,
    val borderArgb: Int,
    val rowBackgroundArgb: Int,
    val textPrimaryArgb: Int,
    val textSecondaryArgb: Int,
    val accentArgb: Int,
    val onAccentArgb: Int,
    val softChipBgArgb: Int,
    val softChipTextArgb: Int,
    val overdueArgb: Int,
    val dueSoonArgb: Int,
    val upcomingArgb: Int,
    val successArgb: Int
)

sealed interface TodayOverviewEntry {
    data class DueTaskEntry(val task: TodoTaskEntity, val urgency: TaskUrgency) : TodayOverviewEntry
    data class MaterialEntry(val material: CourseMaterialEntity) : TodayOverviewEntry
}

data class WidgetSnapshot(
    val strings: AppStrings,
    val settings: UserSettings,
    val theme: WidgetThemeColors,
    val isMoodleConfigured: Boolean,
    val nowMillis: Long,
    val pendingCount: Int,
    val overdueCount: Int,
    val dueSoonCount: Int,
    val upcomingTasks: List<TodoTaskEntity>,
    val nextUrgentTask: TodoTaskEntity?,
    val todayEntries: List<TodayOverviewEntry>,
    val todayWeekNumber: Int,
    val todayShortDate: String
)

object WidgetThemeResolver {
    fun resolve(context: Context, settings: UserSettings): WidgetThemeColors {
        val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val isDark = when (settings.colorMode) {
            ColorMode.LIGHT -> false
            ColorMode.DARK -> true
            ColorMode.FOLLOW_SYSTEM -> nightMask == Configuration.UI_MODE_NIGHT_YES
        }

        val accentArgb: Int = when (settings.colorPalette) {
            ColorPalette.ACADEMIC -> if (isDark) 0xFF818CF8.toInt() else 0xFF4F46E5.toInt()
            ColorPalette.MACARON -> if (isDark) 0xFFF78DA7.toInt() else 0xFFEC6D92.toInt()
            ColorPalette.CUSTOM -> {
                val raw = settings.customButtonColorArgb.toInt()
                if (isDark) {
                    val hsl = FloatArray(3)
                    ColorUtils.colorToHSL(raw, hsl)
                    ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1], hsl[2].coerceAtLeast(0.62f)))
                } else {
                    val hsl = FloatArray(3)
                    ColorUtils.colorToHSL(raw, hsl)
                    ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1], hsl[2].coerceIn(0.28f, 0.70f)))
                }
            }
        }

        val onAccentArgb = if (ColorUtils.calculateLuminance(accentArgb) > 0.44) {
            0xFF10172A.toInt()
        } else {
            Color.WHITE
        }

        val cardBg = if (isDark) 0xF2111827.toInt() else 0xF7FFFFFF.toInt()
        val rowBg = if (isDark) 0xFF1E293B.toInt() else 0xFFF3F6FB.toInt()
        val softChipBg = ColorUtils.blendARGB(rowBg, accentArgb, if (isDark) 0.25f else 0.14f)

        return WidgetThemeColors(
            isDark = isDark,
            cardBackgroundArgb = cardBg,
            borderArgb = if (isDark) 0x44FFFFFF.toInt() else 0x2664748B.toInt(),
            rowBackgroundArgb = rowBg,
            textPrimaryArgb = if (isDark) 0xFFF1F5F9.toInt() else 0xFF10172A.toInt(),
            textSecondaryArgb = if (isDark) 0xFF94A3B8.toInt() else 0xFF64748B.toInt(),
            accentArgb = accentArgb,
            onAccentArgb = onAccentArgb,
            softChipBgArgb = softChipBg,
            softChipTextArgb = if (isDark) 0xFFE2E8F0.toInt() else 0xFF1E293B.toInt(),
            overdueArgb = if (isDark) 0xFFF87171.toInt() else 0xFFDC2626.toInt(),
            dueSoonArgb = if (isDark) 0xFFFBBF24.toInt() else 0xFFD97706.toInt(),
            upcomingArgb = accentArgb,
            successArgb = if (isDark) 0xFF34D399.toInt() else 0xFF059669.toInt()
        )
    }
}

object WidgetDataLoader {
    suspend fun load(context: Context): WidgetSnapshot {
        val app = context.applicationContext as? CampusFlowApp
        val db = app?.container?.database ?: AppDatabase.build(context.applicationContext)
        val prefs = app?.container?.preferencesRepository ?: PreferencesRepository(context.applicationContext)

        val settings = prefs.userSettings.first()
        val moodleConfig = prefs.moodleConfig.first()
        val rawTasks = db.todoDao().getAllTasksOnce()
        val rawMaterials = db.courseMaterialDao().getAllMaterialsOnce()

        val now = System.currentTimeMillis()
        val effectiveLang = resolveEffectiveLanguage(settings.language)
        val strings = stringsFor(effectiveLang)
        val theme = WidgetThemeResolver.resolve(context, settings)

        val visibleTasks = TaskFilterSorter.filterVisibleTasksBySemester(rawTasks, settings.hiddenCourses)
        val visibleMaterials = TaskFilterSorter.filterVisibleMaterialsBySemester(rawMaterials, settings.hiddenCourses)

        val upcomingTasks = TaskFilterSorter.filterAndSort(
            tasks = visibleTasks,
            filter = TaskFilterState(completionFilter = CompletionFilter.INCOMPLETE),
            nowMillis = now,
            dueSoonWindowHours = settings.dueSoonHours,
            hideCompleted = true,
            hiddenCourses = settings.hiddenCourses
        )

        var overdueCount = 0
        var dueSoonCount = 0
        upcomingTasks.forEach { task ->
            when (TaskFilterSorter.computeUrgency(task, now, settings.dueSoonHours)) {
                TaskUrgency.OVERDUE -> overdueCount++
                TaskUrgency.DUE_SOON -> dueSoonCount++
                else -> {}
            }
        }

        val nextUrgent = upcomingTasks.firstOrNull { !it.isDatePending && it.dueEpochMillis != null }
            ?: upcomingTasks.firstOrNull()

        val todayStart = CalendarHelper.startOfDayMillis(now)
        val todayEnd = CalendarHelper.endOfDayMillis(now)

        val todayOrOverdueTasks = upcomingTasks.filter { task ->
            val due = task.dueEpochMillis
            due != null && !task.isDatePending && due <= todayEnd
        }

        val todayUploads = visibleMaterials.filter { it.uploadedAtMillis in todayStart..todayEnd }
        val materialHighlights = if (todayUploads.isNotEmpty()) {
            todayUploads.take(4)
        } else {
            visibleMaterials.take(3)
        }

        val combinedTodayEntries = buildList {
            todayOrOverdueTasks.forEach { task ->
                add(
                    TodayOverviewEntry.DueTaskEntry(
                        task = task,
                        urgency = TaskFilterSorter.computeUrgency(task, now, settings.dueSoonHours)
                    )
                )
            }
            materialHighlights.forEach { material ->
                add(TodayOverviewEntry.MaterialEntry(material))
            }
        }

        return WidgetSnapshot(
            strings = strings,
            settings = settings,
            theme = theme,
            isMoodleConfigured = moodleConfig.isConfigured,
            nowMillis = now,
            pendingCount = upcomingTasks.size,
            overdueCount = overdueCount,
            dueSoonCount = dueSoonCount,
            upcomingTasks = upcomingTasks,
            nextUrgentTask = nextUrgent,
            todayEntries = combinedTodayEntries,
            todayWeekNumber = CalendarHelper.weekNumber(now),
            todayShortDate = DateTimeFormatterUtil.formatShortDate(now, strings)
        )
    }
}

object WidgetUpdater {
    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            val manager = AppWidgetManager.getInstance(appContext)
            val upcomingIds = manager.getAppWidgetIds(
                ComponentName(appContext, UpcomingTasksWidgetProvider::class.java)
            )
            if (upcomingIds.isNotEmpty()) {
                UpcomingTasksWidgetProvider.updateWidgets(appContext, manager, upcomingIds)
            }

            val countdownIds = manager.getAppWidgetIds(
                ComponentName(appContext, DeadlineCountdownWidgetProvider::class.java)
            )
            if (countdownIds.isNotEmpty()) {
                DeadlineCountdownWidgetProvider.updateWidgets(appContext, manager, countdownIds)
            }

            val todayIds = manager.getAppWidgetIds(
                ComponentName(appContext, TodayOverviewWidgetProvider::class.java)
            )
            if (todayIds.isNotEmpty()) {
                TodayOverviewWidgetProvider.updateWidgets(appContext, manager, todayIds)
            }
        }.onFailure { err ->
            Log.w("WidgetUpdater", "Failed to refresh app widgets", err)
        }
    }
}

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent.action
        val taskId = intent.getStringExtra(WidgetIntents.EXTRA_TASK_ID)
        val targetCompleted = intent.getBooleanExtra("extra_target_completed", true)

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = appContext as? CampusFlowApp
                when (action) {
                    WidgetIntents.ACTION_TOGGLE_TASK -> {
                        if (!taskId.isNullOrBlank()) {
                            if (app != null) {
                                app.container.todoRepository.toggleTaskCompletion(taskId, targetCompleted)
                            } else {
                                val db = AppDatabase.build(appContext)
                                val now = System.currentTimeMillis()
                                db.todoDao().updateCompletion(
                                    id = taskId,
                                    isCompleted = targetCompleted,
                                    completedAtMillis = if (targetCompleted) now else null,
                                    updatedAtMillis = now
                                )
                            }
                        }
                    }

                    WidgetIntents.ACTION_WIDGET_SYNC -> {
                        withTimeoutOrNull(8_500L) {
                            app?.container?.todoRepository?.syncMoodle()
                        }
                    }
                }
                WidgetUpdater.refreshAll(appContext)
            } catch (e: Exception) {
                Log.w("WidgetActionReceiver", "Widget action $action failed", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

internal fun urgencyBadgeColor(urgency: TaskUrgency, theme: WidgetThemeColors): Int {
    return when (urgency) {
        TaskUrgency.OVERDUE -> theme.overdueArgb
        TaskUrgency.DUE_SOON -> theme.dueSoonArgb
        TaskUrgency.UPCOMING -> theme.upcomingArgb
        TaskUrgency.DATE_PENDING -> theme.textSecondaryArgb
        TaskUrgency.COMPLETED -> theme.successArgb
    }
}

internal fun maxRowsForWidgetHeightDp(heightDp: Int, defaultRows: Int): Int {
    return when {
        heightDp <= 0 -> defaultRows
        heightDp < 150 -> 2
        heightDp < 210 -> 3
        heightDp < 270 -> 4
        else -> 5
    }
}
