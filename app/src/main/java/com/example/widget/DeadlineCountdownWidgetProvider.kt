package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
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

class DeadlineCountdownWidgetProvider : AppWidgetProvider() {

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
                    val views = buildRemoteViews(appContext, snapshot, appWidgetId)
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }

        fun buildRemoteViews(
            context: Context,
            snapshot: WidgetSnapshot,
            appWidgetId: Int
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_deadline_countdown)
            val theme = snapshot.theme
            val strings = snapshot.strings

            views.setInt(R.id.widget_bg_image, "setColorFilter", theme.cardBackgroundArgb)
            views.setInt(R.id.widget_border_image, "setColorFilter", theme.borderArgb)

            views.setInt(R.id.widget_add_btn_bg, "setColorFilter", theme.accentArgb)
            views.setInt(R.id.widget_add_btn_icon, "setColorFilter", theme.onAccentArgb)
            views.setOnClickPendingIntent(
                R.id.widget_add_btn,
                WidgetIntents.openMainPendingIntent(
                    context = context,
                    destination = WidgetIntents.DEST_QUICK_ADD,
                    requestCode = 2100 + appWidgetId
                )
            )

            val urgentTask = snapshot.nextUrgentTask
            if (urgentTask == null) {
                views.setInt(R.id.widget_countdown_pill_bg, "setColorFilter", theme.successArgb)
                views.setInt(R.id.widget_countdown_alarm_icon, "setColorFilter", 0xFFFFFFFF.toInt())
                views.setTextViewText(R.id.widget_countdown_pill_text, strings.widgetCountdownTitle)
                views.setTextColor(R.id.widget_countdown_pill_text, 0xFFFFFFFF.toInt())

                views.setTextViewText(R.id.widget_countdown_course, strings.appTitle)
                views.setTextColor(R.id.widget_countdown_course, theme.textSecondaryArgb)
                views.setTextViewText(R.id.widget_countdown_title, strings.widgetCountdownNoDueTitle)
                views.setTextColor(R.id.widget_countdown_title, theme.textPrimaryArgb)
                views.setTextViewText(R.id.widget_countdown_due, strings.widgetCountdownNoDueSubtitle)
                views.setTextColor(R.id.widget_countdown_due, theme.textSecondaryArgb)

                views.setOnClickPendingIntent(
                    R.id.widget_countdown_body,
                    WidgetIntents.openMainPendingIntent(
                        context = context,
                        destination = WidgetIntents.DEST_TASKS,
                        requestCode = 2200 + appWidgetId
                    )
                )
            } else {
                val urgency = TaskFilterSorter.computeUrgency(
                    task = urgentTask,
                    nowMillis = snapshot.nowMillis,
                    dueSoonWindowHours = snapshot.settings.dueSoonHours
                )
                val pillColor = urgencyBadgeColor(urgency, theme)
                val pillTextColor = if (urgency == TaskUrgency.UPCOMING) theme.onAccentArgb else 0xFFFFFFFF.toInt()
                val countdownText = DateTimeFormatterUtil.formatRelativeUrgency(
                    dueEpochMillis = urgentTask.dueEpochMillis,
                    urgency = urgency,
                    strings = strings,
                    nowMillis = snapshot.nowMillis
                )
                val courseLabel = urgentTask.courseDisplayLabel() ?: strings.categoryLabel(urgentTask.category)
                val dueStr = DateTimeFormatterUtil.formatDueDateTime(
                    epochMillis = urgentTask.dueEpochMillis,
                    isDatePending = urgentTask.isDatePending,
                    strings = strings
                )

                views.setInt(R.id.widget_countdown_pill_bg, "setColorFilter", pillColor)
                views.setInt(R.id.widget_countdown_alarm_icon, "setColorFilter", pillTextColor)
                views.setTextViewText(R.id.widget_countdown_pill_text, countdownText)
                views.setTextColor(R.id.widget_countdown_pill_text, pillTextColor)

                views.setTextViewText(R.id.widget_countdown_course, courseLabel)
                views.setTextColor(R.id.widget_countdown_course, theme.accentArgb)
                views.setTextViewText(R.id.widget_countdown_title, urgentTask.title)
                views.setTextColor(R.id.widget_countdown_title, theme.textPrimaryArgb)
                views.setTextViewText(R.id.widget_countdown_due, dueStr)
                views.setTextColor(R.id.widget_countdown_due, theme.textSecondaryArgb)

                views.setOnClickPendingIntent(
                    R.id.widget_countdown_body,
                    WidgetIntents.openMainPendingIntent(
                        context = context,
                        destination = WidgetIntents.DEST_TASK_DETAIL,
                        taskId = urgentTask.id,
                        requestCode = 2300 + appWidgetId
                    )
                )
            }

            views.setInt(R.id.widget_countdown_stats_bg, "setColorFilter", theme.softChipBgArgb)
            views.setTextViewText(
                R.id.widget_countdown_stats_text,
                strings.widgetCountdownStatsLine(
                    snapshot.pendingCount,
                    snapshot.dueSoonCount,
                    snapshot.overdueCount
                )
            )
            views.setTextColor(R.id.widget_countdown_stats_text, theme.softChipTextArgb)

            return views
        }
    }
}
