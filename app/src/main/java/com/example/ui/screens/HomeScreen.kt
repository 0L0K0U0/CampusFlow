package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CompletionFilter
import com.example.data.model.SourceSyncStatus
import com.example.data.model.SyncState
import com.example.data.model.TaskCategory
import com.example.data.model.TaskSource
import com.example.data.model.TodoTaskEntity
import com.example.data.model.UiStyle
import com.example.ui.components.AddEditTaskDialog
import com.example.ui.components.TaskItemCard
import com.example.ui.components.TaskSourceDetailSheet
import com.example.ui.components.openExternalUrl
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AdaptiveSurfaceCard
import com.example.ui.theme.LocalCampusVisualConfig
import com.example.ui.theme.ObserveLazyListScrollCollapse
import com.example.ui.theme.MoodleOrange
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.UrgencyDueSoonDark
import com.example.ui.theme.UrgencyDueSoonLight
import com.example.ui.theme.UrgencyOverdueDark
import com.example.ui.theme.UrgencyOverdueLight
import com.example.ui.theme.adaptiveFilterChipBorder
import com.example.ui.theme.adaptiveFilterChipColors
import com.example.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: MainUiState,
    onToggleComplete: (TodoTaskEntity) -> Unit,
    onAddManualTask: (String, TaskCategory, String?, Long?, Boolean, String?) -> Unit,
    onUpdateManualTask: (TodoTaskEntity, String, TaskCategory, String?, Long?, Boolean, String?) -> Unit,
    onDeleteTask: (String) -> Unit,
    onCourseFilterChange: (String?) -> Unit,
    onCategoryFilterChange: (TaskCategory?) -> Unit,
    onSourceFilterChange: (TaskSource?) -> Unit,
    onCompletionFilterChange: (CompletionFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearFilters: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenMoodleSyncSettings: () -> Unit,
    onOpenSemesterCourses: () -> Unit,
    onOpenCoursesPortal: () -> Unit = {},
    onToggleLightDark: (Boolean) -> Unit,
    extraBottomPadding: Dp = 0.dp,
    fabBottomOffset: Dp = 20.dp + extraBottomPadding,
    onScrollCollapseChange: (Boolean) -> Unit = {},
    openQuickAddSignal: Boolean = false,
    onConsumeQuickAddSignal: () -> Unit = {},
    openTaskDetailIdSignal: String? = null,
    onConsumeTaskDetailSignal: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val isGlass = visual.uiStyle == UiStyle.GLASS
    val context = LocalContext.current

    var selectedTaskForSheet by remember { mutableStateOf<TodoTaskEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingManualTask by remember { mutableStateOf<TodoTaskEntity?>(null) }
    var showSearchBar by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(openQuickAddSignal) {
        if (openQuickAddSignal) {
            showAddDialog = true
            onConsumeQuickAddSignal()
        }
    }

    LaunchedEffect(openTaskDetailIdSignal, uiState.allTasks) {
        val targetId = openTaskDetailIdSignal
        if (!targetId.isNullOrBlank()) {
            val matched = uiState.allTasks.firstOrNull { it.id == targetId }
            if (matched != null) {
                selectedTaskForSheet = matched
                onConsumeTaskDetailSignal()
            }
        }
    }

    ObserveLazyListScrollCollapse(
        listState = listState,
        enabled = uiState.settings.collapseNavOnScroll,
        onCollapseChange = onScrollCollapseChange
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onSyncNow,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_task_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp + extraBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(if (uiState.settings.compactMode) 8.dp else 12.dp)
            ) {
                // 1. Header Row with Settings button
                item(key = "header", contentType = "header") {
                    StaggeredEntranceItem(index = 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.appTitle,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = strings.pendingSummary(uiState.pendingCount),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val actionCluster: @Composable () -> Unit = {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(
                                        onClick = { showSearchBar = !showSearchBar },
                                        modifier = Modifier.testTag("toggle_search_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (showSearchBar) Icons.Default.Close else Icons.Default.Search,
                                            contentDescription = strings.searchPlaceholder
                                        )
                                    }
                                    IconButton(
                                        onClick = onSyncNow,
                                        enabled = !uiState.isRefreshing,
                                        modifier = Modifier.testTag("home_sync_btn")
                                    ) {
                                        if (uiState.isRefreshing) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = strings.syncNowAction
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onToggleLightDark(visual.isDark) },
                                        modifier = Modifier
                                            .testTag("home_theme_toggle_btn")
                                            .semantics {
                                                stateDescription = if (visual.isDark) "dark" else "light"
                                            }
                                    ) {
                                        Icon(
                                            imageVector = if (visual.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                            contentDescription = strings.toggleThemeAction
                                        )
                                    }
                                }
                            }
                            if (isGlass) {
                                AdaptiveSurfaceCard(shape = visual.cornerShape) {
                                    Box(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                                        actionCluster()
                                    }
                                }
                            } else {
                                actionCluster()
                            }
                        }
                    }
                }

                // 2. Compact Moodle Sync Status & Current Semester Courses Entry Strip
                item(key = "sync_strip", contentType = "sync_strip") {
                    StaggeredEntranceItem(index = 1) {
                        val allCoursesCount = uiState.allCoursesForSelection.size
                        val selectedCoursesCount = uiState.allCoursesForSelection.count { c ->
                            uiState.settings.hiddenCourses.none { it.equals(c, ignoreCase = true) }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactSyncStatusPill(
                                label = strings.sourceMoodle,
                                status = uiState.moodleSyncStatus,
                                accent = MoodleOrange,
                                onClick = onOpenMoodleSyncSettings,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_moodle_status_pill")
                            )
                            CompactSemesterCoursesPill(
                                label = strings.semesterCoursesShortLabel,
                                selectedCount = selectedCoursesCount,
                                totalCount = allCoursesCount,
                                onClick = onOpenSemesterCourses,
                                modifier = Modifier.testTag("home_semester_courses_btn")
                            )
                        }
                    }
                }

                // 3. Error preservation banner if Moodle sync failed
                val activeError = uiState.moodleSyncStatus.takeIf { it.state == SyncState.ERROR }
                if (activeError != null) {
                    item(key = "error_banner", contentType = "error_banner") {
                        val errColor = if (visual.isDark) UrgencyOverdueDark else UrgencyOverdueLight
                        AdaptiveSurfaceCard(
                            highlightAccent = errColor,
                            onClick = onOpenMoodleSyncSettings
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = errColor
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${strings.sourceLabel(activeError.source)}: ${strings.syncStateError}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = errColor
                                    )
                                    Text(
                                        text = "${activeError.errorMessage.orEmpty()} · ${strings.errorPreservedHint}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Urgency Stat Summary Strip
                item(key = "stats", contentType = "stats") {
                    StaggeredEntranceItem(index = 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatBadgeCard(
                                text = strings.overdueCountLabel(uiState.overdueCount),
                                color = if (visual.isDark) UrgencyOverdueDark else UrgencyOverdueLight,
                                modifier = Modifier.weight(1f)
                            )
                            StatBadgeCard(
                                text = strings.dueSoonCountLabel(uiState.dueSoonCount),
                                color = if (visual.isDark) UrgencyDueSoonDark else UrgencyDueSoonLight,
                                modifier = Modifier.weight(1f)
                            )
                            StatBadgeCard(
                                text = strings.completedCountLabel(uiState.completedCount),
                                color = if (visual.isDark) SuccessGreenDark else SuccessGreenLight,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 5. Optional Search Bar
                item(key = "search_bar", contentType = "search") {
                    AnimatedVisibility(visible = showSearchBar || uiState.filterState.searchQuery.isNotBlank()) {
                        OutlinedTextField(
                            value = uiState.filterState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text(strings.searchPlaceholder) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (uiState.filterState.searchQuery.isNotBlank()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Default.Close, contentDescription = strings.clearFilters)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = visual.cornerShape,
                            colors = if (isGlass) {
                                OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = if (visual.isDark) MaterialTheme.colorScheme.surface.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.56f),
                                    unfocusedContainerColor = if (visual.isDark) MaterialTheme.colorScheme.surface.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.46f),
                                    unfocusedBorderColor = if (visual.isDark) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.88f)
                                )
                            } else {
                                OutlinedTextFieldDefaults.colors()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_tasks_input")
                        )
                    }
                }

                // 6. Multi-Criteria Filter Strip (Course, Category, Source, Completion)
                item(key = "filters", contentType = "filters") {
                    FilterStripRow(
                        uiState = uiState,
                        onCourseFilterChange = onCourseFilterChange,
                        onCategoryFilterChange = onCategoryFilterChange,
                        onSourceFilterChange = onSourceFilterChange,
                        onCompletionFilterChange = onCompletionFilterChange,
                        onClearFilters = onClearFilters
                    )
                }

                // 7. Task List or Empty State
                if (uiState.filteredTasks.isEmpty()) {
                    item(key = "empty_state", contentType = "empty") {
                        AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_tasks),
                                    contentDescription = strings.emptyTasksTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(visual.cornerShape)
                                )
                                Text(
                                    text = strings.emptyTasksTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = strings.emptyTasksBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (!uiState.moodleConfig.isConfigured) {
                                        Button(
                                            onClick = onOpenMoodleSyncSettings,
                                            shape = visual.cornerShape,
                                            modifier = Modifier.testTag("empty_connect_moodle_btn")
                                        ) {
                                            Text(strings.configureMoodleBtn)
                                        }
                                    }
                                    if (uiState.filterState.courseFilter != null ||
                                        uiState.filterState.categoryFilter != null ||
                                        uiState.filterState.sourceFilter != null ||
                                        uiState.filterState.completionFilter != CompletionFilter.ALL
                                    ) {
                                        TextButton(
                                            onClick = onClearFilters,
                                            modifier = Modifier.testTag("empty_clear_filters_btn")
                                        ) {
                                            Text(strings.clearFilters)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.filteredTasks,
                        key = { it.id },
                        contentType = { "todo_card" }
                    ) { task ->
                        TaskItemCard(
                            task = task,
                            onToggleComplete = { onToggleComplete(task) },
                            onOpenTaskDetail = { selectedTaskForSheet = task },
                            onSourceClick = { source ->
                                when (source) {
                                    TaskSource.MOODLE -> {
                                        val url = task.moodleUrl
                                        if (!url.isNullOrBlank()) {
                                            openExternalUrl(context, url, strings.linkOpenHint)
                                        } else {
                                            selectedTaskForSheet = task
                                        }
                                    }
                                    TaskSource.MANUAL -> selectedTaskForSheet = task
                                }
                            },
                            dueSoonWindowHours = uiState.settings.dueSoonHours,
                            compactMode = uiState.settings.compactMode,
                            showNotesPreview = uiState.settings.showTaskNotesPreview,
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(durationMillis = 180),
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                fadeOutSpec = tween(durationMillis = 140)
                            )
                        )
                    }
                }
            }
        }

        if (!uiState.settings.showCoursesTabInBottomNav) {
            FloatingActionButton(
                onClick = onOpenCoursesPortal,
                shape = visual.cornerShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = fabBottomOffset + 68.dp)
                    .then(
                        if (isGlass) {
                            Modifier.border(
                                width = 1.2.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.85f),
                                        Color.White.copy(alpha = 0.22f)
                                    )
                                ),
                                shape = visual.cornerShape
                            )
                        } else {
                            Modifier
                        }
                    )
                    .testTag("home_floating_courses_btn"),
                containerColor = if (isGlass) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = strings.navCourses,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.navCourses,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            shape = visual.cornerShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = fabBottomOffset)
                .then(
                    if (isGlass) {
                        Modifier.border(
                            width = 1.3.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    Color.White.copy(alpha = 0.20f)
                                )
                            ),
                            shape = visual.cornerShape
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag("fab_add_task"),
            containerColor = if (isGlass) MaterialTheme.colorScheme.primary.copy(alpha = 0.88f) else MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = strings.addTaskAction
            )
        }
    }

    selectedTaskForSheet?.let { task ->
        val latest = uiState.allTasks.firstOrNull { it.id == task.id } ?: task
        TaskSourceDetailSheet(
            task = latest,
            onDismiss = { selectedTaskForSheet = null },
            onToggleComplete = { onToggleComplete(latest) },
            onEditManual = { editingManualTask = latest },
            onDelete = { onDeleteTask(latest.id) }
        )
    }

    if (showAddDialog) {
        AddEditTaskDialog(
            initialTask = null,
            existingCourses = uiState.availableCourses,
            onDismiss = { showAddDialog = false },
            onSave = { title, cat, course, due, pending, notes ->
                onAddManualTask(title, cat, course, due, pending, notes)
                showAddDialog = false
            }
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
private fun CompactSyncStatusPill(
    label: String,
    status: SourceSyncStatus,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val dotColor = when (status.state) {
        SyncState.SUCCESS -> if (visual.isDark) SuccessGreenDark else SuccessGreenLight
        SyncState.ERROR -> if (visual.isDark) UrgencyOverdueDark else UrgencyOverdueLight
        SyncState.SYNCING -> accent
        SyncState.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    }
    AdaptiveSurfaceCard(
        modifier = modifier,
        shape = visual.cornerShape,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.syncStateLabel(status.state),
                    style = MaterialTheme.typography.labelSmall,
                    color = dotColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (status.state == SyncState.SUCCESS) Icons.Default.CheckCircle else Icons.Default.Sync,
                contentDescription = null,
                tint = dotColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun CompactSemesterCoursesPill(
    label: String,
    selectedCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val isFiltered = totalCount > 0 && selectedCount < totalCount
    AdaptiveSurfaceCard(
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = visual.cornerShape,
        highlightAccent = if (isFiltered) MaterialTheme.colorScheme.primary else null,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (totalCount > 0) "$selectedCount/$totalCount" else strings.allCourses,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFiltered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StaggeredEntranceItem(
    index: Int,
    content: @Composable () -> Unit
) {
    var hasAnimated by rememberSaveable(index) { mutableStateOf(false) }
    val progress = remember { Animatable(if (hasAnimated) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!hasAnimated) {
            val delayMs = (index.coerceAtMost(3) * 20L)
            if (delayMs > 0L) kotlinx.coroutines.delay(delayMs)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 200,
                    easing = FastOutSlowInEasing
                )
            )
            hasAnimated = true
        }
    }
    Box(
        modifier = Modifier.graphicsLayer {
            val v = progress.value
            alpha = v.coerceIn(0f, 1f)
            translationY = (1f - v) * 14.dp.toPx()
        }
    ) {
        content()
    }
}

@Composable
private fun StatBadgeCard(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val visual = LocalCampusVisualConfig.current
    val isGlass = visual.uiStyle == UiStyle.GLASS
    val container = when {
        isGlass && visual.isDark -> MaterialTheme.colorScheme.surface.copy(alpha = 0.68f)
        isGlass && !visual.isDark -> Color.White.copy(alpha = 0.48f)
        visual.isDark -> color.copy(alpha = 0.16f)
        else -> color.copy(alpha = 0.12f)
    }
    val border = if (isGlass) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    if (visual.isDark) color.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.92f),
                    color.copy(alpha = if (visual.isDark) 0.34f else 0.38f)
                )
            )
        )
    } else if (visual.isDark) {
        BorderStroke(width = 1.dp, color = color.copy(alpha = 0.35f))
    } else {
        null
    }

    Surface(
        modifier = modifier,
        shape = visual.cornerShape,
        color = container,
        border = border
    ) {
        Box(
            modifier = if (isGlass) {
                Modifier.drawWithCache {
                    val sheen = Brush.verticalGradient(
                        listOf(
                            color.copy(alpha = if (visual.isDark) 0.12f else 0.14f),
                            Color.Transparent
                        )
                    )
                    onDrawBehind { drawRect(brush = sheen) }
                }
            } else {
                Modifier
            }
        ) {
            AnimatedContent(
                targetState = text,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn(tween(180))) togetherWith
                        (slideOutVertically { -it / 2 } + fadeOut(tween(140)))
                },
                label = "stat_badge_anim"
            ) { animatedText ->
                Text(
                    text = animatedText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = color,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun FilterStripRow(
    uiState: MainUiState,
    onCourseFilterChange: (String?) -> Unit,
    onCategoryFilterChange: (TaskCategory?) -> Unit,
    onSourceFilterChange: (TaskSource?) -> Unit,
    onCompletionFilterChange: (CompletionFilter) -> Unit,
    onClearFilters: () -> Unit
) {
    val strings = LocalAppStrings.current
    val f = uiState.filterState
    var showCourseMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showSourceMenu by remember { mutableStateOf(false) }
    var showCompletionMenu by remember { mutableStateOf(false) }

    val hasAnyFilter = f.courseFilter != null || f.categoryFilter != null ||
        f.sourceFilter != null || f.completionFilter != CompletionFilter.ALL

    val chipColors = adaptiveFilterChipColors()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Course filter
        Box {
            FilterChip(
                selected = f.courseFilter != null,
                onClick = { showCourseMenu = true },
                colors = chipColors,
                border = adaptiveFilterChipBorder(f.courseFilter != null),
                label = {
                    Text(
                        text = f.courseFilter ?: strings.allCourses,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                modifier = Modifier.testTag("filter_course_chip")
            )
            DropdownMenu(expanded = showCourseMenu, onDismissRequest = { showCourseMenu = false }) {
                DropdownMenuItem(
                    text = { Text(strings.allCourses) },
                    onClick = {
                        onCourseFilterChange(null)
                        showCourseMenu = false
                    }
                )
                uiState.availableCourses.forEach { course ->
                    DropdownMenuItem(
                        text = { Text(course) },
                        onClick = {
                            onCourseFilterChange(course)
                            showCourseMenu = false
                        }
                    )
                }
            }
        }

        // Category filter
        Box {
            FilterChip(
                selected = f.categoryFilter != null,
                onClick = { showCategoryMenu = true },
                colors = chipColors,
                border = adaptiveFilterChipBorder(f.categoryFilter != null),
                label = {
                    Text(
                        text = f.categoryFilter?.let { strings.categoryLabel(it) } ?: strings.allCategories
                    )
                },
                trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                modifier = Modifier.testTag("filter_category_chip")
            )
            DropdownMenu(expanded = showCategoryMenu, onDismissRequest = { showCategoryMenu = false }) {
                DropdownMenuItem(
                    text = { Text(strings.allCategories) },
                    onClick = {
                        onCategoryFilterChange(null)
                        showCategoryMenu = false
                    }
                )
                TaskCategory.entries.forEach { cat ->
                    DropdownMenuItem(
                        text = { Text(strings.categoryLabel(cat)) },
                        onClick = {
                            onCategoryFilterChange(cat)
                            showCategoryMenu = false
                        }
                    )
                }
            }
        }

        // Source filter
        Box {
            FilterChip(
                selected = f.sourceFilter != null,
                onClick = { showSourceMenu = true },
                colors = chipColors,
                border = adaptiveFilterChipBorder(f.sourceFilter != null),
                label = {
                    Text(
                        text = f.sourceFilter?.let { strings.sourceLabel(it) } ?: strings.allSources
                    )
                },
                trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                modifier = Modifier.testTag("filter_source_chip")
            )
            DropdownMenu(expanded = showSourceMenu, onDismissRequest = { showSourceMenu = false }) {
                DropdownMenuItem(
                    text = { Text(strings.allSources) },
                    onClick = {
                        onSourceFilterChange(null)
                        showSourceMenu = false
                    }
                )
                TaskSource.entries.forEach { src ->
                    DropdownMenuItem(
                        text = { Text(strings.sourceLabel(src)) },
                        onClick = {
                            onSourceFilterChange(src)
                            showSourceMenu = false
                        }
                    )
                }
            }
        }

        // Completion status filter
        Box {
            FilterChip(
                selected = f.completionFilter != CompletionFilter.ALL,
                onClick = { showCompletionMenu = true },
                colors = chipColors,
                border = adaptiveFilterChipBorder(f.completionFilter != CompletionFilter.ALL),
                label = {
                    Text(
                        when (f.completionFilter) {
                            CompletionFilter.ALL -> strings.filterCompletionAll
                            CompletionFilter.INCOMPLETE -> strings.filterCompletionIncomplete
                            CompletionFilter.COMPLETED -> strings.filterCompletionCompleted
                        }
                    )
                },
                trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                modifier = Modifier.testTag("filter_completion_chip")
            )
            DropdownMenu(expanded = showCompletionMenu, onDismissRequest = { showCompletionMenu = false }) {
                DropdownMenuItem(
                    text = { Text(strings.filterCompletionAll) },
                    onClick = {
                        onCompletionFilterChange(CompletionFilter.ALL)
                        showCompletionMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text(strings.filterCompletionIncomplete) },
                    onClick = {
                        onCompletionFilterChange(CompletionFilter.INCOMPLETE)
                        showCompletionMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text(strings.filterCompletionCompleted) },
                    onClick = {
                        onCompletionFilterChange(CompletionFilter.COMPLETED)
                        showCompletionMenu = false
                    }
                )
            }
        }

        if (hasAnyFilter) {
            TextButton(onClick = onClearFilters) {
                Text(strings.clearFilters)
            }
        }
    }
}
