package com.example.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundPreset
import com.example.data.model.ColorMode
import com.example.data.model.ColorPalette
import com.example.data.model.SyncState
import com.example.data.model.TaskCategory
import com.example.data.model.TaskSource
import com.example.data.model.UiStyle
import java.util.Locale

enum class EffectiveLanguage {
    ZH_CN,
    ZH_TW,
    EN,
    JA,
    KO,
    ES,
    FR,
    DE
}

fun resolveEffectiveLanguage(
    preference: AppLanguage,
    systemLocale: Locale = Locale.getDefault()
): EffectiveLanguage {
    return when (preference) {
        AppLanguage.ZH_CN -> EffectiveLanguage.ZH_CN
        AppLanguage.ZH_TW -> EffectiveLanguage.ZH_TW
        AppLanguage.EN -> EffectiveLanguage.EN
        AppLanguage.JA -> EffectiveLanguage.JA
        AppLanguage.KO -> EffectiveLanguage.KO
        AppLanguage.ES -> EffectiveLanguage.ES
        AppLanguage.FR -> EffectiveLanguage.FR
        AppLanguage.DE -> EffectiveLanguage.DE
        AppLanguage.FOLLOW_SYSTEM -> {
            val lang = systemLocale.language.lowercase(Locale.US)
            val country = systemLocale.country.uppercase(Locale.US)
            val script = systemLocale.script.lowercase(Locale.US)
            when {
                lang.startsWith("zh") -> {
                    if (script == "hant" || country in setOf("TW", "HK", "MO")) {
                        EffectiveLanguage.ZH_TW
                    } else {
                        EffectiveLanguage.ZH_CN
                    }
                }
                lang.startsWith("en") -> EffectiveLanguage.EN
                lang.startsWith("ja") -> EffectiveLanguage.JA
                lang.startsWith("ko") -> EffectiveLanguage.KO
                lang.startsWith("es") -> EffectiveLanguage.ES
                lang.startsWith("fr") -> EffectiveLanguage.FR
                lang.startsWith("de") -> EffectiveLanguage.DE
                // Unsupported system language defaults to Simplified Chinese per specification
                else -> EffectiveLanguage.ZH_CN
            }
        }
    }
}

data class CoursePortalStrings(
    val navCourses: String,
    val showCoursesTabTitle: String,
    val showCoursesTabDesc: String,
    val coursesPortalTitle: String,
    val coursesPortalSubtitle: String,
    val coursesManageSemesterBtn: String,
    val coursesEmptyTitle: String,
    val coursesEmptyBody: String,
    val coursesHiddenEmptyTitle: String,
    val coursesHiddenEmptyBody: String,
    val coursesStatsAnnouncements: (Int) -> String,
    val coursesStatsSections: (Int) -> String,
    val coursesStatsMaterials: (Int) -> String,
    val coursesStatsPendingTasks: (Int) -> String,
    val coursesLatestNoticePrefix: String,
    val courseOpenOriginalWebBtn: String,
    val courseFilterAll: String,
    val courseFilterAnnouncements: String,
    val courseFilterMaterials: String,
    val courseFilterTasks: String,
    val courseExpandAllBtn: String,
    val courseCollapseAllBtn: String,
    val courseAnnouncementsHeader: String,
    val coursePinnedBadge: String,
    val courseAnnouncementBadge: String,
    val courseNoAnnouncementsHint: String,
    val courseOpenPostInWeb: String,
    val courseSectionsEmptyHint: String,
    val courseReadFullPageBtn: String,
    val courseDownloadOpenBtn: String,
    val courseFilesCountLabel: (Int) -> String,
    val courseLabelBadge: String,
    val coursePageBadge: String,
    val courseForumBadge: String
)

