package com.example.ui.i18n

import com.example.data.model.TaskUrgency
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object DateTimeFormatterUtil {
    fun localeFor(lang: EffectiveLanguage): Locale = when (lang) {
        EffectiveLanguage.ZH_CN -> Locale.SIMPLIFIED_CHINESE
        EffectiveLanguage.ZH_TW -> Locale.TRADITIONAL_CHINESE
        EffectiveLanguage.EN -> Locale.US
        EffectiveLanguage.JA -> Locale.JAPAN
        EffectiveLanguage.KO -> Locale.KOREA
        EffectiveLanguage.ES -> Locale.forLanguageTag("es-ES")
        EffectiveLanguage.FR -> Locale.FRANCE
        EffectiveLanguage.DE -> Locale.GERMANY
    }

    fun formatDueDateTime(
        epochMillis: Long?,
        isDatePending: Boolean,
        strings: AppStrings
    ): String {
        if (isDatePending || epochMillis == null) return strings.datePendingLabel
        val date = Date(epochMillis)
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val targetYear = java.util.Calendar.getInstance().apply { timeInMillis = epochMillis }.get(java.util.Calendar.YEAR)
        val showYear = targetYear != currentYear
        val pattern = when (strings.effectiveLanguage) {
            EffectiveLanguage.ZH_CN, EffectiveLanguage.ZH_TW -> if (showYear) "yyyy年M月d日 HH:mm" else "M月d日 HH:mm"
            EffectiveLanguage.EN -> if (showYear) "MMM d, yyyy, h:mm a" else "MMM d, h:mm a"
            EffectiveLanguage.JA -> if (showYear) "yyyy年M月d日 HH:mm" else "M月d日 HH:mm"
            EffectiveLanguage.KO -> if (showYear) "yyyy년 M월 d일 HH:mm" else "M월 d일 HH:mm"
            EffectiveLanguage.ES, EffectiveLanguage.FR -> if (showYear) "d MMM yyyy, HH:mm" else "d MMM, HH:mm"
            EffectiveLanguage.DE -> if (showYear) "d. MMM yyyy, HH:mm" else "d. MMM, HH:mm"
        }
        return SimpleDateFormat(pattern, localeFor(strings.effectiveLanguage)).format(date)
    }

    fun formatSyncTimestamp(epochMillis: Long?, strings: AppStrings): String {
        if (epochMillis == null) return strings.neverSynced
        val pattern = when (strings.effectiveLanguage) {
            EffectiveLanguage.ZH_CN, EffectiveLanguage.ZH_TW, EffectiveLanguage.JA -> "MM-dd HH:mm"
            EffectiveLanguage.KO -> "M/d HH:mm"
            EffectiveLanguage.EN -> "MMM d, HH:mm"
            EffectiveLanguage.ES, EffectiveLanguage.FR, EffectiveLanguage.DE -> "dd/MM HH:mm"
        }
        return SimpleDateFormat(pattern, localeFor(strings.effectiveLanguage)).format(Date(epochMillis))
    }

    fun formatMaterialTimestamp(epochMillis: Long, strings: AppStrings): String {
        if (epochMillis <= 0L) return strings.datePendingLabel
        val pattern = when (strings.effectiveLanguage) {
            EffectiveLanguage.ZH_CN, EffectiveLanguage.ZH_TW, EffectiveLanguage.JA -> "yyyy-MM-dd HH:mm"
            EffectiveLanguage.KO -> "yyyy.MM.dd HH:mm"
            EffectiveLanguage.EN -> "MMM d, yyyy, HH:mm"
            EffectiveLanguage.ES, EffectiveLanguage.FR, EffectiveLanguage.DE -> "dd/MM/yyyy HH:mm"
        }
        return SimpleDateFormat(pattern, localeFor(strings.effectiveLanguage)).format(Date(epochMillis))
    }

    fun formatMonthYear(epochMillis: Long, strings: AppStrings): String {
        val pattern = when (strings.effectiveLanguage) {
            EffectiveLanguage.ZH_CN, EffectiveLanguage.ZH_TW, EffectiveLanguage.JA -> "yyyy年M月"
            EffectiveLanguage.KO -> "yyyy년 M월"
            else -> "MMMM yyyy"
        }
        return SimpleDateFormat(pattern, localeFor(strings.effectiveLanguage)).format(Date(epochMillis))
    }

    fun formatDayHeader(epochMillis: Long, strings: AppStrings): String {
        val pattern = when (strings.effectiveLanguage) {
            EffectiveLanguage.ZH_CN, EffectiveLanguage.ZH_TW, EffectiveLanguage.JA -> "yyyy年M月d日 EEEE"
            EffectiveLanguage.KO -> "yyyy년 M월 d일 EEEE"
            EffectiveLanguage.EN -> "EEE, MMM d, yyyy"
            else -> "EEE, d MMM yyyy"
        }
        return SimpleDateFormat(pattern, localeFor(strings.effectiveLanguage)).format(Date(epochMillis))
    }

    fun formatShortDate(epochMillis: Long, strings: AppStrings): String {
        val pattern = when (strings.effectiveLanguage) {
            EffectiveLanguage.ZH_CN, EffectiveLanguage.ZH_TW, EffectiveLanguage.JA -> "M/d"
            EffectiveLanguage.KO -> "M/d"
            EffectiveLanguage.EN -> "MMM d"
            else -> "d MMM"
        }
        return SimpleDateFormat(pattern, localeFor(strings.effectiveLanguage)).format(Date(epochMillis))
    }

    fun formatFileSize(bytes: Long?): String? {
        if (bytes == null || bytes <= 0L) return null
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun formatRelativeUrgency(
        dueEpochMillis: Long?,
        urgency: TaskUrgency,
        strings: AppStrings,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        return when (urgency) {
            TaskUrgency.COMPLETED -> strings.completedBadge
            TaskUrgency.DATE_PENDING -> strings.datePendingLabel
            TaskUrgency.OVERDUE -> {
                val diff = abs((dueEpochMillis ?: nowMillis) - nowMillis)
                val days = TimeUnit.MILLISECONDS.toDays(diff)
                val hours = TimeUnit.MILLISECONDS.toHours(diff).coerceAtLeast(1)
                if (days >= 1) strings.overdueByDays(days) else strings.overdueByHours(hours)
            }
            TaskUrgency.DUE_SOON, TaskUrgency.UPCOMING -> {
                val diff = ((dueEpochMillis ?: nowMillis) - nowMillis).coerceAtLeast(0L)
                val days = TimeUnit.MILLISECONDS.toDays(diff)
                val hours = TimeUnit.MILLISECONDS.toHours(diff)
                val mins = TimeUnit.MILLISECONDS.toMinutes(diff).coerceAtLeast(1)
                when {
                    days >= 1 -> strings.dueInDays(days)
                    hours >= 1 -> strings.dueInHours(hours)
                    else -> strings.dueInMinutes(mins)
                }
            }
        }
    }
}
