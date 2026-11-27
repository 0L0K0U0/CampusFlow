package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.MoodleCourseItemEntity
import com.example.data.model.MoodleForumPostEntity
import com.example.data.model.TaskCategory
import com.example.data.model.TaskSource
import com.example.data.model.TodoTaskEntity
import com.example.data.model.UiStyle
import com.example.data.remote.MoodleApiClient
import com.example.ui.components.AddEditTaskDialog
import com.example.ui.components.TaskItemCard
import com.example.ui.components.TaskSourceDetailSheet
import com.example.ui.components.openExternalUrl
import com.example.ui.i18n.DateTimeFormatterUtil
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AdaptiveSurfaceCard
import com.example.ui.theme.LocalCampusVisualConfig
import com.example.ui.theme.MoodleOrange
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.UrgencyDueSoonDark
import com.example.ui.theme.UrgencyDueSoonLight
import com.example.ui.theme.adaptiveDialogContainerColor
import com.example.ui.theme.adaptiveFilterChipBorder
import com.example.ui.theme.adaptiveFilterChipColors
import com.example.ui.viewmodel.CoursePortalSummary
import com.example.ui.viewmodel.CourseSectionWithItems
import com.example.ui.viewmodel.MainUiState

private enum class CourseDetailFilter {
    ALL,
    ANNOUNCEMENTS,
    MATERIALS,
    TASKS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseMoodleDetailScreen(
    courseKey: String,
    uiState: MainUiState,
    onToggleTaskComplete: (TodoTaskEntity) -> Unit,
    onUpdateManualTask: (TodoTaskEntity, String, TaskCategory, String?, Long?, Boolean, String?) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSyncNow: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val context = LocalContext.current

    BackHandler(onBack = onBack)

    val portal = remember(uiState.semesterCoursePortals, courseKey) {
        uiState.semesterCoursePortals.firstOrNull { it.courseKey.equals(courseKey, ignoreCase = true) }
            ?: uiState.semesterCoursePortals.firstOrNull {
                it.courseKey.replace(" ", "").equals(courseKey.replace(" ", ""), ignoreCase = true)
            }
            ?: CoursePortalSummary(
                courseKey = courseKey,
                moodleCourseId = null,
                shortName = courseKey.substringBefore(" ·").takeIf { it.isNotBlank() },
                fullName = courseKey,
                summaryText = null,
                courseUrl = uiState.moodleConfig.baseUrl.takeIf { it.isNotBlank() }?.let { "${it.trimEnd('/')}/my/" },
                startDateMillis = null,
                endDateMillis = null,
                syncedAtMillis = null
            )
    }

    var selectedFilter by rememberSaveable(courseKey) { mutableStateOf(CourseDetailFilter.ALL) }
    var collapsedSectionIds by remember(courseKey) { mutableStateOf<Set<String>>(emptySet()) }
    var expandedPostIds by remember(courseKey) { mutableStateOf<Set<String>>(emptySet()) }
    var readerPageItem by remember { mutableStateOf<MoodleCourseItemEntity?>(null) }
    var selectedTaskForSheet by remember { mutableStateOf<TodoTaskEntity?>(null) }
    var editingManualTask by remember { mutableStateOf<TodoTaskEntity?>(null) }

    val tasksById = remember(portal.tasks) { portal.tasks.associateBy { it.id } }
    val allSectionIds = remember(portal.sections) { portal.sections.map { it.section.id }.toSet() }
    val areAllCollapsed = allSectionIds.isNotEmpty() && collapsedSectionIds.containsAll(allSectionIds)

    val visibleSections = remember(portal.sections, selectedFilter) {
        when (selectedFilter) {
            CourseDetailFilter.ALL -> portal.sections
            CourseDetailFilter.MATERIALS -> portal.sections.mapNotNull { sec ->
                val matItems = sec.items.filter { it.moduleType !in TASK_MODULES }
                if (matItems.isNotEmpty() || !sec.section.summaryText.isNullOrBlank()) {
                    sec.copy(items = matItems)
                } else {
                    null
                }
            }
            CourseDetailFilter.ANNOUNCEMENTS, CourseDetailFilter.TASKS -> emptyList()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // 1. Pinned Top Navigation Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("course_detail_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.backLabel
                    )
                }
                Text(
                    text = portal.shortName ?: portal.fullName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onSyncNow,
                    enabled = !uiState.isRefreshing,
                    modifier = Modifier.testTag("course_detail_refresh_btn")
                ) {
                    if (uiState.isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = strings.syncNowAction
                        )
                    }
                }
                val webUrl = portal.courseUrl
                if (!webUrl.isNullOrBlank()) {
                    Button(
                        onClick = { openExternalUrl(context, webUrl, strings.linkOpenHint) },
                        shape = visual.cornerShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoodleOrange),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("course_detail_open_web_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.courseOpenOriginalWebBtn,
                            maxLines = 1
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("course_detail_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

            // 2. Hero Course Banner Card
            item(key = "detail_hero") {
                var summaryExpanded by rememberSaveable(courseKey) { mutableStateOf(false) }
                AdaptiveSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("course_detail_hero"),
                    highlightAccent = MaterialTheme.colorScheme.primary
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = visual.cornerShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.School,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = portal.shortName ?: strings.sourceMoodle,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (portal.syncedAtMillis != null && portal.syncedAtMillis > 0L) {
                                Text(
                                    text = strings.lastSyncPrefix + DateTimeFormatterUtil.formatSyncTimestamp(portal.syncedAtMillis, strings),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Text(
                            text = portal.fullName,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val summary = portal.summaryText
                        if (!summary.isNullOrBlank()) {
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (summaryExpanded) Int.MAX_VALUE else 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { summaryExpanded = !summaryExpanded }
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DetailMetricChip(
                                label = strings.coursesStatsAnnouncements(portal.announcementCount),
                                tint = MoodleOrange
                            )
                            DetailMetricChip(
                                label = strings.coursesStatsSections(portal.sectionCount),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            DetailMetricChip(
                                label = strings.coursesStatsMaterials(portal.materialCount),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            DetailMetricChip(
                                label = strings.coursesStatsPendingTasks(portal.pendingTaskCount),
                                tint = if (portal.pendingTaskCount > 0) {
                                    if (visual.isDark) UrgencyDueSoonDark else UrgencyDueSoonLight
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // 3. Filter Chips + Expand/Collapse All
            item(key = "detail_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val chipColors = adaptiveFilterChipColors()
                    FilterChip(
                        selected = selectedFilter == CourseDetailFilter.ALL,
                        onClick = { selectedFilter = CourseDetailFilter.ALL },
                        colors = chipColors,
                        border = adaptiveFilterChipBorder(selectedFilter == CourseDetailFilter.ALL),
                        label = { Text(strings.courseFilterAll) },
                        modifier = Modifier.testTag("course_filter_all")
                    )
                    FilterChip(
                        selected = selectedFilter == CourseDetailFilter.ANNOUNCEMENTS,
                        onClick = { selectedFilter = CourseDetailFilter.ANNOUNCEMENTS },
                        colors = chipColors,
                        border = adaptiveFilterChipBorder(selectedFilter == CourseDetailFilter.ANNOUNCEMENTS),
                        label = { Text(strings.courseFilterAnnouncements) },
                        modifier = Modifier.testTag("course_filter_announcements")
                    )
                    FilterChip(
                        selected = selectedFilter == CourseDetailFilter.MATERIALS,
                        onClick = { selectedFilter = CourseDetailFilter.MATERIALS },
                        colors = chipColors,
                        border = adaptiveFilterChipBorder(selectedFilter == CourseDetailFilter.MATERIALS),
                        label = { Text(strings.courseFilterMaterials) },
                        modifier = Modifier.testTag("course_filter_materials")
                    )
                    FilterChip(
                        selected = selectedFilter == CourseDetailFilter.TASKS,
                        onClick = { selectedFilter = CourseDetailFilter.TASKS },
                        colors = chipColors,
                        border = adaptiveFilterChipBorder(selectedFilter == CourseDetailFilter.TASKS),
                        label = { Text(strings.courseFilterTasks) },
                        modifier = Modifier.testTag("course_filter_tasks")
                    )

                    if (allSectionIds.isNotEmpty() &&
                        (selectedFilter == CourseDetailFilter.ALL || selectedFilter == CourseDetailFilter.MATERIALS)
                    ) {
                        TextButton(
                            onClick = {
                                collapsedSectionIds = if (areAllCollapsed) emptySet() else allSectionIds
                            },
                            shape = visual.cornerShape,
                            modifier = Modifier.testTag("course_expand_collapse_all_btn")
                        ) {
                            Icon(
                                imageVector = if (areAllCollapsed) Icons.Default.UnfoldMore else Icons.Default.UnfoldLess,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (areAllCollapsed) strings.courseExpandAllBtn else strings.courseCollapseAllBtn)
                        }
                    }
                }
            }

            // 4. Announcements & Forum Latest Posts
            if (selectedFilter == CourseDetailFilter.ALL || selectedFilter == CourseDetailFilter.ANNOUNCEMENTS) {
                item(key = "detail_announcements_card") {
                    CourseAnnouncementsCard(
                        posts = portal.forumPosts,
                        expandedPostIds = expandedPostIds,
                        onToggleExpandPost = { postId ->
                            expandedPostIds = if (postId in expandedPostIds) {
                                expandedPostIds - postId
                            } else {
                                expandedPostIds + postId
                            }
                        }
                    )
                }
            }

            // 5. All Moodle Sections (General, Week 1..N, Topic X, Labels, Pages, Files, Quizzes, Assignments)
            if (selectedFilter == CourseDetailFilter.ALL || selectedFilter == CourseDetailFilter.MATERIALS) {
                if (visibleSections.isEmpty()) {
                    item(key = "sections_empty_hint") {
                        AdaptiveSurfaceCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("course_sections_empty_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = strings.courseSectionsEmptyHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val webUrl = portal.courseUrl
                                if (!webUrl.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = { openExternalUrl(context, webUrl, strings.linkOpenHint) },
                                        shape = visual.cornerShape
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.courseOpenOriginalWebBtn)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = visibleSections,
                        key = { it.section.id }
                    ) { sectionWithItems ->
                        val isExpanded = sectionWithItems.section.id !in collapsedSectionIds
                        MoodleSectionCard(
                            sectionWithItems = sectionWithItems,
                            isExpanded = isExpanded,
                            baseUrl = uiState.moodleConfig.baseUrl,
                            token = uiState.moodleConfig.token,
                            tasksById = tasksById,
                            courseUrlFallback = portal.courseUrl,
                            onToggleExpand = {
                                val id = sectionWithItems.section.id
                                collapsedSectionIds = if (id in collapsedSectionIds) {
                                    collapsedSectionIds - id
                                } else {
                                    collapsedSectionIds + id
                                }
                            },
                            onOpenPageReader = { item -> readerPageItem = item },
                            onOpenTaskSheet = { task -> selectedTaskForSheet = task },
                            onToggleTaskComplete = onToggleTaskComplete
                        )
                    }
                }
            }

            // 6. Course Tasks & Quizzes (Full Interactive Task Cards)
            if (selectedFilter == CourseDetailFilter.TASKS ||
                (selectedFilter == CourseDetailFilter.ALL && portal.tasks.isNotEmpty() && visibleSections.isEmpty())
            ) {
                if (portal.tasks.isEmpty()) {
                    item(key = "course_tasks_empty") {
                        AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = strings.emptyTasksTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(
                        items = portal.tasks,
                        key = { "course_task_${it.id}" }
                    ) { task ->
                        TaskItemCard(
                            task = task,
                            onToggleComplete = { onToggleTaskComplete(task) },
                            onOpenTaskDetail = { selectedTaskForSheet = task },
                            onSourceClick = { source ->
                                if (source == TaskSource.MOODLE && !task.moodleUrl.isNullOrBlank()) {
                                    openExternalUrl(context, task.moodleUrl, strings.linkOpenHint)
                                } else {
                                    selectedTaskForSheet = task
                                }
                            },
                            dueSoonWindowHours = uiState.settings.dueSoonHours,
                            compactMode = uiState.settings.compactMode,
                            showNotesPreview = uiState.settings.showTaskNotesPreview
                        )
                    }
                }
            }
        }
        }
    }

    readerPageItem?.let { pageItem ->
        PageContentReaderDialog(
            item = pageItem,
            baseUrl = uiState.moodleConfig.baseUrl,
            token = uiState.moodleConfig.token,
            onDismiss = { readerPageItem = null }
        )
    }

    selectedTaskForSheet?.let { task ->
        val latest = uiState.allTasks.firstOrNull { it.id == task.id } ?: task
        TaskSourceDetailSheet(
            task = latest,
            onDismiss = { selectedTaskForSheet = null },
            onToggleComplete = { onToggleTaskComplete(latest) },
            onEditManual = { editingManualTask = latest },
            onDelete = { onDeleteTask(latest.id) }
        )
    }

    editingManualTask?.let { target ->
        AddEditTaskDialog(
            initialTask = target,
            existingCourses = uiState.availableCourses,
            onDismiss = { editingManualTask = null },
            onSave = { title, cat, course, due, pending, notes ->
                onUpdateManualTask(target, title, cat, course, due, pending, notes)
                editingManualTask = null
            }
        )
    }
}

@Composable
private fun DetailMetricChip(
    label: String,
    tint: Color
) {
    val visual = LocalCampusVisualConfig.current
    Surface(
        shape = visual.cornerShape,
        color = tint.copy(alpha = if (visual.isDark) 0.18f else 0.12f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CourseAnnouncementsCard(
    posts: List<MoodleForumPostEntity>,
    expandedPostIds: Set<String>,
    onToggleExpandPost: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val context = LocalContext.current

    AdaptiveSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("course_announcements_card"),
        highlightAccent = MoodleOrange
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = visual.cornerShape,
                    color = MoodleOrange.copy(alpha = 0.16f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = MoodleOrange,
                        modifier = Modifier.padding(7.dp).size(18.dp)
                    )
                }
                Text(
                    text = strings.courseAnnouncementsHeader,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (posts.isEmpty()) {
                Text(
                    text = strings.courseNoAnnouncementsHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                posts.forEachIndexed { idx, post ->
                    if (idx > 0) HorizontalDivider()
                    val isExpanded = post.id in expandedPostIds || idx == 0
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(visual.cornerShape)
                            .clickable { onToggleExpandPost(post.id) }
                            .padding(vertical = 4.dp)
                            .testTag("course_post_${post.id}"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (post.pinned) {
                                Surface(
                                    shape = visual.cornerShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PushPin,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = strings.coursePinnedBadge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = visual.cornerShape,
                                color = MoodleOrange.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (post.isAnnouncementForum) strings.courseAnnouncementBadge else post.forumName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MoodleOrange,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = post.subject,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val metaParts = buildList {
                            post.authorName?.takeIf { it.isNotBlank() }?.let { add(it) }
                            if (post.createdAtMillis > 0L) {
                                add(DateTimeFormatterUtil.formatMaterialTimestamp(post.createdAtMillis, strings))
                            }
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val body = post.messageText
                        if (!body.isNullOrBlank()) {
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val postUrl = post.url
                        if (!postUrl.isNullOrBlank() && isExpanded) {
                            TextButton(
                                onClick = { openExternalUrl(context, postUrl, strings.linkOpenHint) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("course_post_open_${post.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(strings.courseOpenPostInWeb)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodleSectionCard(
    sectionWithItems: CourseSectionWithItems,
    isExpanded: Boolean,
    baseUrl: String,
    token: String,
    tasksById: Map<String, TodoTaskEntity>,
    courseUrlFallback: String?,
    onToggleExpand: () -> Unit,
    onOpenPageReader: (MoodleCourseItemEntity) -> Unit,
    onOpenTaskSheet: (TodoTaskEntity) -> Unit,
    onToggleTaskComplete: (TodoTaskEntity) -> Unit
) {
    val visual = LocalCampusVisualConfig.current
    val sec = sectionWithItems.section

    AdaptiveSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("course_section_${sec.sectionIndex}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(visual.cornerShape)
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("course_section_header_${sec.sectionIndex}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = visual.cornerShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (sec.sectionIndex == 0) "0" else "${sec.sectionIndex}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = sec.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = visual.cornerShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
                    ) {
                        Text(
                            text = "${sectionWithItems.items.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!sec.summaryText.isNullOrBlank()) {
                        Surface(
                            shape = visual.cornerShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(
                                alpha = if (visual.isDark) 0.28f else 0.40f
                            ),
                            border = BorderStroke(
                                0.8.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("course_section_summary_${sec.sectionIndex}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 2.dp).size(16.dp)
                                )
                                Text(
                                    text = sec.summaryText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    sectionWithItems.items.forEach { item ->
                        MoodleSectionItemCard(
                            item = item,
                            baseUrl = baseUrl,
                            token = token,
                            linkedTask = item.linkedTaskId?.let { tasksById[it] },
                            courseUrlFallback = courseUrlFallback,
                            onOpenPageReader = { onOpenPageReader(item) },
                            onOpenTaskSheet = onOpenTaskSheet,
                            onToggleTaskComplete = onToggleTaskComplete
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoodleSectionItemCard(
    item: MoodleCourseItemEntity,
    baseUrl: String,
    token: String,
    linkedTask: TodoTaskEntity?,
    courseUrlFallback: String?,
    onOpenPageReader: () -> Unit,
    onOpenTaskSheet: (TodoTaskEntity) -> Unit,
    onToggleTaskComplete: (TodoTaskEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val context = LocalContext.current
    val modType = item.moduleType.lowercase()

    if (modType == "label") {
        val labelText = item.descriptionText?.takeIf { it.isNotBlank() } ?: item.title
        Surface(
            shape = visual.cornerShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(
                alpha = if (visual.isDark) 0.42f else 0.50f
            ),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("course_label_item_${item.moodleModuleId}")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = visual.cornerShape,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = strings.courseLabelBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        return
    }

    val isTaskModule = modType in TASK_MODULES
    val isPageModule = modType == "page" || modType == "book"
    val attachments = remember(item.attachmentsJson) {
        MoodleApiClient.decodeAttachments(item.attachmentsJson)
    }
    var attachmentsExpanded by remember(item.id) { mutableStateOf(attachments.size <= 2) }

    val (icon, accent) = moduleIconAndTint(modType, visual.isDark, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)

    val buildSynthesizedTask: () -> TodoTaskEntity = {
        linkedTask ?: TodoTaskEntity(
            id = "portal_mod_${item.moodleCourseId}_${item.moodleModuleId}",
            title = item.title,
            category = when (modType) {
                "quiz" -> TaskCategory.QUIZ
                "assign", "workshop" -> TaskCategory.ASSIGNMENT
                else -> TaskCategory.OTHER
            },
            courseName = item.courseKey,
            courseCode = item.courseKey.substringBefore(" ·").takeIf { it.isNotBlank() },
            dueEpochMillis = item.dueAtMillis,
            isDatePending = item.dueAtMillis == null,
            isCompleted = item.isCompleted,
            notes = item.descriptionText,
            hasMoodleSource = true,
            moodleUrl = item.url ?: courseUrlFallback
        )
    }

    val rawPrimaryTarget = item.primaryFileUrl?.takeIf { it.isNotBlank() } ?: item.url
    val authPrimaryTarget = remember(rawPrimaryTarget, baseUrl, token) {
        MoodleApiClient.buildAuthenticatedMoodleUrl(rawPrimaryTarget, baseUrl, token)
    }

    Surface(
        onClick = {
            when {
                isTaskModule -> onOpenTaskSheet(buildSynthesizedTask())
                isPageModule && !item.pageContentText.isNullOrBlank() -> onOpenPageReader()
                attachments.size > 1 -> attachmentsExpanded = !attachmentsExpanded
                !authPrimaryTarget.isNullOrBlank() -> openExternalUrl(context, authPrimaryTarget, strings.linkOpenHint)
            }
        },
        shape = visual.cornerShape,
        color = MaterialTheme.colorScheme.surface.copy(
            alpha = if (visual.uiStyle == UiStyle.GLASS) {
                if (visual.isDark) 0.45f else 0.62f
            } else {
                0.85f
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = accent.copy(alpha = if (visual.isDark) 0.34f else 0.25f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(
                when {
                    isPageModule -> "course_page_item_${item.moodleModuleId}"
                    isTaskModule -> "course_activity_item_${item.moodleModuleId}"
                    else -> "course_item_${item.moodleModuleId}"
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = visual.cornerShape,
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.padding(8.dp).size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val badgeText = when (modType) {
                            "page", "book" -> strings.coursePageBadge
                            "forum" -> strings.courseForumBadge
                            "assign" -> strings.categoryAssignment
                            "quiz" -> strings.categoryQuiz
                            else -> modType.uppercase()
                        }
                        Surface(
                            shape = visual.cornerShape,
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        if (isTaskModule && (linkedTask?.isCompleted == true || item.isCompleted)) {
                            val doneColor = if (visual.isDark) SuccessGreenDark else SuccessGreenLight
                            Surface(
                                shape = visual.cornerShape,
                                color = doneColor.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = doneColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = strings.completedBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = doneColor
                                    )
                                }
                            }
                        }

                        val sizeLabel = DateTimeFormatterUtil.formatFileSize(item.fileSizeBytes)
                        if (sizeLabel != null) {
                            Text(
                                text = sizeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (isTaskModule) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.dueLabelPrefix + DateTimeFormatterUtil.formatDueDateTime(
                                    epochMillis = linkedTask?.dueEpochMillis ?: item.dueAtMillis,
                                    isDatePending = (linkedTask?.dueEpochMillis ?: item.dueAtMillis) == null,
                                    strings = strings
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (item.postedAtMillis != null && item.postedAtMillis > 0L) {
                        Text(
                            text = "${strings.calendarUploadedAtPrefix}${DateTimeFormatterUtil.formatMaterialTimestamp(item.postedAtMillis, strings)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val preview = item.pageContentText?.takeIf { isPageModule && it.isNotBlank() }
                        ?: item.descriptionText?.takeIf { it.isNotBlank() }
                    if (!preview.isNullOrBlank()) {
                        Text(
                            text = preview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isTaskModule && linkedTask != null) {
                    IconButton(
                        onClick = { onToggleTaskComplete(linkedTask) },
                        modifier = Modifier.testTag("course_task_toggle_${item.moodleModuleId}")
                    ) {
                        val doneColor = if (visual.isDark) SuccessGreenDark else SuccessGreenLight
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = if (linkedTask.isCompleted) strings.markIncomplete else strings.markComplete,
                            tint = if (linkedTask.isCompleted) doneColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                } else if (!authPrimaryTarget.isNullOrBlank() && attachments.size <= 1) {
                    IconButton(
                        onClick = { openExternalUrl(context, authPrimaryTarget, strings.linkOpenHint) },
                        modifier = Modifier.testTag("course_open_item_${item.moodleModuleId}")
                    ) {
                        Icon(
                            imageVector = if (item.primaryFileUrl != null) Icons.Default.Download else Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = strings.courseDownloadOpenBtn,
                            tint = accent
                        )
                    }
                }
            }

            if (isPageModule && !item.pageContentText.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenPageReader,
                        shape = visual.cornerShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("course_read_page_btn_${item.moodleModuleId}")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.courseReadFullPageBtn)
                    }
                    if (!authPrimaryTarget.isNullOrBlank()) {
                        TextButton(
                            onClick = { openExternalUrl(context, authPrimaryTarget, strings.linkOpenHint) },
                            shape = visual.cornerShape
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.courseOpenOriginalWebBtn)
                        }
                    }
                }
            }

            if (attachments.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { attachmentsExpanded = !attachmentsExpanded }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.courseFilesCountLabel(attachments.size),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accent
                    )
                    Icon(
                        imageVector = if (attachmentsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = attachmentsExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        attachments.forEachIndexed { idx, att ->
                            val attUrl = MoodleApiClient.buildAuthenticatedMoodleUrl(
                                rawUrl = att.fileUrl ?: item.url,
                                baseUrl = baseUrl,
                                token = token
                            )
                            Surface(
                                onClick = {
                                    if (!attUrl.isNullOrBlank()) {
                                        openExternalUrl(context, attUrl, strings.linkOpenHint)
                                    }
                                },
                                shape = visual.cornerShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = if (visual.isDark) 0.45f else 0.56f
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("course_attachment_${item.moodleModuleId}_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AttachFile,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = att.fileName,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val attSize = DateTimeFormatterUtil.formatFileSize(att.fileSizeBytes)
                                        if (attSize != null) {
                                            Text(
                                                text = attSize,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = strings.courseDownloadOpenBtn,
                                        tint = accent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageContentReaderDialog(
    item: MoodleCourseItemEntity,
    baseUrl: String,
    token: String,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val context = LocalContext.current
    val webUrl = remember(item.url, baseUrl, token) {
        MoodleApiClient.buildAuthenticatedMoodleUrl(item.url, baseUrl, token)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = visual.cornerShape,
            color = adaptiveDialogContainerColor(),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("course_page_reader_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("course_page_reader_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.cancelButton)
                    }
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = item.pageContentText ?: item.descriptionText.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (!webUrl.isNullOrBlank()) {
                    Button(
                        onClick = { openExternalUrl(context, webUrl, strings.linkOpenHint) },
                        shape = visual.cornerShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.courseOpenOriginalWebBtn)
                    }
                }
            }
        }
    }
}

private fun moduleIconAndTint(
    modType: String,
    isDark: Boolean,
    primaryColor: Color,
    secondaryColor: Color
): Pair<ImageVector, Color> = when (modType) {
    "assign", "workshop" -> Icons.AutoMirrored.Filled.Assignment to primaryColor
    "quiz" -> Icons.Default.Quiz to (if (isDark) UrgencyDueSoonDark else UrgencyDueSoonLight)
    "page", "book" -> Icons.AutoMirrored.Filled.Article to secondaryColor
    "folder" -> Icons.Default.Folder to MoodleOrange
    "url" -> Icons.Default.Link to secondaryColor
    "forum" -> Icons.Default.Forum to MoodleOrange
    else -> Icons.Default.Description to primaryColor
}

private val TASK_MODULES = setOf("assign", "quiz", "workshop")
