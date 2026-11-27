package com.example

import com.example.data.model.AppLanguage
import com.example.data.model.CompletionFilter
import com.example.data.model.CourseMaterialEntity
import com.example.data.model.TaskCategory
import com.example.data.model.TaskSource
import com.example.data.model.TaskUrgency
import com.example.data.model.TodoTaskEntity
import com.example.data.remote.MoodleApiClient
import com.example.data.remote.MoodleCourseDto
import com.example.data.remote.MoodleCourseModuleDto
import com.example.data.remote.MoodleCourseSectionDto
import com.example.data.remote.MoodleForumDiscussionDto
import com.example.data.remote.MoodleForumDto
import com.example.data.remote.MoodleModuleContentDto
import com.example.data.remote.MoodleModuleDateDto
import com.example.data.remote.MoodlePageDto
import com.example.domain.CalendarHelper
import com.example.domain.CalendarSelectionMode
import com.example.domain.TaskFilterSorter
import com.example.domain.TaskFilterState
import com.example.ui.i18n.EffectiveLanguage
import com.example.ui.i18n.resolveEffectiveLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class CampusFlowDomainTest {

    @Test
    fun `moodle module classification categorizes quiz assignment exam and other`() {
        assertEquals(
            TaskCategory.QUIZ,
            MoodleApiClient.classifyMoodleCategory("quiz", "Week 3 Reading Check", null)
        )
        assertEquals(
            TaskCategory.ASSIGNMENT,
            MoodleApiClient.classifyMoodleCategory("assign", "Lab 2 Implementation", "due")
        )
        assertEquals(
            TaskCategory.EXAM,
            MoodleApiClient.classifyMoodleCategory("quiz", "CS301 Final Exam", null)
        )
        assertEquals(
            TaskCategory.OTHER,
            MoodleApiClient.classifyMoodleCategory("forum", "Course Feedback Survey", null)
        )
    }

    @Test
    fun `moodle course material extraction parses teacher uploads and skips assign modules`() {
        val now = 1_795_500_000_000L
        val course = MoodleCourseDto(
            id = 42L,
            shortname = "CS 301",
            fullname = "CS 301 · Data Structures"
        )
        val sections = listOf(
            MoodleCourseSectionDto(
                id = 10L,
                name = "Week 6: Trees & Heaps",
                visible = 1,
                modules = listOf(
                    MoodleCourseModuleDto(
                        id = 101L,
                        url = "https://moodle.uni.edu/mod/resource/view.php?id=101",
                        name = "Lecture 12 Slides",
                        modname = "resource",
                        visible = 1,
                        contents = listOf(
                            MoodleModuleContentDto(
                                type = "file",
                                filename = "L12_Heaps.pdf",
                                fileurl = "https://moodle.uni.edu/pluginfile.php/101/L12_Heaps.pdf",
                                filesize = 1_250_000L,
                                timemodified = 1_795_480_000L
                            )
                        )
                    ),
                    MoodleCourseModuleDto(
                        id = 102L,
                        url = "https://moodle.uni.edu/mod/url/view.php?id=102",
                        name = "Visualgo Heap Demo",
                        modname = "url",
                        visible = 1,
                        dates = listOf(
                            MoodleModuleDateDto(label = "Opened", timestamp = 1_795_490_000L)
                        )
                    ),
                    MoodleCourseModuleDto(
                        id = 103L,
                        url = "https://moodle.uni.edu/mod/assign/view.php?id=103",
                        name = "Lab 3 Heap Priority Queue",
                        modname = "assign",
                        visible = 1
                    )
                )
            )
        )

        val materials = MoodleApiClient.extractCourseMaterials(
            baseUrl = "https://moodle.uni.edu",
            course = course,
            sections = sections,
            nowMillis = now
        )

        assertEquals(2, materials.size)
        assertEquals("Lecture 12 Slides", materials[0].title)
        assertEquals("L12_Heaps.pdf", materials[0].fileName)
        assertEquals(1_795_480_000L * 1000L, materials[0].uploadedAtMillis)
        assertEquals(1_250_000L, materials[0].fileSizeBytes)
        assertEquals("CS 301", materials[0].courseCode)
        assertEquals("Week 6: Trees & Heaps", materials[0].sectionName)
        assertEquals("Visualgo Heap Demo", materials[1].title)
        assertEquals(1_795_490_000L * 1000L, materials[1].uploadedAtMillis)

        // Historical 2025 file whose timemodified was bumped in 2026 must preserve its 2025 timecreated upload date,
        // and undated modules must NOT fall back to nowMillis (today).
        val oldUploadSec = 1_764_140_000L // 2025-11-26
        val bumpedModSec = 1_795_680_000L // 2026-11-26
        val edgeSections = listOf(
            MoodleCourseSectionDto(
                id = 20L,
                name = "Archive",
                visible = 1,
                modules = listOf(
                    MoodleCourseModuleDto(
                        id = 201L,
                        name = "2025 Lecture Slides",
                        modname = "resource",
                        visible = 1,
                        contents = listOf(
                            MoodleModuleContentDto(
                                type = "file",
                                filename = "L10_2025.pdf",
                                timecreated = oldUploadSec,
                                timemodified = bumpedModSec
                            )
                        )
                    ),
                    MoodleCourseModuleDto(
                        id = 202L,
                        name = "Undated Course Page",
                        modname = "page",
                        visible = 1
                    ),
                    MoodleCourseModuleDto(
                        id = 203L,
                        name = "Folder via contentsinfo",
                        modname = "folder",
                        visible = 1,
                        contentsinfo = com.example.data.remote.MoodleContentsInfoDto(lastmodified = oldUploadSec)
                    )
                )
            )
        )
        val edgeMaterials = MoodleApiClient.extractCourseMaterials(
            baseUrl = "https://moodle.uni.edu",
            course = course,
            sections = edgeSections,
            nowMillis = bumpedModSec * 1000L
        )
        assertEquals(3, edgeMaterials.size)
        assertEquals(oldUploadSec * 1000L, edgeMaterials[0].uploadedAtMillis)
        assertEquals(0L, edgeMaterials[1].uploadedAtMillis)
        assertEquals(oldUploadSec * 1000L, edgeMaterials[2].uploadedAtMillis)

        val todayStart = CalendarHelper.startOfDayMillis(bumpedModSec * 1000L)
        val todayEnd = CalendarHelper.endOfDayMillis(bumpedModSec * 1000L)
        assertTrue(CalendarHelper.filterMaterialsInRange(edgeMaterials, todayStart, todayEnd).isEmpty())
    }

    @Test
    fun `calendar helper builds monday-first weeks and filters uploads and due tasks by day and week`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 11, 14, 0, 0) // Wednesday Nov 11, 2026
            set(Calendar.MILLISECOND, 0)
        }
        val wedMillis = cal.timeInMillis
        val tueCal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 10, 10, 0, 0) // Tuesday same week
            set(Calendar.MILLISECOND, 0)
        }
        val tueMillis = tueCal.timeInMillis
        val nextWeekCal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 18, 10, 0, 0) // Next Wednesday
            set(Calendar.MILLISECOND, 0)
        }
        val nextWeekMillis = nextWeekCal.timeInMillis

        val matTue = CourseMaterialEntity(
            id = "mat_tue",
            title = "Tuesday Slides.pdf",
            courseName = "CS 301",
            courseCode = "CS 301",
            sectionName = "Week 10",
            moduleType = "resource",
            uploadedAtMillis = tueMillis
        )
        val matWed = matTue.copy(
            id = "mat_wed",
            title = "Wednesday Notes.pdf",
            uploadedAtMillis = wedMillis
        )
        val taskWed = TodoTaskEntity(
            id = "task_wed",
            title = "Wednesday Homework",
            category = TaskCategory.ASSIGNMENT,
            courseName = "CS 301",
            courseCode = "CS 301",
            dueEpochMillis = wedMillis,
            hasMoodleSource = true
        )
        val taskNextWeek = taskWed.copy(
            id = "task_next_week",
            title = "Next Week Quiz",
            dueEpochMillis = nextWeekMillis
        )

        val monthStart = CalendarHelper.startOfMonthMillis(2026, Calendar.NOVEMBER)
        val weeks = CalendarHelper.buildMonthWeeks(
            monthStartMillis = monthStart,
            tasks = listOf(taskWed, taskNextWeek),
            materials = listOf(matTue, matWed),
            todayMillis = wedMillis
        )
        assertTrue(weeks.isNotEmpty())
        assertEquals(7, weeks.first().days.size)
        val wedCell = weeks.flatMap { it.days }.first { it.dayKey == "2026-11-11" }
        assertTrue(wedCell.hasUploads)
        assertTrue(wedCell.hasDueTasks)

        // Day mode on Nov 11 -> only matWed & taskWed
        val (dayStart, dayEnd) = CalendarHelper.selectedRangeBounds(wedMillis, CalendarSelectionMode.DAY)
        assertEquals(listOf("mat_wed"), CalendarHelper.filterMaterialsInRange(listOf(matTue, matWed), dayStart, dayEnd).map { it.id })
        assertEquals(listOf("task_wed"), CalendarHelper.filterTasksInRange(listOf(taskWed, taskNextWeek), dayStart, dayEnd).map { it.id })

        // Week mode on Nov 11 -> matWed + matTue, and taskWed (not taskNextWeek)
        val (weekStart, weekEnd) = CalendarHelper.selectedRangeBounds(wedMillis, CalendarSelectionMode.WEEK)
        assertEquals(listOf("mat_wed", "mat_tue"), CalendarHelper.filterMaterialsInRange(listOf(matTue, matWed), weekStart, weekEnd).map { it.id })
        assertEquals(listOf("task_wed"), CalendarHelper.filterTasksInRange(listOf(taskWed, taskNextWeek), weekStart, weekEnd).map { it.id })
    }

    @Test
    fun `filter and sorter orders overdue first then due soon then date pending then completed`() {
        val now = 1_795_500_000_000L
        val tasks = listOf(
            TodoTaskEntity(
                id = "t_done",
                title = "Done Task",
                category = TaskCategory.OTHER,
                courseName = "CS 101",
                courseCode = "CS 101",
                dueEpochMillis = now - TimeUnit.HOURS.toMillis(1),
                isCompleted = true,
                hasManualSource = true
            ),
            TodoTaskEntity(
                id = "t_pending_date",
                title = "TBD Project",
                category = TaskCategory.ASSIGNMENT,
                courseName = "CS 101",
                courseCode = "CS 101",
                dueEpochMillis = null,
                isDatePending = true,
                hasMoodleSource = true
            ),
            TodoTaskEntity(
                id = "t_overdue",
                title = "Overdue Lab",
                category = TaskCategory.ASSIGNMENT,
                courseName = "CS 301",
                courseCode = "CS 301",
                dueEpochMillis = now - TimeUnit.HOURS.toMillis(3),
                hasMoodleSource = true
            ),
            TodoTaskEntity(
                id = "t_due_soon",
                title = "Due Soon Quiz",
                category = TaskCategory.QUIZ,
                courseName = "CS 301",
                courseCode = "CS 301",
                dueEpochMillis = now + TimeUnit.HOURS.toMillis(6),
                hasMoodleSource = true
            )
        )
        val sorted = TaskFilterSorter.filterAndSort(tasks, TaskFilterState(), now)

        assertEquals(TaskUrgency.OVERDUE, TaskFilterSorter.computeUrgency(sorted.first(), now))
        assertTrue(sorted.last().isCompleted)

        val onlyMoodle = TaskFilterSorter.filterAndSort(
            tasks,
            TaskFilterState(sourceFilter = TaskSource.MOODLE, completionFilter = CompletionFilter.INCOMPLETE),
            now
        )
        assertTrue(onlyMoodle.all { it.hasMoodleSource && !it.isCompleted })
        assertEquals(3, onlyMoodle.size)
    }

    @Test
    fun `supported locales resolve properly and unsupported system locale falls back to Simplified Chinese`() {
        assertEquals(
            EffectiveLanguage.JA,
            resolveEffectiveLanguage(AppLanguage.FOLLOW_SYSTEM, Locale.JAPANESE)
        )
        assertEquals(
            EffectiveLanguage.FR,
            resolveEffectiveLanguage(AppLanguage.FOLLOW_SYSTEM, Locale.FRENCH)
        )
        assertEquals(
            EffectiveLanguage.KO,
            resolveEffectiveLanguage(AppLanguage.FOLLOW_SYSTEM, Locale.KOREAN)
        )
        assertEquals(
            EffectiveLanguage.ZH_TW,
            resolveEffectiveLanguage(AppLanguage.FOLLOW_SYSTEM, Locale.TRADITIONAL_CHINESE)
        )
        assertEquals(
            EffectiveLanguage.ES,
            resolveEffectiveLanguage(AppLanguage.FOLLOW_SYSTEM, Locale("es", "ES"))
        )
        assertEquals(
            EffectiveLanguage.DE,
            resolveEffectiveLanguage(AppLanguage.FOLLOW_SYSTEM, Locale.GERMAN)
        )
        assertEquals(
            EffectiveLanguage.ZH_CN,
            resolveEffectiveLanguage(AppLanguage.FOLLOW_SYSTEM, Locale("ar"))
        )
        assertEquals(
            EffectiveLanguage.EN,
            resolveEffectiveLanguage(AppLanguage.FOLLOW_SYSTEM, Locale.US)
        )
        assertEquals(
            EffectiveLanguage.ZH_CN,
            resolveEffectiveLanguage(AppLanguage.FOLLOW_SYSTEM, Locale.SIMPLIFIED_CHINESE)
        )
    }

    @Test
    fun `moodle url normalization strips subpaths and builds mobile sso launch url`() {
        assertEquals(
            "https://moodle.uni.edu",
            MoodleApiClient.normalizeHttpsUrl("moodle.uni.edu/login/index.php?lang=en")
        )
        assertEquals(
            "https://lms.school.edu/moodle",
            MoodleApiClient.normalizeHttpsUrl("https://lms.school.edu/moodle/my/")
        )
        val launch = MoodleApiClient.buildMobileLaunchUrl("moodle.uni.edu/my/", "pass123")
        assertTrue(launch.startsWith("https://moodle.uni.edu/admin/tool/mobile/launch.php?"))
        assertTrue(launch.contains("urlscheme=campusflow"))
        assertTrue(launch.contains("passport=pass123"))
    }

    @Test
    fun `configurable due soon window and hide completed filter work accurately`() {
        val now = 1_795_500_000_000L
        val dueIn36h = TodoTaskEntity(
            id = "t_36h",
            title = "Quiz in 36h",
            category = TaskCategory.QUIZ,
            courseName = null,
            courseCode = null,
            dueEpochMillis = now + TimeUnit.HOURS.toMillis(36),
            isCompleted = false,
            hasManualSource = true
        )
        val completedTask = TodoTaskEntity(
            id = "t_done",
            title = "Completed Task",
            category = TaskCategory.OTHER,
            courseName = null,
            courseCode = null,
            dueEpochMillis = now - TimeUnit.HOURS.toMillis(5),
            isCompleted = true,
            hasManualSource = true
        )

        assertEquals(
            TaskUrgency.UPCOMING,
            TaskFilterSorter.computeUrgency(dueIn36h, now, dueSoonWindowHours = 24)
        )
        assertEquals(
            TaskUrgency.DUE_SOON,
            TaskFilterSorter.computeUrgency(dueIn36h, now, dueSoonWindowHours = 48)
        )

        val visibleWhenHidden = TaskFilterSorter.filterAndSort(
            tasks = listOf(dueIn36h, completedTask),
            filter = TaskFilterState(),
            nowMillis = now,
            dueSoonWindowHours = 24,
            hideCompleted = true
        )
        assertEquals(1, visibleWhenHidden.size)
        assertEquals("t_36h", visibleWhenHidden.first().id)
    }

    @Test
    fun `moodle completion state and cmid url extraction handle mark-as-done activities`() {
        assertFalse(MoodleApiClient.isMoodleCompletionDone(0))
        assertFalse(MoodleApiClient.isMoodleCompletionDone(-1))
        assertTrue(MoodleApiClient.isMoodleCompletionDone(1))
        assertTrue(MoodleApiClient.isMoodleCompletionDone(2))
        assertTrue(MoodleApiClient.isMoodleCompletionDone(3))

        assertEquals(
            4582L,
            MoodleApiClient.extractCmIdFromUrl("https://moodle.uni.edu/mod/assign/view.php?id=4582")
        )
        assertEquals(
            901L,
            MoodleApiClient.extractCmIdFromUrl("https://moodle.uni.edu/mod/quiz/view.php?course=12&id=901#top")
        )
        assertNull(MoodleApiClient.extractCmIdFromUrl("https://moodle.uni.edu/my/"))
        assertNull(MoodleApiClient.extractCmIdFromUrl(null))
    }

    @Test
    fun `semester course filter hides uncompleted tasks and materials from other semesters`() {
        val now = 1_795_500_000_000L
        val currentSemTask = TodoTaskEntity(
            id = "t_cur",
            title = "CS 301 Project",
            category = TaskCategory.ASSIGNMENT,
            courseName = "CS 301 · Data Structures",
            courseCode = "CS 301",
            dueEpochMillis = now + TimeUnit.DAYS.toMillis(2),
            isCompleted = false,
            hasMoodleSource = true
        )
        val oldSemUncompletedTask = TodoTaskEntity(
            id = "t_old",
            title = "HIST 101 Final Essay (Old Sem)",
            category = TaskCategory.ASSIGNMENT,
            courseName = "HIST 101 · World History",
            courseCode = "HIST 101",
            dueEpochMillis = now - TimeUnit.DAYS.toMillis(120),
            isCompleted = false,
            hasMoodleSource = true
        )
        val noCourseManualTask = TodoTaskEntity(
            id = "t_manual",
            title = "Pick up campus ID card",
            category = TaskCategory.OTHER,
            courseName = null,
            courseCode = null,
            dueEpochMillis = null,
            isDatePending = true,
            hasManualSource = true
        )

        val hidden = setOf("hist 101 · world history")
        val filtered = TaskFilterSorter.filterAndSort(
            tasks = listOf(currentSemTask, oldSemUncompletedTask, noCourseManualTask),
            filter = TaskFilterState(),
            nowMillis = now,
            hiddenCourses = hidden
        )
        assertEquals(listOf("t_cur", "t_manual"), filtered.map { it.id })

        val matCurrent = CourseMaterialEntity(
            id = "m_cur",
            title = "Week 3 Slides.pdf",
            courseName = "CS 301 · Data Structures",
            courseCode = "CS 301",
            sectionName = "Week 3",
            moduleType = "resource",
            uploadedAtMillis = now
        )
        val matOld = matCurrent.copy(
            id = "m_old",
            title = "Old Sem Syllabus.pdf",
            courseName = "HIST 101 · World History",
            courseCode = "HIST 101"
        )
        val visibleMats = TaskFilterSorter.filterVisibleMaterialsBySemester(
            listOf(matCurrent, matOld),
            hiddenCourses = hidden
        )
        assertEquals(listOf("m_cur"), visibleMats.map { it.id })
    }

    @Test
    fun `moodle rich html formatter and authenticated pluginfile url builder work accurately`() {
        val rawHtml = "<p>Welcome to <b>Week 1</b>!</p><ul><li>Read syllabus</li><li>Install Android Studio &amp; JDK</li></ul>"
        val formatted = MoodleApiClient.formatRichHtmlToReadableText(rawHtml)
        assertTrue(formatted!!.contains("Welcome to Week 1!"))
        assertTrue(formatted.contains("• Read syllabus"))
        assertTrue(formatted.contains("• Install Android Studio & JDK"))

        val tokenized = MoodleApiClient.buildAuthenticatedMoodleUrl(
            rawUrl = "https://moodle.uni.edu/pluginfile.php/42/mod_resource/content/1/slides.pdf",
            baseUrl = "https://moodle.uni.edu",
            token = "secret_tok_999"
        )
        assertEquals(
            "https://moodle.uni.edu/webservice/pluginfile.php/42/mod_resource/content/1/slides.pdf?token=secret_tok_999",
            tokenized
        )

        val external = MoodleApiClient.buildAuthenticatedMoodleUrl(
            rawUrl = "https://external.example.com/pluginfile.php/test.pdf",
            baseUrl = "https://moodle.uni.edu",
            token = "secret_tok_999"
        )
        assertEquals("https://external.example.com/pluginfile.php/test.pdf", external)
    }

    @Test
    fun `extractCoursePortalData parses sections labels pages folders announcements and links tasks`() {
        val course = MoodleCourseDto(
            id = 77L,
            shortname = "CS 301",
            fullname = "CS 301 · Data Structures",
            summary = "<p>Core algorithms &amp; data structures course.</p>"
        )
        val sections = listOf(
            MoodleCourseSectionDto(
                id = 100L,
                name = "General",
                section = 0,
                summary = "<p>Course office hours: Tue 14:00-16:00</p>",
                visible = 1,
                modules = listOf(
                    MoodleCourseModuleDto(
                        id = 501L,
                        name = "Welcome Notice",
                        modname = "label",
                        visible = 1,
                        description = "<p>Please read the lab safety rules before Friday.</p>"
                    )
                )
            ),
            MoodleCourseSectionDto(
                id = 101L,
                name = "Week 1: Asymptotic Complexity",
                section = 1,
                summary = "<p>Big-O, Omega, and Theta analysis.</p>",
                visible = 1,
                modules = listOf(
                    MoodleCourseModuleDto(
                        id = 502L,
                        url = "https://moodle.uni.edu/mod/page/view.php?id=502",
                        name = "Reading Guide",
                        modname = "page",
                        visible = 1
                    ),
                    MoodleCourseModuleDto(
                        id = 503L,
                        url = "https://moodle.uni.edu/mod/folder/view.php?id=503",
                        name = "Lecture Pack",
                        modname = "folder",
                        visible = 1,
                        contents = listOf(
                            MoodleModuleContentDto(
                                filename = "W1_Slides.pdf",
                                fileurl = "https://moodle.uni.edu/pluginfile.php/503/W1_Slides.pdf",
                                filesize = 500_000L,
                                mimetype = "application/pdf",
                                timecreated = 1_795_400_000L
                            ),
                            MoodleModuleContentDto(
                                filename = "W1_Code.zip",
                                fileurl = "https://moodle.uni.edu/pluginfile.php/503/W1_Code.zip",
                                filesize = 120_000L,
                                mimetype = "application/zip",
                                timecreated = 1_795_400_000L
                            )
                        )
                    ),
                    MoodleCourseModuleDto(
                        id = 504L,
                        url = "https://moodle.uni.edu/mod/assign/view.php?id=504",
                        name = "Homework 1: Big-O Proofs",
                        modname = "assign",
                        visible = 1
                    )
                )
            )
        )
        val forums = listOf(
            MoodleForumDto(id = 900L, course = 77L, type = "general", name = "Q&A Forum"),
            MoodleForumDto(id = 901L, course = 77L, type = "news", name = "Announcements")
        )
        val discussions = mapOf(
            900L to listOf(
                MoodleForumDiscussionDto(
                    id = 1L,
                    discussion = 11L,
                    subject = "Question about Lab 1",
                    message = "<p>Can we use Kotlin 2.0?</p>",
                    userfullname = "Alice",
                    pinned = false,
                    created = 1_795_410_000L
                )
            ),
            901L to listOf(
                MoodleForumDiscussionDto(
                    id = 2L,
                    discussion = 22L,
                    subject = "Midterm Room Updated",
                    message = "<p>Moved to Hall B.</p>",
                    userfullname = "Prof. Chen",
                    pinned = true,
                    created = 1_795_405_000L
                )
            )
        )
        val pages = mapOf(
            502L to MoodlePageDto(
                id = 88L,
                coursemodule = 502L,
                course = 77L,
                name = "Reading Guide",
                intro = "<p>Required chapters:</p>",
                content = "<p>CLRS Chapters 1-3.</p>"
            )
        )
        val linkedTask = TodoTaskEntity(
            id = "moodle_cm_504",
            title = "Homework 1: Big-O Proofs",
            category = TaskCategory.ASSIGNMENT,
            courseName = "CS 301 · Data Structures",
            courseCode = "CS 301",
            dueEpochMillis = 1_795_600_000_000L,
            isCompleted = true,
            hasMoodleSource = true,
            moodleUrl = "https://moodle.uni.edu/mod/assign/view.php?id=504"
        )

        val parsed = MoodleApiClient.extractCoursePortalData(
            baseUrl = "https://moodle.uni.edu",
            course = course,
            sections = sections,
            forums = forums,
            discussionsByForumId = discussions,
            pagesByCourseModuleId = pages,
            tasksByCmId = mapOf(504L to linkedTask)
        )

        assertEquals("CS 301 · Data Structures", parsed.course.courseKey)
        assertEquals("https://moodle.uni.edu/course/view.php?id=77", parsed.course.courseUrl)
        assertEquals(2, parsed.sections.size)
        assertEquals("General", parsed.sections[0].title)
        assertTrue(parsed.sections[0].summaryText!!.contains("Tue 14:00-16:00"))
        assertEquals(4, parsed.items.size)

        val pageItem = parsed.items.first { it.moodleModuleId == 502L }
        assertTrue(pageItem.pageContentText!!.contains("CLRS Chapters 1-3"))

        val folderItem = parsed.items.first { it.moodleModuleId == 503L }
        val attachments = MoodleApiClient.decodeAttachments(folderItem.attachmentsJson)
        assertEquals(2, attachments.size)
        assertEquals("W1_Slides.pdf", attachments[0].fileName)
        assertEquals("W1_Code.zip", attachments[1].fileName)

        val assignItem = parsed.items.first { it.moodleModuleId == 504L }
        assertEquals("moodle_cm_504", assignItem.linkedTaskId)
        assertTrue(assignItem.isCompleted)
        assertEquals(1_795_600_000_000L, assignItem.dueAtMillis)

        // Pinned / Announcement forum post should appear first
        assertEquals(2, parsed.forumPosts.size)
        assertEquals("Midterm Room Updated", parsed.forumPosts.first().subject)
        assertTrue(parsed.forumPosts.first().pinned)
    }
}
