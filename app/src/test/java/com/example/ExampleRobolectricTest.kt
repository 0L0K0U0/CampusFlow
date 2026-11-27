package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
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
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundPreset
import com.example.data.model.ColorMode
import com.example.data.model.ColorPalette
import com.example.data.model.CourseMaterialEntity
import com.example.data.model.MoodleCourseAttachment
import com.example.data.model.MoodleCourseEntity
import com.example.data.model.MoodleCourseItemEntity
import com.example.data.model.MoodleCourseSectionEntity
import com.example.data.model.MoodleForumPostEntity
import com.example.data.model.SyncState
import com.example.data.model.TaskCategory
import com.example.data.model.TaskSource
import com.example.data.model.TodoTaskEntity
import com.example.data.model.UiStyle
import com.example.data.remote.MoodleApiClient
import com.example.domain.CalendarHelper
import com.example.domain.ClockAlarmHelper
import com.example.domain.TaskSyncEngine
import com.example.widget.DeadlineCountdownWidgetProvider
import com.example.widget.TodayOverviewEntry
import com.example.widget.TodayOverviewWidgetProvider
import com.example.widget.UpcomingTasksWidgetProvider
import com.example.widget.WidgetDataLoader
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
    fun `initial launch starts clean without demo data and top-right button toggles light and dark mode`() {
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("empty_connect_moodle_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("empty_connect_moodle_btn").assertIsDisplayed()

        val app = composeRule.activity.application as CampusFlowApp
        val db = app.container.database
        val initialTasks = runBlocking { db.todoDao().getAllTasksOnce() }
        val initialMaterials = runBlocking { db.courseMaterialDao().getAllMaterialsOnce() }
        assertTrue(initialTasks.isEmpty())
        assertTrue(initialMaterials.isEmpty())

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
    fun `horizontal pager swipe and bottom nav tabs switch between tasks calendar courses and settings`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("main_horizontal_pager").assertIsDisplayed()
        composeRule.onNodeWithTag("home_task_list").assertIsDisplayed()

        // Swipe left from Tasks -> Calendar
        composeRule.onNodeWithTag("main_horizontal_pager").performTouchInput { swipeLeft() }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("calendar_grid_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("calendar_grid_card").assertIsDisplayed()

        // Swipe left from Calendar -> Courses
        composeRule.onNodeWithTag("main_horizontal_pager").performTouchInput { swipeLeft() }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("courses_portal_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("courses_portal_list").assertIsDisplayed()

        // Swipe left from Courses -> Settings
        composeRule.onNodeWithTag("main_horizontal_pager").performTouchInput { swipeLeft() }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_list").assertIsDisplayed()

        // Swipe right from Settings -> Courses -> Calendar
        composeRule.onNodeWithTag("main_horizontal_pager").performTouchInput { swipeRight() }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("courses_portal_list").fetchSemanticsNodes().isNotEmpty()
        }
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

        val app = composeRule.activity.application as CampusFlowApp
        val db = app.container.database
        val now = System.currentTimeMillis()
        val task = TodoTaskEntity(
            id = "test_moodle_cal_1",
            title = "Linear Algebra Problem Set 5",
            category = TaskCategory.ASSIGNMENT,
            courseName = "MATH 202 · Linear Algebra",
            courseCode = "MATH 202",
            dueEpochMillis = now + 6 * 3_600_000L,
            hasMoodleSource = true
        )
        val mat = CourseMaterialEntity(
            id = "test_mat_cal_1",
            title = "Week 11 Lecture Slides.pdf",
            courseName = "MATH 202 · Linear Algebra",
            courseCode = "MATH 202",
            sectionName = "Week 11",
            moduleType = "resource",
            uploadedAtMillis = now - 3_600_000L
        )
        runBlocking {
            db.todoDao().upsert(task)
            db.courseMaterialDao().upsertAll(listOf(mat))
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("task_card_${task.id}"))
                .fetchSemanticsNodes().isNotEmpty()
        }

        val matDayKey = CalendarHelper.dayKey(mat.uploadedAtMillis)
        val taskDueMillis = task.dueEpochMillis!!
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
            .performScrollToNode(hasTestTag("calendar_material_${mat.id}"))
        composeRule.onNodeWithTag("calendar_material_${mat.id}").assertIsDisplayed()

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
            tasks = listOf(task),
            materials = listOf(mat)
        ).indexOfFirst { it.weekStartMillis == taskWeekStart }.coerceAtLeast(0)

        composeRule.onNodeWithTag("calendar_week_btn_$weekRowIndex").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_list")
            .performScrollToNode(hasTestTag("task_card_${task.id}"))
        composeRule.onNode(
            hasTestTag("task_card_${task.id}") and hasAnyAncestor(hasTestTag("calendar_list"))
        ).assertIsDisplayed()
    }

    @Test
    fun `integrated moodle sync inside settings guide and language switching work cleanly`() {
        composeRule.waitForIdle()

        val app = composeRule.activity.application as CampusFlowApp
        val db = app.container.database
        val task = TodoTaskEntity(
            id = "test_moodle_int_1",
            title = "Linear Algebra Problem Set 5",
            category = TaskCategory.ASSIGNMENT,
            courseName = "MATH 202 · Linear Algebra",
            courseCode = "MATH 202",
            dueEpochMillis = System.currentTimeMillis() + 6 * 3_600_000L,
            hasMoodleSource = true
        )
        runBlocking { db.todoDao().upsert(task) }

        // Toggle completion on test task
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("task_checkbox_${task.id}"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("task_checkbox_${task.id}").performClick()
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
        composeRule.onNodeWithTag("nav_courses").assert(hasText("Courses"))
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

        // Scroll to Guide card and open Guide screen
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_guide_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_guide_card").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("guide_moodle_card"))
                .fetchSemanticsNodes()
                .any { it.boundsInRoot.height > 0f }
        }
        composeRule.onNodeWithTag("guide_moodle_card").assertIsDisplayed()
        composeRule.onNodeWithTag("guide_back_btn").performClick()
        composeRule.waitForIdle()

        // Return to Tasks tab and verify task is preserved
        composeRule.onNodeWithTag("nav_tasks").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("task_card_${task.id}").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Linear Algebra Problem Set 5").assertIsDisplayed()
    }

    @Test
    fun `default frosted glass bottom dock shrink and customization settings persist cleanly`() {
        composeRule.waitForIdle()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val initialSettings = runBlocking { PreferencesRepository(context).userSettings.first() }
        assertEquals(UiStyle.GLASS, initialSettings.uiStyle)
        assertEquals(ColorMode.LIGHT, initialSettings.colorMode)
        assertEquals(ColorPalette.MACARON, initialSettings.colorPalette)
        assertEquals(28f, initialSettings.cornerRadiusDp)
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

        // Toggle Glass Auto-Adjust, Sunset background, Collapse Nav, Compact Mode, Notes Preview, and Due Soon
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
            .performScrollToNode(hasTestTag("clear_completed_btn"))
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

    @Test
    fun `macaron button palette and current semester course selection persist and filter todo list`() {
        composeRule.waitForIdle()
        val app = composeRule.activity.application as CampusFlowApp
        val db = app.container.database
        val courseTask = TodoTaskEntity(
            id = "test_moodle_sem_1",
            title = "Linear Algebra Problem Set 5",
            category = TaskCategory.ASSIGNMENT,
            courseName = "MATH 202 · Linear Algebra",
            courseCode = "MATH 202",
            dueEpochMillis = System.currentTimeMillis() + 6 * 3_600_000L,
            hasMoodleSource = true
        )
        runBlocking { db.todoDao().upsert(courseTask) }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("task_card_${courseTask.id}"))
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Settings
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_list")
                .fetchSemanticsNodes()
                .any { it.boundsInRoot.left == 0f && it.boundsInRoot.width > 0f }
        }

        // Verify Macaron is default, switch to Academic, then customize button color
        assertEquals(
            ColorPalette.MACARON,
            runBlocking { app.container.preferencesRepository.userSettings.first() }.colorPalette
        )
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("due_soon_chip_24"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("palette_option_academic").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("palette_option_academic") and isSelected())
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(
            ColorPalette.ACADEMIC,
            runBlocking { app.container.preferencesRepository.userSettings.first() }.colorPalette
        )

        // Select Custom palette and apply a custom hex button color
        composeRule.onNodeWithTag("palette_option_custom").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("palette_option_custom") and isSelected())
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("custom_color_apply_btn"))
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("custom_color_hex_input")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("custom_color_hex_input").performTextReplacement("#FF6B6B")
        composeRule.onNodeWithTag("custom_color_apply_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(
                hasTestTag("custom_color_hex_input") and hasText("#FF6B6B")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        val updatedSettings = runBlocking { app.container.preferencesRepository.userSettings.first() }
        assertEquals(ColorPalette.CUSTOM, updatedSettings.colorPalette)
        assertEquals(0xFFFF6B6BL, updatedSettings.customButtonColorArgb)

        // Open Current Semester Courses secondary screen from Settings and uncheck MATH 202
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_semester_courses_card"))
        composeRule.onNodeWithTag("settings_semester_courses_card").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("semester_courses_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("semester_course_MATH 202 · Linear Algebra").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("semester_courses_select_all_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("semester_courses_back_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_list").fetchSemanticsNodes().isNotEmpty()
        }

        // Return to Home Tasks tab: MATH 202 task must be hidden
        composeRule.onNodeWithTag("nav_tasks").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("home_task_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("task_card_${courseTask.id}").fetchSemanticsNodes().isEmpty()
        }

        // Open Current Semester Courses secondary screen directly from Tasks button and tap Show All
        composeRule.onNodeWithTag("home_semester_courses_btn").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("semester_courses_select_all_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("semester_courses_select_all_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("semester_courses_select_all_btn").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("semester_courses_back_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("task_card_${courseTask.id}").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("task_card_${courseTask.id}").assertIsDisplayed()
    }

    @Test
    fun `clicking task opens clock alarm reminder presets and computes exact alarm intent`() {
        composeRule.waitForIdle()
        val app = composeRule.activity.application as CampusFlowApp
        val db = app.container.database
        val dueCal = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_YEAR, 2)
            set(java.util.Calendar.HOUR_OF_DAY, 14)
            set(java.util.Calendar.MINUTE, 30)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val task = TodoTaskEntity(
            id = "test_alarm_task_1",
            title = "Compiler Lab 3 Submission",
            category = TaskCategory.ASSIGNMENT,
            courseName = "CS 410 · Compilers",
            courseCode = "CS 410",
            dueEpochMillis = dueCal.timeInMillis,
            hasMoodleSource = true
        )

        val schedule = ClockAlarmHelper.computeAlarmSchedule(task, leadMinutes = 45)!!
        assertEquals(13, schedule.hour)
        assertEquals(45, schedule.minute)
        assertFalse(schedule.isInPast)
        val alarmIntent = ClockAlarmHelper.buildSetAlarmIntent(schedule)
        assertEquals(AlarmClock.ACTION_SET_ALARM, alarmIntent.action)
        assertEquals(13, alarmIntent.getIntExtra(AlarmClock.EXTRA_HOUR, -1))
        assertEquals(45, alarmIntent.getIntExtra(AlarmClock.EXTRA_MINUTES, -1))
        assertEquals("Compiler Lab 3 Submission (CS 410 · Compilers)", alarmIntent.getStringExtra(AlarmClock.EXTRA_MESSAGE))

        runBlocking { db.todoDao().upsert(task) }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("task_card_${task.id}").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("task_card_${task.id}").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("clock_alarm_section").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("alarm_preset_30").performClick()
        composeRule.onNodeWithTag("alarm_scheduled_preview").assertIsDisplayed()

        composeRule.onNodeWithTag("alarm_preset_custom").performClick()
        composeRule.onNodeWithTag("alarm_custom_minutes_input").performTextReplacement("45")
        composeRule.onNodeWithTag("set_clock_alarm_btn").assertIsDisplayed()
    }

    @Test
    fun `desktop app widgets are registered and render upcoming tasks countdown and today uploads`() {
        composeRule.waitForIdle()
        val app = composeRule.activity.application as CampusFlowApp
        val context = app.applicationContext
        val resolvedReceivers = context.packageManager.queryBroadcastReceivers(
            Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(context.packageName),
            PackageManager.GET_META_DATA
        )
        val registeredNames = resolvedReceivers.map { it.activityInfo.name }
        assertTrue(registeredNames.contains(UpcomingTasksWidgetProvider::class.java.name))
        assertTrue(registeredNames.contains(DeadlineCountdownWidgetProvider::class.java.name))
        assertTrue(registeredNames.contains(TodayOverviewWidgetProvider::class.java.name))
        assertTrue(resolvedReceivers.all { it.activityInfo.metaData?.containsKey(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER) == true })

        val now = System.currentTimeMillis()
        val urgentTask = TodoTaskEntity(
            id = "widget_task_1",
            title = "Operating Systems Lab 2",
            category = TaskCategory.ASSIGNMENT,
            courseName = "CS 350 · Operating Systems",
            courseCode = "CS 350",
            dueEpochMillis = now + 2 * 3_600_000L,
            hasMoodleSource = true
        )
        val hiddenCourseTask = TodoTaskEntity(
            id = "widget_task_hidden",
            title = "Old Semester Essay",
            category = TaskCategory.ASSIGNMENT,
            courseName = "HIST 101 · World History",
            courseCode = "HIST 101",
            dueEpochMillis = now + 3_600_000L,
            hasMoodleSource = true
        )
        val upload = CourseMaterialEntity(
            id = "widget_mat_1",
            title = "Process Scheduling Slides.pdf",
            courseName = "CS 350 · Operating Systems",
            courseCode = "CS 350",
            sectionName = "Week 6",
            moduleType = "resource",
            uploadedAtMillis = now - 1_800_000L
        )

        runBlocking {
            app.container.database.todoDao().upsertAll(listOf(urgentTask, hiddenCourseTask))
            app.container.database.courseMaterialDao().upsertAll(listOf(upload))
            app.container.preferencesRepository.setCourseVisibleInSemester("HIST 101 · World History", false)
            app.container.preferencesRepository.setCustomButtonColor(0xFF10B981L)
        }

        val snapshot = runBlocking { WidgetDataLoader.load(context) }
        assertEquals(1, snapshot.pendingCount)
        assertEquals("widget_task_1", snapshot.nextUrgentTask?.id)
        assertEquals(0xFF10B981.toInt(), snapshot.theme.accentArgb)
        assertTrue(snapshot.todayEntries.any { it is TodayOverviewEntry.DueTaskEntry && it.task.id == "widget_task_1" })
        assertTrue(snapshot.todayEntries.any { it is TodayOverviewEntry.MaterialEntry && it.material.id == "widget_mat_1" })

        val upcomingViews = UpcomingTasksWidgetProvider.buildRemoteViews(context, snapshot, appWidgetId = 1)
        val countdownViews = DeadlineCountdownWidgetProvider.buildRemoteViews(context, snapshot, appWidgetId = 2)
        val todayViews = TodayOverviewWidgetProvider.buildRemoteViews(context, snapshot, appWidgetId = 3)
        assertEquals(R.layout.widget_upcoming_tasks, upcomingViews.layoutId)
        assertEquals(R.layout.widget_deadline_countdown, countdownViews.layoutId)
        assertEquals(R.layout.widget_today_overview, todayViews.layoutId)
    }

    @Test
    fun `courses portal displays selected semester moodle hub and supports toggling floating courses entry`() {
        composeRule.waitForIdle()
        val app = composeRule.activity.application as CampusFlowApp
        val db = app.container.database
        val now = System.currentTimeMillis()

        val selectedCourse = MoodleCourseEntity(
            courseKey = "CS 301 · Data Structures",
            moodleCourseId = 301L,
            shortName = "CS 301",
            fullName = "CS 301 · Data Structures & Algorithms",
            summaryText = "Weekly lectures, lab assignments, and algorithm reading guides.",
            courseUrl = "https://moodle.uni.edu/course/view.php?id=301",
            syncedAtMillis = now
        )
        val hiddenOldCourse = MoodleCourseEntity(
            courseKey = "HIST 100 · Ancient History",
            moodleCourseId = 100L,
            shortName = "HIST 100",
            fullName = "HIST 100 · Ancient History",
            courseUrl = "https://moodle.uni.edu/course/view.php?id=100",
            syncedAtMillis = now
        )
        val secGeneral = MoodleCourseSectionEntity(
            id = "sec_301_0",
            courseKey = selectedCourse.courseKey,
            moodleCourseId = 301L,
            sectionIndex = 0,
            title = "General",
            summaryText = "Welcome to CS 301! Lab sessions start Week 2."
        )
        val secWeek1 = MoodleCourseSectionEntity(
            id = "sec_301_1",
            courseKey = selectedCourse.courseKey,
            moodleCourseId = 301L,
            sectionIndex = 1,
            title = "Week 1: Trees & Graphs",
            summaryText = "Please review BFS/DFS slides before tutorial."
        )
        val labelItem = MoodleCourseItemEntity(
            id = "item_301_label",
            sectionId = secGeneral.id,
            courseKey = selectedCourse.courseKey,
            moodleCourseId = 301L,
            moodleModuleId = 1001L,
            sectionIndex = 0,
            sortOrder = 0,
            title = "Office Hours Note",
            moduleType = "label",
            descriptionText = "TA office hours are held every Wednesday at 15:00 in Room 402."
        )
        val pageItem = MoodleCourseItemEntity(
            id = "item_301_page",
            sectionId = secWeek1.id,
            courseKey = selectedCourse.courseKey,
            moodleCourseId = 301L,
            moodleModuleId = 1002L,
            sectionIndex = 1,
            sortOrder = 0,
            title = "Syllabus & Grading Policy",
            moduleType = "page",
            descriptionText = "Course policy overview",
            pageContentText = "Assignments 40%, Quizzes 20%, Final Exam 40%.",
            url = "https://moodle.uni.edu/mod/page/view.php?id=1002"
        )
        val folderItem = MoodleCourseItemEntity(
            id = "item_301_folder",
            sectionId = secWeek1.id,
            courseKey = selectedCourse.courseKey,
            moodleCourseId = 301L,
            moodleModuleId = 1003L,
            sectionIndex = 1,
            sortOrder = 1,
            title = "Week 1 Slides & Starter Code",
            moduleType = "folder",
            attachmentsJson = MoodleApiClient.encodeAttachments(
                listOf(
                    MoodleCourseAttachment("W1_Slides.pdf", "https://moodle.uni.edu/pluginfile.php/1003/W1_Slides.pdf", 204800L),
                    MoodleCourseAttachment("Starter.zip", "https://moodle.uni.edu/pluginfile.php/1003/Starter.zip", 51200L)
                )
            ),
            url = "https://moodle.uni.edu/mod/folder/view.php?id=1003"
        )
        val assignTask = TodoTaskEntity(
            id = "task_301_assign",
            title = "Lab 1 Balanced Trees",
            category = TaskCategory.ASSIGNMENT,
            courseName = selectedCourse.courseKey,
            courseCode = "CS 301",
            dueEpochMillis = now + 86_400_000L,
            hasMoodleSource = true,
            moodleUrl = "https://moodle.uni.edu/mod/assign/view.php?id=1004"
        )
        val assignItem = MoodleCourseItemEntity(
            id = "item_301_assign",
            sectionId = secWeek1.id,
            courseKey = selectedCourse.courseKey,
            moodleCourseId = 301L,
            moodleModuleId = 1004L,
            sectionIndex = 1,
            sortOrder = 2,
            title = "Lab 1 Balanced Trees",
            moduleType = "assign",
            dueAtMillis = assignTask.dueEpochMillis,
            linkedTaskId = assignTask.id,
            url = assignTask.moodleUrl
        )
        val forumPost = MoodleForumPostEntity(
            id = "post_301_1",
            courseKey = selectedCourse.courseKey,
            moodleCourseId = 301L,
            forumId = 50L,
            forumName = "Announcements",
            isAnnouncementForum = true,
            discussionId = 88L,
            subject = "Midterm Date Confirmed",
            messageText = "The midterm exam will take place in Week 8.",
            authorName = "Prof. Lin",
            pinned = true,
            createdAtMillis = now - 3_600_000L,
            url = "https://moodle.uni.edu/mod/forum/discuss.php?d=88"
        )

        runBlocking {
            app.container.preferencesRepository.setCourseVisibleInSemester(hiddenOldCourse.courseKey, false)
            db.todoDao().upsert(assignTask)
            db.moodleCoursePortalDao().replaceAllPortalData(
                courses = listOf(selectedCourse, hiddenOldCourse),
                sections = listOf(secGeneral, secWeek1),
                items = listOf(labelItem, pageItem, folderItem, assignItem),
                posts = listOf(forumPost)
            )
        }

        // Open Courses 4th tab from bottom bar
        composeRule.onNodeWithTag("nav_courses").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("course_portal_card_${selectedCourse.courseKey}")
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            composeRule.onAllNodesWithTag("course_portal_card_${hiddenOldCourse.courseKey}")
                .fetchSemanticsNodes().isEmpty()
        )

        // Click CS 301 card -> Native Course Moodle Detail Hub
        composeRule.onNodeWithTag("course_portal_card_${selectedCourse.courseKey}").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("course_detail_hero").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("course_detail_open_web_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("course_announcements_card").assertIsDisplayed()
        composeRule.onNodeWithText("Midterm Date Confirmed").assertIsDisplayed()

        // Scroll to General section label & Week 1 Page reader
        composeRule.onNodeWithTag("course_detail_list")
            .performScrollToNode(hasTestTag("course_label_item_1001"))
        composeRule.onNodeWithTag("course_label_item_1001").assertIsDisplayed()

        composeRule.onNodeWithTag("course_detail_list")
            .performScrollToNode(hasTestTag("course_read_page_btn_1002"))
        composeRule.onNodeWithTag("course_read_page_btn_1002").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("course_page_reader_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(
            hasText("Assignments 40%, Quizzes 20%, Final Exam 40%.") and
                hasAnyAncestor(hasTestTag("course_page_reader_dialog"))
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("course_page_reader_close_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("course_page_reader_dialog").fetchSemanticsNodes().isEmpty()
        }

        // Navigate back to Courses tab, then open Settings and toggle Courses tab off -> 3 tabs + floating button
        composeRule.onNodeWithTag("course_detail_back_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_list")
                .fetchSemanticsNodes()
                .any { it.boundsInRoot.left == 0f && it.boundsInRoot.width > 0f }
        }
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("bg_preset_sunset"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("show_courses_tab_switch")
            .assertIsDisplayed()
            .assertIsOn()
            .performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_courses").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("nav_tasks").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("home_floating_courses_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_floating_courses_btn").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("courses_portal_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("course_portal_card_${selectedCourse.courseKey}").assertIsDisplayed()
    }

    @Test
    fun `room migration 2 to 3 preserves existing tasks and adds course portal tables`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_2_3_test.db"
        context.deleteDatabase(dbName)

        val sqliteDb = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(
            context.getDatabasePath(dbName).apply { parentFile?.mkdirs() },
            null
        )
        sqliteDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS todo_tasks (
                id TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                courseName TEXT,
                courseCode TEXT,
                dueEpochMillis INTEGER,
                isDatePending INTEGER NOT NULL,
                isCompleted INTEGER NOT NULL,
                completedAtMillis INTEGER,
                hasMoodleSource INTEGER NOT NULL,
                hasManualSource INTEGER NOT NULL,
                moodleEventId TEXT,
                moodleUrl TEXT,
                moodleModuleType TEXT,
                notes TEXT,
                dedupKey TEXT,
                createdAtMillis INTEGER NOT NULL,
                updatedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqliteDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS course_materials (
                id TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                courseName TEXT,
                courseCode TEXT,
                sectionName TEXT,
                moduleType TEXT NOT NULL,
                fileName TEXT,
                fileSizeBytes INTEGER,
                mimeType TEXT,
                url TEXT,
                summary TEXT,
                uploadedAtMillis INTEGER NOT NULL,
                isDemo INTEGER NOT NULL,
                createdAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqliteDb.execSQL(
            """
            INSERT INTO todo_tasks (
                id, title, category, courseName, courseCode, dueEpochMillis,
                isDatePending, isCompleted, completedAtMillis, hasMoodleSource,
                hasManualSource, moodleEventId, moodleUrl, moodleModuleType,
                notes, dedupKey, createdAtMillis, updatedAtMillis
            ) VALUES (
                'legacy_1', 'Pre-migration Task', 'ASSIGNMENT', 'CS 200', 'CS 200', 1795600000000,
                0, 0, NULL, 1, 0, 'ev_1', 'https://moodle.uni.edu/mod/assign/view.php?id=1', 'assign',
                NULL, 'cs200_pre', 1000, 1000
            )
            """.trimIndent()
        )
        sqliteDb.version = 2
        sqliteDb.close()

        val migratedDb = androidx.room.Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        val tasks = migratedDb.todoDao().getAllTasksOnce()
        assertEquals(1, tasks.size)
        assertEquals("legacy_1", tasks.first().id)

        migratedDb.moodleCoursePortalDao().replaceAllPortalData(
            courses = listOf(
                MoodleCourseEntity(
                    courseKey = "CS 200",
                    moodleCourseId = 200L,
                    shortName = "CS 200",
                    fullName = "CS 200 Systems",
                    courseUrl = "https://moodle.uni.edu/course/view.php?id=200"
                )
            ),
            sections = emptyList(),
            items = emptyList(),
            posts = emptyList()
        )
        assertEquals(1, migratedDb.moodleCoursePortalDao().getCoursesOnce().size)
        migratedDb.close()
        context.deleteDatabase(dbName)
    }
}
