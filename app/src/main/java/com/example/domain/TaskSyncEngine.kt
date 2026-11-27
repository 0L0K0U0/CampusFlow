package com.example.domain

import com.example.data.local.CourseMaterialDao
import com.example.data.local.PreferencesRepository
import com.example.data.local.TodoDao
import com.example.data.model.CourseMaterialEntity
import com.example.data.model.SyncState
import com.example.data.model.TaskCategory
import com.example.data.model.TaskSource
import com.example.data.model.TodoTaskEntity
import com.example.data.remote.MoodleApiClient
import kotlinx.coroutines.flow.first
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class MergeSyncStats(
    val fetchedCount: Int,
    val mergedCount: Int,
    val materialsCount: Int = 0
)

class TaskSyncEngine(
    private val todoDao: TodoDao,
    private val materialDao: CourseMaterialDao? = null,
    private val prefs: PreferencesRepository,
    private val moodleClient: MoodleApiClient
) {
    suspend fun syncMoodle(): Result<MergeSyncStats> {
        val config = prefs.moodleConfig.first()
        if (!config.isConfigured) {
            val err = "Moodle URL or access token is not configured"
            prefs.updateMoodleSyncStatus(state = SyncState.ERROR, errorMessage = err)
            return Result.failure(IllegalStateException(err))
        }

        prefs.updateMoodleSyncStatus(state = SyncState.SYNCING)
        val result = moodleClient.fetchMoodleTasks(config.baseUrl, config.token)
        return result.fold(
            onSuccess = { fetched ->
                prefs.saveMoodleConfig(config.baseUrl, config.token, fetched.accountLabel)
                val stats = mergeAndPersist(fetched.tasks, TaskSource.MOODLE)
                materialDao?.replaceSyncedMaterials(fetched.materials)
                prefs.updateMoodleSyncStatus(
                    state = SyncState.SUCCESS,
                    lastSyncMillis = System.currentTimeMillis(),
                    syncedCount = stats.fetchedCount,
                    mergedCount = stats.mergedCount,
                    errorMessage = null
                )
                Result.success(stats.copy(materialsCount = fetched.materials.size))
            },
            onFailure = { error ->
                // Preserve last successfully synced tasks & materials! Only report error status.
                prefs.updateMoodleSyncStatus(
                    state = SyncState.ERROR,
                    errorMessage = error.message ?: "Moodle connection failed"
                )
                Result.failure(error)
            }
        )
    }

    suspend fun syncAllConfigured(): Result<MergeSyncStats>? {
        val moodleCfg = prefs.moodleConfig.first()
        return if (moodleCfg.isConfigured) syncMoodle() else null
    }

    suspend fun mergeAndPersist(
        incomingTasks: List<TodoTaskEntity>,
        source: TaskSource
    ): MergeSyncStats {
        val existingList = todoDao.getAllTasksOnce().toMutableList()
        val now = System.currentTimeMillis()
        var mergedCount = 0

        for (incoming in incomingTasks) {
            val exactIndex = existingList.indexOfFirst { existing ->
                existing.id == incoming.id ||
                    (source == TaskSource.MOODLE && !incoming.moodleEventId.isNullOrBlank() &&
                        existing.moodleEventId == incoming.moodleEventId) ||
                    (source == TaskSource.MOODLE &&
                        MoodleApiClient.extractCmIdFromUrl(incoming.moodleUrl)?.let { inCm ->
                            inCm == MoodleApiClient.extractCmIdFromUrl(existing.moodleUrl)
                        } == true)
            }

            if (exactIndex >= 0) {
                val existing = existingList[exactIndex]
                existingList[exactIndex] = mergeTasks(
                    primary = existing,
                    incoming = incoming,
                    nowMillis = now
                )
                continue
            }

            val dupIndex = existingList.indexOfFirst { existing ->
                areEquivalentTasks(existing, incoming)
            }

            if (dupIndex >= 0) {
                val existing = existingList[dupIndex]
                existingList[dupIndex] = mergeTasks(
                    primary = existing,
                    incoming = incoming,
                    nowMillis = now
                )
                mergedCount++
            } else {
                existingList.add(incoming.copy(updatedAtMillis = now))
            }
        }

        todoDao.upsertAll(existingList)
        return MergeSyncStats(
            fetchedCount = incomingTasks.size,
            mergedCount = mergedCount
        )
    }

    fun areEquivalentTasks(a: TodoTaskEntity, b: TodoTaskEntity): Boolean {
        val aOnlyMoodle = a.hasMoodleSource && !a.hasManualSource
        val bOnlyMoodle = b.hasMoodleSource && !b.hasManualSource
        if (aOnlyMoodle && bOnlyMoodle && a.moodleEventId != b.moodleEventId) return false

        if (!a.dedupKey.isNullOrBlank() && a.dedupKey == b.dedupKey) return true

        val courseA = normalizeCourseCode(a.courseCode ?: a.courseName)
        val courseB = normalizeCourseCode(b.courseCode ?: b.courseName)
        if (courseA.isNotBlank() && courseB.isNotBlank() && courseA != courseB &&
            !courseA.contains(courseB) && !courseB.contains(courseA)
        ) {
            return false
        }

        val dueA = a.dueEpochMillis
        val dueB = b.dueEpochMillis
        if (dueA != null && dueB != null && abs(dueA - dueB) > TimeUnit.HOURS.toMillis(72)) {
            return false
        }

        val tokensA = tokenize(a.title)
        val tokensB = tokenize(b.title)
        if (tokensA.isEmpty() || tokensB.isEmpty()) return false

        val overlap = tokensA.intersect(tokensB).size
        val minSize = minOf(tokensA.size, tokensB.size)
        val containment = overlap.toDouble() / minSize.toDouble()
        val jaccard = overlap.toDouble() / tokensA.union(tokensB).size.toDouble()

        return containment >= 0.6 || jaccard >= 0.45
    }

    private fun mergeTasks(
        primary: TodoTaskEntity,
        incoming: TodoTaskEntity,
        nowMillis: Long
    ): TodoTaskEntity {
        val mergedDue = when {
            primary.dueEpochMillis != null && !primary.isDatePending &&
                (incoming.isDatePending || incoming.dueEpochMillis == null) -> primary.dueEpochMillis
            incoming.dueEpochMillis != null && !incoming.isDatePending -> incoming.dueEpochMillis
            else -> primary.dueEpochMillis ?: incoming.dueEpochMillis
        }
        val mergedPending = mergedDue == null

        return primary.copy(
            title = incoming.title.ifBlank { primary.title },
            category = incoming.category,
            courseName = primary.courseName?.takeIf { it.length >= (incoming.courseName?.length ?: 0) }
                ?: incoming.courseName,
            courseCode = primary.courseCode ?: incoming.courseCode,
            dueEpochMillis = mergedDue,
            isDatePending = mergedPending,
            // Preserve user's local completion checkmarks AND honor Moodle's "Mark as done" / submitted state
            isCompleted = primary.isCompleted || incoming.isCompleted,
            completedAtMillis = primary.completedAtMillis ?: incoming.completedAtMillis,
            hasMoodleSource = primary.hasMoodleSource || incoming.hasMoodleSource,
            hasManualSource = primary.hasManualSource || incoming.hasManualSource,
            moodleEventId = incoming.moodleEventId ?: primary.moodleEventId,
            moodleUrl = incoming.moodleUrl ?: primary.moodleUrl,
            moodleModuleType = incoming.moodleModuleType ?: primary.moodleModuleType,
            notes = primary.notes ?: incoming.notes,
            dedupKey = primary.dedupKey ?: incoming.dedupKey,
            updatedAtMillis = nowMillis
        )
    }

    private fun normalizeCourseCode(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val match = Regex("[A-Za-z]{2,5}[\\s-]?\\d{3,4}").find(raw)
        return (match?.value ?: raw)
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\u4e00-\\u9fa5]"), "")
    }

    private fun tokenize(text: String): Set<String> {
        val stopWords = setOf(
            "the", "and", "for", "with", "your", "please", "submit", "complete", "due",
            "reminder", "notice", "re", "fw", "fwd", "to", "in", "on", "of", "a", "an",
            "请", "的", "与", "和", "通知", "提醒", "关于", "提交", "完成"
        )
        return text.lowercase(Locale.US)
            .split(Regex("[^a-z0-9\\u4e00-\\u9fa5]+"))
            .filter { it.length >= 2 && it !in stopWords }
            .toSet()
    }

    // --- Demo & Evaluation Helpers ---

    suspend fun seedDemoData(forceReset: Boolean = false) {
        val existingTasks = todoDao.getAllTasksOnce()
        val hasSeededFlag = prefs.userSettings.first().hasSeededDemo
        if (!forceReset && (hasSeededFlag || existingTasks.isNotEmpty())) {
            // Also trim legacy pre-refactor demo items if user only had old untouched demo items
            if (!forceReset && existingTasks.size > 1 && existingTasks.all { it.id.startsWith("demo_") }) {
                todoDao.clearAll()
                materialDao?.clearAll()
            } else {
                return
            }
        }
        if (forceReset) {
            todoDao.clearAll()
            materialDao?.clearAll()
        }
        val now = System.currentTimeMillis()
        val demoTasks = DemoDataFactory.createInitialDemoTasks(now)
        val demoMaterials = DemoDataFactory.createInitialDemoMaterials(now)
        todoDao.upsertAll(demoTasks)
        materialDao?.upsertAll(demoMaterials)
        prefs.updateMoodleSyncStatus(
            state = SyncState.SUCCESS,
            lastSyncMillis = now - TimeUnit.MINUTES.toMillis(18),
            syncedCount = demoTasks.size,
            mergedCount = 0,
            errorMessage = null
        )
        prefs.markDemoSeeded()
    }

    suspend fun simulateConnectionError(source: TaskSource, reason: String) {
        if (source == TaskSource.MOODLE) {
            prefs.updateMoodleSyncStatus(state = SyncState.ERROR, errorMessage = reason)
        }
    }
}

