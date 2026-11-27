package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MoodleTokenResponse(
    val token: String? = null,
    val error: String? = null,
    val errorcode: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodleSiteInfoResponse(
    val sitename: String? = null,
    val username: String? = null,
    val fullname: String? = null,
    val userid: Long? = null,
    val exception: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodleCourseDto(
    val id: Long,
    val shortname: String? = null,
    val fullname: String? = null,
    val summary: String? = null,
    val startdate: Long? = null,
    val enddate: Long? = null,
    val timemodified: Long? = null,
    val hidden: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class MoodleActionEventsResponse(
    val events: List<MoodleEventDto> = emptyList(),
    val exception: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodleEventActionDto(
    val name: String? = null,
    val url: String? = null,
    val actionable: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class MoodleEventDto(
    val id: Long,
    val name: String? = null,
    val description: String? = null,
    val modulename: String? = null,
    val activityname: String? = null,
    val eventtype: String? = null,
    val timesort: Long? = null,
    val timestart: Long? = null,
    val url: String? = null,
    val instance: Long? = null,
    val cmid: Long? = null,
    val action: MoodleEventActionDto? = null,
    val course: MoodleEventCourseDto? = null
)

@JsonClass(generateAdapter = true)
data class MoodleEventCourseDto(
    val id: Long? = null,
    val fullname: String? = null,
    val shortname: String? = null,
    val viewurl: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodleAssignmentsResponse(
    val courses: List<MoodleAssignmentCourseDto> = emptyList(),
    val exception: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodleAssignmentCourseDto(
    val id: Long,
    val fullname: String? = null,
    val shortname: String? = null,
    val assignments: List<MoodleAssignmentDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MoodleAssignmentDto(
    val id: Long,
    val cmid: Long? = null,
    val name: String? = null,
    val duedate: Long? = null,
    val intro: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodleQuizzesResponse(
    val quizzes: List<MoodleQuizDto> = emptyList(),
    val exception: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodleQuizDto(
    val id: Long,
    val coursemodule: Long? = null,
    val course: Long? = null,
    val name: String? = null,
    val timeclose: Long? = null,
    val intro: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodleCompletionResponse(
    val statuses: List<MoodleCompletionStatusDto> = emptyList(),
    val exception: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodleCompletionStatusDto(
    val cmid: Long,
    val state: Int = 0, // 0 = incomplete, 1 = complete, 2 = complete_pass, 3 = complete_fail
    val timecompleted: Long? = null
)

@JsonClass(generateAdapter = true)
data class MoodleSubmissionStatusResponse(
    val lastattempt: MoodleLastAttemptDto? = null,
    val exception: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodleLastAttemptDto(
    val submission: MoodleSubmissionDto? = null
)

@JsonClass(generateAdapter = true)
data class MoodleSubmissionDto(
    val status: String? = null, // "submitted", "draft", "new"
    val timemodified: Long? = null
)

@JsonClass(generateAdapter = true)
data class MoodleCourseSectionDto(
    val id: Long = 0L,
    val name: String? = null,
    val section: Int? = null,
    val visible: Int? = 1,
    val summary: String? = null,
    val modules: List<MoodleCourseModuleDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MoodleContentsInfoDto(
    val lastmodified: Long? = null
)

@JsonClass(generateAdapter = true)
data class MoodleCourseModuleDto(
    val id: Long = 0L,
    val url: String? = null,
    val name: String? = null,
    val instance: Long? = null,
    val description: String? = null,
    val visible: Int? = 1,
    val modname: String? = null,
    val timecreated: Long? = null,
    val timemodified: Long? = null,
    val contentsinfo: MoodleContentsInfoDto? = null,
    val contents: List<MoodleModuleContentDto> = emptyList(),
    val dates: List<MoodleModuleDateDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MoodleModuleContentDto(
    val type: String? = null,
    val filename: String? = null,
    val fileurl: String? = null,
    val filesize: Long? = null,
    val timecreated: Long? = null,
    val timemodified: Long? = null,
    val mimetype: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodleModuleDateDto(
    val label: String? = null,
    val timestamp: Long? = null
)

@JsonClass(generateAdapter = true)
data class MoodleForumDto(
    val id: Long = 0L,
    val course: Long? = null,
    val type: String? = null,
    val name: String? = null,
    val intro: String? = null,
    val cmid: Long? = null
)

@JsonClass(generateAdapter = true)
data class MoodleForumDiscussionsResponse(
    val discussions: List<MoodleForumDiscussionDto> = emptyList(),
    val exception: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodleForumDiscussionDto(
    val id: Long = 0L,
    val discussion: Long? = null,
    val name: String? = null,
    val subject: String? = null,
    val message: String? = null,
    val userfullname: String? = null,
    val created: Long? = null,
    val timemodified: Long? = null,
    val pinned: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class MoodlePagesResponse(
    val pages: List<MoodlePageDto> = emptyList(),
    val exception: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class MoodlePageDto(
    val id: Long = 0L,
    val coursemodule: Long? = null,
    val course: Long? = null,
    val name: String? = null,
    val intro: String? = null,
    val content: String? = null,
    val timemodified: Long? = null
)

@JsonClass(generateAdapter = true)
data class MoodleErrorPayload(
    val exception: String? = null,
    val errorcode: String? = null,
    val message: String? = null
)
