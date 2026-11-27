package com.example.domain

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import com.example.data.model.TodoTaskEntity
import java.util.Calendar

data class TaskAlarmSchedule(
    val alarmEpochMillis: Long,
    val hour: Int,
    val minute: Int,
    val isInPast: Boolean,
    val label: String
)

object ClockAlarmHelper {
    val PRESET_LEAD_MINUTES = listOf(15, 30, 60, 120, 1440)

    fun computeAlarmSchedule(
        task: TodoTaskEntity,
        leadMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): TaskAlarmSchedule? {
        val dueMillis = task.dueEpochMillis ?: return null
        if (task.isDatePending) return null
        val safeLead = leadMinutes.coerceIn(1, 7 * 24 * 60)
        val alarmMillis = dueMillis - safeLead * 60_000L
        val cal = Calendar.getInstance().apply {
            timeInMillis = alarmMillis
        }
        val label = buildAlarmMessage(task)
        return TaskAlarmSchedule(
            alarmEpochMillis = alarmMillis,
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            isInPast = alarmMillis <= nowMillis,
            label = label
        )
    }

    fun buildAlarmMessage(task: TodoTaskEntity): String {
        val course = task.courseDisplayLabel()
        return if (!course.isNullOrBlank()) {
            "${task.title} ($course)"
        } else {
            task.title
        }
    }

    fun buildSetAlarmIntent(schedule: TaskAlarmSchedule): Intent {
        return Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, schedule.hour)
            putExtra(AlarmClock.EXTRA_MINUTES, schedule.minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, schedule.label)
            putExtra(AlarmClock.EXTRA_VIBRATE, true)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun launchClockAlarm(
        context: Context,
        task: TodoTaskEntity,
        leadMinutes: Int
    ): Boolean {
        val schedule = computeAlarmSchedule(task, leadMinutes) ?: return false
        val intent = buildSetAlarmIntent(schedule)
        return runCatching {
            context.startActivity(intent)
        }.isSuccess
    }
}