data class AppStrings(
    val effectiveLanguage: EffectiveLanguage,
    val appTitle: String,
    val appSubtitle: String,
    // Navigation (Tasks <-> Calendar <-> Courses <-> Settings)
    val navTasks: String,
    val navCalendar: String,
    val navSettings: String,
    // Home header & stats
    val pendingSummary: (Int) -> String,
    val overdueCountLabel: (Int) -> String,
    val dueSoonCountLabel: (Int) -> String,
    val completedCountLabel: (Int) -> String,
    val syncNowAction: String,
    val toggleThemeAction: String,
    val addTaskAction: String,
    val searchPlaceholder: String,
    val allCourses: String,
    val allCategories: String,
    val allSources: String,
    val filterCompletionAll: String,
    val filterCompletionIncomplete: String,
    val filterCompletionCompleted: String,
    val clearFilters: String,
    // Categories
    val categoryQuiz: String,
    val categoryAssignment: String,
    val categoryExam: String,
    val categoryOther: String,
    // Sources
    val sourceMoodle: String,
    val sourceManual: String,
    // Urgency & dates
    val dueLabelPrefix: String,
    val datePendingLabel: String,
    val overdueBadge: String,
    val dueSoonBadge: String,
    val completedBadge: String,
    val overdueByHours: (Long) -> String,
    val overdueByDays: (Long) -> String,
    val dueInMinutes: (Long) -> String,
    val dueInHours: (Long) -> String,
    val dueInDays: (Long) -> String,
    // Empty states
    val emptyTasksTitle: String,
    val emptyTasksBody: String,
    // Calendar screen
    val calendarTitle: String,
    val calendarSubtitle: String,
    val calendarDayMode: String,
    val calendarWeekMode: String,
    val calendarTodayBtn: String,
    val calendarWeekLabel: (Int) -> String,
    val calendarWeekdays: List<String>,
    val calendarTeacherUploadsTitle: String,
    val calendarDueTasksTitle: String,
    val calendarNoUploadsInRange: String,
    val calendarNoDueInRange: String,
    val calendarUploadedAtPrefix: String,
    val calendarSummaryBadge: (Int, Int) -> String,
    val calendarLegendUpload: String,
    val calendarLegendHomework: String,
    // Task detail / Source inspection sheet
    val openOriginalSourceTitle: String,
    val taskNotesLabel: String,
    val courseLabel: String,
    val openMoodleActivity: String,
    val editManualTask: String,
    val deleteTask: String,
    val markComplete: String,
    val markIncomplete: String,
    val linkOpenHint: String,
    // Clock app alarm reminder
    val alarmReminderTitle: String,
    val alarmReminderPendingHint: String,
    val alarmPresetLabel: (Int) -> String,
    val alarmCustomChip: String,
    val alarmCustomMinutesLabel: String,
    val alarmScheduledPreview: (String) -> String,
    val alarmPastWarning: String,
    val alarmSetClockBtn: String,
    val alarmClockUnavailableHint: String,
    val alarmSetSuccessHint: (String) -> String,
    // Add / Edit Task dialog
    val addManualTaskTitle: String,
    val editManualTaskTitle: String,
    val taskTitleLabel: String,
    val taskTitlePlaceholder: String,
    val taskCategoryLabel: String,
    val taskCourseLabel: String,
    val taskCoursePlaceholder: String,
    val taskDueDateLabel: String,
    val taskDatePendingSwitch: String,
    val pickDateButton: String,
    val pickTimeButton: String,
    val taskNotesInputLabel: String,
    val saveButton: String,
    val cancelButton: String,
    // Integrated Moodle Sync inside Settings
    val syncCenterTitle: String,
    val syncCenterSubtitle: String,
    val moodleCardTitle: String,
    val moodleCardDesc: String,
    val connectedStatus: String,
    val notConnectedStatus: String,
    val syncStateIdle: String,
    val syncStateSyncing: String,
    val syncStateSuccess: String,
    val syncStateError: String,
    val lastSyncPrefix: String,
    val neverSynced: String,
    val syncedItemsSummary: (Int, Int) -> String,
    val errorPreservedHint: String,
    val configureMoodleBtn: String,
    val syncMoodleBtn: String,
    val disconnectBtn: String,
    val autoSyncTitle: String,
    val autoSyncSubtitle: (Int) -> String,
    val intervalHoursLabel: (Int) -> String,
    val openAccountGuideBtn: String,
    val moodleNotConfiguredToast: String,
    // Moodle Login screen & WebView flow
    val moodleUrlLabel: String,
    val moodleUrlPlaceholder: String,
    val moodleAuthModeWeb: String,
    val moodleAuthModeToken: String,
    val moodleAuthModeCreds: String,
    val moodleWebLoginHint: String,
    val moodleOpenWebLoginBtn: String,
    val moodleOpenBrowserSsoBtn: String,
    val moodleExtractTokenBtn: String,
    val moodleWebHintBanner: String,
    val moodleTokenLabel: String,
    val moodleUsernameLabel: String,
    val moodlePasswordLabel: String,
    val moodleAuthorizeSave: String,
    val syncSuccessToast: (String, Int, Int) -> String,
    val syncFailedToast: (String, String) -> String,
    // Settings
    val settingsTitle: String,
    val languageSectionTitle: String,
    val languageFollowSystem: String,
    val languageHint: String,
    val styleSectionTitle: String,
    val styleMaterialTitle: String,
    val styleMaterialDesc: String,
    val styleGlassTitle: String,
    val styleGlassDesc: String,
    val glassAutoAdjustTitle: String,
    val glassAutoAdjustDesc: String,
    val glassIntensityTitle: String,
    val glassIntensitySubtle: String,
    val glassIntensityBalanced: String,
    val glassIntensityFrosted: String,
    val backgroundSectionTitle: String,
    val backgroundPresetAurora: String,
    val backgroundPresetSunset: String,
    val backgroundPresetForest: String,
    val backgroundPresetMidnight: String,
    val backgroundPresetMinimal: String,
    val backgroundPresetCustom: String,
    val pickBackgroundPhotoBtn: String,
    val resetBackgroundBtn: String,
    val backgroundDimTitle: String,
    val colorModeSectionTitle: String,
    val colorModeLight: String,
    val colorModeDark: String,
    val colorModeFollowSystem: String,
    val colorPaletteSectionTitle: String,
    val colorPaletteSectionDesc: String,
    val colorPaletteAcademicTitle: String,
    val colorPaletteAcademicDesc: String,
    val colorPaletteMacaronTitle: String,
    val colorPaletteMacaronDesc: String,
    val colorPaletteCustomTitle: String,
    val colorPaletteCustomDesc: String,
    val customColorQuickPresetsLabel: String,
    val customColorHueLabel: String,
    val customColorBrightnessLabel: String,
    val customColorHexLabel: String,
    val customColorApplyBtn: String,
    val customColorPreviewBtn: String,
    val semesterCoursesTitle: String,
    val semesterCoursesShortLabel: String,
    val semesterCoursesEntryHint: String,
    val semesterCoursesDesc: String,
    val semesterCoursesEmpty: String,
    val semesterCoursesSelectedSummary: (Int, Int) -> String,
    val semesterCoursesSelectAll: String,
    val cornerRadiusTitle: String,
    val cornerRadiusDesc: String,
    val cornerSharp: String,
    val cornerBalanced: String,
    val cornerPill: String,
    val collapseNavTitle: String,
    val collapseNavDesc: String,
    val guideSectionTitle: String,
    val guideSectionDesc: String,
    val checklistSectionTitle: String,
    val dueSoonWindowTitle: String,
    val dueSoonWindowDesc: (Int) -> String,
    val hideCompletedTitle: String,
    val hideCompletedDesc: String,
    val compactModeTitle: String,
    val compactModeDesc: String,
    val notesPreviewTitle: String,
    val notesPreviewDesc: String,
    val syncSettingsSectionTitle: String,
    val wifiOnlySyncTitle: String,
    val wifiOnlySyncDesc: String,
    val dataSectionTitle: String,
    val storageStatsSummary: (Int, Int) -> String,
    val clearCompletedBtn: String,
    val clearCompletedConfirmTitle: String,
    val clearCompletedConfirmBody: (Int) -> String,
    val clearCompletedToast: (Int) -> String,
    val appVersionLabel: String,
    // Guide screen
    val guideScreenTitle: String,
    val guideMoodleHeading: String,
    val guideMoodleSteps: List<String>,
    val guidePrivacyHeading: String,
    val guidePrivacyBody: String,
    val backLabel: String,
    // Desktop widgets
    val widgetUpcomingTitle: String,
    val widgetPendingBadge: (Int) -> String,
    val widgetEmptyTasksTitle: String,
    val widgetEmptyTasksBody: String,
    val widgetCountdownTitle: String,
    val widgetCountdownNoDueTitle: String,
    val widgetCountdownNoDueSubtitle: String,
    val widgetCountdownStatsLine: (Int, Int, Int) -> String,
    val widgetTodayTitle: String,
    val widgetTodayDateSubtitle: (String, Int) -> String,
    val widgetTodayMaterialBadge: String,
    val widgetTodayEmptyTitle: String,
    val widgetTodayEmptyBody: String,
    // Courses Portal & Native Moodle Course Hub
    val coursePortal: CoursePortalStrings
) {
    val navCourses: String get() = coursePortal.navCourses
    val showCoursesTabTitle: String get() = coursePortal.showCoursesTabTitle
    val showCoursesTabDesc: String get() = coursePortal.showCoursesTabDesc
    val coursesPortalTitle: String get() = coursePortal.coursesPortalTitle
    val coursesPortalSubtitle: String get() = coursePortal.coursesPortalSubtitle
    val coursesManageSemesterBtn: String get() = coursePortal.coursesManageSemesterBtn
    val coursesEmptyTitle: String get() = coursePortal.coursesEmptyTitle
    val coursesEmptyBody: String get() = coursePortal.coursesEmptyBody
    val coursesHiddenEmptyTitle: String get() = coursePortal.coursesHiddenEmptyTitle
    val coursesHiddenEmptyBody: String get() = coursePortal.coursesHiddenEmptyBody
    val coursesStatsAnnouncements: (Int) -> String get() = coursePortal.coursesStatsAnnouncements
    val coursesStatsSections: (Int) -> String get() = coursePortal.coursesStatsSections
    val coursesStatsMaterials: (Int) -> String get() = coursePortal.coursesStatsMaterials
    val coursesStatsPendingTasks: (Int) -> String get() = coursePortal.coursesStatsPendingTasks
    val coursesLatestNoticePrefix: String get() = coursePortal.coursesLatestNoticePrefix
    val courseOpenOriginalWebBtn: String get() = coursePortal.courseOpenOriginalWebBtn
    val courseFilterAll: String get() = coursePortal.courseFilterAll
    val courseFilterAnnouncements: String get() = coursePortal.courseFilterAnnouncements
    val courseFilterMaterials: String get() = coursePortal.courseFilterMaterials
    val courseFilterTasks: String get() = coursePortal.courseFilterTasks
    val courseExpandAllBtn: String get() = coursePortal.courseExpandAllBtn
    val courseCollapseAllBtn: String get() = coursePortal.courseCollapseAllBtn
    val courseAnnouncementsHeader: String get() = coursePortal.courseAnnouncementsHeader
    val coursePinnedBadge: String get() = coursePortal.coursePinnedBadge
    val courseAnnouncementBadge: String get() = coursePortal.courseAnnouncementBadge
    val courseNoAnnouncementsHint: String get() = coursePortal.courseNoAnnouncementsHint
    val courseOpenPostInWeb: String get() = coursePortal.courseOpenPostInWeb
    val courseSectionsEmptyHint: String get() = coursePortal.courseSectionsEmptyHint
    val courseReadFullPageBtn: String get() = coursePortal.courseReadFullPageBtn
    val courseDownloadOpenBtn: String get() = coursePortal.courseDownloadOpenBtn
    val courseFilesCountLabel: (Int) -> String get() = coursePortal.courseFilesCountLabel
    val courseLabelBadge: String get() = coursePortal.courseLabelBadge
    val coursePageBadge: String get() = coursePortal.coursePageBadge
    val courseForumBadge: String get() = coursePortal.courseForumBadge
    fun categoryLabel(category: TaskCategory): String = when (category) {
        TaskCategory.QUIZ -> categoryQuiz
        TaskCategory.ASSIGNMENT -> categoryAssignment
        TaskCategory.EXAM -> categoryExam
        TaskCategory.OTHER -> categoryOther
    }

    fun sourceLabel(source: TaskSource): String = when (source) {
        TaskSource.MOODLE -> sourceMoodle
        TaskSource.MANUAL -> sourceManual
    }

    fun syncStateLabel(state: SyncState): String = when (state) {
        SyncState.IDLE -> syncStateIdle
        SyncState.SYNCING -> syncStateSyncing
        SyncState.SUCCESS -> syncStateSuccess
        SyncState.ERROR -> syncStateError
    }

    fun languageOptionLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.FOLLOW_SYSTEM -> languageFollowSystem
        AppLanguage.ZH_CN -> "简体中文"
        AppLanguage.ZH_TW -> "繁體中文"
        AppLanguage.EN -> "English"
        AppLanguage.JA -> "日本語"
        AppLanguage.KO -> "한국어"
        AppLanguage.ES -> "Español"
        AppLanguage.FR -> "Français"
        AppLanguage.DE -> "Deutsch"
    }

    fun backgroundPresetLabel(preset: BackgroundPreset): String = when (preset) {
        BackgroundPreset.AURORA -> backgroundPresetAurora
        BackgroundPreset.SUNSET -> backgroundPresetSunset
        BackgroundPreset.FOREST -> backgroundPresetForest
        BackgroundPreset.MIDNIGHT -> backgroundPresetMidnight
        BackgroundPreset.MINIMAL -> backgroundPresetMinimal
        BackgroundPreset.CUSTOM_PHOTO -> backgroundPresetCustom
    }

    fun uiStyleLabel(style: UiStyle): String = when (style) {
        UiStyle.MATERIAL -> styleMaterialTitle
        UiStyle.GLASS -> styleGlassTitle
    }

    fun colorModeLabel(mode: ColorMode): String = when (mode) {
        ColorMode.LIGHT -> colorModeLight
        ColorMode.DARK -> colorModeDark
        ColorMode.FOLLOW_SYSTEM -> colorModeFollowSystem
    }

    fun colorPaletteLabel(palette: ColorPalette): String = when (palette) {
        ColorPalette.ACADEMIC -> colorPaletteAcademicTitle
        ColorPalette.MACARON -> colorPaletteMacaronTitle
        ColorPalette.CUSTOM -> colorPaletteCustomTitle
    }
}

