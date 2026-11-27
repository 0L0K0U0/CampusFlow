package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.data.model.TaskUrgency
import com.example.domain.courseDisplayLabel
import com.example.ui.i18n.DateTimeFormatterUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TodayOverviewWidgetProvider : AppWidgetProvider() {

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
                    val maxRows = maxRowsForWidgetHeightDp(maxHeightDp, defaultRows = 3)
                    val views = buildRemoteViews(appContext, snapshot, appWidgetId, maxRows)
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }

        fun buildRemoteViews(
            context: Context,
            snapshot: WidgetSnapshot,
            appWidgetId: Int,
            maxRows: Int = 3
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_today_overview)
            val theme = snapshot.theme
            val strings = snapshot.strings

            views.setInt(R.id.widget_bg_image, "setColorFilter", theme.cardBackgroundArgb)
            views.setInt(R.id.widget_border_image, "setColorFilter", theme.borderArgb)

            views.setTextViewText(R.id.widget_today_title, strings.widgetTodayTitle)
            views.setTextColor(R.id.widget_today_title, theme.textPrimaryArgb)
            views.setTextViewText(
                R.id.widget_today_date,
                strings.widgetTodayDateSubtitle(snapshot.todayShortDate, snapshot.todayWeekNumber)
            )
            views.setTextColor(R.id.widget_today_date, theme.textSecondaryArgb)

            views.setInt(R.id.widget_sync_btn_bg, "setColorFilter", theme.softChipBgArgb)
            views.setInt(R.id.widget_sync_btn_icon, "setColorFilter", theme.softChipTextArgb)
            views.setInt(R.id.widget_calendar_btn_bg, "setColorFilter", theme.accentArgb)
            views.setInt(R.id.widget_calendar_btn_icon, "setColorFilter", theme.onAccentArgb)

            views.setOnClickPendingIntent(
                R.id.widget_today_header,
                WidgetIntents.openMainPendingIntent(
                    context = context,
                    destination = WidgetIntents.DEST_CALENDAR,
                    requestCode = 3100 + appWidgetId
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_sync_btn,
                WidgetIntents.syncPendingIntent(
                    context = context,
                    isMoodleConfigured = snapshot.isMoodleConfigured,
                    requestCode = 3200 + appWidgetId
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_calendar_btn,
                WidgetIntents.openMainPendingIntent(
                    context = context,
                    destination = WidgetIntents.DEST_CALENDAR,
                    requestCode = 3300 + appWidgetId
                )
            )

            views.removeAllViews(R.id.widget_items_container)
            val entries = snapshot.todayEntries.take(maxRows)
            if (entries.isEmpty()) {
                views.setViewVisibility(R.id.widget_items_container, View.GONE)
                views.setViewVisibility(R.id.widget_empty_view, View.VISIBLE)
                views.setInt(R.id.widget_empty_icon, "setColorFilter", theme.accentArgb)
                views.setTextViewText(R.id.widget_empty_title, strings.widgetTodayEmptyTitle)
                views.setTextColor(R.id.widget_empty_title, theme.textPrimaryArgb)
                views.setTextViewText(R.id.widget_empty_subtitle, strings.widgetTodayEmptyBody)
                views.setTextColor(R.id.widget_empty_subtitle, theme.textSecondaryArgb)
                views.setOnClickPendingIntent(
                    R.id.widget_empty_view,
                    WidgetIntents.openMainPendingIntent(
                        context = context,
                        destination = WidgetIntents.DEST_CALENDAR,
                        requestCode = 3400 + appWidgetId
                    )
                )
            } else {
                views.setViewVisibility(R.id.widget_items_container, View.VISIBLE)
                views.setViewVisibility(R.id.widget_empty_view, View.GONE)

                entries.forEachIndexed { index, entry ->
                    val row = RemoteViews(context.packageName, R.layout.widget_today_row)
                    row.setInt(R.id.widget_row_bg, "setColorFilter", theme.rowBackgroundArgb)
                    val reqBase = 30_000 + (appWidgetId * 20) + index

                    when (entry) {
                        is TodayOverviewEntry.DueTaskEntry -> {
                            val task = entry.task
                            val badgeColor = urgencyBadgeColor(entry.urgency, theme)
                            val badgeTextColor = if (entry.urgency == TaskUrgency.UPCOMING) {
                                theme.onAccentArgb
                            } else {
                                0xFFFFFFFF.toInt()
                            }
                            val badgeLabel = DateTimeFormatterUtil.formatRelativeUrgency(
                                dueEpochMillis = task.dueEpochMillis,
                                urgency = entry.urgency,
                                strings = strings,
                                nowMillis = snapshot.nowMillis
                            )
                            val course = task.courseDisplayLabel() ?: strings.categoryLabel(task.category)
                            val dueStr = DateTimeFormatterUtil.formatDueDateTime(
                                epochMillis = task.dueEpochMillis,
                                isDatePending = task.isDatePending,
                                strings = strings
                            )

                            row.setImageViewResource(
                                R.id.widget_today_row_icon,
                                if (task.isCompleted) R.drawable.ic_widget_check_on else R.drawable.ic_widget_check_off
                            )
                            row.setInt(
                                R.id.widget_today_row_icon,
                                "setColorFilter",
                                if (task.isCompleted) theme.successArgb else badgeColor
                            )
                            row.setTextViewText(R.id.widget_today_row_title, task.title)
                            row.setTextColor(R.id.widget_today_row_title, theme.textPrimaryArgb)
                            row.setTextViewText(R.id.widget_today_row_subtitle, "$course · $dueStr")
                            row.setTextColor(R.id.widget_today_row_subtitle, theme.textSecondaryArgb)
                            row.setInt(R.id.widget_today_badge_bg, "setColorFilter", badgeColor)
                            row.setTextViewText(R.id.widget_today_badge_text, badgeLabel)
                            row.setTextColor(R.id.widget_today_badge_text, badgeTextColor)

                            row.setOnClickPendingIntent(
                                R.id.widget_today_row_icon,
                                WidgetIntents.toggleTaskPendingIntent(
                                    context = context,
                                    taskId = task.id,
                                    completed = !task.isCompleted,
                                    requestCode = reqBase
                                )
                            )
                            row.setOnClickPendingIntent(
                                R.id.widget_today_row_body,
                                WidgetIntents.openMainPendingIntent(
                                    context = context,
                                    destination = WidgetIntents.DEST_TASK_DETAIL,
                                    taskId = task.id,
                                    requestCode = reqBase + 5_000
                                )
                            )
                        }

                        is TodayOverviewEntry.MaterialEntry -> {
                            val mat = entry.material
                            val course = mat.courseDisplayLabel() ?: mat.sectionName.orEmpty().ifBlank { strings.sourceMoodle }
                            val uploaded = DateTimeFormatterUtil.formatSyncTimestamp(mat.uploadedAtMillis, strings)

                            row.setImageViewResource(R.id.widget_today_row_icon, R.drawable.ic_widget_material)
                            row.setInt(R.id.widget_today_row_icon, "setColorFilter", theme.accentArgb)
                            row.setTextViewText(R.id.widget_today_row_title, mat.title)
                            row.setTextColor(R.id.widget_today_row_title, theme.textPrimaryArgb)
                            row.setTextViewText(R.id.widget_today_row_subtitle, "$course · $uploaded")
                            row.setTextColor(R.id.widget_today_row_subtitle, theme.textSecondaryArgb)
                            row.setInt(R.id.widget_today_badge_bg, "setColorFilter", theme.softChipBgArgb)
                            row.setTextViewText(R.id.widget_today_badge_text, strings.widgetTodayMaterialBadge)
                            row.setTextColor(R.id.widget_today_badge_text, theme.softChipTextArgb)

                            row.setOnClickPendingIntent(
                                R.id.widget_today_row_root,
                                WidgetIntents.openMainPendingIntent(
                                    context = context,
                                    destination = WidgetIntents.DEST_CALENDAR,
                                    requestCode = reqBase + 5_000
                                )
                            )
                        }
                    }
                    views.addView(R.id.widget_items_container, row)
                }
            }
            return views
        }
    }
}
