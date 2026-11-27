package com.example.data.remote

import com.example.data.model.CourseMaterialEntity
import com.example.data.model.MoodleCourseAttachment
import com.example.data.model.MoodleCourseEntity
import com.example.data.model.MoodleCourseItemEntity
import com.example.data.model.MoodleCourseSectionEntity
import com.example.data.model.MoodleForumPostEntity
import com.example.data.model.TaskCategory
import com.example.data.model.TodoTaskEntity
import com.example.domain.formatCourseDisplayLabel
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

data class MoodleCoursePortalParsed(
    val course: MoodleCourseEntity,
    val sections: List<MoodleCourseSectionEntity>,
    val items: List<MoodleCourseItemEntity>,
    val forumPosts: List<MoodleForumPostEntity>
)

data class MoodleFetchResult(
    val accountLabel: String,
    val tasks: List<TodoTaskEntity>,
    val materials: List<CourseMaterialEntity> = emptyList(),
    val courses: List<String> = emptyList(),
    val coursePortals: List<MoodleCourseEntity> = emptyList(),
    val courseSections: List<MoodleCourseSectionEntity> = emptyList(),
    val courseItems: List<MoodleCourseItemEntity> = emptyList(),
    val forumPosts: List<MoodleForumPostEntity> = emptyList()
)