val ZhCnStrings = AppStrings(
    effectiveLanguage = EffectiveLanguage.ZH_CN,
    appTitle = "CampusFlow",
    appSubtitle = "校务待办与课程日历",
    navTasks = "待办清单",
    navCalendar = "课程日历",
    navSettings = "设置",
    pendingSummary = { count -> "还有 $count 项待办任务" },
    overdueCountLabel = { n -> "逾期 $n" },
    dueSoonCountLabel = { n -> "临近 $n" },
    completedCountLabel = { n -> "已完成 $n" },
    syncNowAction = "立即刷新",
    toggleThemeAction = "切换黑白主题",
    addTaskAction = "添加待办",
    searchPlaceholder = "搜索任务、课程或备注…",
    allCourses = "全部课程",
    allCategories = "全部类别",
    allSources = "全部来源",
    filterCompletionAll = "全部状态",
    filterCompletionIncomplete = "未完成",
    filterCompletionCompleted = "已完成",
    clearFilters = "重置筛选",
    categoryQuiz = "测验",
    categoryAssignment = "作业",
    categoryExam = "考试",
    categoryOther = "其他",
    sourceMoodle = "Moodle",
    sourceManual = "手动添加",
    dueLabelPrefix = "截止：",
    datePendingLabel = "待确认",
    overdueBadge = "已逾期",
    dueSoonBadge = "即将到期",
    completedBadge = "已完成",
    overdueByHours = { h -> "已逾期 $h 小时" },
    overdueByDays = { d -> "已逾期 $d 天" },
    dueInMinutes = { m -> "剩 $m 分钟" },
    dueInHours = { h -> "剩 $h 小时" },
    dueInDays = { d -> "剩 $d 天" },
    emptyTasksTitle = "当前列表暂无待办",
    emptyTasksBody = "你可以点击右下角添加待办，或前往「设置 → Moodle 同步」连接学校账号。",
    calendarTitle = "课程日历",
    calendarSubtitle = "点击日期或周次，查看老师上传的课件资料与需提交的作业",
    calendarDayMode = "按日",
    calendarWeekMode = "按周",
    calendarTodayBtn = "今天",
    calendarWeekLabel = { w -> "第${w}周" },
    calendarWeekdays = listOf("一", "二", "三", "四", "五", "六", "日"),
    calendarTeacherUploadsTitle = "老师上传的资料 / 课件",
    calendarDueTasksTitle = "要交的作业 / 测验 / 考试",
    calendarNoUploadsInRange = "该时段暂无老师上传的资料或课件",
    calendarNoDueInRange = "该时段暂无到期作业或考试",
    calendarUploadedAtPrefix = "上传：",
    calendarSummaryBadge = { due, uploads -> "$due 项待交 · $uploads 份资料" },
    calendarLegendUpload = "老师资料",
    calendarLegendHomework = "作业截止",
    openOriginalSourceTitle = "任务详情与原始来源",
    taskNotesLabel = "补充说明",
    courseLabel = "所属课程",
    openMoodleActivity = "打开 Moodle 原活动",
    editManualTask = "编辑任务",
    deleteTask = "删除任务",
    markComplete = "标记已完成",
    markIncomplete = "恢复为未完成",
    linkOpenHint = "无法在浏览器中打开该链接，请检查网址或系统浏览器设置。",
    alarmReminderTitle = "手机时钟铃声提醒",
    alarmReminderPendingHint = "该任务截止时间「待确认」，明确截止时间后可联动手机时钟设置闹钟。",
    alarmPresetLabel = { mins ->
        when {
            mins >= 1440 -> "提前${mins / 1440}天"
            mins >= 60 && mins % 60 == 0 -> "提前${mins / 60}小时"
            else -> "提前${mins}分钟"
        }
    },
    alarmCustomChip = "自定义",
    alarmCustomMinutesLabel = "提前多少分钟提醒（如 45）",
    alarmScheduledPreview = { time -> "预计响铃时间：$time" },
    alarmPastWarning = "该提前时间已过，建议选更短的提前时间或在时钟内手动微调。",
    alarmSetClockBtn = "添加到手机时钟闹钟",
    alarmClockUnavailableHint = "未检测到可接收闹钟请求的手机时钟应用，请手动在时钟中设置。",
    alarmSetSuccessHint = { time -> "已打开手机时钟准备设置 $time 的提醒闹钟" },
    addManualTaskTitle = "添加个人待办",
    editManualTaskTitle = "编辑待办任务",
    taskTitleLabel = "要做什么",
    taskTitlePlaceholder = "例如：提交数据结构实验报告",
    taskCategoryLabel = "任务类别",
    taskCourseLabel = "所属课程（可选）",
    taskCoursePlaceholder = "例如：CS 301 · 数据结构",
    taskDueDateLabel = "截止时间",
    taskDatePendingSwitch = "日期暂不明确（标为「待确认」）",
    pickDateButton = "选择日期",
    pickTimeButton = "选择时间",
    taskNotesInputLabel = "备注（可选）",
    saveButton = "保存",
    cancelButton = "取消",
    syncCenterTitle = "Moodle 账号与同步",
    syncCenterSubtitle = "连接学校 Moodle 后，自动同步作业截止日与老师上传的课件资料",
    moodleCardTitle = "学校 Moodle 课程平台",
    moodleCardDesc = "自动抓取作业（Assignment）、测验（Quiz）、考试及老师上传的课件资料。",
    connectedStatus = "已连接",
    notConnectedStatus = "未连接",
    syncStateIdle = "待同步",
    syncStateSyncing = "同步中…",
    syncStateSuccess = "同步成功",
    syncStateError = "连接失败",
    lastSyncPrefix = "上次成功同步：",
    neverSynced = "尚未同步",
    syncedItemsSummary = { total, merged -> "已同步 $total 项，合并 $merged 项" },
    errorPreservedHint = "已保留上次成功同步的待办清单与勾选状态。",
    configureMoodleBtn = "配置 / 登录",
    syncMoodleBtn = "立即同步 Moodle",
    disconnectBtn = "断开连接",
    autoSyncTitle = "后台定期自动同步",
    autoSyncSubtitle = { hrs -> "每 $hrs 小时在联网时自动后台刷新" },
    intervalHoursLabel = { hrs -> "${hrs}小时" },
    openAccountGuideBtn = "查看 Moodle 接入说明",
    moodleNotConfiguredToast = "请先在「设置 → Moodle 账号与同步」中登录学校账号",
    moodleUrlLabel = "学校 Moodle 网址",
    moodleUrlPlaceholder = "https://moodle.university.edu",
    moodleAuthModeWeb = "网页登录 (推荐)",
    moodleAuthModeToken = "密钥 Token",
    moodleAuthModeCreds = "学号密码",
    moodleWebLoginHint = "输入学校 Moodle 网址后直接跳转学校登录页（兼容 SSO / CAS / 微软统一认证），登录后自动提取授权密钥。",
    moodleOpenWebLoginBtn = "打开学校 Moodle 直接登录",
    moodleOpenBrowserSsoBtn = "调用系统浏览器 SSO 登录",
    moodleExtractTokenBtn = "已登录，一键提取安全密钥",
    moodleWebHintBanner = "请在下方完成学校账号登录；若未自动跳转，登录后点击下方按钮即可提取密钥。",
    moodleTokenLabel = "Moodle 安全密钥 (Token)",
    moodleUsernameLabel = "学号 / 用户名",
    moodlePasswordLabel = "密码",
    moodleAuthorizeSave = "验证并保存",
    syncSuccessToast = { src, fetched, merged -> "$src 同步完成：获取 $fetched 项，合并 $merged 项" },
    syncFailedToast = { src, reason -> "$src 同步失败（已保留原清单）：$reason" },
    settingsTitle = "设置",
    languageSectionTitle = "界面语言",
    languageFollowSystem = "跟随系统",
    languageHint = "系统语言未受支持时默认使用简体中文。Moodle 活动标题与手动任务保持原语言显示。",
    styleSectionTitle = "界面风格",
    styleMaterialTitle = "Android Material Design",
    styleMaterialDesc = "经典 Material 3 质感层次与清晰色阶",
    styleGlassTitle = "毛玻璃效果 (Frosted Glass)",
    styleGlassDesc = "柔和透光磨砂卡片与自适应光影边框",
    glassAutoAdjustTitle = "自动调节玻璃质感",
    glassAutoAdjustDesc = "根据深浅配色与背景自动匹配均衡通透度",
    glassIntensityTitle = "玻璃通透度微调",
    glassIntensitySubtle = "轻透",
    glassIntensityBalanced = "均衡",
    glassIntensityFrosted = "浓厚",
    backgroundSectionTitle = "背景主题与壁纸",
    backgroundPresetAurora = "极光蓝青",
    backgroundPresetSunset = "暮色暖阳",
    backgroundPresetForest = "森系青翠",
    backgroundPresetMidnight = "深邃星夜",
    backgroundPresetMinimal = "极简纯色",
    backgroundPresetCustom = "相册壁纸",
    pickBackgroundPhotoBtn = "从相册自选背景",
    resetBackgroundBtn = "恢复预设背景",
    backgroundDimTitle = "壁纸文字可读性遮罩",
    colorModeSectionTitle = "配色模式",
    colorModeLight = "浅色（白）",
    colorModeDark = "深色（黑）",
    colorModeFollowSystem = "跟随系统",
    colorPaletteSectionTitle = "按钮与组件配色",
    colorPaletteSectionDesc = "仅更改按钮、开关、导航胶囊与选中标签的点缀色，不影响壁纸背景",
    colorPaletteAcademicTitle = "学院蓝青",
    colorPaletteAcademicDesc = "沉稳钴蓝与青碧，清晰利落",
    colorPaletteMacaronTitle = "甜心马卡龙",
    colorPaletteMacaronDesc = "草莓粉、开心果薄荷与杏仁奶糖按钮配色",
    colorPaletteCustomTitle = "自定义按钮配色",
    colorPaletteCustomDesc = "自由挑选色板、色相、明度或十六进制色号，专属你的按钮主色",
    customColorQuickPresetsLabel = "精选快选色",
    customColorHueLabel = "色相",
    customColorBrightnessLabel = "明度",
    customColorHexLabel = "十六进制色号 (#RRGGBB)",
    customColorApplyBtn = "应用",
    customColorPreviewBtn = "按钮预览",
    semesterCoursesTitle = "本学期课程筛选",
    semesterCoursesShortLabel = "本学期课程",
    semesterCoursesEntryHint = "进入二级界面勾选本学期课程，隐藏其他学期任务",
    semesterCoursesDesc = "勾选本学期正在上的课程；未勾选的其他学期课程将不会出现在待办与日历中",
    semesterCoursesEmpty = "暂无课程记录，添加任务或同步 Moodle 后可在此勾选本学期课程。",
    semesterCoursesSelectedSummary = { selected, total -> "已选 $selected / $total 门课程" },
    semesterCoursesSelectAll = "全部显示",
    cornerRadiusTitle = "统一矩形圆角曲率",
    cornerRadiusDesc = "所有卡片、弹窗、按钮、输入框与标签共享同一圆角",
    cornerSharp = "微圆角",
    cornerBalanced = "均衡",
    cornerPill = "大圆角",
    collapseNavTitle = "下滑缩小底部导航至右下角",
    collapseNavDesc = "向下滚动清单时将底部三个按钮平滑收起为右下角胶囊",
    guideSectionTitle = "Moodle 账号接入说明",
    guideSectionDesc = "查看学校 Moodle 网页 SSO 登录与安全密钥获取步骤",
    checklistSectionTitle = "清单与提醒偏好",
    dueSoonWindowTitle = "「即将到期」预警窗口",
    dueSoonWindowDesc = { hrs -> "截止时间在 $hrs 小时内的任务将重点高亮提醒" },
    hideCompletedTitle = "隐藏已完成任务",
    hideCompletedDesc = "开启后在默认视图隐藏已完成项（仍可通过筛选查看）",
    compactModeTitle = "紧凑清单视图",
    compactModeDesc = "缩小任务卡片内边距与行距，一屏展示更多待办",
    notesPreviewTitle = "在列表显示补充备注",
    notesPreviewDesc = "直接在首页任务卡片下方预览一行补充说明",
    syncSettingsSectionTitle = "同步网络偏好",
    wifiOnlySyncTitle = "仅在 Wi-Fi 下后台同步",
    wifiOnlySyncDesc = "开启后后台自动刷新仅在连接 Wi-Fi 时执行，节省移动流量",
    dataSectionTitle = "数据管理与关于",
    storageStatsSummary = { active, done -> "当前本地共 $active 项待办，$done 项已完成" },
    clearCompletedBtn = "清理已完成任务",
    clearCompletedConfirmTitle = "清理已完成任务",
    clearCompletedConfirmBody = { count -> "确定删除已完成的 $count 项任务记录吗？此操作不会影响未完成待办。" },
    clearCompletedToast = { count -> "已清理 $count 项已完成任务" },
    appVersionLabel = "CampusFlow v1.0 · 本地优先存储",
    guideScreenTitle = "Moodle 账号接入说明",
    guideMoodleHeading = "一、连接学校 Moodle 平台",
    guideMoodleSteps = listOf(
        "1. 在「设置 → Moodle 账号与同步」点击「配置 / 登录」，输入学校 Moodle 网址（如 https://moodle.xxx.edu），点击「打开学校 Moodle 直接登录」。",
        "2. 在跳转后的学校官方登录页完成账密或统一身份认证（SSO / CAS），系统将自动捕获并校验安全密钥。",
        "3. 若学校未启用移动端回调，登录后点击底部「一键提取安全密钥」即可自动从个人安全密钥页获取 Token。",
        "4. 连接后将自动抓取课程作业（Assignment）、测验（Quiz）、考试（Exam）及老师上传的课件资料。"
    ),
    guidePrivacyHeading = "二、本地隐私与容错说明",
    guidePrivacyBody = "所有待办清单、课程资料缓存、完成勾选状态、主题、壁纸与语言偏好均保存在设备本地数据库与 DataStore 中。若某次 Moodle 同步失败，系统会展示具体错误原因并完整保留上次成功同步的数据及勾选记录。",
    backLabel = "返回",
    widgetUpcomingTitle = "待办截止清单",
    widgetPendingBadge = { n -> "$n 待办" },
    widgetEmptyTasksTitle = "当前暂无未完成待办",
    widgetEmptyTasksBody = "点击右上角 + 添加任务或同步 Moodle",
    widgetCountdownTitle = "DDL 倒计时",
    widgetCountdownNoDueTitle = "暂无紧迫截止任务",
    widgetCountdownNoDueSubtitle = "点右上角 + 新建待办或打开日历",
    widgetCountdownStatsLine = { pending, soon, overdue -> "待办 $pending · 临近 $soon · 逾期 $overdue" },
    widgetTodayTitle = "今日作业与课件",
    widgetTodayDateSubtitle = { date, week -> "$date · 第${week}周" },
    widgetTodayMaterialBadge = "课件资料",
    widgetTodayEmptyTitle = "今日暂无截止作业或新课件",
    widgetTodayEmptyBody = "点击右上角进入课程日历或立即刷新",
    coursePortal = CoursePortalStrings(
        navCourses = "课程",
        showCoursesTabTitle = "底部导航显示「课程」标签页",
        showCoursesTabDesc = "开启时作为第 4 页支持左右滑动；关闭后保留 3 页并在待办页提供悬浮课程入口",
        coursesPortalTitle = "本学期课程",
        coursesPortalSubtitle = "点击课程进入原生版 Moodle 主页，浏览公告、每周版块、讲义与作业",
        coursesManageSemesterBtn = "管理选课",
        coursesEmptyTitle = "暂无本学期课程",
        coursesEmptyBody = "连接学校 Moodle 并同步后，本学期课程将自动汇集到这里。",
        coursesHiddenEmptyTitle = "当前已隐藏全部课程",
        coursesHiddenEmptyBody = "你已在「本学期课程筛选」中取消勾选所有课程，可点击下方按钮恢复。",
        coursesStatsAnnouncements = { n -> "公告 $n" },
        coursesStatsSections = { n -> "版块 $n" },
        coursesStatsMaterials = { n -> "资料 $n" },
        coursesStatsPendingTasks = { n -> "待办 $n" },
        coursesLatestNoticePrefix = "最新消息：",
        courseOpenOriginalWebBtn = "打开原网页",
        courseFilterAll = "全部",
        courseFilterAnnouncements = "公告论坛",
        courseFilterMaterials = "课件资料",
        courseFilterTasks = "作业测验",
        courseExpandAllBtn = "展开全部",
        courseCollapseAllBtn = "收起全部",
        courseAnnouncementsHeader = "课程公告与论坛最新帖子",
        coursePinnedBadge = "置顶",
        courseAnnouncementBadge = "课程公告",
        courseNoAnnouncementsHint = "暂无已同步的论坛帖子；可点击上方「打开原网页」直接查看学校论坛。",
        courseOpenPostInWeb = "在 Moodle 查看原帖",
        courseSectionsEmptyHint = "该课程暂未同步到详细版块结构，可点击右上角刷新同步或直接打开 Moodle 原网页。",
        courseReadFullPageBtn = "阅读全文",
        courseDownloadOpenBtn = "打开 / 下载",
        courseFilesCountLabel = { n -> "共 $n 个附件" },
        courseLabelBadge = "课程说明",
        coursePageBadge = "教学页面",
        courseForumBadge = "讨论区"
    )
)

