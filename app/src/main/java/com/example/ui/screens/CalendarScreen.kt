package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.CourseMaterialEntity
import com.example.data.model.TaskSource
import com.example.data.model.TodoTaskEntity
import com.example.data.model.UiStyle
import com.example.domain.CalendarHelper
import com.example.domain.CalendarSelectionMode
import com.example.domain.CalendarWeekRow
import com.example.ui.components.AddEditTaskDialog
import com.example.ui.components.TaskItemCard
import com.example.ui.components.TaskSourceDetailSheet
import com.example.ui.components.openExternalUrl
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.DateTimeFormatterUtil
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AdaptiveSurfaceCard
import com.example.ui.theme.CampusVisualConfig
import com.example.ui.theme.LocalCampusVisualConfig
import com.example.ui.theme.MoodleOrange
import com.example.ui.theme.ObserveLazyListScrollCollapse
import com.example.ui.theme.TealSecondaryDark
import com.example.ui.theme.TealSecondaryLight
import com.example.ui.theme.adaptiveFilterChipBorder
import com.example.ui.theme.adaptiveFilterChipColors
import com.example.ui.viewmodel.MainUiState
import java.util.Calendar

@Composable
fun CalendarScreen(
    uiState: MainUiState,
    onToggleComplete: (TodoTaskEntity) -> Unit,
    onUpdateManualTask: (TodoTaskEntity, String, com.example.data.model.TaskCategory, String?, Long?, Boolean, String?) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSyncNow: () -> Unit,
    extraBottomPadding: Dp = 0.dp,
    onScrollCollapseChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val context = LocalContext.current

    val initialToday = remember { CalendarHelper.startOfDayMillis(System.currentTimeMillis()) }
    var selectedAnchorMillis by remember { mutableLongStateOf(initialToday) }
    var selectionMode by remember { mutableStateOf(CalendarSelectionMode.DAY) }
    var displayedMonthMillis by remember {
        mutableLongStateOf(
            Calendar.getInstance().let {
                CalendarHelper.startOfMonthMillis(it.get(Calendar.YEAR), it.get(Calendar.MONTH))
            }
        )
    }

    var selectedTaskForSheet by remember { mutableStateOf<TodoTaskEntity?>(null) }
    var editingManualTask by remember { mutableStateOf<TodoTaskEntity?>(null) }

    val weekRows = remember(displayedMonthMillis, uiState.allTasks, uiState.allMaterials) {
        CalendarHelper.buildMonthWeeks(
            monthStartMillis = displayedMonthMillis,
            tasks = uiState.allTasks,
            materials = uiState.allMaterials,
            todayMillis = initialToday
        )
    }

    val (rangeStart, rangeEnd) = remember(selectedAnchorMillis, selectionMode) {
        CalendarHelper.selectedRangeBounds(selectedAnchorMillis, selectionMode)
    }

    val dueTasksInRange = remember(uiState.allTasks, rangeStart, rangeEnd) {
        CalendarHelper.filterTasksInRange(uiState.allTasks, rangeStart, rangeEnd)
    }

    val uploadsInRange = remember(uiState.allMaterials, rangeStart, rangeEnd) {
        CalendarHelper.filterMaterialsInRange(uiState.allMaterials, rangeStart, rangeEnd)
    }

    val selectedDayKey = remember(selectedAnchorMillis) { CalendarHelper.dayKey(selectedAnchorMillis) }
    val selectedWeekStart = remember(selectedAnchorMillis) {
        CalendarHelper.startOfWeekMondayMillis(selectedAnchorMillis)
    }

    val uploadAccent = if (visual.isDark) TealSecondaryDark else TealSecondaryLight
    val homeworkAccent = MoodleOrange

    val listState = rememberLazyListState()
    ObserveLazyListScrollCollapse(
        listState = listState,
        enabled = uiState.settings.collapseNavOnScroll,
        onCollapseChange = onScrollCollapseChange
    )

    val jumpToToday: () -> Unit = {
        val now = CalendarHelper.startOfDayMillis(System.currentTimeMillis())
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        selectedAnchorMillis = now
        displayedMonthMillis = CalendarHelper.startOfMonthMillis(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH)
        )
    }

    val onClickDay: (Long) -> Unit = { dayMillis ->
        selectedAnchorMillis = dayMillis
        selectionMode = CalendarSelectionMode.DAY
        val cal = Calendar.getInstance().apply { timeInMillis = dayMillis }
        displayedMonthMillis = CalendarHelper.startOfMonthMillis(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH)
        )
    }

    val onClickWeek: (CalendarWeekRow) -> Unit = { row ->
        selectedAnchorMillis = row.weekStartMillis
        selectionMode = CalendarSelectionMode.WEEK
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1040.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.weight(0.48f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CalendarHeaderBlock(
                        strings = strings,
                        visual = visual,
                        isRefreshing = uiState.isRefreshing,
                        onSyncNow = onSyncNow
                    )
                    CalendarGridCard(
                        displayedMonthMillis = displayedMonthMillis,
                        weekRows = weekRows,
                        selectionMode = selectionMode,
                        selectedDayKey = selectedDayKey,
                        selectedWeekStart = selectedWeekStart,
                        uploadAccent = uploadAccent,
                        homeworkAccent = homeworkAccent,
                        onPrevMonth = {
                            displayedMonthMillis = CalendarHelper.shiftMonth(displayedMonthMillis, -1)
                        },
                        onNextMonth = {
                            displayedMonthMillis = CalendarHelper.shiftMonth(displayedMonthMillis, 1)
                        },
                        onToday = jumpToToday,
                        onModeChange = { selectionMode = it },
                        onClickDay = onClickDay,
                        onClickWeek = onClickWeek
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxSize()
                        .testTag("calendar_list"),
                    contentPadding = PaddingValues(bottom = 24.dp + extraBottomPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    calendarDetailsItems(
                        selectionMode = selectionMode,
                        selectedAnchorMillis = selectedAnchorMillis,
                        rangeStart = rangeStart,
                        rangeEnd = rangeEnd,
                        uploadsInRange = uploadsInRange,
                        dueTasksInRange = dueTasksInRange,
                        strings = strings,
                        visual = visual,
                        uploadAccent = uploadAccent,
                        homeworkAccent = homeworkAccent,
                        dueSoonHours = uiState.settings.dueSoonHours,
                        compactMode = uiState.settings.compactMode,
                        showNotesPreview = uiState.settings.showTaskNotesPreview,
                        onMaterialClick = { mat ->
                            val url = mat.url
                            if (!url.isNullOrBlank() && !url.contains("example.edu")) {
                                openExternalUrl(context, url, strings.linkOpenHint)
                            }
                        },
                        onToggleComplete = onToggleComplete,
                        onOpenTaskDetail = { selectedTaskForSheet = it },
                        onSourceClick = { task, src ->
                            if (src == TaskSource.MOODLE &&
                                !task.moodleUrl.isNullOrBlank() &&
                                !task.moodleUrl.contains("example.edu")
                            ) {
                                openExternalUrl(context, task.moodleUrl, strings.linkOpenHint)
                            } else {
                                selectedTaskForSheet = task
                            }
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("calendar_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 24.dp + extraBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "cal_header") {
                    CalendarHeaderBlock(
                        strings = strings,
                        visual = visual,
                        isRefreshing = uiState.isRefreshing,
                        onSyncNow = onSyncNow
                    )
                }

                item(key = "cal_grid") {
                    CalendarGridCard(
                        displayedMonthMillis = displayedMonthMillis,
                        weekRows = weekRows,
                        selectionMode = selectionMode,
                        selectedDayKey = selectedDayKey,
                        selectedWeekStart = selectedWeekStart,
                        uploadAccent = uploadAccent,
                        homeworkAccent = homeworkAccent,
                        onPrevMonth = {
                            displayedMonthMillis = CalendarHelper.shiftMonth(displayedMonthMillis, -1)
                        },
                        onNextMonth = {
                            displayedMonthMillis = CalendarHelper.shiftMonth(displayedMonthMillis, 1)
                        },
                        onToday = jumpToToday,
                        onModeChange = { selectionMode = it },
                        onClickDay = onClickDay,
                        onClickWeek = onClickWeek
                    )
                }

                calendarDetailsItems(
                    selectionMode = selectionMode,
                    selectedAnchorMillis = selectedAnchorMillis,
                    rangeStart = rangeStart,
                    rangeEnd = rangeEnd,
                    uploadsInRange = uploadsInRange,
                    dueTasksInRange = dueTasksInRange,
                    strings = strings,
                    visual = visual,
                    uploadAccent = uploadAccent,
                    homeworkAccent = homeworkAccent,
                    dueSoonHours = uiState.settings.dueSoonHours,
                    compactMode = uiState.settings.compactMode,
                    showNotesPreview = uiState.settings.showTaskNotesPreview,
                    onMaterialClick = { mat ->
                        val url = mat.url
                        if (!url.isNullOrBlank() && !url.contains("example.edu")) {
                            openExternalUrl(context, url, strings.linkOpenHint)
                        }
                    },
                    onToggleComplete = onToggleComplete,
                    onOpenTaskDetail = { selectedTaskForSheet = it },
                    onSourceClick = { task, src ->
                        if (src == TaskSource.MOODLE &&
                            !task.moodleUrl.isNullOrBlank() &&
                            !task.moodleUrl.contains("example.edu")
                        ) {
                            openExternalUrl(context, task.moodleUrl, strings.linkOpenHint)
                        } else {
                            selectedTaskForSheet = task
                        }
                    }
                )
            }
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
private fun CalendarHeaderBlock(
    strings: AppStrings,
    visual: CampusVisualConfig,
    isRefreshing: Boolean,
    onSyncNow: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.calendarTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = strings.calendarSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AdaptiveSurfaceCard(shape = visual.cornerShape) {
            IconButton(
                onClick = onSyncNow,
                enabled = !isRefreshing,
                modifier = Modifier.testTag("calendar_sync_btn")
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = strings.syncNowAction
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarGridCard(
    displayedMonthMillis: Long,
    weekRows: List<CalendarWeekRow>,
    selectionMode: CalendarSelectionMode,
    selectedDayKey: String,
    selectedWeekStart: Long,
    uploadAccent: Color,
    homeworkAccent: Color,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit,
    onModeChange: (CalendarSelectionMode) -> Unit,
    onClickDay: (Long) -> Unit,
    onClickWeek: (CalendarWeekRow) -> Unit
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val isGlass = visual.uiStyle == UiStyle.GLASS

    AdaptiveSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calendar_grid_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Month navigation + Day/Week switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPrevMonth,
                        modifier = Modifier.testTag("calendar_prev_month_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous month"
                        )
                    }
                    Text(
                        text = DateTimeFormatterUtil.formatMonthYear(displayedMonthMillis, strings),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier.testTag("calendar_next_month_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next month"
                        )
                    }
                }

                TextButton(
                    onClick = onToday,
                    shape = visual.cornerShape,
                    modifier = Modifier.testTag("calendar_today_btn")
                ) {
                    Text(strings.calendarTodayBtn)
                }
            }

            // Mode chips + Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectionMode == CalendarSelectionMode.DAY,
                        onClick = { onModeChange(CalendarSelectionMode.DAY) },
                        colors = adaptiveFilterChipColors(),
                        border = adaptiveFilterChipBorder(selectionMode == CalendarSelectionMode.DAY),
                        label = { Text(strings.calendarDayMode) },
                        modifier = Modifier.testTag("calendar_mode_day")
                    )
                    FilterChip(
                        selected = selectionMode == CalendarSelectionMode.WEEK,
                        onClick = { onModeChange(CalendarSelectionMode.WEEK) },
                        colors = adaptiveFilterChipColors(),
                        border = adaptiveFilterChipBorder(selectionMode == CalendarSelectionMode.WEEK),
                        label = { Text(strings.calendarWeekMode) },
                        modifier = Modifier.testTag("calendar_mode_week")
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDotLabel(color = uploadAccent, label = strings.calendarLegendUpload)
                    LegendDotLabel(color = homeworkAccent, label = strings.calendarLegendHomework)
                }
            }

            // Weekday Header Row (Week badge spacer + Mon..Sun)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.width(42.dp))
                strings.calendarWeekdays.forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Week Rows
            weekRows.forEachIndexed { rowIdx, weekRow ->
                val isWeekSelected = selectionMode == CalendarSelectionMode.WEEK &&
                    weekRow.weekStartMillis == selectedWeekStart
                val rowBg = if (isWeekSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = if (isGlass) 0.14f else 0.10f)
                } else {
                    Color.Transparent
                }
                val rowBorder = if (isWeekSelected) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                } else {
                    null
                }

                Surface(
                    shape = visual.cornerShape,
                    color = rowBg,
                    border = rowBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Clickable Week Selector Pill
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(48.dp)
                                .clip(visual.cornerShape)
                                .background(
                                    if (isWeekSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isGlass) 0.55f else 0.7f)
                                )
                                .clickable { onClickWeek(weekRow) }
                                .testTag("calendar_week_btn_$rowIdx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.calendarWeekLabel(weekRow.weekOfYear),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isWeekSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }

                        // 7 Day Cells
                        weekRow.days.forEach { cell ->
                            val isCellSelected = selectionMode == CalendarSelectionMode.DAY &&
                                cell.dayKey == selectedDayKey
                            val cellBg = when {
                                isCellSelected -> MaterialTheme.colorScheme.primary
                                cell.isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                else -> Color.Transparent
                            }
                            val numColor = when {
                                isCellSelected -> MaterialTheme.colorScheme.onPrimary
                                cell.isToday -> MaterialTheme.colorScheme.primary
                                cell.inDisplayedMonth -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                            }
                            val borderMod = if (cell.isToday && !isCellSelected) {
                                Modifier.border(
                                    width = 1.2.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                    shape = visual.cornerShape
                                )
                            } else {
                                Modifier
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .padding(horizontal = 1.dp)
                                    .clip(visual.cornerShape)
                                    .background(cellBg)
                                    .then(borderMod)
                                    .clickable { onClickDay(cell.epochMillis) }
                                    .testTag("calendar_day_${cell.dayKey}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = cell.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isCellSelected || cell.isToday) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = numColor
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.height(6.dp)
                                    ) {
                                        if (cell.hasUploads) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isCellSelected) MaterialTheme.colorScheme.onPrimary else uploadAccent)
                                            )
                                        }
                                        if (cell.hasDueTasks) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isCellSelected) MaterialTheme.colorScheme.onPrimary else homeworkAccent)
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
    }
}

