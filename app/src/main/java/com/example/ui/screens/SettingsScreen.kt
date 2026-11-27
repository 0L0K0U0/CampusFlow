package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundPreset
import com.example.data.model.ColorMode
import com.example.data.model.SyncState
import com.example.data.model.UiStyle
import com.example.ui.i18n.DateTimeFormatterUtil
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AdaptiveSurfaceCard
import com.example.ui.theme.LocalCampusVisualConfig
import com.example.ui.theme.MoodleOrange
import com.example.ui.theme.ObserveLazyListScrollCollapse
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.UrgencyOverdueDark
import com.example.ui.theme.UrgencyOverdueLight
import com.example.ui.theme.adaptiveDialogContainerColor
import com.example.ui.theme.adaptiveFilterChipBorder
import com.example.ui.theme.adaptiveFilterChipColors
import com.example.ui.theme.presetPaletteFor
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectUiStyle: (UiStyle) -> Unit,
    onToggleGlassAutoAdjust: (Boolean) -> Unit,
    onChangeGlassIntensity: (Float) -> Unit,
    onChangeCornerRadius: (Float) -> Unit,
    onToggleCollapseNavOnScroll: (Boolean) -> Unit,
    onSelectBackgroundPreset: (BackgroundPreset) -> Unit,
    onPickCustomBackgroundUri: (Uri) -> Unit,
    onClearCustomBackground: () -> Unit,
    onChangeBackgroundDim: (Float) -> Unit,
    onSelectColorMode: (ColorMode) -> Unit,
    onSelectDueSoonHours: (Int) -> Unit,
    onToggleHideCompleted: (Boolean) -> Unit,
    onToggleCompactMode: (Boolean) -> Unit,
    onToggleShowNotesPreview: (Boolean) -> Unit,
    onToggleWifiOnlySync: (Boolean) -> Unit,
    onToggleAutoSync: (Boolean, Int) -> Unit,
    onOpenMoodleLogin: () -> Unit,
    onSyncMoodle: () -> Unit,
    onDisconnectMoodle: () -> Unit,
    onResetDemoData: () -> Unit,
    onSimulateMoodleError: () -> Unit,
    onClearCompletedTasks: () -> Unit,
    onOpenGuide: () -> Unit,
    scrollToSyncSignal: Boolean = false,
    onConsumeScrollToSyncSignal: () -> Unit = {},
    extraBottomPadding: Dp = 0.dp,
    onScrollCollapseChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val visual = LocalCampusVisualConfig.current
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(scrollToSyncSignal) {
        if (scrollToSyncSignal) {
            listState.animateScrollToItem(1)
            onConsumeScrollToSyncSignal()
        }
    }

    ObserveLazyListScrollCollapse(
        listState = listState,
        enabled = uiState.settings.collapseNavOnScroll,
        onCollapseChange = onScrollCollapseChange
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickCustomBackgroundUri(uri)
        }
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
                .testTag("settings_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp + extraBottomPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "settings_title") {
                SettingsEntranceItem(index = 0) {
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // 1. Integrated Moodle Account & Sync Center
            item(key = "moodle_sync_section") {
                SettingsEntranceItem(index = 1) {
                    val moodleCfg = uiState.moodleConfig
                    val moodleStatus = uiState.moodleSyncStatus
                    val statusTint = when (moodleStatus.state) {
                        SyncState.SUCCESS -> if (visual.isDark) SuccessGreenDark else SuccessGreenLight
                        SyncState.ERROR -> if (visual.isDark) UrgencyOverdueDark else UrgencyOverdueLight
                        SyncState.SYNCING -> MoodleOrange
                        SyncState.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    AdaptiveSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_moodle_card"),
                        highlightAccent = MoodleOrange
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                        color = MoodleOrange.copy(alpha = 0.14f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = null,
                                            tint = MoodleOrange,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = strings.syncCenterTitle,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            text = if (moodleCfg.isConfigured) {
                                                moodleCfg.accountLabel.ifBlank { moodleCfg.baseUrl }
                                            } else {
                                                strings.notConnectedStatus
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    shape = visual.cornerShape,
                                    color = statusTint.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = when (moodleStatus.state) {
                                                SyncState.SUCCESS -> Icons.Default.CheckCircle
                                                SyncState.ERROR -> Icons.Default.ErrorOutline
                                                else -> Icons.Default.Sync
                                            },
                                            contentDescription = null,
                                            tint = statusTint,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = strings.syncStateLabel(moodleStatus.state),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = statusTint
                                        )
                                    }
                                }
                            }

                            Text(
                                text = strings.moodleCardDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val lastSyncText = moodleStatus.lastSyncEpochMillis?.let {
                                strings.lastSyncPrefix + DateTimeFormatterUtil.formatSyncTimestamp(it, strings)
                            } ?: (strings.lastSyncPrefix + strings.neverSynced)
                            Text(
                                text = lastSyncText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (moodleStatus.state == SyncState.SUCCESS) {
                                Text(
                                    text = strings.syncedItemsSummary(moodleStatus.syncedCount, moodleStatus.mergedCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (visual.isDark) SuccessGreenDark else SuccessGreenLight
                                )
                            }

                            if (moodleStatus.state == SyncState.ERROR && !moodleStatus.errorMessage.isNullOrBlank()) {
                                val errColor = if (visual.isDark) UrgencyOverdueDark else UrgencyOverdueLight
                                Surface(
                                    shape = visual.cornerShape,
                                    color = errColor.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, errColor.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = moodleStatus.errorMessage,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = errColor
                                        )
                                        Text(
                                            text = strings.errorPreservedHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onOpenMoodleLogin,
                                    shape = visual.cornerShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = MoodleOrange),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sync_moodle_card_primary_btn")
                                ) {
                                    Text(
                                        text = strings.configureMoodleBtn,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (moodleCfg.isConfigured) {
                                    OutlinedButton(
                                        onClick = onSyncMoodle,
                                        enabled = !uiState.isRefreshing,
                                        shape = visual.cornerShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("sync_moodle_now_btn")
                                    ) {
                                        if (uiState.isRefreshing) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Text(
                                                text = strings.syncMoodleBtn,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            if (moodleCfg.isConfigured) {
                                OutlinedButton(
                                    onClick = onDisconnectMoodle,
                                    shape = visual.cornerShape,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.disconnectBtn)
                                }
                            }

                            HorizontalDivider()

                            // Background Auto-Sync Interval + Wi-Fi-Only Toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = strings.autoSyncTitle,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = strings.autoSyncSubtitle(uiState.settings.syncIntervalHours),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = uiState.settings.autoSyncEnabled,
                                    onCheckedChange = { enabled ->
                                        onToggleAutoSync(enabled, uiState.settings.syncIntervalHours)
                                    },
                                    modifier = Modifier.testTag("auto_sync_switch")
                                )
                            }

                            AnimatedVisibility(visible = uiState.settings.autoSyncEnabled) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    listOf(1, 3, 6).forEach { hrs ->
                                        val selected = uiState.settings.syncIntervalHours == hrs
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onToggleAutoSync(true, hrs) },
                                            colors = adaptiveFilterChipColors(),
                                            border = adaptiveFilterChipBorder(selected),
                                            label = { Text(strings.intervalHoursLabel(hrs)) },
                                            modifier = Modifier.testTag("auto_sync_interval_$hrs")
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Wifi,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = strings.wifiOnlySyncTitle,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = strings.wifiOnlySyncDesc,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = uiState.settings.syncOnWifiOnly,
                                    onCheckedChange = onToggleWifiOnlySync,
                                    modifier = Modifier.testTag("wifi_only_sync_switch")
                                )
                            }
                        }
                    }
                }
            }

            // 1. Language Selection (Follow System + 8 Common Languages)
            item(key = "language_section") {
                SettingsEntranceItem(index = 1) {
                    AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionHeader(icon = Icons.Default.Language, title = strings.languageSectionTitle)
                            RadioOptionRow(
                                label = strings.languageOptionLabel(AppLanguage.FOLLOW_SYSTEM),
                                selected = uiState.settings.language == AppLanguage.FOLLOW_SYSTEM,
                                onClick = { onSelectLanguage(AppLanguage.FOLLOW_SYSTEM) },
                                tag = "lang_option_follow_system"
                            )
                            val otherLangs = AppLanguage.entries.filter { it != AppLanguage.FOLLOW_SYSTEM }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                otherLangs.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { lang ->
                                            val isSelected = uiState.settings.language == lang
                                            LanguageGridPill(
                                                label = strings.languageOptionLabel(lang),
                                                selected = isSelected,
                                                onClick = { onSelectLanguage(lang) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("lang_option_${lang.name.lowercase()}")
                                            )
                                        }
                                        if (pair.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                            Text(
                                text = strings.languageHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }

            // 2. UI Style (Material Design vs Balanced Frosted Glass + Auto-adjust)
            item(key = "style_section") {
                SettingsEntranceItem(index = 2) {
                    AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionHeader(icon = Icons.Default.Layers, title = strings.styleSectionTitle)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StylePreviewOptionCard(
                                    title = strings.styleMaterialTitle,
                                    description = strings.styleMaterialDesc,
                                    icon = Icons.Default.Palette,
                                    isGlassPreview = false,
                                    selected = uiState.settings.uiStyle == UiStyle.MATERIAL,
                                    onClick = { onSelectUiStyle(UiStyle.MATERIAL) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("style_option_material")
                                )
                                StylePreviewOptionCard(
                                    title = strings.styleGlassTitle,
                                    description = strings.styleGlassDesc,
                                    icon = Icons.Default.AutoAwesome,
                                    isGlassPreview = true,
                                    selected = uiState.settings.uiStyle == UiStyle.GLASS,
                                    onClick = { onSelectUiStyle(UiStyle.GLASS) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("style_option_glass")
                                )
                            }

                            AnimatedVisibility(visible = uiState.settings.uiStyle == UiStyle.GLASS) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp)
                                        ) {
                                            Text(
                                                text = strings.glassAutoAdjustTitle,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = strings.glassAutoAdjustDesc,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = uiState.settings.glassAutoAdjust,
                                            onCheckedChange = onToggleGlassAutoAdjust,
                                            modifier = Modifier.testTag("glass_auto_switch")
                                        )
                                    }

                                    val shownIntensity = if (uiState.settings.glassAutoAdjust) {
                                        visual.effectiveGlassIntensity
                                    } else {
                                        uiState.settings.glassIntensity
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = strings.glassIntensityTitle,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "${(shownIntensity * 100).roundToInt()}%",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Slider(
                                            value = shownIntensity,
                                            onValueChange = { value ->
                                                if (uiState.settings.glassAutoAdjust) {
                                                    onToggleGlassAutoAdjust(false)
                                                }
                                                onChangeGlassIntensity(value)
                                            },
                                            valueRange = 0f..1f,
                                            modifier = Modifier.testTag("glass_intensity_slider")
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = strings.glassIntensitySubtle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = strings.glassIntensityBalanced,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = strings.glassIntensityFrosted,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider()

                            // Uniform Corner Curvature Control + Live Shape Preview
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RoundedCorner,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = strings.cornerRadiusTitle,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Surface(
                                        shape = visual.cornerShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                    ) {
                                        Text(
                                            text = "${uiState.settings.cornerRadiusDp.roundToInt()} dp",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = strings.cornerRadiusDesc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                // Live curvature preview strip
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = visual.cornerShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                    ) {}
                                    Surface(
                                        shape = visual.cornerShape,
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .width(68.dp)
                                            .height(34.dp)
                                    ) {}
                                    Surface(
                                        shape = visual.cornerShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .width(46.dp)
                                            .height(34.dp)
                                    ) {}
                                }
                                Slider(
                                    value = uiState.settings.cornerRadiusDp,
                                    onValueChange = onChangeCornerRadius,
                                    valueRange = 4f..28f,
                                    steps = 11,
                                    modifier = Modifier.testTag("corner_radius_slider")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.cornerSharp} (4dp)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${strings.cornerBalanced} (16dp)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${strings.cornerPill} (28dp)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Text(
                                        text = strings.collapseNavTitle,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = strings.collapseNavDesc,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.settings.collapseNavOnScroll,
                                    onCheckedChange = onToggleCollapseNavOnScroll,
                                    modifier = Modifier.testTag("collapse_nav_switch")
                                )
                            }
                        }
                    }
                }
            }

            // 3. Background Theme & Custom Wallpaper
            item(key = "background_section") {
                SettingsEntranceItem(index = 3) {
                    AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionHeader(icon = Icons.Default.Image, title = strings.backgroundSectionTitle)

                            val presets = listOf(
                                BackgroundPreset.AURORA,
                                BackgroundPreset.SUNSET,
                                BackgroundPreset.FOREST,
                                BackgroundPreset.MIDNIGHT,
                                BackgroundPreset.MINIMAL
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presets.forEach { preset ->
                                    val isSelected = uiState.settings.backgroundPreset == preset
                                    val palette = presetPaletteFor(
                                        preset = preset,
                                        isDark = visual.isDark,
                                        isGlass = true,
                                        fallbackBg = MaterialTheme.colorScheme.background
                                    )
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onSelectBackgroundPreset(preset) },
                                        colors = adaptiveFilterChipColors(),
                                        border = adaptiveFilterChipBorder(isSelected),
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (preset == BackgroundPreset.MINIMAL) {
                                                            Brush.linearGradient(listOf(palette.base, MaterialTheme.colorScheme.surfaceVariant))
                                                        } else {
                                                            Brush.linearGradient(
                                                                listOf(
                                                                    palette.orb1.copy(alpha = 0.95f),
                                                                    palette.orb2.copy(alpha = 0.95f)
                                                                )
                                                            )
                                                        }
                                                    )
                                            )
                                        },
                                        label = { Text(strings.backgroundPresetLabel(preset)) },
                                        modifier = Modifier.testTag("bg_preset_${preset.name.lowercase()}")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = visual.cornerShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pick_bg_photo_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.pickBackgroundPhotoBtn,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (uiState.settings.backgroundPreset == BackgroundPreset.CUSTOM_PHOTO ||
                                    !uiState.settings.customBackgroundPath.isNullOrBlank()
                                ) {
                                    OutlinedButton(
                                        onClick = onClearCustomBackground,
                                        shape = visual.cornerShape,
                                        modifier = Modifier.testTag("reset_bg_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RestartAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.resetBackgroundBtn, maxLines = 1)
                                    }
                                }
                            }

                            AnimatedVisibility(visible = uiState.settings.backgroundPreset == BackgroundPreset.CUSTOM_PHOTO) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.backgroundDimTitle,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "${(uiState.settings.customBackgroundDim * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = uiState.settings.customBackgroundDim,
                                        onValueChange = onChangeBackgroundDim,
                                        valueRange = 0f..1f,
                                        modifier = Modifier.testTag("bg_dim_slider")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Color Mode (Light / Dark / Follow System)
            item(key = "color_mode_section") {
                SettingsEntranceItem(index = 4) {
                    AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionHeader(icon = Icons.Default.DarkMode, title = strings.colorModeSectionTitle)
                            ColorMode.entries.forEach { mode ->
                                val icon = when (mode) {
                                    ColorMode.LIGHT -> Icons.Default.LightMode
                                    ColorMode.DARK -> Icons.Default.DarkMode
                                    ColorMode.FOLLOW_SYSTEM -> Icons.Default.BrightnessAuto
                                }
                                RadioOptionRow(
                                    label = strings.colorModeLabel(mode),
                                    icon = icon,
                                    selected = uiState.settings.colorMode == mode,
                                    onClick = { onSelectColorMode(mode) },
                                    tag = "color_option_${mode.name.lowercase()}"
                                )
                            }
                        }
                    }
                }
            }

            // 4. Checklist & Urgency Rules
            item(key = "checklist_section") {
                SettingsEntranceItem(index = 4) {
                    AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionHeader(
                                icon = Icons.Default.NotificationsActive,
                                title = strings.checklistSectionTitle
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = strings.dueSoonWindowTitle,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = strings.dueSoonWindowDesc(uiState.settings.dueSoonHours),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    listOf(24, 48, 72).forEach { hrs ->
                                        val isSel = uiState.settings.dueSoonHours == hrs
                                        FilterChip(
                                            selected = isSel,
                                            onClick = { onSelectDueSoonHours(hrs) },
                                            colors = adaptiveFilterChipColors(),
                                            border = adaptiveFilterChipBorder(isSel),
                                            label = { Text(strings.intervalHoursLabel(hrs)) },
                                            modifier = Modifier.testTag("due_soon_chip_$hrs")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Text(
                                        text = strings.hideCompletedTitle,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = strings.hideCompletedDesc,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.settings.hideCompletedTasks,
                                    onCheckedChange = onToggleHideCompleted,
                                    modifier = Modifier.testTag("hide_completed_switch")
                                )
                            }

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Text(
                                        text = strings.compactModeTitle,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = strings.compactModeDesc,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.settings.compactMode,
                                    onCheckedChange = onToggleCompactMode,
                                    modifier = Modifier.testTag("compact_mode_switch")
                                )
                            }

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Text(
                                        text = strings.notesPreviewTitle,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = strings.notesPreviewDesc,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.settings.showTaskNotesPreview,
                                    onCheckedChange = onToggleShowNotesPreview,
                                    modifier = Modifier.testTag("notes_preview_switch")
                                )
                            }
                        }
                    }
                }
            }

            // 5. Demo Data & Resilience Test Lab
            item(key = "demo_lab_section") {
                SettingsEntranceItem(index = 5) {
                    AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeader(icon = Icons.Default.Science, title = strings.demoLabTitle)
                            Text(
                                text = strings.demoLabSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onResetDemoData,
                                    shape = visual.cornerShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("demo_reset_btn")
                                ) {
                                    Text(
                                        text = strings.demoResetBtn,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = onSimulateMoodleError,
                                    shape = visual.cornerShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("demo_error_btn")
                                ) {
                                    Text(
                                        text = strings.demoErrorTestBtn,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Data Management & About
            item(key = "data_section") {
                SettingsEntranceItem(index = 6) {
                    AdaptiveSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeader(icon = Icons.Default.Info, title = strings.dataSectionTitle)
                            Text(
                                text = strings.storageStatsSummary(uiState.pendingCount, uiState.completedCount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { showClearConfirmDialog = true },
                                enabled = uiState.completedCount > 0,
                                shape = visual.cornerShape,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clear_completed_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(strings.clearCompletedBtn)
                            }
                            Text(
                                text = strings.appVersionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 7. School Account Setup Guide
            item(key = "guide_section") {
                AdaptiveSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_guide_card"),
                    onClick = onOpenGuide
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.guideSectionTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = strings.guideSectionDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = adaptiveDialogContainerColor(),
            title = { Text(strings.clearCompletedConfirmTitle) },
            text = { Text(strings.clearCompletedConfirmBody(uiState.completedCount)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearCompletedTasks()
                        showClearConfirmDialog = false
                    }
                ) {
                    Text(strings.clearCompletedBtn, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }
}

@Composable
private fun SettingsEntranceItem(
    index: Int,
    content: @Composable () -> Unit
) {
    var hasAnimated by rememberSaveable(index) { mutableStateOf(false) }
    val progress = remember { Animatable(if (hasAnimated) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!hasAnimated) {
            val delayMs = (index.coerceAtMost(6) * 35L)
            if (delayMs > 0L) delay(delayMs)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            hasAnimated = true
        }
    }
    Box(
        modifier = Modifier.graphicsLayer {
            val v = progress.value
            alpha = v.coerceIn(0f, 1f)
            translationY = (1f - v) * 20.dp.toPx()
        }
    ) {
        content()
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun RadioOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    icon: ImageVector? = null
) {
    val visual = LocalCampusVisualConfig.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(visual.cornerShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        RadioButton(
            selected = selected,
            onClick = onClick
        )
    }
}

@Composable
private fun StylePreviewOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    isGlassPreview: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual = LocalCampusVisualConfig.current
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = visual.cornerShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(visual.cornerShape)
                    .background(
                        if (isGlassPreview) {
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF436BFF), Color(0xFF10CFC3), Color(0xFF9E6BFF))
                            )
                        } else {
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                    )
                    .padding(8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Surface(
                    shape = visual.cornerShape,
                    color = if (isGlassPreview) Color.White.copy(alpha = 0.42f) else MaterialTheme.colorScheme.surface,
                    border = if (isGlassPreview) {
                        BorderStroke(
                            1.2.dp,
                            Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.96f), Color.White.copy(alpha = 0.35f))
                            )
                        )
                    } else {
                        null
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isGlassPreview) Color.White else MaterialTheme.colorScheme.primary)
                        )
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isGlassPreview) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LanguageGridPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual = LocalCampusVisualConfig.current
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = visual.cornerShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
