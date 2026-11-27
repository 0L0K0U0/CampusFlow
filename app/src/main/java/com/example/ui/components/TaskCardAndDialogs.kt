package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.TaskCategory
import com.example.data.model.TaskSource
import com.example.data.model.TaskUrgency
import com.example.data.model.TodoTaskEntity
import com.example.data.model.UiStyle
import com.example.domain.ClockAlarmHelper
import com.example.domain.TaskFilterSorter
import com.example.domain.courseDisplayLabel
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.DateTimeFormatterUtil
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AdaptiveSurfaceCard
import com.example.ui.theme.LocalCampusVisualConfig
import com.example.ui.theme.ManualViolet
import com.example.ui.theme.MoodleOrange
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.UrgencyDueSoonDark
import com.example.ui.theme.UrgencyDueSoonLight
import com.example.ui.theme.UrgencyOverdueDark
import com.example.ui.theme.UrgencyOverdueLight
import com.example.ui.theme.adaptiveDialogContainerColor
import com.example.ui.theme.adaptiveFilterChipBorder
import com.example.ui.theme.adaptiveFilterChipColors
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskItemCard(
    task: TodoTaskEntity,
    onToggleComplete: () -> Unit,
    onOpenTaskDetail: () -> Unit,
    onSourceClick: (TaskSource) -> Unit,
    dueSoonWindowHours: Int = 48,
    compactMode: Boolean = false,
    showNotesPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val cornerShape = visual.cornerShape
    val haptic = LocalHapticFeedback.current
    val urgency = remember(task.dueEpochMillis, task.isDatePending, task.isCompleted, dueSoonWindowHours) {
        TaskFilterSorter.computeUrgency(task, dueSoonWindowHours = dueSoonWindowHours)
    }

    val accentColor = when (urgency) {
        TaskUrgency.OVERDUE -> if (visual.isDark) UrgencyOverdueDark else UrgencyOverdueLight
        TaskUrgency.DUE_SOON -> if (visual.isDark) UrgencyDueSoonDark else UrgencyDueSoonLight
        TaskUrgency.COMPLETED -> if (visual.isDark) SuccessGreenDark else SuccessGreenLight
        else -> null
    }

    // Track transitions from incomplete -> completed to trigger celebratory pulse + halo ring
    var prevCompleted by remember(task.id) { mutableStateOf(task.isCompleted) }
    val celebrationHalo = remember(task.id) { Animatable(0f) }
    val cardPulse = remember(task.id) { Animatable(1f) }
    LaunchedEffect(task.isCompleted) {
        if (task.isCompleted && !prevCompleted) {
            celebrationHalo.snapTo(0f)
            cardPulse.snapTo(0.975f)
            cardPulse.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
            )
            celebrationHalo.animateTo(1f, animationSpec = tween(durationMillis = 360))
        }
        prevCompleted = task.isCompleted
    }

    val cardAlpha by animateFloatAsState(
        targetValue = if (task.isCompleted) 0.72f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "cardAlpha"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (task.isCompleted) 1.04f else 0.94f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "checkScale"
    )
    val successTint = if (visual.isDark) SuccessGreenDark else SuccessGreenLight
    val checkBg by animateColorAsState(
        targetValue = if (task.isCompleted) successTint else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "checkBg"
    )
    val titleColor by animateColorAsState(
        targetValue = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(durationMillis = 180),
        label = "titleColor"
    )
    val showUrgencyBar = accentColor != null && !task.isCompleted
    val barAlpha by animateFloatAsState(
        targetValue = if (showUrgencyBar) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "urgencyBarAlpha"
    )

    AdaptiveSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardPulse.value
                scaleY = cardPulse.value
                alpha = cardAlpha
            }
            .testTag("task_card_${task.id}"),
        onClick = onOpenTaskDetail,
        highlightAccent = if (urgency == TaskUrgency.OVERDUE || urgency == TaskUrgency.DUE_SOON) accentColor else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compactMode) 10.dp else 12.dp,
                    vertical = if (compactMode) 8.dp else 12.dp
                ),
            verticalAlignment = Alignment.Top
        ) {
            if (accentColor != null) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp, end = 6.dp)
                        .width(4.dp)
                        .height(if (compactMode) 34.dp else 44.dp)
                        .graphicsLayer { alpha = barAlpha }
                        .clip(cornerShape)
                        .background(accentColor)
                )
            }

            // Accessible 48dp checkbox touch target with expanding celebration halo
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .drawBehind {
                        val p = celebrationHalo.value
                        if (p > 0f && p < 1f) {
                            val radius = (size.minDimension * 0.28f) + (size.minDimension * 0.28f * p)
                            drawCircle(
                                color = successTint.copy(alpha = (1f - p) * 0.55f),
                                radius = radius,
                                style = Stroke(width = 3.dp.toPx() * (1f - p * 0.5f))
                            )
                        }
                    }
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleComplete()
                    }
                    .testTag("task_checkbox_${task.id}")
                    .semantics(mergeDescendants = true) {
                        contentDescription = if (task.isCompleted) {
                            "${task.title} ${strings.completedBadge}"
                        } else {
                            "${task.title} ${strings.markComplete}"
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .scale(checkScale)
                        .clip(CircleShape)
                        .background(checkBg)
                        .border(
                            width = 2.dp,
                            color = if (task.isCompleted) successTint
                            else accentColor ?: MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = task.isCompleted,
                        enter = scaleIn(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        ) + fadeIn(tween(160)),
                        exit = scaleOut(tween(140)) + fadeOut(tween(140))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compactMode) 4.dp else 6.dp)
            ) {
                // Top meta row: Category chip + Course label + Completed badge
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CategoryPill(category = task.category, strings = strings)
                    task.courseDisplayLabel()?.let { course ->
                        Surface(
                            shape = cornerShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = course,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = task.isCompleted,
                        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(180)),
                        exit = scaleOut(tween(140)) + fadeOut(tween(140))
                    ) {
                        Surface(
                            shape = cornerShape,
                            color = successTint.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = strings.completedBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = successTint,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Task title (always preserved in original language)
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Due date + Urgency pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = accentColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = buildString {
                            append(strings.dueLabelPrefix)
                            append(
                                DateTimeFormatterUtil.formatDueDateTime(
                                    epochMillis = task.dueEpochMillis,
                                    isDatePending = task.isDatePending,
                                    strings = strings
                                )
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor ?: MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (urgency == TaskUrgency.OVERDUE || urgency == TaskUrgency.DUE_SOON) {
                        val badgeBg = (accentColor ?: MaterialTheme.colorScheme.error).copy(alpha = 0.14f)
                        Surface(
                            shape = cornerShape,
                            color = badgeBg
                        ) {
                            Text(
                                text = DateTimeFormatterUtil.formatRelativeUrgency(
                                    dueEpochMillis = task.dueEpochMillis,
                                    urgency = urgency,
                                    strings = strings
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = accentColor ?: MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (showNotesPreview) {
                    val previewText = task.notes?.takeIf { it.isNotBlank() }
                    if (previewText != null) {
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("task_notes_preview_${task.id}")
                        )
                    }
                }

                // Source Badges (clickable to open original Moodle activity)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    task.sourcesList().forEach { src ->
                        SourceChipButton(
                            source = src,
                            label = strings.sourceLabel(src),
                            onClick = { onSourceClick(src) },
                            testTag = "source_chip_${task.id}_${src.name.lowercase()}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryPill(category: TaskCategory, strings: AppStrings) {
    val visual = LocalCampusVisualConfig.current
    val (icon, tint) = when (category) {
        TaskCategory.QUIZ -> Icons.Default.Quiz to if (visual.isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)
        TaskCategory.ASSIGNMENT -> Icons.Default.Assignment to MaterialTheme.colorScheme.primary
        TaskCategory.EXAM -> Icons.Default.MenuBook to if (visual.isDark) UrgencyOverdueDark else UrgencyOverdueLight
        TaskCategory.OTHER -> Icons.Default.EventNote to MaterialTheme.colorScheme.secondary
    }
    val isGlass = visual.uiStyle == UiStyle.GLASS
    Surface(
        shape = visual.cornerShape,
        color = tint.copy(alpha = if (isGlass) 0.18f else 0.14f),
        border = if (isGlass) BorderStroke(0.8.dp, tint.copy(alpha = 0.35f)) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = strings.categoryLabel(category),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tint
            )
        }
    }
}

@Composable
fun SourceChipButton(
    source: TaskSource,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val visual = LocalCampusVisualConfig.current
    val isGlass = visual.uiStyle == UiStyle.GLASS
    val (color, icon) = when (source) {
        TaskSource.MOODLE -> MoodleOrange to Icons.Default.School
        TaskSource.MANUAL -> ManualViolet to Icons.Default.Edit
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.testTag(testTag),
        shape = visual.cornerShape,
        color = color.copy(alpha = if (isGlass) 0.17f else 0.13f),
        border = BorderStroke(if (isGlass) 1.dp else 0.8.dp, color.copy(alpha = if (isGlass) 0.48f else 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color
            )
            if (source != TaskSource.MANUAL) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskSourceDetailSheet(
    task: TodoTaskEntity,
    onDismiss: () -> Unit,
    onToggleComplete: () -> Unit,
    onEditManual: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = adaptiveDialogContainerColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.openOriginalSourceTitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryPill(category = task.category, strings = strings)
            }

            Text(
                text = task.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            task.courseDisplayLabel()?.let { course ->
                DetailMetaLine(label = strings.courseLabel, value = course)
            }

            DetailMetaLine(
                label = strings.taskDueDateLabel,
                value = DateTimeFormatterUtil.formatDueDateTime(
                    epochMillis = task.dueEpochMillis,
                    isDatePending = task.isDatePending,
                    strings = strings
                )
            )

            task.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                DetailMetaLine(label = strings.taskNotesLabel, value = notes)
            }

            // External source launcher
            if (task.hasMoodleSource && !task.moodleUrl.isNullOrBlank()) {
                Button(
                    onClick = { openExternalUrl(context, task.moodleUrl, strings.linkOpenHint) },
                    shape = visual.cornerShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_moodle_link_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = MoodleOrange)
                ) {
                    Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.openMoodleActivity)
                }
            }

            // Phone Clock App Alarm Reminder
            ClockAlarmReminderSection(task = task)

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onToggleComplete()
                        onDismiss()
                    },
                    shape = visual.cornerShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (task.isCompleted) strings.markIncomplete else strings.markComplete)
                }

                if (task.hasManualSource && !task.hasMoodleSource) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onEditManual()
                        },
                        shape = visual.cornerShape
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = strings.editManualTask, modifier = Modifier.size(16.dp))
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    shape = visual.cornerShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = strings.deleteTask, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClockAlarmReminderSection(task: TodoTaskEntity) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val context = LocalContext.current

    val initialLead = remember(task.id, task.dueEpochMillis) {
        val due = task.dueEpochMillis
        val now = System.currentTimeMillis()
        when {
            due == null -> 60
            due - 60 * 60_000L > now -> 60
            due - 30 * 60_000L > now -> 30
            else -> 15
        }
    }
    var selectedLeadMinutes by remember(task.id) { mutableStateOf(initialLead) }
    var useCustomLead by remember(task.id) { mutableStateOf(false) }
    var customMinutesText by remember(task.id) { mutableStateOf("45") }

    val effectiveLeadMinutes = if (useCustomLead) {
        customMinutesText.toIntOrNull()?.coerceIn(1, 7 * 24 * 60)
    } else {
        selectedLeadMinutes
    }

    val schedule = remember(task.dueEpochMillis, task.isDatePending, effectiveLeadMinutes) {
        effectiveLeadMinutes?.let { mins ->
            ClockAlarmHelper.computeAlarmSchedule(task, mins)
        }
    }

    AdaptiveSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clock_alarm_section"),
        shape = visual.cornerShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Alarm,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.alarmReminderTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (task.isDatePending || task.dueEpochMillis == null) {
                Text(
                    text = strings.alarmReminderPendingHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ClockAlarmHelper.PRESET_LEAD_MINUTES.forEach { mins ->
                        val isSelected = !useCustomLead && selectedLeadMinutes == mins
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                useCustomLead = false
                                selectedLeadMinutes = mins
                            },
                            colors = adaptiveFilterChipColors(),
                            border = adaptiveFilterChipBorder(isSelected),
                            label = { Text(strings.alarmPresetLabel(mins)) },
                            modifier = Modifier.testTag("alarm_preset_$mins")
                        )
                    }
                    FilterChip(
                        selected = useCustomLead,
                        onClick = { useCustomLead = true },
                        colors = adaptiveFilterChipColors(),
                        border = adaptiveFilterChipBorder(useCustomLead),
                        label = { Text(strings.alarmCustomChip) },
                        modifier = Modifier.testTag("alarm_preset_custom")
                    )
                }

                if (useCustomLead) {
                    OutlinedTextField(
                        value = customMinutesText,
                        onValueChange = { raw ->
                            customMinutesText = raw.filter { it.isDigit() }.take(4)
                        },
                        label = { Text(strings.alarmCustomMinutesLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = visual.cornerShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_custom_minutes_input")
                    )
                }

                if (schedule != null) {
                    val formattedAlarmTime = DateTimeFormatterUtil.formatDueDateTime(
                        epochMillis = schedule.alarmEpochMillis,
                        isDatePending = false,
                        strings = strings
                    )
                    Text(
                        text = strings.alarmScheduledPreview(formattedAlarmTime),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (schedule.isInPast) {
                            if (visual.isDark) UrgencyOverdueDark else UrgencyOverdueLight
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.testTag("alarm_scheduled_preview")
                    )
                    if (schedule.isInPast) {
                        Text(
                            text = strings.alarmPastWarning,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (visual.isDark) UrgencyOverdueDark else UrgencyOverdueLight
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val mins = effectiveLeadMinutes ?: return@OutlinedButton
                        val computed = ClockAlarmHelper.computeAlarmSchedule(task, mins) ?: return@OutlinedButton
                        val formatted = DateTimeFormatterUtil.formatDueDateTime(
                            epochMillis = computed.alarmEpochMillis,
                            isDatePending = false,
                            strings = strings
                        )
                        val launched = ClockAlarmHelper.launchClockAlarm(context, task, mins)
                        Toast.makeText(
                            context,
                            if (launched) strings.alarmSetSuccessHint(formatted) else strings.alarmClockUnavailableHint,
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    enabled = effectiveLeadMinutes != null && schedule != null,
                    shape = visual.cornerShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("set_clock_alarm_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AlarmAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.alarmSetClockBtn)
                }
            }
        }
    }
}

@Composable
private fun DetailMetaLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

fun openExternalUrl(context: Context, url: String, fallbackToast: String) {
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return
    val launched = runCatching {
        val customTabs = CustomTabsIntent.Builder().setShowTitle(true).build()
        customTabs.launchUrl(context, uri)
    }.isSuccess
    if (!launched) {
        val fallback = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        if (!fallback) {
            Toast.makeText(context, fallbackToast, Toast.LENGTH_SHORT).show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTaskDialog(
    initialTask: TodoTaskEntity? = null,
    existingCourses: List<String>,
    onDismiss: () -> Unit,
    onSave: (title: String, category: TaskCategory, course: String?, dueMillis: Long?, isDatePending: Boolean, notes: String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    var title by remember { mutableStateOf(initialTask?.title.orEmpty()) }
    var category by remember { mutableStateOf(initialTask?.category ?: TaskCategory.ASSIGNMENT) }
    var course by remember { mutableStateOf(initialTask?.courseName.orEmpty()) }
    var notes by remember { mutableStateOf(initialTask?.notes.orEmpty()) }
    var isDatePending by remember { mutableStateOf(initialTask?.isDatePending ?: false) }

    val defaultDue = remember(initialTask) {
        initialTask?.dueEpochMillis ?: (System.currentTimeMillis() + 86_400_000L)
    }
    var selectedDueMillis by remember { mutableStateOf(defaultDue) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = visual.cornerShape,
            color = adaptiveDialogContainerColor(),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initialTask == null) strings.addManualTaskTitle else strings.editManualTaskTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.taskTitleLabel) },
                    placeholder = { Text(strings.taskTitlePlaceholder) },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_task_title_input")
                )

                Text(
                    text = strings.taskCategoryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskCategory.entries.forEach { cat ->
                        val isSel = category == cat
                        FilterChip(
                            selected = isSel,
                            onClick = { category = cat },
                            colors = adaptiveFilterChipColors(),
                            border = adaptiveFilterChipBorder(isSel),
                            label = { Text(strings.categoryLabel(cat)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = course,
                    onValueChange = { course = it },
                    label = { Text(strings.taskCourseLabel) },
                    placeholder = { Text(strings.taskCoursePlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_task_course_input")
                )

                if (existingCourses.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingCourses.take(5).forEach { c ->
                            val isSel = course == c
                            FilterChip(
                                selected = isSel,
                                onClick = { course = c },
                                colors = adaptiveFilterChipColors(),
                                border = adaptiveFilterChipBorder(isSel),
                                label = { Text(c, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.taskDatePendingSwitch,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = isDatePending,
                        onCheckedChange = { isDatePending = it },
                        modifier = Modifier.testTag("manual_task_pending_switch")
                    )
                }

                if (!isDatePending) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${strings.dueLabelPrefix}${
                                DateTimeFormatterUtil.formatDueDateTime(
                                    selectedDueMillis,
                                    false,
                                    strings
                                )
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                shape = visual.cornerShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.pickDateButton)
                            }
                            OutlinedButton(
                                onClick = { showTimePicker = true },
                                shape = visual.cornerShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.pickTimeButton)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.taskNotesInputLabel) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancelButton)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(
                                title,
                                category,
                                course.takeIf { it.isNotBlank() },
                                if (isDatePending) null else selectedDueMillis,
                                isDatePending,
                                notes.takeIf { it.isNotBlank() }
                            )
                        },
                        enabled = title.isNotBlank(),
                        shape = visual.cornerShape,
                        modifier = Modifier.testTag("save_manual_task_btn")
                    ) {
                        Text(strings.saveButton)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDueMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val utcSelected = datePickerState.selectedDateMillis
                    if (utcSelected != null) {
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = utcSelected
                        }
                        val localCal = Calendar.getInstance().apply {
                            timeInMillis = selectedDueMillis
                            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                        }
                        selectedDueMillis = localCal.timeInMillis
                    }
                    showDatePicker = false
                }) { Text(strings.saveButton) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelButton) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val initCal = Calendar.getInstance().apply { timeInMillis = selectedDueMillis }
        val timeState = rememberTimePickerState(
            initialHour = initCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = initCal.get(Calendar.MINUTE),
            is24Hour = true
        )
        Dialog(onDismissRequest = { showTimePicker = false }) {
            Surface(shape = visual.cornerShape, color = MaterialTheme.colorScheme.surface) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TimePicker(state = timeState)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showTimePicker = false }) { Text(strings.cancelButton) }
                        TextButton(onClick = {
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = selectedDueMillis
                                set(Calendar.HOUR_OF_DAY, timeState.hour)
                                set(Calendar.MINUTE, timeState.minute)
                                set(Calendar.SECOND, 0)
                            }
                            selectedDueMillis = cal.timeInMillis
                            showTimePicker = false
                        }) { Text(strings.saveButton) }
                    }
                }
            }
        }
    }
}