@Composable
private fun LegendDotLabel(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun LazyListScope.calendarDetailsItems(
    selectionMode: CalendarSelectionMode,
    selectedAnchorMillis: Long,
    rangeStart: Long,
    rangeEnd: Long,
    uploadsInRange: List<CourseMaterialEntity>,
    dueTasksInRange: List<TodoTaskEntity>,
    strings: AppStrings,
    visual: CampusVisualConfig,
    uploadAccent: Color,
    homeworkAccent: Color,
    dueSoonHours: Int,
    compactMode: Boolean,
    showNotesPreview: Boolean,
    onMaterialClick: (CourseMaterialEntity) -> Unit,
    onToggleComplete: (TodoTaskEntity) -> Unit,
    onOpenTaskDetail: (TodoTaskEntity) -> Unit,
    onSourceClick: (TodoTaskEntity, TaskSource) -> Unit
) {
    // 1. Selected Period Banner
    item(key = "selected_range_banner") {
        val rangeLabel = if (selectionMode == CalendarSelectionMode.DAY) {
            DateTimeFormatterUtil.formatDayHeader(selectedAnchorMillis, strings)
        } else {
            val wNum = CalendarHelper.weekNumber(rangeStart)
            val weekYear = Calendar.getInstance().apply { timeInMillis = rangeStart }.get(Calendar.YEAR)
            "$weekYear · ${strings.calendarWeekLabel(wNum)} · ${DateTimeFormatterUtil.formatShortDate(rangeStart, strings)} – ${DateTimeFormatterUtil.formatShortDate(rangeEnd, strings)}"
        }

        AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    AnimatedContent(
                        targetState = rangeLabel,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "calendar_range_label"
                    ) { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("calendar_selected_range_text")
                        )
                    }
                }

                Surface(
                    shape = visual.cornerShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = strings.calendarSummaryBadge(dueTasksInRange.size, uploadsInRange.size),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    // 2. Teacher Uploads Section
    item(key = "uploads_section_title") {
        CalendarSectionHeader(
            icon = Icons.Default.UploadFile,
            title = strings.calendarTeacherUploadsTitle,
            count = uploadsInRange.size,
            accent = uploadAccent
        )
    }

    if (uploadsInRange.isEmpty()) {
        item(key = "uploads_empty") {
            AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.calendarNoUploadsInRange,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .testTag("calendar_uploads_empty")
                )
            }
        }
    } else {
        items(items = uploadsInRange, key = { "mat_${it.id}" }) { mat ->
            CourseMaterialCard(
                material = mat,
                accent = uploadAccent,
                onClick = { onMaterialClick(mat) }
            )
        }
    }

    // 3. Due Homework Section
    item(key = "due_section_title") {
        CalendarSectionHeader(
            icon = Icons.Default.Assignment,
            title = strings.calendarDueTasksTitle,
            count = dueTasksInRange.size,
            accent = homeworkAccent
        )
    }

    if (dueTasksInRange.isEmpty()) {
        item(key = "due_empty") {
            AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.calendarNoDueInRange,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .testTag("calendar_due_empty")
                )
            }
        }
    } else {
        items(items = dueTasksInRange, key = { "cal_task_${it.id}" }) { task ->
            TaskItemCard(
                task = task,
                onToggleComplete = { onToggleComplete(task) },
                onOpenTaskDetail = { onOpenTaskDetail(task) },
                onSourceClick = { src -> onSourceClick(task, src) },
                dueSoonWindowHours = dueSoonHours,
                compactMode = compactMode,
                showNotesPreview = showNotesPreview
            )
        }
    }
}

