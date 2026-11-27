package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.UiStyle
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.AccountGuideScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CourseMoodleDetailScreen
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoodleLoginScreen
import com.example.ui.screens.SemesterCoursesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CampusBackgroundCanvas
import com.example.ui.theme.CampusFlowTheme
import com.example.ui.theme.GlassChromeDockSurface
import com.example.ui.theme.LocalCampusVisualConfig
import com.example.ui.theme.adaptiveChromeBarColor
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiToastEvent
import com.example.widget.WidgetIntents
import kotlinx.coroutines.launch

data class WidgetLaunchRequest(
    val id: Long = System.nanoTime(),
    val destination: String,
    val taskId: String? = null
)

object AppRoutes {
    const val MAIN = "main"
    const val TASKS = "tasks"
    const val CALENDAR = "calendar"
    const val COURSES = "courses"
    const val SETTINGS = "settings"
    const val GUIDE = "guide"
    const val MOODLE_LOGIN = "moodle_login"
    const val SEMESTER_COURSES = "semester_courses"
    const val COURSE_DETAIL = "course_detail?courseKey={courseKey}"

    fun courseDetailRoute(courseKey: String): String =
        "course_detail?courseKey=${Uri.encode(courseKey)}"
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(application) as T
            }
        }
    }

    private var widgetLaunchRequestState by mutableStateOf<WidgetLaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            CampusFlowTheme(
                uiStyle = uiState.settings.uiStyle,
                colorMode = uiState.settings.colorMode,
                colorPalette = uiState.settings.colorPalette,
                customButtonColorArgb = uiState.settings.customButtonColorArgb,
                appLanguage = uiState.settings.language,
                glassAutoAdjust = uiState.settings.glassAutoAdjust,
                glassIntensity = uiState.settings.glassIntensity,
                cornerRadiusDp = uiState.settings.cornerRadiusDp,
                backgroundPreset = uiState.settings.backgroundPreset,
                customBackgroundPath = uiState.settings.customBackgroundPath,
                customBackgroundDim = uiState.settings.customBackgroundDim
            ) {
                CampusFlowRoot(
                    uiState = uiState,
                    viewModel = viewModel,
                    widgetLaunchRequest = widgetLaunchRequestState,
                    onConsumeWidgetLaunchRequest = { widgetLaunchRequestState = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(incoming: Intent?) {
        incoming?.data?.let { viewModel.handleOAuthRedirectUri(it) }
        val dest = incoming?.getStringExtra(WidgetIntents.EXTRA_WIDGET_DESTINATION)
        if (!dest.isNullOrBlank()) {
            widgetLaunchRequestState = WidgetLaunchRequest(
                destination = dest,
                taskId = incoming.getStringExtra(WidgetIntents.EXTRA_TASK_ID)
            )
            incoming.removeExtra(WidgetIntents.EXTRA_WIDGET_DESTINATION)
            incoming.removeExtra(WidgetIntents.EXTRA_TASK_ID)
        }
    }
}

private data class MainTabSpec(
    val routeKey: String,
    val pageIndex: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun CampusFlowRoot(
    uiState: MainUiState,
    viewModel: MainViewModel,
    widgetLaunchRequest: WidgetLaunchRequest? = null,
    onConsumeWidgetLaunchRequest: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.MAIN

    val showCoursesTab = uiState.settings.showCoursesTabInBottomNav
    val settingsPageIndex = if (showCoursesTab) 3 else 2
    val tabCount = if (showCoursesTab) 4 else 3
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabCount })
    val coroutineScope = rememberCoroutineScope()

    var previousShowCoursesTab by remember { mutableStateOf(showCoursesTab) }
    LaunchedEffect(showCoursesTab) {
        if (previousShowCoursesTab != showCoursesTab) {
            val prevSettingsIndex = if (previousShowCoursesTab) 3 else 2
            val current = pagerState.currentPage
            val target = when {
                current == prevSettingsIndex -> settingsPageIndex
                !showCoursesTab && current >= 2 -> settingsPageIndex
                else -> current.coerceAtMost(tabCount - 1)
            }
            previousShowCoursesTab = showCoursesTab
            if (target != pagerState.currentPage) {
                pagerState.scrollToPage(target)
            }
        }
    }

    var isNavCollapsed by remember { mutableStateOf(false) }
    var scrollToSyncSignal by remember { mutableStateOf(false) }
    var homeQuickAddSignal by remember { mutableStateOf(false) }
    var homeOpenTaskIdSignal by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(widgetLaunchRequest?.id) {
        val req = widgetLaunchRequest ?: return@LaunchedEffect
        isNavCollapsed = false
        if (currentRoute != AppRoutes.MAIN) {
            navController.popBackStack(AppRoutes.MAIN, inclusive = false)
        }
        when (req.destination) {
            WidgetIntents.DEST_CALENDAR -> pagerState.animateScrollToPage(1)
            WidgetIntents.DEST_SETTINGS_SYNC -> {
                scrollToSyncSignal = true
                pagerState.animateScrollToPage(settingsPageIndex)
            }
            WidgetIntents.DEST_QUICK_ADD -> {
                pagerState.animateScrollToPage(0)
                homeQuickAddSignal = true
            }
            WidgetIntents.DEST_TASK_DETAIL -> {
                pagerState.animateScrollToPage(0)
                homeOpenTaskIdSignal = req.taskId
            }
            else -> pagerState.animateScrollToPage(0)
        }
        onConsumeWidgetLaunchRequest()
    }

    LaunchedEffect(currentRoute, pagerState.currentPage) {
        isNavCollapsed = false
    }
    LaunchedEffect(uiState.settings.collapseNavOnScroll) {
        if (!uiState.settings.collapseNavOnScroll) {
            isNavCollapsed = false
        }
    }

    LaunchedEffect(viewModel, strings) {
        viewModel.toastEvents.collect { event ->
            val msg = when (event) {
                is UiToastEvent.SyncSuccess ->
                    strings.syncSuccessToast(event.sourceName, event.fetched, event.merged)
                is UiToastEvent.SyncError ->
                    strings.syncFailedToast(event.sourceName, event.reason)
                UiToastEvent.MoodleNotConfigured ->
                    strings.moodleNotConfiguredToast
                is UiToastEvent.ClearedCompleted -> strings.clearCompletedToast(event.count)
                is UiToastEvent.Message -> event.text
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navItems = remember(showCoursesTab, strings) {
        buildList {
            add(MainTabSpec(AppRoutes.TASKS, 0, strings.navTasks, Icons.Filled.Checklist, Icons.Outlined.Checklist))
            add(MainTabSpec(AppRoutes.CALENDAR, 1, strings.navCalendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth))
            if (showCoursesTab) {
                add(MainTabSpec(AppRoutes.COURSES, 2, strings.navCourses, Icons.Filled.School, Icons.Outlined.School))
                add(MainTabSpec(AppRoutes.SETTINGS, 3, strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings))
            } else {
                add(MainTabSpec(AppRoutes.SETTINGS, 2, strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings))
            }
        }
    }

    val navigateToPage: (Int) -> Unit = { targetPage ->
        isNavCollapsed = false
        if (currentRoute != AppRoutes.MAIN) {
            navController.popBackStack(AppRoutes.MAIN, inclusive = false)
        }
        coroutineScope.launch {
            pagerState.animateScrollToPage(targetPage.coerceIn(0, tabCount - 1))
        }
    }

    val visual = LocalCampusVisualConfig.current
    val isGlass = visual.uiStyle == UiStyle.GLASS

    CampusBackgroundCanvas {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val isSubScreen = currentRoute == AppRoutes.GUIDE ||
                currentRoute == AppRoutes.MOODLE_LOGIN ||
                currentRoute == AppRoutes.SEMESTER_COURSES ||
                currentRoute == AppRoutes.COURSES ||
                currentRoute.startsWith("course_detail")
            val showBottomBar = !useRail && !isSubScreen
            val effectiveCollapsed = showBottomBar && isNavCollapsed && uiState.settings.collapseNavOnScroll
            val dockOverlapPadding = if (showBottomBar) 92.dp else 0.dp
            val fabBottomOffset by animateDpAsState(
                targetValue = when {
                    !showBottomBar -> 20.dp
                    effectiveCollapsed -> 82.dp
                    else -> 100.dp
                },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                label = "fabBottomOffset"
            )

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = if (showBottomBar) Modifier.padding(bottom = 84.dp) else Modifier
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail && !isSubScreen) {
                            val railContent: @Composable () -> Unit = {
                                NavigationRail(containerColor = Color.Transparent) {
                                    navItems.forEach { tab ->
                                        val isTabSelected = pagerState.currentPage == tab.pageIndex
                                        NavigationRailItem(
                                            selected = isTabSelected,
                                            onClick = { navigateToPage(tab.pageIndex) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (isTabSelected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            colors = if (isGlass) {
                                                NavigationRailItemDefaults.colors(
                                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                                                )
                                            } else {
                                                NavigationRailItemDefaults.colors()
                                            },
                                            modifier = Modifier.testTag("rail_${tab.routeKey}")
                                        )
                                    }
                                }
                            }
                            if (isGlass) {
                                GlassChromeDockSurface(shape = visual.cornerShape) {
                                    railContent()
                                }
                            } else {
                                NavigationRail(containerColor = adaptiveChromeBarColor()) {
                                    navItems.forEach { tab ->
                                        val isTabSelected = pagerState.currentPage == tab.pageIndex
                                        NavigationRailItem(
                                            selected = isTabSelected,
                                            onClick = { navigateToPage(tab.pageIndex) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (isTabSelected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag("rail_${tab.routeKey}")
                                        )
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = AppRoutes.MAIN,
                                enterTransition = {
                                    fadeIn(animationSpec = tween(220)) +
                                        scaleIn(initialScale = 0.98f, animationSpec = tween(220))
                                },
                                exitTransition = {
                                    fadeOut(animationSpec = tween(160))
                                },
                                popEnterTransition = {
                                    fadeIn(animationSpec = tween(220)) +
                                        scaleIn(initialScale = 0.98f, animationSpec = tween(220))
                                },
                                popExitTransition = {
                                    fadeOut(animationSpec = tween(160))
                                }
                            ) {
                                composable(AppRoutes.MAIN) {
                                    HorizontalPager(
                                        state = pagerState,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("main_horizontal_pager")
                                    ) { page ->
                                        when {
                                            page == 0 -> HomeScreen(
                                                uiState = uiState,
                                                onToggleComplete = viewModel::toggleTaskCompletion,
                                                onAddManualTask = viewModel::addManualTask,
                                                onUpdateManualTask = viewModel::updateManualTask,
                                                onDeleteTask = viewModel::deleteTask,
                                                onCourseFilterChange = viewModel::setCourseFilter,
                                                onCategoryFilterChange = viewModel::setCategoryFilter,
                                                onSourceFilterChange = viewModel::setSourceFilter,
                                                onCompletionFilterChange = viewModel::setCompletionFilter,
                                                onSearchQueryChange = viewModel::setSearchQuery,
                                                onClearFilters = viewModel::clearFilters,
                                                onSyncNow = viewModel::syncNow,
                                                onOpenMoodleSyncSettings = {
                                                    scrollToSyncSignal = true
                                                    navigateToPage(settingsPageIndex)
                                                },
                                                onOpenSemesterCourses = {
                                                    navController.navigate(AppRoutes.SEMESTER_COURSES)
                                                },
                                                onOpenCoursesPortal = {
                                                    navController.navigate(AppRoutes.COURSES)
                                                },
                                                onToggleLightDark = viewModel::toggleLightDarkMode,
                                                extraBottomPadding = dockOverlapPadding,
                                                fabBottomOffset = fabBottomOffset,
                                                onScrollCollapseChange = { collapsed ->
                                                    if (pagerState.currentPage == 0 && uiState.settings.collapseNavOnScroll) {
                                                        isNavCollapsed = collapsed
                                                    }
                                                },
                                                openQuickAddSignal = homeQuickAddSignal,
                                                onConsumeQuickAddSignal = { homeQuickAddSignal = false },
                                                openTaskDetailIdSignal = homeOpenTaskIdSignal,
                                                onConsumeTaskDetailSignal = { homeOpenTaskIdSignal = null }
                                            )

                                            page == 1 -> CalendarScreen(
                                                uiState = uiState,
                                                onToggleComplete = viewModel::toggleTaskCompletion,
                                                onUpdateManualTask = viewModel::updateManualTask,
                                                onDeleteTask = viewModel::deleteTask,
                                                onSyncNow = viewModel::syncNow,
                                                extraBottomPadding = dockOverlapPadding,
                                                onScrollCollapseChange = { collapsed ->
                                                    if (pagerState.currentPage == 1 && uiState.settings.collapseNavOnScroll) {
                                                        isNavCollapsed = collapsed
                                                    }
                                                }
                                            )

                                            showCoursesTab && page == 2 -> CoursesScreen(
                                                uiState = uiState,
                                                onOpenCourseDetail = { courseKey ->
                                                    navController.navigate(AppRoutes.courseDetailRoute(courseKey))
                                                },
                                                onOpenManageSemesterCourses = {
                                                    navController.navigate(AppRoutes.SEMESTER_COURSES)
                                                },
                                                onOpenMoodleSyncSettings = {
                                                    scrollToSyncSignal = true
                                                    navigateToPage(settingsPageIndex)
                                                },
                                                onSyncNow = viewModel::syncNow,
                                                extraBottomPadding = dockOverlapPadding,
                                                onScrollCollapseChange = { collapsed ->
                                                    if (pagerState.currentPage == 2 && uiState.settings.collapseNavOnScroll) {
                                                        isNavCollapsed = collapsed
                                                    }
                                                }
                                            )

                                            else -> SettingsScreen(
                                                uiState = uiState,
                                                onSelectLanguage = viewModel::setLanguage,
                                                onSelectUiStyle = viewModel::setUiStyle,
                                                onToggleGlassAutoAdjust = viewModel::setGlassAutoAdjust,
                                                onChangeGlassIntensity = viewModel::setGlassIntensity,
                                                onChangeCornerRadius = viewModel::setCornerRadiusDp,
                                                onToggleCollapseNavOnScroll = viewModel::setCollapseNavOnScroll,
                                                onToggleShowCoursesTab = viewModel::setShowCoursesTabInBottomNav,
                                                onSelectBackgroundPreset = viewModel::setBackgroundPreset,
                                                onPickCustomBackgroundUri = viewModel::importCustomBackgroundImage,
                                                onClearCustomBackground = viewModel::clearCustomBackgroundImage,
                                                onChangeBackgroundDim = viewModel::setCustomBackgroundDim,
                                                onSelectColorMode = viewModel::setColorMode,
                                                onSelectColorPalette = viewModel::setColorPalette,
                                                onSelectCustomButtonColor = viewModel::setCustomButtonColor,
                                                onOpenSemesterCourses = {
                                                    navController.navigate(AppRoutes.SEMESTER_COURSES)
                                                },
                                                onSelectDueSoonHours = viewModel::setDueSoonHours,
                                                onToggleHideCompleted = viewModel::setHideCompletedTasks,
                                                onToggleCompactMode = viewModel::setCompactMode,
                                                onToggleShowNotesPreview = viewModel::setShowTaskNotesPreview,
                                                onToggleWifiOnlySync = viewModel::setSyncOnWifiOnly,
                                                onToggleAutoSync = viewModel::setAutoSync,
                                                onOpenMoodleLogin = { navController.navigate(AppRoutes.MOODLE_LOGIN) },
                                                onSyncMoodle = viewModel::syncMoodle,
                                                onDisconnectMoodle = viewModel::disconnectMoodle,
                                                onClearCompletedTasks = viewModel::clearCompletedTasks,
                                                onOpenGuide = { navController.navigate(AppRoutes.GUIDE) },
                                                scrollToSyncSignal = scrollToSyncSignal,
                                                onConsumeScrollToSyncSignal = { scrollToSyncSignal = false },
                                                extraBottomPadding = dockOverlapPadding,
                                                onScrollCollapseChange = { collapsed ->
                                                    if (pagerState.currentPage == settingsPageIndex && uiState.settings.collapseNavOnScroll) {
                                                        isNavCollapsed = collapsed
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                                composable(
                                    route = AppRoutes.MOODLE_LOGIN,
                                    enterTransition = {
                                        slideInHorizontally(initialOffsetX = { it / 4 }, animationSpec = tween(240)) +
                                            fadeIn(tween(240))
                                    },
                                    exitTransition = {
                                        slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(200)) +
                                            fadeOut(tween(200))
                                    },
                                    popEnterTransition = {
                                        fadeIn(tween(200))
                                    },
                                    popExitTransition = {
                                        slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(200)) +
                                            fadeOut(tween(200))
                                    }
                                ) {
                                    MoodleLoginScreen(
                                        currentConfig = uiState.moodleConfig,
                                        onSaveToken = viewModel::configureMoodleWithToken,
                                        onSaveCredentials = viewModel::configureMoodleWithCredentials,
                                        onPrepareExternalSso = viewModel::setPendingMoodleUrl,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable(
                                    route = AppRoutes.GUIDE,
                                    enterTransition = {
                                        slideInHorizontally(initialOffsetX = { it / 4 }, animationSpec = tween(240)) +
                                            fadeIn(tween(240))
                                    },
                                    exitTransition = {
                                        slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(200)) +
                                            fadeOut(tween(200))
                                    },
                                    popEnterTransition = {
                                        fadeIn(tween(200))
                                    },
                                    popExitTransition = {
                                        slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(200)) +
                                            fadeOut(tween(200))
                                    }
                                ) {
                                    AccountGuideScreen(
                                        onBack = { navController.popBackStack() },
                                        onGoConfigureMoodle = {
                                            navController.popBackStack()
                                            navController.navigate(AppRoutes.MOODLE_LOGIN)
                                        }
                                    )
                                }
                                composable(
                                    route = AppRoutes.SEMESTER_COURSES,
                                    enterTransition = {
                                        slideInHorizontally(initialOffsetX = { it / 4 }, animationSpec = tween(240)) +
                                            fadeIn(tween(240))
                                    },
                                    exitTransition = {
                                        slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(200)) +
                                            fadeOut(tween(200))
                                    },
                                    popEnterTransition = {
                                        fadeIn(tween(200))
                                    },
                                    popExitTransition = {
                                        slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(200)) +
                                            fadeOut(tween(200))
                                    }
                                ) {
                                    SemesterCoursesScreen(
                                        uiState = uiState,
                                        onToggleSemesterCourse = viewModel::setCourseVisibleInSemester,
                                        onSelectAllSemesterCourses = viewModel::showAllSemesterCourses,
                                        onOpenMoodleLogin = {
                                            navController.popBackStack()
                                            navController.navigate(AppRoutes.MOODLE_LOGIN)
                                        },
                                        onOpenCoursePortal = { courseKey ->
                                            navController.navigate(AppRoutes.courseDetailRoute(courseKey))
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable(
                                    route = AppRoutes.COURSES,
                                    enterTransition = {
                                        slideInHorizontally(initialOffsetX = { it / 4 }, animationSpec = tween(240)) +
                                            fadeIn(tween(240))
                                    },
                                    exitTransition = {
                                        slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(200)) +
                                            fadeOut(tween(200))
                                    },
                                    popEnterTransition = {
                                        fadeIn(tween(200))
                                    },
                                    popExitTransition = {
                                        slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(200)) +
                                            fadeOut(tween(200))
                                    }
                                ) {
                                    CoursesScreen(
                                        uiState = uiState,
                                        onOpenCourseDetail = { courseKey ->
                                            navController.navigate(AppRoutes.courseDetailRoute(courseKey))
                                        },
                                        onOpenManageSemesterCourses = {
                                            navController.navigate(AppRoutes.SEMESTER_COURSES)
                                        },
                                        onOpenMoodleSyncSettings = {
                                            navController.popBackStack(AppRoutes.MAIN, inclusive = false)
                                            scrollToSyncSignal = true
                                            navigateToPage(settingsPageIndex)
                                        },
                                        onSyncNow = viewModel::syncNow,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable(
                                    route = AppRoutes.COURSE_DETAIL,
                                    arguments = listOf(
                                        navArgument("courseKey") {
                                            type = NavType.StringType
                                            defaultValue = ""
                                        }
                                    ),
                                    enterTransition = {
                                        slideInHorizontally(initialOffsetX = { it / 4 }, animationSpec = tween(240)) +
                                            fadeIn(tween(240))
                                    },
                                    exitTransition = {
                                        slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(200)) +
                                            fadeOut(tween(200))
                                    },
                                    popEnterTransition = {
                                        fadeIn(tween(200))
                                    },
                                    popExitTransition = {
                                        slideOutHorizontally(targetOffsetX = { it / 4 }, animationSpec = tween(200)) +
                                            fadeOut(tween(200))
                                    }
                                ) { backStackEntry ->
                                    val argCourseKey = backStackEntry.arguments?.getString("courseKey").orEmpty()
                                    CourseMoodleDetailScreen(
                                        courseKey = argCourseKey,
                                        uiState = uiState,
                                        onToggleTaskComplete = viewModel::toggleTaskCompletion,
                                        onUpdateManualTask = viewModel::updateManualTask,
                                        onDeleteTask = viewModel::deleteTask,
                                        onSyncNow = viewModel::syncNow,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }

                    // Adaptive Bottom Navigation Dock that smoothly shrinks to the bottom-right corner on downward scroll
                    if (showBottomBar) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            val expandedWidth = maxWidth
                            val collapsedDockWidth = if (navItems.size >= 4) 204.dp else 168.dp
                            val dockWidth by animateDpAsState(
                                targetValue = if (effectiveCollapsed) collapsedDockWidth else expandedWidth,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                                label = "dockWidth"
                            )
                            val dockHeight by animateDpAsState(
                                targetValue = if (effectiveCollapsed) 52.dp else 68.dp,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                                label = "dockHeight"
                            )

                            val dockInner: @Composable () -> Unit = {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = if (effectiveCollapsed) 6.dp else 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    navItems.forEach { tab ->
                                        val isTabSelected = pagerState.currentPage == tab.pageIndex
                                        MorphingNavButton(
                                            label = tab.label,
                                            selectedIcon = tab.selectedIcon,
                                            unselectedIcon = tab.unselectedIcon,
                                            isSelected = isTabSelected,
                                            collapsed = effectiveCollapsed,
                                            isGlass = isGlass,
                                            onClick = { navigateToPage(tab.pageIndex) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .testTag("nav_${tab.routeKey}")
                                        )
                                    }
                                }
                            }

                            if (isGlass) {
                                GlassChromeDockSurface(
                                    modifier = Modifier
                                        .width(dockWidth)
                                        .height(dockHeight)
                                        .testTag("bottom_nav_dock"),
                                    shape = visual.cornerShape
                                ) {
                                    dockInner()
                                }
                            } else {
                                Surface(
                                    modifier = Modifier
                                        .width(dockWidth)
                                        .height(dockHeight)
                                        .testTag("bottom_nav_dock"),
                                    shape = visual.cornerShape,
                                    color = adaptiveChromeBarColor(),
                                    tonalElevation = 4.dp,
                                    shadowElevation = 4.dp,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    )
                                ) {
                                    dockInner()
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
private fun MorphingNavButton(
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    isSelected: Boolean,
    collapsed: Boolean,
    isGlass: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual = LocalCampusVisualConfig.current
    val indicatorColor by animateColorAsState(
        targetValue = when {
            isSelected && isGlass -> MaterialTheme.colorScheme.primary.copy(
                alpha = if (visual.isDark) 0.28f else 0.16f
            )
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            else -> Color.Transparent
        },
        animationSpec = tween(200),
        label = "navIndicatorColor"
    )
    val contentTint by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "navContentTint"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .padding(horizontal = if (collapsed) 2.dp else 4.dp, vertical = 2.dp)
            .clip(visual.cornerShape)
            .background(indicatorColor)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                selected = isSelected
                role = Role.Tab
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = if (isSelected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(if (collapsed) 20.dp else 22.dp)
            )
            AnimatedVisibility(
                visible = !collapsed,
                enter = fadeIn(tween(130)),
                exit = fadeOut(tween(90))
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = contentTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
