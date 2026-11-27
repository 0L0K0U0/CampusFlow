package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AdaptiveSurfaceCard
import com.example.ui.theme.LocalCampusVisualConfig
import com.example.ui.viewmodel.MainUiState

@Composable
fun SemesterCoursesScreen(
    uiState: MainUiState,
    onToggleSemesterCourse: (String, Boolean) -> Unit,
    onSelectAllSemesterCourses: () -> Unit,
    onOpenMoodleLogin: () -> Unit,
    onOpenCoursePortal: ((String) -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val allCourses = uiState.allCoursesForSelection
    val hidden = uiState.settings.hiddenCourses
    val selectedCount = allCourses.count { c ->
        hidden.none { it.equals(c, ignoreCase = true) }
    }

    BackHandler(onBack = onBack)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("semester_courses_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "semester_courses_top") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("semester_courses_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backLabel
                        )
                    }
                    Text(
                        text = strings.semesterCoursesTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (allCourses.isNotEmpty() && selectedCount < allCourses.size) {
                        TextButton(
                            onClick = onSelectAllSemesterCourses,
                            shape = visual.cornerShape,
                            modifier = Modifier.testTag("semester_courses_select_all_btn")
                        ) {
                            Text(strings.semesterCoursesSelectAll)
                        }
                    }
                }
            }

            item(key = "semester_courses_summary_card") {
                AdaptiveSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("semester_courses_summary_card"),
                    highlightAccent = MaterialTheme.colorScheme.primary
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = visual.cornerShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                                Text(
                                    text = if (allCourses.isNotEmpty()) {
                                        strings.semesterCoursesSelectedSummary(selectedCount, allCourses.size)
                                    } else {
                                        strings.semesterCoursesTitle
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Text(
                            text = strings.semesterCoursesDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (allCourses.isEmpty()) {
                item(key = "semester_courses_empty") {
                    AdaptiveSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("semester_courses_empty_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = strings.semesterCoursesEmpty,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!uiState.moodleConfig.isConfigured) {
                                Button(
                                    onClick = onOpenMoodleLogin,
                                    shape = visual.cornerShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("semester_courses_connect_moodle_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.School,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.configureMoodleBtn)
                                }
                            }
                        }
                    }
                }
            } else {
                items(
                    items = allCourses,
                    key = { it.lowercase() }
                ) { course ->
                    val isSelected = hidden.none { it.equals(course, ignoreCase = true) }
                    SemesterCourseRow(
                        courseLabel = course,
                        selected = isSelected,
                        onToggle = { onToggleSemesterCourse(course, !isSelected) },
                        onOpenPortal = if (isSelected && onOpenCoursePortal != null) {
                            { onOpenCoursePortal(course) }
                        } else {
                            null
                        },
                        modifier = Modifier.testTag("semester_course_$course")
                    )
                }
            }
        }
    }
}

@Composable
private fun SemesterCourseRow(
    courseLabel: String,
    selected: Boolean,
    onToggle: () -> Unit,
    onOpenPortal: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visual = LocalCampusVisualConfig.current
    Surface(
        onClick = onToggle,
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .semantics { this.selected = selected },
        shape = visual.cornerShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (visual.isDark) 0.44f else 0.56f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (visual.isDark) 0.36f else 0.42f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = null
            )
            Text(
                text = courseLabel,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (selected) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp)
            )
            if (onOpenPortal != null) {
                IconButton(
                    onClick = onOpenPortal,
                    modifier = Modifier.testTag("semester_open_portal_$courseLabel")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = courseLabel,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
