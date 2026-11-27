package com.example.domain

import com.example.data.model.CourseMaterialEntity
import com.example.data.model.TodoTaskEntity
import java.util.Calendar
import java.util.Locale

enum class CalendarSelectionMode {
    DAY,
    WEEK
}

data class CalendarDayCell(
    val epochMillis: Long,
    val dayOfMonth: Int,
    val inDisplayedMonth: Boolean,
    val isToday: Boolean,
    val dayKey: String,
    val hasDueTasks: Boolean,
    val hasUploads: Boolean
)

data class CalendarWeekRow(
    val weekOfYear: Int,
    val weekStartMillis: Long,
    val weekEndMillis: Long,
    val days: List<CalendarDayCell>
)

object CalendarHelper {
    fun startOfDayMillis(epochMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDayMillis(epochMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayMillis(epochMillis)
            add(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.timeInMillis - 1L
    }

    fun startOfWeekMondayMillis(epochMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayMillis(epochMillis)
            firstDayOfWeek = Calendar.MONDAY
            val dow = get(Calendar.DAY_OF_WEEK)
            val offsetFromMonday = when (dow) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            add(Calendar.DAY_OF_MONTH, -offsetFromMonday)
        }
        return cal.timeInMillis
    }

    fun endOfWeekSundayMillis(epochMillis: Long): Long {
        val start = startOfWeekMondayMillis(epochMillis)
        val cal = Calendar.getInstance().apply {
            timeInMillis = start
            add(Calendar.DAY_OF_MONTH, 7)
        }
        return cal.timeInMillis - 1L
    }

    fun dayKey(epochMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun weekNumber(epochMillis: Long): Int {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
        }
        return cal.get(Calendar.WEEK_OF_YEAR)
    }

    fun startOfMonthMillis(year: Int, monthZeroBased: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun shiftMonth(monthStartMillis: Long, deltaMonths: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = monthStartMillis
            add(Calendar.MONTH, deltaMonths)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return startOfDayMillis(cal.timeInMillis)
    }

    fun buildMonthWeeks(
        monthStartMillis: Long,
        tasks: List<TodoTaskEntity>,
        materials: List<CourseMaterialEntity>,
        todayMillis: Long = System.currentTimeMillis()
    ): List<CalendarWeekRow> {
        val monthCal = Calendar.getInstance().apply { timeInMillis = monthStartMillis }
        val targetMonth = monthCal.get(Calendar.MONTH)
        val targetYear = monthCal.get(Calendar.YEAR)

        val todayKey = dayKey(todayMillis)
        val taskDayKeys = tasks.mapNotNull { t ->
            t.dueEpochMillis?.takeIf { !t.isDatePending }?.let { dayKey(it) }
        }.toSet()
        val uploadDayKeys = materials
            .filter { it.uploadedAtMillis > 0L }
            .map { dayKey(it.uploadedAtMillis) }
            .toSet()

        val firstMonthDay = startOfMonthMillis(targetYear, targetMonth)
        val gridStart = startOfWeekMondayMillis(firstMonthDay)

        val cursor = Calendar.getInstance().apply { timeInMillis = gridStart }
        val weeks = mutableListOf<CalendarWeekRow>()

        for (w in 0 until 6) {
            val weekStart = cursor.timeInMillis
            val days = mutableListOf<CalendarDayCell>()
            for (d in 0 until 7) {
                val cellMillis = cursor.timeInMillis
                val key = dayKey(cellMillis)
                val inMonth = cursor.get(Calendar.MONTH) == targetMonth &&
                    cursor.get(Calendar.YEAR) == targetYear
                days += CalendarDayCell(
                    epochMillis = cellMillis,
                    dayOfMonth = cursor.get(Calendar.DAY_OF_MONTH),
                    inDisplayedMonth = inMonth,
                    isToday = key == todayKey,
                    dayKey = key,
                    hasDueTasks = key in taskDayKeys,
                    hasUploads = key in uploadDayKeys
                )
                cursor.add(Calendar.DAY_OF_MONTH, 1)
            }
            val weekEnd = endOfWeekSundayMillis(weekStart)
            // Always show rows that overlap the displayed month (or first 5/6 rows cleanly)
            if (days.any { it.inDisplayedMonth }) {
                weeks += CalendarWeekRow(
                    weekOfYear = weekNumber(weekStart),
                    weekStartMillis = weekStart,
                    weekEndMillis = weekEnd,
                    days = days
                )
            }
        }
        return weeks
    }

    fun selectedRangeBounds(anchorMillis: Long, mode: CalendarSelectionMode): Pair<Long, Long> {
        return when (mode) {
            CalendarSelectionMode.DAY -> startOfDayMillis(anchorMillis) to endOfDayMillis(anchorMillis)
            CalendarSelectionMode.WEEK -> startOfWeekMondayMillis(anchorMillis) to endOfWeekSundayMillis(anchorMillis)
        }
    }

    fun filterTasksInRange(
        tasks: List<TodoTaskEntity>,
        startMillis: Long,
        endMillis: Long
    ): List<TodoTaskEntity> {
        return tasks
            .filter { task ->
                val due = task.dueEpochMillis
                due != null && !task.isDatePending && due in startMillis..endMillis
            }
            .sortedWith(compareBy<TodoTaskEntity>({ it.isCompleted }, { it.dueEpochMillis ?: Long.MAX_VALUE }))
    }

    fun filterMaterialsInRange(
        materials: List<CourseMaterialEntity>,
        startMillis: Long,
        endMillis: Long
    ): List<CourseMaterialEntity> {
        return materials
            .filter { it.uploadedAtMillis > 0L && it.uploadedAtMillis in startMillis..endMillis }
            .sortedByDescending { it.uploadedAtMillis }
    }
}
