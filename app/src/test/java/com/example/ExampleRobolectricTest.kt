package com.example

import android.content.Context
import android.util.Base64
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundPreset
import com.example.data.model.ColorMode
import com.example.data.model.CourseMaterialEntity
import com.example.data.model.SyncState
import com.example.data.model.TaskCategory
import com.example.data.model.TaskSource
import com.example.data.model.TodoTaskEntity
import com.example.data.model.UiStyle
import com.example.data.remote.MoodleApiClient
import com.example.domain.CalendarHelper
import com.example.domain.TaskSyncEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches CampusFlow`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("CampusFlow", context.getString(R.string.app_name))
    }

    @Test
    fun `sync engine preserves completion stores course materials and preserves tasks on moodle error`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = PreferencesRepository(context)
        val engine = TaskSyncEngine(
            todoDao = db.todoDao(),
            materialDao = db.courseMaterialDao(),
            prefs = prefs,
            moodleClient = MoodleApiClient()
        )

        val moodleTask = TodoTaskEntity(
            id = "moodle_ev_101",
            title = "Lab 4 Graph Shortest Path Report",
            category = TaskCategory.ASSIGNMENT,
            courseName = "CS 301 · Data Structures",
            courseCode = "CS 301",
            dueEpochMillis = 1_795_600_000_000L,
            isCompleted = true,
            completedAtMillis = 1_795_500_000_000L,
            hasMoodleSource = true,
            moodleEventId = "ev_101",
            moodleUrl = "https://moodle.uni.edu/mod/assign/view.php?id=101",
            dedupKey = "cs301_lab4graphshortestpathreport"
        )
        engine.mergeAndPersist(listOf(moodleTask), TaskSource.MOODLE)

        // Re-syncing the same Moodle task when user marked it done in Moodle must update isCompleted = true
        val incompleteLocal = TodoTaskEntity(
            id = "moodle_ev_202",
            title = "Physics Lab 2 Worksheet",
            category = TaskCategory.ASSIGNMENT,
            courseName = "PHYS 101",
            courseCode = "PHYS 101",
            dueEpochMillis = 1_700_000_000_000L,
            isCompleted = false,
            hasMoodleSource = true,
            moodleEventId = "ev_202",
            dedupKey = "phys101_physicslab2worksheet"
        )
        engine.mergeAndPersist(listOf(incompleteLocal), TaskSource.MOODLE)
        val moodleMarkedDone = incompleteLocal.copy(
            isCompleted = true,
            completedAtMillis = 1_795_555_000_000L
        )
        engine.mergeAndPersist(listOf(moodleMarkedDone), TaskSource.MOODLE)
        val syncedTask = db.todoDao().getAllTasksOnce().first { it.id == "moodle_ev_202" }
        assertTrue(syncedTask.isCompleted)

        // Store teacher-uploaded course materials
        val mat = CourseMaterialEntity(
            id = "moodle_mat_10",
            title = "Shortest Path Lecture Notes.pdf",
            courseName = "CS 301 · Data Structures",
            courseCode = "CS 301",
            sectionName = "Week 11",
            moduleType = "resource",
            uploadedAtMillis = 1_795_520_000_000L
        )
        db.courseMaterialDao().replaceSyncedMaterials(listOf(mat))
        assertEquals(1, db.courseMaterialDao().getAllMaterialsOnce().size)

        // Simulate Moodle connection failure and confirm existing task list is preserved
        engine.simulateConnectionError(TaskSource.MOODLE, "HTTP 503 Maintenance")
        val status = prefs.moodleSyncStatus.first()
        assertEquals(SyncState.ERROR, status.state)
        assertEquals("HTTP 503 Maintenance", status.errorMessage)
        assertEquals(2, db.todoDao().getAllTasksOnce().size)

        db.close()
    }

    @Test
    fun `initial demo list has strictly one task and top-right button toggles light and dark mode`() {
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("task_card_demo_moodle_1"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("task_card_demo_moodle_1").assertIsDisplayed()

        val app = composeRule.activity.application as CampusFlowApp
        val db = app.container.database
        val initialTasks = runBlocking { db.todoDao().getAllTasksOnce() }
        assertEquals(1, initialTasks.size)
        assertEquals("demo_moodle_1", initialTasks[0].id)

        // Toggle Light -> Dark via top-right Home button
        composeRule.onNodeWithTag("home_theme_toggle_btn").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(
                hasTestTag("home_theme_toggle_btn") and hasStateDescription("dark")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(ColorMode.DARK, runBlocking { app.container.preferencesRepository.userSettings.first() }.colorMode)

        // Toggle Dark -> Light via top-right Home button
        composeRule.onNodeWithTag("home_theme_toggle_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(
                hasTestTag("home_theme_toggle_btn") and hasStateDescription("light")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(ColorMode.LIGHT, runBlocking { app.container.preferencesRepository.userSettings.first() }.colorMode)
    }

    @Test
    fun `horizontal pager swipe and bottom nav tabs switch between tasks calendar and settings`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("main_horizontal_pager").assertIsDisplayed()
        composeRule.onNodeWithTag("home_task_list").assertIsDisplayed()

        // Swipe left from Tasks -> Calendar
        composeRule.onNodeWithTag("main_horizontal_pager").performTouchInput { swipeLeft() }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("calendar_grid_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("calendar_grid_card").assertIsDisplayed()

        // Swipe left from Calendar -> Settings
        composeRule.onNodeWithTag("main_horizontal_pager").performTouchInput { swipeLeft() }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_list").assertIsDisplayed()

        // Swipe right from Settings -> Calendar
        composeRule.onNodeWithTag("main_horizontal_pager").performTouchInput { swipeRight() }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("calendar_grid_card").fetchSemanticsNodes().isNotEmpty()
        }

        // Tap bottom nav Tasks tab back to Home
        composeRule.onNodeWithTag("nav_tasks").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("home_task_list").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `calendar screen shows teacher uploads and due homework when clicking day or week`() {
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("task_card_demo_moodle_1"))
                .fetchSemanticsNodes().isNotEmpty()
        }

        val app = composeRule.activity.application as CampusFlowApp
        val db = app.container.database
        val demoTask = runBlocking { db.todoDao().getAllTasksOnce() }[0]
        val demoMat = runBlocking { db.courseMaterialDao().getAllMaterialsOnce() }[0]
        val matDayKey = CalendarHelper.dayKey(demoMat.uploadedAtMillis)
        val taskDueMillis = demoTask.dueEpochMillis!!
        val taskWeekStart = CalendarHelper.startOfWeekMondayMillis(taskDueMillis)

        // Navigate to Calendar screen
        composeRule.onNodeWithTag("nav_calendar").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("calendar_grid_card").fetchSemanticsNodes().isNotEmpty()
        }

        // Click the day containing teacher upload
        composeRule.onNodeWithTag("calendar_day_$matDayKey").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_list")
            .performScrollToNode(hasTestTag("calendar_material_${demoMat.id}"))
        composeRule.onNodeWithTag("calendar_material_${demoMat.id}").assertIsDisplayed()

        // Switch to Week mode and click the week row containing the due task
        composeRule.onNodeWithTag("calendar_list")
            .performScrollToNode(hasTestTag("calendar_mode_week"))
        composeRule.onNodeWithTag("calendar_mode_week").performClick()
        composeRule.waitForIdle()

        val monthStart = CalendarHelper.startOfMonthMillis(
            java.util.Calendar.getInstance().apply { timeInMillis = taskDueMillis }.get(java.util.Calendar.YEAR),
            java.util.Calendar.getInstance().apply { timeInMillis = taskDueMillis }.get(java.util.Calendar.MONTH)
        )
        val weekRowIndex = CalendarHelper.buildMonthWeeks(
            monthStartMillis = monthStart,
            tasks = listOf(demoTask),
            materials = listOf(demoMat)
        ).indexOfFirst { it.weekStartMillis == taskWeekStart }.coerceAtLeast(0)

        composeRule.onNodeWithTag("calendar_week_btn_$weekRowIndex").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_list")
            .performScrollToNode(hasTestTag("task_card_${demoTask.id}"))
        composeRule.onNode(
            hasTestTag("task_card_${demoTask.id}") and hasAnyAncestor(hasTestTag("calendar_list"))
        ).assertIsDisplayed()
    }

    @Test
    fun `integrated moodle sync inside settings demo error lab guide and language switching work cleanly`() {
        composeRule.waitForIdle()

        // Toggle completion on demo_moodle_1
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("task_checkbox_demo_moodle_1"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("task_checkbox_demo_moodle_1").performClick()
        composeRule.waitForIdle()

        // Tap Moodle status pill on Home -> navigates to Settings & scrolls to Moodle Sync card
        composeRule.onNodeWithTag("home_moodle_status_pill").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("sync_moodle_card").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Moodle Login from integrated Settings card and go back
        composeRule.onNodeWithTag("sync_moodle_card_primary_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("moodle_url_input").assertIsDisplayed()
        composeRule.onNodeWithTag("moodle_login_back_btn").performClick()
        composeRule.waitForIdle()

        // Switch Language to English & verify 3 tab labels
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("lang_option_en"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lang_option_en").performClick()
        // Scroll back to top so the bottom dock expands and displays tab text labels
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("sync_moodle_card"))
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Calendar"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_tasks").assert(hasText("Tasks"))
        composeRule.onNodeWithTag("nav_calendar").assert(hasText("Calendar"))
        composeRule.onNodeWithTag("nav_settings").assert(hasText("Settings"))

        // Switch Language to Simplified Chinese
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("lang_option_zh_cn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lang_option_zh_cn").performClick()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("sync_moodle_card"))
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("课程日历"))
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Trigger simulated Moodle error in Settings Demo Lab and open Guide screen
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("demo_error_btn"))
        composeRule.onNodeWithTag("demo_error_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_guide_card"))
        composeRule.onNodeWithTag("settings_guide_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guide_moodle_card").assertIsDisplayed()
        composeRule.onNodeWithTag("guide_back_btn").performClick()
        composeRule.waitForIdle()

        // Return to Tasks tab and verify demo task is still preserved despite error
        composeRule.onNodeWithTag("nav_tasks").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("task_card_demo_moodle_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Linear Algebra Problem Set 5").assertIsDisplayed()
    }

    @Test
    fun `default frosted glass bottom dock shrink and customization settings persist cleanly`() {
        composeRule.waitForIdle()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val initialSettings = runBlocking { PreferencesRepository(context).userSettings.first() }
        assertEquals(UiStyle.GLASS, initialSettings.uiStyle)
        assertEquals(16f, initialSettings.cornerRadiusDp)
        assertTrue(initialSettings.collapseNavOnScroll)

        // Bottom dock exists and shrinks on downward scroll inside Settings
        composeRule.onNodeWithTag("bottom_nav_dock").assertIsDisplayed()
        val expandedWidth = composeRule.onNodeWithTag("bottom_nav_dock")
            .fetchSemanticsNode().boundsInRoot.width

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_list").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_guide_card"))
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onNodeWithTag("bottom_nav_dock")
                .fetchSemanticsNode().boundsInRoot.width < expandedWidth * 0.7f
        }

        // Toggle Glass Auto-Adjust, Sunset background, Collapse Nav, Compact Mode, Notes Preview, Due Soon, and Wi-Fi Only
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("glass_auto_switch"))
        composeRule.onNodeWithTag("glass_auto_switch").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("pick_bg_photo_btn"))
        composeRule.onNodeWithTag("collapse_nav_switch")
            .assertIsDisplayed()
            .assertIsOn()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("collapse_nav_switch") and isOff())
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("collapse_nav_switch").assertIsOff()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("bg_preset_sunset"))
        composeRule.onNodeWithTag("bg_preset_sunset").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("due_soon_chip_24"))
        composeRule.onNodeWithTag("due_soon_chip_24").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("demo_reset_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("compact_mode_switch").performClick()
        composeRule.onNodeWithTag("notes_preview_switch").performClick()
        composeRule.waitForIdle()

        val app = composeRule.activity.application as CampusFlowApp
        composeRule.waitUntil(timeoutMillis = 5_000) {
            val s = runBlocking { app.container.preferencesRepository.userSettings.first() }
            !s.glassAutoAdjust &&
                !s.collapseNavOnScroll &&
                s.backgroundPreset == BackgroundPreset.SUNSET &&
                s.dueSoonHours == 24 &&
                s.compactMode &&
                s.showTaskNotesPreview
        }

        // Verify Moodle mobile launch redirect Base64 token extraction
        val encoded = Base64.encodeToString("sig_abc:::deadbeef1234567890abcdef12345678".toByteArray(), Base64.NO_WRAP)
        val extracted = MoodleApiClient.extractTokenFromLaunchRedirect("campusflow://token=$encoded")
        assertEquals("deadbeef1234567890abcdef12345678", extracted)
    }
}