val EnStrings = AppStrings(
    effectiveLanguage = EffectiveLanguage.EN,
    appTitle = "CampusFlow",
    appSubtitle = "Academic Todo & Calendar",
    navTasks = "Tasks",
    navCalendar = "Calendar",
    navSettings = "Settings",
    pendingSummary = { count -> "$count tasks remaining" },
    overdueCountLabel = { n -> "$n Overdue" },
    dueSoonCountLabel = { n -> "$n Due Soon" },
    completedCountLabel = { n -> "$n Done" },
    syncNowAction = "Refresh",
    toggleThemeAction = "Toggle Light/Dark Theme",
    addTaskAction = "Add Task",
    searchPlaceholder = "Search tasks, courses, or notes…",
    allCourses = "All Courses",
    allCategories = "All Categories",
    allSources = "All Sources",
    filterCompletionAll = "All Status",
    filterCompletionIncomplete = "Active",
    filterCompletionCompleted = "Completed",
    clearFilters = "Reset",
    categoryQuiz = "Quiz",
    categoryAssignment = "Assignment",
    categoryExam = "Exam",
    categoryOther = "Other",
    sourceMoodle = "Moodle",
    sourceManual = "Manual",
    dueLabelPrefix = "Due: ",
    datePendingLabel = "To be confirmed",
    overdueBadge = "Overdue",
    dueSoonBadge = "Due Soon",
    completedBadge = "Done",
    overdueByHours = { h -> "Overdue by ${h}h" },
    overdueByDays = { d -> "Overdue by ${d}d" },
    dueInMinutes = { m -> "In ${m}m" },
    dueInHours = { h -> "In ${h}h" },
    dueInDays = { d -> "In ${d}d" },
    emptyTasksTitle = "No tasks yet",
    emptyTasksBody = "Tap + to add a task, or sign in to Moodle in Settings.",
    calendarTitle = "Course Calendar",
    calendarSubtitle = "Tap any day or week to see teacher uploads and due homework",
    calendarDayMode = "Day",
    calendarWeekMode = "Week",
    calendarTodayBtn = "Today",
    calendarWeekLabel = { w -> "W$w" },
    calendarWeekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
    calendarTeacherUploadsTitle = "Teacher Uploads & Materials",
    calendarDueTasksTitle = "Due Homework & Exams",
    calendarNoUploadsInRange = "No teacher uploads in this period",
    calendarNoDueInRange = "No assignments or exams due in this period",
    calendarUploadedAtPrefix = "Uploaded: ",
    calendarSummaryBadge = { due, uploads -> "$due due · $uploads uploads" },
    calendarLegendUpload = "Uploads",
    calendarLegendHomework = "Due",
    openOriginalSourceTitle = "Task Details & Source",
    taskNotesLabel = "Notes",
    courseLabel = "Course",
    openMoodleActivity = "Open Moodle Activity",
    editManualTask = "Edit Task",
    deleteTask = "Delete Task",
    markComplete = "Mark as Completed",
    markIncomplete = "Mark as Active",
    linkOpenHint = "Unable to open this link in your device browser.",
    alarmReminderTitle = "Phone Clock Alarm Reminder",
    alarmReminderPendingHint = "Due date is pending. Set a specific due date to schedule an alarm in your Clock app.",
    alarmPresetLabel = { mins ->
        when {
            mins >= 1440 -> "${mins / 1440}d before"
            mins >= 60 && mins % 60 == 0 -> "${mins / 60}h before"
            else -> "${mins}m before"
        }
    },
    alarmCustomChip = "Custom",
    alarmCustomMinutesLabel = "Minutes before due (e.g. 45)",
    alarmScheduledPreview = { time -> "Alarm rings at: $time" },
    alarmPastWarning = "This reminder time is in the past. Choose a shorter lead time or adjust in Clock.",
    alarmSetClockBtn = "Set Alarm in Clock App",
    alarmClockUnavailableHint = "No Clock app found on this device to create an alarm.",
    alarmSetSuccessHint = { time -> "Opened Clock app to set $time alarm" },
    addManualTaskTitle = "New Personal Task",
    editManualTaskTitle = "Edit Task",
    taskTitleLabel = "What needs to be done",
    taskTitlePlaceholder = "e.g., Submit Data Structures Lab Report",
    taskCategoryLabel = "Category",
    taskCourseLabel = "Course (optional)",
    taskCoursePlaceholder = "e.g., CS 301 · Data Structures",
    taskDueDateLabel = "Due Date & Time",
    taskDatePendingSwitch = "Date unclear (mark as \"To be confirmed\")",
    pickDateButton = "Pick Date",
    pickTimeButton = "Pick Time",
    taskNotesInputLabel = "Notes (optional)",
    saveButton = "Save",
    cancelButton = "Cancel",
    syncCenterTitle = "Moodle Account & Sync",
    syncCenterSubtitle = "Connect school Moodle to sync due homework and teacher-uploaded materials",
    moodleCardTitle = "School Moodle Portal",
    moodleCardDesc = "Sync Quizzes, Assignments, Exams, and teacher-uploaded course files.",
    connectedStatus = "Connected",
    notConnectedStatus = "Not Connected",
    syncStateIdle = "Idle",
    syncStateSyncing = "Syncing…",
    syncStateSuccess = "Synced",
    syncStateError = "Sync Failed",
    lastSyncPrefix = "Last synced: ",
    neverSynced = "Never synced",
    syncedItemsSummary = { total, merged -> "$total synced · $merged merged" },
    errorPreservedHint = "Previous synced tasks and completion checkmarks are preserved.",
    configureMoodleBtn = "Connect / Sign In",
    syncMoodleBtn = "Sync Moodle Now",
    disconnectBtn = "Disconnect",
    autoSyncTitle = "Periodic Background Sync",
    autoSyncSubtitle = { hrs -> "Automatically refreshes every ${hrs}h when online" },
    intervalHoursLabel = { hrs -> "${hrs}h" },
    openAccountGuideBtn = "Moodle Setup Guide",
    moodleNotConfiguredToast = "Connect your Moodle account in Settings → Moodle Sync first",
    moodleUrlLabel = "School Moodle URL",
    moodleUrlPlaceholder = "https://moodle.university.edu",
    moodleAuthModeWeb = "Web Sign-In",
    moodleAuthModeToken = "Token",
    moodleAuthModeCreds = "Password",
    moodleWebLoginHint = "Enter your school Moodle URL to jump directly to your university login page (supports SSO / CAS / SAML) and capture your token.",
    moodleOpenWebLoginBtn = "Open Moodle to Sign In",
    moodleOpenBrowserSsoBtn = "Sign in via System Browser SSO",
    moodleExtractTokenBtn = "Signed in? Extract Security Key",
    moodleWebHintBanner = "Sign in below on your school portal. Tap the button if you aren't redirected automatically.",
    moodleTokenLabel = "Moodle Security Key (Token)",
    moodleUsernameLabel = "Student ID / Username",
    moodlePasswordLabel = "Password",
    moodleAuthorizeSave = "Verify & Save",
    syncSuccessToast = { src, fetched, merged -> "$src synced: $fetched items, $merged merged" },
    syncFailedToast = { src, reason -> "$src sync failed (list preserved): $reason" },
    settingsTitle = "Settings",
    languageSectionTitle = "App Language",
    languageFollowSystem = "Follow System",
    languageHint = "Falls back to Simplified Chinese for unsupported system locales. Moodle titles and manual tasks keep their original language.",
    styleSectionTitle = "Interface Style",
    styleMaterialTitle = "Android Material Design",
    styleMaterialDesc = "Crisp Material 3 surfaces, tonal elevation, and clean hierarchy",
    styleGlassTitle = "Frosted Glass",
    styleGlassDesc = "Balanced translucent frosted cards with subtle light edges",
    glassAutoAdjustTitle = "Auto-Adjust Glass Effect",
    glassAutoAdjustDesc = "Automatically tunes opacity and blur for your active theme",
    glassIntensityTitle = "Glass Intensity",
    glassIntensitySubtle = "Subtle",
    glassIntensityBalanced = "Balanced",
    glassIntensityFrosted = "Frosted",
    backgroundSectionTitle = "Background & Wallpaper",
    backgroundPresetAurora = "Aurora",
    backgroundPresetSunset = "Sunset",
    backgroundPresetForest = "Forest",
    backgroundPresetMidnight = "Midnight",
    backgroundPresetMinimal = "Minimal",
    backgroundPresetCustom = "Photo",
    pickBackgroundPhotoBtn = "Choose Photo from Gallery",
    resetBackgroundBtn = "Reset to Preset",
    backgroundDimTitle = "Wallpaper Readability Scrim",
    colorModeSectionTitle = "Color Mode",
    colorModeLight = "Light (White)",
    colorModeDark = "Dark (Black)",
    colorModeFollowSystem = "Follow System",
    colorPaletteSectionTitle = "Button & Control Palette",
    colorPaletteSectionDesc = "Changes accent colors for buttons, switches, chips, and tabs without altering wallpaper",
    colorPaletteAcademicTitle = "Academic Indigo",
    colorPaletteAcademicDesc = "Crisp cobalt blue and teal accents",
    colorPaletteMacaronTitle = "Macaron Pastel",
    colorPaletteMacaronDesc = "Strawberry rose, pistachio mint & apricot buttons",
    colorPaletteCustomTitle = "Custom Button Color",
    colorPaletteCustomDesc = "Pick a swatch, dial hue & brightness, or enter any #RRGGBB hex",
    customColorQuickPresetsLabel = "Quick Swatches",
    customColorHueLabel = "Hue",
    customColorBrightnessLabel = "Brightness",
    customColorHexLabel = "Hex Color (#RRGGBB)",
    customColorApplyBtn = "Apply",
    customColorPreviewBtn = "Button Preview",
    semesterCoursesTitle = "Current Semester Courses",
    semesterCoursesShortLabel = "Courses",
    semesterCoursesEntryHint = "Choose courses for this semester & hide other terms",
    semesterCoursesDesc = "Select courses for this semester; unchecked courses from other semesters stay hidden from tasks & calendar",
    semesterCoursesEmpty = "No courses found yet. Sync Moodle or add tasks with a course to filter by semester.",
    semesterCoursesSelectedSummary = { selected, total -> "$selected / $total selected" },
    semesterCoursesSelectAll = "Show All",
    cornerRadiusTitle = "Uniform Corner Curvature",
    cornerRadiusDesc = "Applies the exact same corner radius to all cards, dialogs, pills, and buttons",
    cornerSharp = "Crisp",
    cornerBalanced = "Balanced",
    cornerPill = "Soft",
    collapseNavTitle = "Shrink Bottom Bar on Scroll",
    collapseNavDesc = "Smoothly shrinks the 3 navigation buttons into a bottom-right capsule when scrolling down",
    guideSectionTitle = "Moodle Account Setup Guide",
    guideSectionDesc = "Step-by-step instructions for connecting University Moodle",
    checklistSectionTitle = "Checklist & Urgency",
    dueSoonWindowTitle = "\"Due Soon\" Alert Window",
    dueSoonWindowDesc = { hrs -> "Highlight tasks due within the next ${hrs}h" },
    hideCompletedTitle = "Hide Completed Tasks",
    hideCompletedDesc = "Keep completed tasks tucked out of the default list view",
    compactModeTitle = "Compact List Density",
    compactModeDesc = "Tighten card padding and spacing to display more tasks on screen",
    notesPreviewTitle = "Show Task Notes Preview",
    notesPreviewDesc = "Display a one-line preview of notes directly on task cards",
    syncSettingsSectionTitle = "Sync Network Preferences",
    wifiOnlySyncTitle = "Background Sync on Wi-Fi Only",
    wifiOnlySyncDesc = "Conserve mobile data by running periodic sync only on unmetered Wi-Fi",
    dataSectionTitle = "Data & About",
    storageStatsSummary = { active, done -> "$active active · $done completed stored locally" },
    clearCompletedBtn = "Clear Completed Tasks",
    clearCompletedConfirmTitle = "Clear Completed Tasks",
    clearCompletedConfirmBody = { count -> "Delete $count completed tasks from local storage? Active tasks remain untouched." },
    clearCompletedToast = { count -> "Cleared $count completed tasks" },
    appVersionLabel = "CampusFlow v1.0 · Local-first storage",
    guideScreenTitle = "Moodle Account Setup Guide",
    guideMoodleHeading = "1. Connecting University Moodle",
    guideMoodleSteps = listOf(
        "1. In Settings → Moodle Account & Sync, tap Connect / Sign In, enter your school Moodle URL, and tap Open Moodle to Sign In.",
        "2. Sign in on your school's official portal (supports university SSO / CAS / SAML); CampusFlow automatically captures your session token.",
        "3. If your school disables mobile app redirect, tap Extract Security Key after signing in to retrieve your token.",
        "4. CampusFlow syncs assignments, quizzes, exams, and teacher-uploaded course materials into your Tasks and Calendar."
    ),
    guidePrivacyHeading = "2. Local Storage & Resilience",
    guidePrivacyBody = "All tasks, course material caches, completion checkmarks, theme styles, wallpapers, and language choices are stored locally in Room & DataStore. Failed syncs display diagnostics while keeping your last synced checklist intact.",
    backLabel = "Back",
    widgetUpcomingTitle = "Upcoming Tasks",
    widgetPendingBadge = { n -> "$n Left" },
    widgetEmptyTasksTitle = "All caught up!",
    widgetEmptyTasksBody = "Tap + to add a task or sync Moodle",
    widgetCountdownTitle = "DDL Countdown",
    widgetCountdownNoDueTitle = "No urgent deadlines",
    widgetCountdownNoDueSubtitle = "Tap + to add a task or open CampusFlow",
    widgetCountdownStatsLine = { pending, soon, overdue -> "Left $pending · Soon $soon · Late $overdue" },
    widgetTodayTitle = "Today & Uploads",
    widgetTodayDateSubtitle = { date, week -> "$date · W$week" },
    widgetTodayMaterialBadge = "Material",
    widgetTodayEmptyTitle = "Nothing due today",
    widgetTodayEmptyBody = "Tap Calendar to browse weekly uploads",
    coursePortal = CoursePortalStrings(
        navCourses = "Courses",
        showCoursesTabTitle = "Show Courses Tab in Bottom Bar",
        showCoursesTabDesc = "Swipeable 4th tab when on; keeps 3 tabs with a floating Courses button on Tasks when off",
        coursesPortalTitle = "Semester Courses",
        coursesPortalSubtitle = "Tap any course to open a native Moodle hub with announcements, weekly topics & files",
        coursesManageSemesterBtn = "Manage Courses",
        coursesEmptyTitle = "No semester courses yet",
        coursesEmptyBody = "Connect and sync your school Moodle to browse all enrolled courses here.",
        coursesHiddenEmptyTitle = "All courses are currently hidden",
        coursesHiddenEmptyBody = "All courses were unchecked in Current Semester Courses. Tap below to restore them.",
        coursesStatsAnnouncements = { n -> "$n Notices" },
        coursesStatsSections = { n -> "$n Sections" },
        coursesStatsMaterials = { n -> "$n Files" },
        coursesStatsPendingTasks = { n -> "$n Due" },
        coursesLatestNoticePrefix = "Latest: ",
        courseOpenOriginalWebBtn = "Moodle Web",
        courseFilterAll = "All",
        courseFilterAnnouncements = "Notices & Forum",
        courseFilterMaterials = "Materials",
        courseFilterTasks = "Tasks & Quizzes",
        courseExpandAllBtn = "Expand All",
        courseCollapseAllBtn = "Collapse All",
        courseAnnouncementsHeader = "Announcements & Latest Forum Posts",
        coursePinnedBadge = "Pinned",
        courseAnnouncementBadge = "Announcement",
        courseNoAnnouncementsHint = "No forum posts synced yet; tap Moodle Web above to view the course forum online.",
        courseOpenPostInWeb = "View Post in Moodle",
        courseSectionsEmptyHint = "No detailed sections synced yet. Tap Refresh above or open the original Moodle course page.",
        courseReadFullPageBtn = "Read Full Page",
        courseDownloadOpenBtn = "Open / Download",
        courseFilesCountLabel = { n -> "$n files" },
        courseLabelBadge = "Note",
        coursePageBadge = "Page",
        courseForumBadge = "Forum"
    )
)

fun stringsFor(language: EffectiveLanguage): AppStrings = when (language) {
    EffectiveLanguage.ZH_CN -> ZhCnStrings
    EffectiveLanguage.ZH_TW -> ZhTwStrings
    EffectiveLanguage.EN -> EnStrings
    EffectiveLanguage.JA -> JaStrings
    EffectiveLanguage.KO -> KoStrings
    EffectiveLanguage.ES -> EsStrings
    EffectiveLanguage.FR -> FrStrings
    EffectiveLanguage.DE -> DeStrings
}

val LocalAppStrings = staticCompositionLocalOf { ZhCnStrings }