object DemoDataFactory {
    /**
     * Keep exactly 1 sample demo todo task on initial launch/reset.
     */
    fun createInitialDemoTasks(nowMillis: Long = System.currentTimeMillis()): List<TodoTaskEntity> {
        val h = TimeUnit.HOURS.toMillis(1)
        val d = TimeUnit.DAYS.toMillis(1)
        return listOf(
            TodoTaskEntity(
                id = "demo_moodle_1",
                title = "Linear Algebra Problem Set 5",
                category = TaskCategory.ASSIGNMENT,
                courseName = "MATH 202 · Linear Algebra",
                courseCode = "MATH 202",
                dueEpochMillis = nowMillis + 6 * h,
                isDatePending = false,
                isCompleted = false,
                hasMoodleSource = true,
                moodleEventId = "demo_ev_math202_ps5",
                moodleUrl = "https://moodle.example.edu/mod/assign/view.php?id=2041",
                moodleModuleType = "assign",
                notes = "Upload PDF solution with MATLAB verification scripts.",
                dedupKey = "math202_linearalgebraproblemset5",
                createdAtMillis = nowMillis - 2 * d
            )
        )
    }

    /**
     * Sample teacher-uploaded course material so Calendar immediately shows how uploads appear.
     */
    fun createInitialDemoMaterials(nowMillis: Long = System.currentTimeMillis()): List<CourseMaterialEntity> {
        val h = TimeUnit.HOURS.toMillis(1)
        return listOf(
            CourseMaterialEntity(
                id = "demo_material_1",
                title = "Week 11 Lecture Slides · Eigenvalues & SVD.pdf",
                courseName = "MATH 202 · Linear Algebra",
                courseCode = "MATH 202",
                sectionName = "Week 11",
                moduleType = "resource",
                fileName = "Week11_Eigenvalues_SVD.pdf",
                fileSizeBytes = 2_450_000L,
                mimeType = "application/pdf",
                url = "https://moodle.example.edu/mod/resource/view.php?id=2040",
                summary = "Lecture slides & practice matrix decomposition examples uploaded by instructor.",
                uploadedAtMillis = nowMillis - 2 * h,
                isDemo = true,
                createdAtMillis = nowMillis - 2 * h
            )
        )
    }
}
