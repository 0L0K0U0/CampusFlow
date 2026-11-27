package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.UiStyle
import com.example.ui.components.openExternalUrl
import com.example.ui.i18n.DateTimeFormatterUtil
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AdaptiveSurfaceCard
import com.example.ui.theme.LocalCampusVisualConfig
import com.example.ui.theme.MoodleOrange
import com.example.ui.theme.ObserveLazyListScrollCollapse
import com.example.ui.theme.UrgencyDueSoonDark
import com.example.ui.theme.UrgencyDueSoonLight
import com.example.ui.viewmodel.CoursePortalSummary
import com.example.ui.viewmodel.MainUiState

@Composable
fun CoursesScreen(
    uiState: MainUiState,
    onOpenCourseDetail: (String) -> Unit,
    onOpenManageSemesterCourses: () -> Unit,
    onOpenMoodleSyncSettings: () -> Unit,
    onSyncNow: () -> Unit,
    extraBottomPadding: Dp = 0.dp,
    onScrollCollapseChange: (Boolean) -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val listState = rememberLazyListState()

    if (onBack != null) {
        BackHandler(onBack = onBack)
    } else {
        ObserveLazyListScrollCollapse(
            listState = listState,
            enabled = uiState.settings.collapseNavOnScroll,
            onCollapseChange = onScrollCollapseChange
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("courses_portal_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 24.dp + extraBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "courses_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onBack != null) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("courses_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.backLabel
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.coursesPortalTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = strings.coursesPortalSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onSyncNow,
                            enabled = !uiState.isRefreshing,
                            modifier = Modifier.testTag("courses_sync_btn")
                        ) {
                            if (uiState.isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = strings.syncNowAction
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val totalCount = uiState.allCoursesForSelection.size
                        val selectedCount = uiState.semesterCoursePortals.size
                        Surface(
                            shape = visual.cornerShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(
                                alpha = if (visual.isDark) 0.36f else 0.52f
                            )
                        ) {
                            Text(
                                text = if (totalCount > 0) {
                                    strings.semesterCoursesSelectedSummary(selectedCount, totalCount)
                                } else {
                                    strings.semesterCoursesShortLabel
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenManageSemesterCourses,
                            shape = visual.cornerShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("courses_manage_semester_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.coursesManageSemesterBtn)
                        }
                    }
                }
            }

            if (uiState.allCoursesForSelection.isEmpty()) {
                item(key = "courses_empty_state") {
                    AdaptiveSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("courses_empty_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = visual.cornerShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(14.dp).size(32.dp)
                                )
                            }
                            Text(
                                text = strings.coursesEmptyTitle,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = strings.coursesEmptyBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onOpenMoodleSyncSettings,
                                shape = visual.cornerShape,
                                modifier = Modifier.testTag("courses_empty_connect_btn")
                            ) {
                                Text(strings.configureMoodleBtn)
                            }
                        }
                    }
                }
            } else if (uiState.semesterCoursePortals.isEmpty()) {
                item(key = "courses_hidden_empty_state") {
                    AdaptiveSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("courses_hidden_empty_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = visual.cornerShape,
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(14.dp).size(32.dp)
                                )
                            }
                            Text(
                                text = strings.coursesHiddenEmptyTitle,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = strings.coursesHiddenEmptyBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onOpenManageSemesterCourses,
                                shape = visual.cornerShape,
                                modifier = Modifier.testTag("courses_empty_manage_btn")
                            ) {
                                Text(strings.coursesManageSemesterBtn)
                            }
                        }
                    }
                }
            } else {
                items(
                    items = uiState.semesterCoursePortals,
                    key = { it.courseKey.lowercase() }
                ) { portal ->
                    CoursePortalCard(
                        portal = portal,
                        onClick = { onOpenCourseDetail(portal.courseKey) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoursePortalCard(
    portal: CoursePortalSummary,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    val isGlass = visual.uiStyle == UiStyle.GLASS
    val context = LocalContext.current
    val urgentAccent = if (visual.isDark) UrgencyDueSoonDark else UrgencyDueSoonLight

    AdaptiveSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("course_portal_card_${portal.courseKey}"),
        highlightAccent = MaterialTheme.colorScheme.primary,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val badgeLabel = portal.shortName?.takeIf { it.isNotBlank() }
                    ?: portal.courseKey.substringBefore(" ·").take(18)
                Surface(
                    shape = visual.cornerShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isGlass) 0.20f else 0.14f),
                    border = if (isGlass) {
                        BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f))
                    } else {
                        null
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val webUrl = portal.courseUrl
                    if (!webUrl.isNullOrBlank()) {
                        IconButton(
                            onClick = { openExternalUrl(context, webUrl, strings.linkOpenHint) },
                            modifier = Modifier.testTag("course_portal_web_${portal.courseKey}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = strings.courseOpenOriginalWebBtn,
                                tint = MoodleOrange,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = portal.fullName,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = portal.fullName,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            val latestNotice = portal.latestAnnouncement
            if (latestNotice != null) {
                Surface(
                    shape = visual.cornerShape,
                    color = MoodleOrange.copy(alpha = if (visual.isDark) 0.16f else 0.10f),
                    border = BorderStroke(0.8.dp, MoodleOrange.copy(alpha = 0.34f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = MoodleOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.coursesLatestNoticePrefix}${latestNotice.subject}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (latestNotice.createdAtMillis > 0L) {
                                Text(
                                    text = DateTimeFormatterUtil.formatShortDate(latestNotice.createdAtMillis, strings),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else if (!portal.summaryText.isNullOrBlank()) {
                Text(
                    text = portal.summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CourseStatPill(
                    text = strings.coursesStatsAnnouncements(portal.announcementCount),
                    accent = MoodleOrange
                )
                CourseStatPill(
                    text = strings.coursesStatsSections(portal.sectionCount),
                    accent = MaterialTheme.colorScheme.primary
                )
                CourseStatPill(
                    text = strings.coursesStatsMaterials(portal.materialCount),
                    accent = MaterialTheme.colorScheme.secondary
                )
                CourseStatPill(
                    text = strings.coursesStatsPendingTasks(portal.pendingTaskCount),
                    accent = if (portal.pendingTaskCount > 0) urgentAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CourseStatPill(
    text: String,
    accent: Color
) {
    val visual = LocalCampusVisualConfig.current
    Surface(
        shape = visual.cornerShape,
        color = accent.copy(alpha = if (visual.isDark) 0.18f else 0.12f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