@Composable
private fun CalendarSectionHeader(
    icon: ImageVector,
    title: String,
    count: Int,
    accent: Color
) {
    val visual = LocalCampusVisualConfig.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = visual.cornerShape,
            color = accent.copy(alpha = 0.16f)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun CourseMaterialCard(
    material: CourseMaterialEntity,
    accent: Color,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val icon = when (material.moduleType.lowercase()) {
        "folder" -> Icons.Default.Folder
        "url", "lti" -> Icons.Default.Link
        "forum" -> Icons.Default.Forum
        "book", "page", "lesson" -> Icons.Default.MenuBook
        else -> Icons.Default.Description
    }
    val sizeText = remember(material.fileSizeBytes) {
        DateTimeFormatterUtil.formatFileSize(material.fileSizeBytes)
    }

    AdaptiveSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calendar_material_${material.id}"),
        onClick = onClick,
        highlightAccent = accent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = visual.cornerShape,
                color = accent.copy(alpha = 0.16f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (material.courseCode ?: material.courseName)?.let { course ->
                        Surface(
                            shape = visual.cornerShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = course,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    material.sectionName?.let { sec ->
                        Text(
                            text = sec,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = material.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val metaText = buildString {
                    append(strings.calendarUploadedAtPrefix)
                    append(DateTimeFormatterUtil.formatMaterialTimestamp(material.uploadedAtMillis, strings))
                    if (sizeText != null) {
                        append(" · ")
                        append(sizeText)
                    }
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                material.summary?.takeIf { it.isNotBlank() }?.let { desc ->
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!material.url.isNullOrBlank()) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(18.dp)
                )
            }
        }
    }
}