class MoodleApiClient(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    suspend fun requestTokenWithCredentials(
        baseUrl: String,
        username: String,
        password: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeHttpsUrl(baseUrl)
            val endpoint = "$cleanBase/login/token.php"
            val body = FormBody.Builder()
                .add("username", username.trim())
                .add("password", password)
                .add("service", "moodle_mobile_app")
                .build()
            val request = Request.Builder().url(endpoint).post(body).build()
            okHttpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IOException("HTTP ${resp.code}: ${resp.message}")
                }
                if (!raw.trimStart().startsWith("{")) {
                    throw IllegalStateException("School Moodle returned an HTML page (SSO/CAS required). Please use the Web Login flow.")
                }
                val parsed = moshi.adapter(MoodleTokenResponse::class.java).fromJson(raw)
                val token = parsed?.token
                if (token.isNullOrBlank()) {
                    throw IllegalStateException(parsed?.error ?: "Moodle authentication failed")
                }
                token
            }
        }
    }

    suspend fun fetchMoodleTasks(
        baseUrl: String,
        token: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<MoodleFetchResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeHttpsUrl(baseUrl)
            val siteInfo = callMoodleFunction(
                cleanBase,
                token,
                "core_webservice_get_site_info",
                emptyMap()
            ).let { raw ->
                checkMoodleError(raw)
                moshi.adapter(MoodleSiteInfoResponse::class.java).fromJson(raw)
                    ?: throw IOException("Invalid Moodle site info response")
            }

            val userId = siteInfo.userid ?: 0L
            val accountLabel = siteInfo.fullname?.takeIf { it.isNotBlank() }
                ?: siteInfo.username?.takeIf { it.isNotBlank() }
                ?: siteInfo.sitename
                ?: cleanBase

            val rawCourses = if (userId > 0L) {
                runCatching {
                    val coursesRaw = callMoodleFunction(
                        cleanBase,
                        token,
                        "core_enrol_get_users_courses",
                        mapOf("userid" to userId.toString())
                    )
                    checkMoodleError(coursesRaw)
                    val listType = Types.newParameterizedType(List::class.java, MoodleCourseDto::class.java)
                    moshi.adapter<List<MoodleCourseDto>>(listType).fromJson(coursesRaw).orEmpty()
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            val nowSec = nowMillis / 1000L
            val courses = rawCourses.sortedWith(
                compareByDescending<MoodleCourseDto> { it.hidden != true }
                    .thenByDescending { c ->
                        val end = c.enddate ?: 0L
                        end == 0L || end >= nowSec - TimeUnit.DAYS.toSeconds(30)
                    }
                    .thenByDescending { maxOf(it.startdate ?: 0L, it.timemodified ?: 0L) }
            )
            val courseMap = courses.associateBy { it.id }

            // Fetch activity completion ("Mark as done" / automatic completion) for enrolled courses
            val completedCmIds = mutableMapOf<Long, Long?>()
            if (userId > 0L && courses.isNotEmpty()) {
                val completionAdapter = moshi.adapter(MoodleCompletionResponse::class.java)
                courses.take(20).forEach { course ->
                    runCatching {
                        val rawComp = callMoodleFunction(
                            cleanBase,
                            token,
                            "core_completion_get_activities_completion_status",
                            mapOf(
                                "courseid" to course.id.toString(),
                                "userid" to userId.toString()
                            )
                        )
                        checkMoodleError(rawComp)
                        completionAdapter.fromJson(rawComp)?.statuses.orEmpty().forEach { status ->
                            if (isMoodleCompletionDone(status.state)) {
                                completedCmIds[status.cmid] = status.timecompleted?.takeIf { it > 0L }?.times(1000L)
                            }
                        }
                    }
                }
            }

            val collected = linkedMapOf<String, TodoTaskEntity>()

            // 1. Action events (covers Calendar action items, quizzes, assignments, exams)
            val fromSec = ((nowMillis - TimeUnit.DAYS.toMillis(14)) / 1000L).toString()
            val toSec = ((nowMillis + TimeUnit.DAYS.toMillis(90)) / 1000L).toString()
            val eventsRaw = callMoodleFunction(
                cleanBase,
                token,
                "core_calendar_get_action_events_by_timesort",
                mapOf(
                    "timesortfrom" to fromSec,
                    "timesortto" to toSec,
                    "limitnum" to "50"
                )
            )
            checkMoodleError(eventsRaw)
            val eventsResp = moshi.adapter(MoodleActionEventsResponse::class.java).fromJson(eventsRaw)
            eventsResp?.events.orEmpty().forEach { ev ->
                val title = (ev.activityname?.takeIf { it.isNotBlank() } ?: ev.name.orEmpty()).trim()
                if (title.isNotBlank()) {
                    val courseName = ev.course?.fullname ?: ev.course?.shortname
                    val courseCode = ev.course?.shortname
                    val dueSec = ev.timesort ?: ev.timestart
                    val dueMillis = dueSec?.takeIf { it > 0L }?.times(1000L)
                    val category = classifyMoodleCategory(ev.modulename, title, ev.eventtype)
                    val moodleId = "ev_${ev.id}"
                    val activityUrl = ev.url?.takeIf { it.isNotBlank() }
                        ?: "$cleanBase/calendar/view.php?view=day"
                    val cmid = ev.cmid ?: extractCmIdFromUrl(activityUrl)
                    val isDoneByCompletion = cmid != null && completedCmIds.containsKey(cmid)
                    val isDoneByAction = ev.action?.actionable == false
                    val isCompleted = isDoneByCompletion || isDoneByAction
                    val completedAt = if (isCompleted) {
                        cmid?.let { completedCmIds[it] } ?: nowMillis
                    } else {
                        null
                    }
                    collected[moodleId] = TodoTaskEntity(
                        id = "moodle_$moodleId",
                        title = title,
                        category = category,
                        courseName = courseName,
                        courseCode = courseCode,
                        dueEpochMillis = dueMillis,
                        isDatePending = dueMillis == null,
                        isCompleted = isCompleted,
                        completedAtMillis = completedAt,
                        hasMoodleSource = true,
                        moodleEventId = moodleId,
                        moodleUrl = activityUrl,
                        moodleModuleType = ev.modulename,
                        notes = stripHtml(ev.description),
                        dedupKey = buildDedupKey(courseCode ?: courseName, title)
                    )
                }
            }

            // 2. Assignments per enrolled course
            if (courses.isNotEmpty()) {
                runCatching {
                    val params = mutableMapOf<String, String>()
                    courses.forEachIndexed { idx, course ->
                        params["courseids[$idx]"] = course.id.toString()
                    }
                    val assignRaw = callMoodleFunction(cleanBase, token, "mod_assign_get_assignments", params)
                    checkMoodleError(assignRaw)
                    val assignResp = moshi.adapter(MoodleAssignmentsResponse::class.java).fromJson(assignRaw)
                    val subAdapter = moshi.adapter(MoodleSubmissionStatusResponse::class.java)
                    var submissionCheckCount = 0

                    assignResp?.courses.orEmpty().forEach { c ->
                        c.assignments.forEach { a ->
                            val title = a.name?.trim().orEmpty()
                            val dueMillis = a.duedate?.takeIf { it > 0L }?.times(1000L)
                            if (title.isNotBlank() && (dueMillis == null || dueMillis >= nowMillis - TimeUnit.DAYS.toMillis(30))) {
                                val key = "assign_${a.id}"
                                val cmUrl = a.cmid?.let { "$cleanBase/mod/assign/view.php?id=$it" }
                                    ?: "$cleanBase/course/view.php?id=${c.id}"
                                val dedup = buildDedupKey(c.shortname ?: c.fullname, title)
                                val existingEntry = collected.entries.firstOrNull { (_, v) ->
                                    v.dedupKey == dedup || (a.cmid != null && extractCmIdFromUrl(v.moodleUrl) == a.cmid)
                                }

                                var isCompleted = a.cmid != null && completedCmIds.containsKey(a.cmid)
                                var completedAt = a.cmid?.let { completedCmIds[it] }

                                if (!isCompleted && userId > 0L && submissionCheckCount < 20) {
                                    submissionCheckCount++
                                    runCatching {
                                        val subRaw = callMoodleFunction(
                                            cleanBase,
                                            token,
                                            "mod_assign_get_submission_status",
                                            mapOf(
                                                "assignid" to a.id.toString(),
                                                "userid" to userId.toString()
                                            )
                                        )
                                        checkMoodleError(subRaw)
                                        val sub = subAdapter.fromJson(subRaw)?.lastattempt?.submission
                                        if (sub?.status.equals("submitted", ignoreCase = true)) {
                                            isCompleted = true
                                            completedAt = sub?.timemodified?.takeIf { it > 0L }?.times(1000L) ?: nowMillis
                                        }
                                    }
                                }

                                if (existingEntry != null) {
                                    if (isCompleted && !existingEntry.value.isCompleted) {
                                        collected[existingEntry.key] = existingEntry.value.copy(
                                            isCompleted = true,
                                            completedAtMillis = existingEntry.value.completedAtMillis ?: completedAt ?: nowMillis
                                        )
                                    }
                                } else {
                                    collected[key] = TodoTaskEntity(
                                        id = "moodle_$key",
                                        title = title,
                                        category = classifyMoodleCategory("assign", title, null),
                                        courseName = c.fullname ?: c.shortname,
                                        courseCode = c.shortname,
                                        dueEpochMillis = dueMillis,
                                        isDatePending = dueMillis == null,
                                        isCompleted = isCompleted,
                                        completedAtMillis = if (isCompleted) (completedAt ?: nowMillis) else null,
                                        hasMoodleSource = true,
                                        moodleEventId = key,
                                        moodleUrl = cmUrl,
                                        moodleModuleType = "assign",
                                        notes = stripHtml(a.intro),
                                        dedupKey = dedup
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Quizzes per enrolled course
                runCatching {
                    val params = mutableMapOf<String, String>()
                    courses.forEachIndexed { idx, course ->
                        params["courseids[$idx]"] = course.id.toString()
                    }
                    val quizRaw = callMoodleFunction(cleanBase, token, "mod_quiz_get_quizzes_by_courses", params)
                    checkMoodleError(quizRaw)
                    val quizResp = moshi.adapter(MoodleQuizzesResponse::class.java).fromJson(quizRaw)
                    quizResp?.quizzes.orEmpty().forEach { q ->
                        val title = q.name?.trim().orEmpty()
                        val dueMillis = q.timeclose?.takeIf { it > 0L }?.times(1000L)
                        if (title.isNotBlank() && (dueMillis == null || dueMillis >= nowMillis - TimeUnit.DAYS.toMillis(30))) {
                            val key = "quiz_${q.id}"
                            val course = q.course?.let { courseMap[it] }
                            val cmUrl = q.coursemodule?.let { "$cleanBase/mod/quiz/view.php?id=$it" }
                                ?: "$cleanBase/course/view.php?id=${q.course ?: 0}"
                            val dedup = buildDedupKey(course?.shortname ?: course?.fullname, title)
                            val isCompleted = q.coursemodule != null && completedCmIds.containsKey(q.coursemodule)
                            val completedAt = q.coursemodule?.let { completedCmIds[it] }
                            val existingEntry = collected.entries.firstOrNull { (_, v) ->
                                v.dedupKey == dedup || (q.coursemodule != null && extractCmIdFromUrl(v.moodleUrl) == q.coursemodule)
                            }
                            if (existingEntry != null) {
                                if (isCompleted && !existingEntry.value.isCompleted) {
                                    collected[existingEntry.key] = existingEntry.value.copy(
                                        isCompleted = true,
                                        completedAtMillis = existingEntry.value.completedAtMillis ?: completedAt ?: nowMillis
                                    )
                                }
                            } else {
                                collected[key] = TodoTaskEntity(
                                    id = "moodle_$key",
                                    title = title,
                                    category = classifyMoodleCategory("quiz", title, null),
                                    courseName = course?.fullname ?: course?.shortname,
                                    courseCode = course?.shortname,
                                    dueEpochMillis = dueMillis,
                                    isDatePending = dueMillis == null,
                                    isCompleted = isCompleted,
                                    completedAtMillis = if (isCompleted) (completedAt ?: nowMillis) else null,
                                    hasMoodleSource = true,
                                    moodleEventId = key,
                                    moodleUrl = cmUrl,
                                    moodleModuleType = "quiz",
                                    notes = stripHtml(q.intro),
                                    dedupKey = dedup
                                )
                            }
                        }
                    }
                }
            }

            // 4. Fetch Moodle Pages & Forums (best-effort; skipped gracefully if school restricts API)
            val pagesByCmId = mutableMapOf<Long, MoodlePageDto>()
            val forumsByCourseId = mutableMapOf<Long, List<MoodleForumDto>>()
            val discussionsByForumId = mutableMapOf<Long, List<MoodleForumDiscussionDto>>()

            if (courses.isNotEmpty()) {
                val courseIdsParams = mutableMapOf<String, String>()
                courses.take(20).forEachIndexed { idx, course ->
                    courseIdsParams["courseids[$idx]"] = course.id.toString()
                }

                runCatching {
                    val pagesRaw = callMoodleFunction(cleanBase, token, "mod_page_get_pages_by_courses", courseIdsParams)
                    checkMoodleError(pagesRaw)
                    val pagesResp = moshi.adapter(MoodlePagesResponse::class.java).fromJson(pagesRaw)
                    pagesResp?.pages.orEmpty().forEach { p ->
                        p.coursemodule?.let { cmid -> pagesByCmId[cmid] = p }
                    }
                }

                runCatching {
                    val forumsRaw = callMoodleFunction(cleanBase, token, "mod_forum_get_forums_by_courses", courseIdsParams)
                    checkMoodleError(forumsRaw)
                    val forumListType = Types.newParameterizedType(List::class.java, MoodleForumDto::class.java)
                    val forums = moshi.adapter<List<MoodleForumDto>>(forumListType).fromJson(forumsRaw).orEmpty()
                    forumsByCourseId.putAll(forums.groupBy { it.course ?: 0L })

                    val prioritizedForums = forums
                        .sortedByDescending { isAnnouncementForumDto(it) }
                        .take(24)
                    val discAdapter = moshi.adapter(MoodleForumDiscussionsResponse::class.java)
                    prioritizedForums.forEach { forum ->
                        runCatching {
                            val discRaw = callMoodleFunction(
                                cleanBase,
                                token,
                                "mod_forum_get_forum_discussions",
                                mapOf(
                                    "forumid" to forum.id.toString(),
                                    "perpage" to "10"
                                )
                            )
                            checkMoodleError(discRaw)
                            val discussions = discAdapter.fromJson(discRaw)?.discussions.orEmpty()
                            if (discussions.isNotEmpty()) {
                                discussionsByForumId[forum.id] = discussions
                            }
                        }
                    }
                }
            }

            // 5. Teacher-uploaded course materials & full course portal structure (core_course_get_contents)
            val collectedMaterials = mutableListOf<CourseMaterialEntity>()
            val collectedPortals = mutableListOf<MoodleCourseEntity>()
            val collectedSections = mutableListOf<MoodleCourseSectionEntity>()
            val collectedItems = mutableListOf<MoodleCourseItemEntity>()
            val collectedPosts = mutableListOf<MoodleForumPostEntity>()

            val tasksByCmId = mutableMapOf<Long, TodoTaskEntity>()
            collected.values.forEach { task ->
                extractCmIdFromUrl(task.moodleUrl)?.let { cm ->
                    tasksByCmId.putIfAbsent(cm, task)
                }
            }

            if (courses.isNotEmpty()) {
                val sectionListType = Types.newParameterizedType(List::class.java, MoodleCourseSectionDto::class.java)
                val sectionAdapter = moshi.adapter<List<MoodleCourseSectionDto>>(sectionListType)
                courses.take(20).forEach { course ->
                    val sections = runCatching {
                        val contentsRaw = callMoodleFunction(
                            cleanBase,
                            token,
                            "core_course_get_contents",
                            mapOf("courseid" to course.id.toString())
                        )
                        checkMoodleError(contentsRaw)
                        sectionAdapter.fromJson(contentsRaw).orEmpty()
                    }.getOrDefault(emptyList())

                    if (sections.isNotEmpty()) {
                        collectedMaterials += extractCourseMaterials(
                            baseUrl = cleanBase,
                            course = course,
                            sections = sections,
                            nowMillis = nowMillis
                        )
                    }

                    val parsedPortal = extractCoursePortalData(
                        baseUrl = cleanBase,
                        course = course,
                        sections = sections,
                        forums = forumsByCourseId[course.id].orEmpty(),
                        discussionsByForumId = discussionsByForumId,
                        pagesByCourseModuleId = pagesByCmId,
                        tasksByCmId = tasksByCmId,
                        allCourseTasks = collected.values.toList(),
                        nowMillis = nowMillis
                    )
                    collectedPortals += parsedPortal.course
                    collectedSections += parsedPortal.sections
                    collectedItems += parsedPortal.items
                    collectedPosts += parsedPortal.forumPosts
                }
            }

            MoodleFetchResult(
                accountLabel = accountLabel,
                tasks = collected.values.toList(),
                materials = collectedMaterials.distinctBy { it.id },
                courses = courses.mapNotNull { formatCourseDisplayLabel(it.shortname, it.fullname) }.distinct(),
                coursePortals = collectedPortals.distinctBy { it.courseKey.lowercase() },
                courseSections = collectedSections.distinctBy { it.id },
                courseItems = collectedItems.distinctBy { it.id },
                forumPosts = collectedPosts.distinctBy { it.id }
            )
        }
    }

    private fun callMoodleFunction(
        baseUrl: String,
        token: String,
        wsFunction: String,
        params: Map<String, String>
    ): String {
        val urlBuilder = "$baseUrl/webservice/rest/server.php".toHttpUrlOrNull()?.newBuilder()
            ?: throw IllegalArgumentException("Invalid Moodle URL: $baseUrl")
        urlBuilder.addQueryParameter("wstoken", token)
        urlBuilder.addQueryParameter("wsfunction", wsFunction)
        urlBuilder.addQueryParameter("moodlewsrestformat", "json")
        params.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }

        val request = Request.Builder().url(urlBuilder.build()).get().build()
        okHttpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException("HTTP ${resp.code}: ${resp.message}")
            }
            return raw
        }
    }

    private fun checkMoodleError(rawJson: String) {
        if (rawJson.trimStart().startsWith("{")) {
            val err = runCatching {
                moshi.adapter(MoodleErrorPayload::class.java).fromJson(rawJson)
            }.getOrNull()
            if (err != null && (!err.exception.isNullOrBlank() || !err.errorcode.isNullOrBlank())) {
                throw IllegalStateException(err.message ?: err.exception ?: "Moodle API error")
            }
        }
    }

    companion object {
        private val companionMoshi: Moshi by lazy {
            Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        }

        private val attachmentsListType =
            Types.newParameterizedType(List::class.java, MoodleCourseAttachment::class.java)

        private val MATERIAL_MODULE_TYPES = setOf(
            "resource",
            "folder",
            "url",
            "page",
            "book",
            "forum",
            "lesson",
            "lti",
            "glossary",
            "imscp"
        )

        fun encodeAttachments(attachments: List<MoodleCourseAttachment>): String? {
            if (attachments.isEmpty()) return null
            return runCatching {
                companionMoshi.adapter<List<MoodleCourseAttachment>>(attachmentsListType).toJson(attachments)
            }.getOrNull()
        }

        fun decodeAttachments(json: String?): List<MoodleCourseAttachment> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                companionMoshi.adapter<List<MoodleCourseAttachment>>(attachmentsListType).fromJson(json).orEmpty()
            }.getOrDefault(emptyList())
        }

        fun isAnnouncementForumDto(forum: MoodleForumDto): Boolean {
            if (forum.type.equals("news", ignoreCase = true)) return true
            val name = forum.name.orEmpty().lowercase()
            return name.contains("announcement") ||
                name.contains("news") ||
                name.contains("公告") ||
                name.contains("通知")
        }

        fun buildAuthenticatedMoodleUrl(
            rawUrl: String?,
            baseUrl: String?,
            token: String?
        ): String? {
            val trimmed = rawUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
            val tok = token?.trim()?.takeIf { it.isNotBlank() } ?: return trimmed
            val parsed = trimmed.toHttpUrlOrNull() ?: return trimmed
            if (!parsed.queryParameter("token").isNullOrBlank()) return trimmed

            val lowerPath = parsed.encodedPath.lowercase()
            val isPluginFile = lowerPath.contains("pluginfile.php")
            if (!isPluginFile) return trimmed

            val baseHost = baseUrl?.trim()?.takeIf { it.isNotBlank() }?.toHttpUrlOrNull()?.host
            if (baseHost != null && !parsed.host.equals(baseHost, ignoreCase = true)) {
                return trimmed
            }

            val finalUrl = if (lowerPath.contains("/pluginfile.php") && !lowerPath.contains("/webservice/pluginfile.php")) {
                val newPath = parsed.encodedPath.replaceFirst(Regex("(?i)/pluginfile\\.php"), "/webservice/pluginfile.php")
                parsed.newBuilder()
                    .encodedPath(newPath)
                    .addQueryParameter("token", tok)
                    .build()
            } else {
                parsed.newBuilder()
                    .addQueryParameter("token", tok)
                    .build()
            }
            return finalUrl.toString()
        }

        fun extractCoursePortalData(
            baseUrl: String,
            course: MoodleCourseDto,
            sections: List<MoodleCourseSectionDto>,
            forums: List<MoodleForumDto> = emptyList(),
            discussionsByForumId: Map<Long, List<MoodleForumDiscussionDto>> = emptyMap(),
            pagesByCourseModuleId: Map<Long, MoodlePageDto> = emptyMap(),
            tasksByCmId: Map<Long, TodoTaskEntity> = emptyMap(),
            allCourseTasks: List<TodoTaskEntity> = emptyList(),
            nowMillis: Long = System.currentTimeMillis()
        ): MoodleCoursePortalParsed {
            val cleanBase = baseUrl.trimEnd('/')
            val courseKey = formatCourseDisplayLabel(course.shortname, course.fullname)
                ?: course.fullname?.trim()?.takeIf { it.isNotBlank() }
                ?: course.shortname?.trim()?.takeIf { it.isNotBlank() }
                ?: "Course ${course.id}"
            val fullName = course.fullname?.trim()?.takeIf { it.isNotBlank() }
                ?: course.shortname?.trim()?.takeIf { it.isNotBlank() }
                ?: courseKey

            val courseEntity = MoodleCourseEntity(
                courseKey = courseKey,
                moodleCourseId = course.id,
                shortName = course.shortname?.trim()?.takeIf { it.isNotBlank() },
                fullName = fullName,
                summaryText = formatRichHtmlToReadableText(course.summary),
                courseUrl = "$cleanBase/course/view.php?id=${course.id}",
                startDateMillis = course.startdate?.takeIf { it > 0L }?.let { toEpochMillis(it) },
                endDateMillis = course.enddate?.takeIf { it > 0L }?.let { toEpochMillis(it) },
                syncedAtMillis = nowMillis
            )

            val sectionEntities = mutableListOf<MoodleCourseSectionEntity>()
            val itemEntities = mutableListOf<MoodleCourseItemEntity>()

            sections.forEachIndexed { listIdx, sec ->
                if (sec.visible == 0) return@forEachIndexed
                val sectionIdx = sec.section ?: listIdx
                val defaultTitle = if (sectionIdx == 0) "General" else "Section $sectionIdx"
                val secTitle = sec.name?.trim()?.takeIf { it.isNotBlank() } ?: defaultTitle
                val secSummary = formatRichHtmlToReadableText(sec.summary)
                val sectionEntityId = "sec_${course.id}_${sec.id.takeIf { it > 0L } ?: sectionIdx}"

                sectionEntities += MoodleCourseSectionEntity(
                    id = sectionEntityId,
                    courseKey = courseKey,
                    moodleCourseId = course.id,
                    sectionIndex = sectionIdx,
                    title = secTitle,
                    summaryText = secSummary,
                    syncedAtMillis = nowMillis
                )

                sec.modules.forEachIndexed { modOrder, mod ->
                    if (mod.visible == 0) return@forEachIndexed
                    val modType = mod.modname?.lowercase()?.trim()?.ifBlank { "resource" } ?: "resource"
                    val formattedDesc = formatRichHtmlToReadableText(mod.description)
                    val matchedPage = pagesByCourseModuleId[mod.id]
                    val pageContent = matchedPage?.let { page ->
                        val introTxt = formatRichHtmlToReadableText(page.intro)
                        val bodyTxt = formatRichHtmlToReadableText(page.content)
                        listOfNotNull(introTxt, bodyTxt).distinct().joinToString("\n\n").takeIf { it.isNotBlank() }
                    } ?: if (modType == "page") formattedDesc else null

                    val fallbackTitleFromDesc = formattedDesc
                        ?.lineSequence()
                        ?.firstOrNull { it.isNotBlank() }
                        ?.take(64)
                    val primaryContent = mod.contents.firstOrNull { !it.filename.isNullOrBlank() }
                        ?: mod.contents.firstOrNull()
                    val title = mod.name?.trim()?.takeIf { it.isNotBlank() }
                        ?: primaryContent?.filename?.trim()?.takeIf { it.isNotBlank() }
                        ?: fallbackTitleFromDesc
                        ?: modType.replaceFirstChar { it.uppercase() }

                    val attachments = mod.contents.mapNotNull { c ->
                        val fname = c.filename?.trim()?.takeIf { it.isNotBlank() }
                            ?: c.fileurl?.substringAfterLast('/')?.substringBefore('?')?.takeIf { it.isNotBlank() }
                            ?: return@mapNotNull null
                        val tsSec = c.timecreated?.takeIf { it > 0L } ?: c.timemodified?.takeIf { it > 0L }
                        MoodleCourseAttachment(
                            fileName = fname,
                            fileUrl = c.fileurl?.takeIf { it.isNotBlank() },
                            fileSizeBytes = c.filesize?.takeIf { it > 0L },
                            mimeType = c.mimetype?.takeIf { it.isNotBlank() },
                            uploadedAtMillis = tsSec?.let { toEpochMillis(it) }
                        )
                    }

                    val contentTimestampSec = mod.contents.mapNotNull { c ->
                        c.timecreated?.takeIf { it > 0L } ?: c.timemodified?.takeIf { it > 0L }
                    }.maxOrNull()
                    val contentsInfoSec = mod.contentsinfo?.lastmodified?.takeIf { it > 0L }
                    val moduleOwnSec = mod.timecreated?.takeIf { it > 0L }
                        ?: mod.timemodified?.takeIf { it > 0L }
                        ?: matchedPage?.timemodified?.takeIf { it > 0L }
                    val moduleDateTimestampSec = mod.dates
                        .firstOrNull { (it.timestamp ?: 0L) > 0L && !it.label.orEmpty().contains("due", ignoreCase = true) }
                        ?.timestamp
                    val rawPosted = contentTimestampSec ?: contentsInfoSec ?: moduleOwnSec ?: moduleDateTimestampSec
                    val postedAtMillis = rawPosted?.let { toEpochMillis(it) }

                    val moduleDueSec = mod.dates
                        .firstOrNull { (it.timestamp ?: 0L) > 0L && it.label.orEmpty().let { lbl -> lbl.contains("due", true) || lbl.contains("close", true) || lbl.contains("截止") } }
                        ?.timestamp

                    val linkedTask = tasksByCmId[mod.id]
                        ?: allCourseTasks.firstOrNull { t ->
                            val tCourse = formatCourseDisplayLabel(t.courseCode, t.courseName)
                            (tCourse.equals(courseKey, ignoreCase = true) || t.courseCode.equals(course.shortname, ignoreCase = true)) &&
                                t.title.equals(title, ignoreCase = true)
                        }

                    val primaryFileUrl = primaryContent?.fileurl?.takeIf { it.isNotBlank() }
                    val cleanUrl = mod.url?.takeIf { it.isNotBlank() }
                        ?: primaryFileUrl
                        ?: if (modType == "label") null else "$cleanBase/course/view.php?id=${course.id}"
                    val totalBytes = mod.contents.sumOf { (it.filesize ?: 0L).coerceAtLeast(0L) }
                        .takeIf { it > 0L }

                    itemEntities += MoodleCourseItemEntity(
                        id = "item_${course.id}_${mod.id}",
                        sectionId = sectionEntityId,
                        courseKey = courseKey,
                        moodleCourseId = course.id,
                        moodleModuleId = mod.id,
                        sectionIndex = sectionIdx,
                        sortOrder = modOrder,
                        title = title,
                        moduleType = modType,
                        descriptionText = formattedDesc,
                        pageContentText = pageContent,
                        url = cleanUrl,
                        primaryFileUrl = primaryFileUrl,
                        primaryFileName = primaryContent?.filename?.takeIf { it.isNotBlank() },
                        fileSizeBytes = totalBytes,
                        mimeType = primaryContent?.mimetype?.takeIf { it.isNotBlank() },
                        attachmentsJson = encodeAttachments(attachments),
                        postedAtMillis = postedAtMillis,
                        dueAtMillis = linkedTask?.dueEpochMillis ?: moduleDueSec?.let { toEpochMillis(it) },
                        linkedTaskId = linkedTask?.id,
                        isCompleted = linkedTask?.isCompleted ?: false
                    )
                }
            }

            val forumPosts = mutableListOf<MoodleForumPostEntity>()
            forums.forEach { forum ->
                val isAnnouncement = isAnnouncementForumDto(forum)
                val forumTitle = forum.name?.trim()?.takeIf { it.isNotBlank() }
                    ?: if (isAnnouncement) "Announcements" else "Forum"
                val discussions = discussionsByForumId[forum.id].orEmpty()
                discussions.forEach { d ->
                    val discId = d.discussion?.takeIf { it > 0L } ?: d.id
                    val subject = d.subject?.trim()?.takeIf { it.isNotBlank() }
                        ?: d.name?.trim()?.takeIf { it.isNotBlank() }
                        ?: return@forEach
                    val tsSec = d.timemodified?.takeIf { it > 0L } ?: d.created?.takeIf { it > 0L } ?: 0L
                    forumPosts += MoodleForumPostEntity(
                        id = "post_${course.id}_${forum.id}_$discId",
                        courseKey = courseKey,
                        moodleCourseId = course.id,
                        forumId = forum.id,
                        forumName = forumTitle,
                        isAnnouncementForum = isAnnouncement,
                        discussionId = discId,
                        subject = subject,
                        messageText = formatRichHtmlToReadableText(d.message),
                        authorName = d.userfullname?.trim()?.takeIf { it.isNotBlank() },
                        pinned = d.pinned == true,
                        createdAtMillis = if (tsSec > 0L) toEpochMillis(tsSec) else 0L,
                        url = "$cleanBase/mod/forum/discuss.php?d=$discId"
                    )
                }
            }

            return MoodleCoursePortalParsed(
                course = courseEntity,
                sections = sectionEntities.sortedBy { it.sectionIndex },
                items = itemEntities.sortedWith(compareBy({ it.sectionIndex }, { it.sortOrder })),
                forumPosts = forumPosts.sortedWith(
                    compareByDescending<MoodleForumPostEntity> { it.pinned }
                        .thenByDescending { it.isAnnouncementForum }
                        .thenByDescending { it.createdAtMillis }
                )
            )
        }

        private fun toEpochMillis(ts: Long): Long = if (ts > 10_000_000_000L) ts else ts * 1000L

        fun extractCourseMaterials(
            baseUrl: String,
            course: MoodleCourseDto,
            sections: List<MoodleCourseSectionDto>,
            nowMillis: Long = System.currentTimeMillis()
        ): List<CourseMaterialEntity> {
            val out = mutableListOf<CourseMaterialEntity>()
            val courseName = course.fullname ?: course.shortname
            val courseCode = course.shortname
            sections.forEach { sec ->
                if (sec.visible == 0) return@forEach
                val sectionName = sec.name?.trim()?.takeIf { it.isNotBlank() }
                sec.modules.forEach { mod ->
                    if (mod.visible == 0) return@forEach
                    val modType = mod.modname?.lowercase().orEmpty()
                    val isMaterialModule = modType in MATERIAL_MODULE_TYPES
                    val hasAttachedFiles = mod.contents.any { !it.filename.isNullOrBlank() }
                    if (!isMaterialModule && !hasAttachedFiles) return@forEach

                    val primaryContent = mod.contents.firstOrNull { !it.filename.isNullOrBlank() }
                        ?: mod.contents.firstOrNull()
                    val title = mod.name?.trim()?.takeIf { it.isNotBlank() }
                        ?: primaryContent?.filename?.trim()
                        ?: return@forEach

                    // Prefer file creation timestamp (actual teacher upload time) before modification/metadata dates.
                    // Never fall back to nowMillis when timestamp is absent, so undated historical resources do not appear on today's date.
                    val contentTimestampSec = mod.contents.mapNotNull { c ->
                        c.timecreated?.takeIf { it > 0L } ?: c.timemodified?.takeIf { it > 0L }
                    }.maxOrNull()
                    val contentsInfoSec = mod.contentsinfo?.lastmodified?.takeIf { it > 0L }
                    val moduleOwnSec = mod.timecreated?.takeIf { it > 0L }
                        ?: mod.timemodified?.takeIf { it > 0L }
                    val moduleDateTimestampSec = mod.dates
                        .firstOrNull { (it.timestamp ?: 0L) > 0L }
                        ?.timestamp
                    val rawTimestamp = contentTimestampSec
                        ?: contentsInfoSec
                        ?: moduleOwnSec
                        ?: moduleDateTimestampSec
                    val uploadedAtMillis = rawTimestamp?.let { ts ->
                        if (ts > 10_000_000_000L) ts else ts * 1000L
                    } ?: 0L

                    val cleanUrl = mod.url?.takeIf { it.isNotBlank() }
                        ?: "$baseUrl/course/view.php?id=${course.id}"
                    val totalBytes = mod.contents.sumOf { (it.filesize ?: 0L).coerceAtLeast(0L) }
                        .takeIf { it > 0L }

                    out += CourseMaterialEntity(
                        id = "moodle_mat_${course.id}_${mod.id}",
                        title = title,
                        courseName = courseName,
                        courseCode = courseCode,
                        sectionName = sectionName,
                        moduleType = modType.ifBlank { "resource" },
                        fileName = primaryContent?.filename?.takeIf { it.isNotBlank() },
                        fileSizeBytes = totalBytes,
                        mimeType = primaryContent?.mimetype?.takeIf { it.isNotBlank() },
                        url = cleanUrl,
                        summary = stripHtml(mod.description),
                        uploadedAtMillis = uploadedAtMillis,
                        isDemo = false,
                        createdAtMillis = nowMillis
                    )
                }
            }
            return out
        }

        fun normalizeHttpsUrl(raw: String): String {
            val trimmed = raw.trim()
            require(trimmed.isNotBlank()) { "Moodle URL cannot be empty" }
            val withScheme = when {
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                trimmed.startsWith("http://", ignoreCase = true) ->
                    throw IllegalArgumentException("Moodle URL must use HTTPS for secure transport")
                else -> "https://$trimmed"
            }
            val parsed = withScheme.toHttpUrlOrNull()
                ?: throw IllegalArgumentException("Invalid Moodle URL format")
            val pathSegments = parsed.pathSegments.filter { it.isNotBlank() }
            val moodleSubPages = setOf("login", "my", "course", "mod", "user", "admin", "calendar", "webservice")
            val rootEndIdx = pathSegments.indexOfFirst { seg ->
                seg.lowercase() in moodleSubPages || seg.endsWith(".php", ignoreCase = true)
            }
            val rootPath = if (rootEndIdx >= 0) {
                pathSegments.take(rootEndIdx)
            } else {
                pathSegments
            }
            val baseBuilder = parsed.newBuilder()
                .encodedPath("/" + rootPath.joinToString("/"))
                .query(null)
                .fragment(null)
            return baseBuilder.build().toString().trimEnd('/')
        }

        fun buildMobileLaunchUrl(baseUrl: String, passport: String): String {
            val clean = normalizeHttpsUrl(baseUrl)
            return "$clean/admin/tool/mobile/launch.php?service=moodle_mobile_app&passport=$passport&urlscheme=campusflow"
        }

        fun isMoodleCompletionDone(state: Int): Boolean = state > 0

        fun extractCmIdFromUrl(url: String?): Long? {
            if (url.isNullOrBlank()) return null
            val match = Regex("[?&]id=(\\d+)").find(url) ?: return null
            return match.groupValues.getOrNull(1)?.toLongOrNull()
        }

        fun extractTokenFromLaunchRedirect(uriString: String): String? {
            val idx = uriString.indexOf("token=", ignoreCase = true)
            if (idx < 0) return null
            val rawParam = uriString.substring(idx + 6).substringBefore('&').substringBefore('#')
            val urlDecoded = runCatching { java.net.URLDecoder.decode(rawParam, "UTF-8") }.getOrDefault(rawParam)
            val decoded = runCatching {
                String(android.util.Base64.decode(urlDecoded, android.util.Base64.DEFAULT), Charsets.UTF_8)
            }.getOrNull() ?: return urlDecoded.takeIf { it.length in 16..128 && !it.contains(" ") }
            val parts = decoded.split(":::")
            return when {
                parts.size >= 2 && parts[1].isNotBlank() -> parts[1].trim()
                parts.size == 1 && parts[0].isNotBlank() -> parts[0].trim()
                else -> null
            }
        }

        fun classifyMoodleCategory(
            moduleName: String?,
            title: String,
            eventType: String?
        ): TaskCategory {
            val lowerTitle = title.lowercase()
            val lowerMod = moduleName?.lowercase().orEmpty()
            val lowerEvent = eventType?.lowercase().orEmpty()

            return when {
                lowerTitle.contains("exam") ||
                    lowerTitle.contains("midterm") ||
                    lowerTitle.contains("final") ||
                    lowerTitle.contains("考试") ||
                    lowerTitle.contains("期中") ||
                    lowerTitle.contains("期末") -> TaskCategory.EXAM

                lowerMod == "quiz" ||
                    lowerTitle.contains("quiz") ||
                    lowerTitle.contains("测验") ||
                    lowerTitle.contains("小测") -> TaskCategory.QUIZ

                lowerMod == "assign" ||
                    lowerMod == "workshop" ||
                    lowerTitle.contains("assignment") ||
                    lowerTitle.contains("homework") ||
                    lowerTitle.contains("lab") ||
                    lowerTitle.contains("project") ||
                    lowerTitle.contains("essay") ||
                    lowerTitle.contains("作业") ||
                    lowerTitle.contains("实验") ||
                    lowerTitle.contains("报告") ||
                    lowerEvent == "due" -> TaskCategory.ASSIGNMENT

                else -> TaskCategory.OTHER
            }
        }

        fun buildDedupKey(course: String?, title: String): String {
            val c = course.orEmpty().lowercase().replace(Regex("[^a-z0-9\\u4e00-\\u9fa5]"), "")
            val t = title.lowercase()
                .replace(Regex("(submit|complete|reminder|due|please|提交|完成|提醒|截止|关于)"), "")
                .replace(Regex("[^a-z0-9\\u4e00-\\u9fa5]"), "")
            return "${c.take(12)}_${t.take(24)}".ifBlank { UUID.randomUUID().toString() }
        }

        fun formatRichHtmlToReadableText(html: String?): String? {
            if (html.isNullOrBlank()) return null
            val structured = html
                .replace(Regex("(?i)<br\\s*/?>"), "\n")
                .replace(Regex("(?i)</(p|div|h[1-6]|tr|blockquote)>"), "\n\n")
                .replace(Regex("(?i)<li[^>]*>"), "\n• ")
                .replace(Regex("(?i)</li>"), "")
                .replace(Regex("(?i)</?(b|strong|i|em|u|span|a|code|small|sub|sup)(\\s+[^>]*)?>"), "")
                .replace(Regex("<[^>]*>"), " ")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&ldquo;", "“")
                .replace("&rdquo;", "”")
                .replace("&mdash;", "—")
            val cleanedLines = structured
                .lines()
                .map { line -> line.replace(Regex("[ \\t\\x0B\\f\\r]+"), " ").trim() }
            val result = buildString {
                var blankRun = 0
                for (line in cleanedLines) {
                    if (line.isEmpty()) {
                        blankRun++
                        if (blankRun == 1 && isNotEmpty()) {
                            append('\n')
                        }
                    } else {
                        blankRun = 0
                        if (isNotEmpty()) append('\n')
                        append(line)
                    }
                }
            }.trim()
            return result.takeIf { it.isNotBlank() }
        }

        fun stripHtml(html: String?): String? {
            if (html.isNullOrBlank()) return null
            return html.replace(Regex("<[^>]*>"), " ")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace(Regex("\\s+"), " ")
                .trim()
                .takeIf { it.isNotBlank() }
        }
    }
}
