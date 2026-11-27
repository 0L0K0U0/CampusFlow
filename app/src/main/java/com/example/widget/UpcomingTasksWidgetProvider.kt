package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.data.model.TaskUrgency
import com.example.domain.TaskFilterSorter
import com.example.domain.courseDisplayLabel
import com.example.ui.i18n.DateTimeFormatterUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class UpcomingTasksWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    companion object {
        fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            if (appWidgetIds.isEmpty()) return
            val appContext = context.applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                val snapshot = WidgetDataLoader.load(appContext)
                appWidgetIds.forEach { appWidgetId ->
                    val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                    val maxHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 0
                    val maxRows = maxRowsForWidgetHeightDp(maxHeightDp, defaultRows = 4)
                    val views = buildRemoteViews(appContext, snapshot, appWidgetId, maxRows)
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }

        fun buildRemoteViews(
            context: Context,
            snapshot: WidgetSnapshot,
            appWidgetId: Int,
            maxRows: Int = 4
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_upcoming_tasks)
            val theme = snapshot.theme
            val strings = snapshot.strings

            // Card surface & border
            views.setInt(R.id.widget_bg_image, "setColorFilter", theme.cardBackgroundArgb)
            views.setInt(R.id.widget_border_image, "setColorFilter", theme.borderArgb)

            // Header title & count pill
            views.setTextViewText(R.id.widget_title, strings.widgetUpcomingTitle)
            views.setTextColor(R.id.widget_title, theme.textPrimaryArgb)
            views.setTextViewText(R.id.widget_count_pill_text, strings.widgetPendingBadge(snapshot.pendingCount))
            views.setTextColor(R.id.widget_count_pill_text, theme.onAccentArgb)
            views.setInt(R.id.widget_count_pill_bg, "setColorFilter", theme.accentArgb)

            // Sync & Quick Add buttons
            views.setInt(R.id.widget_sync_btn_bg, "setColorFilter", theme.softChipBgArgb)
            views.setInt(R.id.widget_sync_btn_icon, "setColorFilter", theme.softChipTextArgb)
            views.setInt(R.id.widget_add_btn_bg, "setColorFilter", theme.accentArgb)
            views.setInt(R.id.widget_add_btn_icon, "setColorFilter", theme.onAccentArgb)

            views.setOnClickPendingIntent(
                R.id.widget_header,
                WidgetIntents.openMainPendingIntent(
                    context = context,
                    destination = WidgetIntents.DEST_TASKS,
                    requestCode = 1100 + appWidgetId
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_sync_btn,
                WidgetIntents.syncPendingIntent(
                    context = context,
                    isMoodleConfigured = snapshot.isMoodleConfigured,
                    requestCode = 1200 + appWidgetId
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_add_btn,
                WidgetIntents.openMainPendingIntent(
                    context = context,
                    destination = WidgetIntents.DEST_QUICK_ADD,
                    requestCode = 1300 + appWidgetId
                )
            )

            views.removeAllViews(R.id.widget_items_container)
            val visibleItems = snapshot.upcomingTasks.take(maxRows)
            if (visibleItems.isEmpty()) {
                views.setViewVisibility(R.id.widget_items_container, View.GONE)
                views.setViewVisibility(R.id.widget_empty_view, View.VISIBLE)
                views.setInt(R.id.widget_empty_icon, "setColorFilter", theme.successArgb)
                views.setTextViewText(R.id.widget_empty_title, strings.widgetEmptyTasksTitle)
                views.setTextColor(R.id.widget_empty_title, theme.textPrimaryArgb)
                views.setTextViewText(R.id.widget_empty_subtitle, strings.widgetEmptyTasksBody)
                views.setTextColor(R.id.widget_empty_subtitle, theme.textSecondaryArgb)
                views.setOnClickPendingIntent(
                    R.id.widget_empty_view,
                    WidgetIntents.openMainPendingIntent(
                        context = context,
                        destination = WidgetIntents.DEST_QUICK_ADD,
                        requestCode = 1400 + appWidgetId
                    )
                )
            } else {
                views.setViewVisibility(R.id.widget_items_container, View.VISIBLE)
                views.setViewVisibility(R.id.widget_empty_view, View.GONE)

                visibleItems.forEachIndexed { index, task ->
                    val row = RemoteViews(context.packageName, R.layout.widget_task_row)
                    val urgency = TaskFilterSorter.computeUrgency(
                        task = task,
                        nowMillis = snapshot.nowMillis,
                        dueSoonWindowHours = snapshot.settings.dueSoonHours
                    )
                    val badgeColor = urgencyBadgeColor(urgency, theme)
                    val badgeText = DateTimeFormatterUtil.formatRelativeUrgency(
                        dueEpochMillis = task.dueEpochMillis,
                        urgency = urgency,
                        strings = strings,
                        nowMillis = snapshot.nowMillis
                    )
                    val dueStr = DateTimeFormatterUtil.formatDueDateTime(
                        epochMillis = task.dueEpochMillis,
                        isDatePending = task.isDatePending,
                        strings = strings
                    )
                    val courseStr = task.courseDisplayLabel() ?: strings.categoryLabel(task.category)
                    val subtitle = "$courseStr · $dueStr"

                    row.setInt(R.id.widget_row_bg, "setColorFilter", theme.rowBackgroundArgb)
                    row.setImageViewResource(
                        R.id.widget_item_check,
                        if (task.isCompleted) R.drawable.ic_widget_check_on else R.drawable.ic_widget_check_off
                    )
                    row.setInt(
                        R.id.widget_item_check,
                        "setColorFilter",
                        if (task.isCompleted) theme.successArgb else badgeColor
                    )
                    row.setTextViewText(R.id.widget_item_title, task.title)
                    row.setTextColor(R.id.widget_item_title, theme.textPrimaryArgb)
                    row.setTextViewText(R.id.widget_item_subtitle, subtitle)
                    row.setTextColor(R.id.widget_item_subtitle, theme.textSecondaryArgb)

                    row.setInt(R.id.widget_item_badge_bg, "setColorFilter", badgeColor)
                    row.setTextViewText(
                        R.id.widget_item_badge_text,
                        badgeText
                    )
                    val badgeTextColor = if (urgency == TaskUrgency.UPCOMING) theme.onAccentArgb else 0xFFFFFFFF.toInt()
                    row.setTextColor(R.id.widget_item_badge_text, badgeTextColor)

                    val reqBase = 10_000 + (appWidgetId * 20) + index
                    row.setOnClickPendingIntent(
                        R.id.widget_item_check,
                        WidgetIntents.toggleTaskPendingIntent(
                            context = context,
                            taskId = task.id,
                            completed = !task.isCompleted,
                            requestCode = reqBase
                        )
                    )
                    row.setOnClickPendingIntent(
                        R.id.widget_item_body,
                        WidgetIntents.openMainPendingIntent(
                            context = context,
                            destination = WidgetIntents.DEST_TASK_DETAIL,
                            taskId = task.id,
                            requestCode = reqBase + 5_000
                        )
                    )
                    views.addView(R.id.widget_items_container, row)
                }
            }
            return views
        }
    }
}
