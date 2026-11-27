package com.example.domain

import com.example.data.model.CompletionFilter
import com.example.data.model.CourseMaterialEntity
import com.example.data.model.TaskCategory
import com.example.data.model.TaskSource
import com.example.data.model.TaskUrgency
import com.example.data.model.TodoTaskEntity
import java.util.concurrent.TimeUnit

data class TaskFilterState(
    val courseFilter: String? = null,
    val categoryFilter: TaskCategory? = null,
    val sourceFilter: TaskSource? = null,
    val completionFilter: CompletionFilter = CompletionFilter.ALL,
    val searchQuery: String = ""
)

object TaskFilterSorter {
    fun computeUrgency(
        task: TodoTaskEntity,
        nowMillis: Long = System.currentTimeMillis(),
        dueSoonWindowHours: Int = 48
    ): TaskUrgency {
        if (task.isCompleted) return TaskUrgency.COMPLETED
        if (task.isDatePending || task.dueEpochMillis == null) return TaskUrgency.DATE_PENDING
        val delta = task.dueEpochMillis - nowMillis
        val windowMillis = TimeUnit.HOURS.toMillis(dueSoonWindowHours.coerceAtLeast(1).toLong())
        return when {
            delta < 0L -> TaskUrgency.OVERDUE
            delta <= windowMillis -> TaskUrgency.DUE_SOON
            else -> TaskUrgency.UPCOMING
        }
    }

    fun isCourseVisible(courseLabel: String?, hiddenCourses: Set<String>): Boolean {
        if (courseLabel.isNullOrBlank() || hiddenCourses.isEmpty()) return true
        return hiddenCourses.none { it.equals(courseLabel, ignoreCase = true) }
    }

    fun filterVisibleTasksBySemester(
        tasks: List<TodoTaskEntity>,
        hiddenCourses: Set<String>
    ): List<TodoTaskEntity> {
        if (hiddenCourses.isEmpty()) return tasks
        return tasks.filter { isCourseVisible(it.courseDisplayLabel(), hiddenCourses) }
    }

    fun filterVisibleMaterialsBySemester(
        materials: List<CourseMaterialEntity>,
        hiddenCourses: Set<String>
    ): List<CourseMaterialEntity> {
        if (hiddenCourses.isEmpty()) return materials
        return materials.filter { isCourseVisible(it.courseDisplayLabel(), hiddenCourses) }
    }

    fun filterAndSort(
        tasks: List<TodoTaskEntity>,
        filter: TaskFilterState,
        nowMillis: Long = System.currentTimeMillis(),
        dueSoonWindowHours: Int = 48,
        hideCompleted: Boolean = false,
        hiddenCourses: Set<String> = emptySet()
    ): List<TodoTaskEntity> {
        val q = filter.searchQuery.trim().lowercase()
        return tasks
            .asSequence()
            .filter { task ->
                val label = task.courseDisplayLabel()
                val semesterOk = isCourseVisible(label, hiddenCourses)
                val courseOk = filter.courseFilter == null ||
                    label.equals(filter.courseFilter, ignoreCase = true)
                val catOk = filter.categoryFilter == null || task.category == filter.categoryFilter
                val srcOk = task.matchesSourceFilter(filter.sourceFilter)
                val compOk = when (filter.completionFilter) {
                    CompletionFilter.ALL -> !hideCompleted || !task.isCompleted
                    CompletionFilter.INCOMPLETE -> !task.isCompleted
                    CompletionFilter.COMPLETED -> task.isCompleted
                }
                val queryOk = q.isEmpty() ||
                    task.title.lowercase().contains(q) ||
                    task.courseName.orEmpty().lowercase().contains(q) ||
                    task.courseCode.orEmpty().lowercase().contains(q) ||
                    task.notes.orEmpty().lowercase().contains(q)
                semesterOk && courseOk && catOk && srcOk && compOk && queryOk
            }
            .sortedWith(
                compareBy<TodoTaskEntity>(
                    { it.isCompleted },
                    { task ->
                        when (computeUrgency(task, nowMillis, dueSoonWindowHours)) {
                            TaskUrgency.OVERDUE -> 0
                            TaskUrgency.DUE_SOON -> 1
                            TaskUrgency.UPCOMING -> 2
                            TaskUrgency.DATE_PENDING -> 3
                            TaskUrgency.COMPLETED -> 4
                        }
                    },
                    { it.dueEpochMillis ?: Long.MAX_VALUE },
                    { it.createdAtMillis }
                )
            )
            .toList()
    }

    fun extractDistinctCourses(tasks: List<TodoTaskEntity>): List<String> {
        return tasks
            .mapNotNull { it.courseDisplayLabel() }
            .distinct()
            .sorted()
    }
}

fun formatCourseDisplayLabel(courseCode: String?, courseName: String?): String? {
    val code = courseCode?.trim().orEmpty()
    val name = courseName?.trim().orEmpty()
    return when {
        code.isNotBlank() && name.isNotBlank() && !name.equals(code, ignoreCase = true) -> {
            if (name.contains(code, ignoreCase = true)) name else "$code · $name"
        }
        name.isNotBlank() -> name
        code.isNotBlank() -> code
        else -> null
    }
}

fun TodoTaskEntity.courseDisplayLabel(): String? = formatCourseDisplayLabel(courseCode, courseName)

fun CourseMaterialEntity.courseDisplayLabel(): String? = formatCourseDisplayLabel(courseCode, courseName)
