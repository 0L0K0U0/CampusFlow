package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MoodleCourseAttachment(
    val fileName: String,
    val fileUrl: String? = null,
    val fileSizeBytes: Long? = null,
    val mimeType: String? = null,
    val uploadedAtMillis: Long? = null
)

@Entity(tableName = "moodle_courses")
data class MoodleCourseEntity(
    @PrimaryKey val courseKey: String,
    val moodleCourseId: Long,
    val shortName: String? = null,
    val fullName: String,
    val summaryText: String? = null,
    val courseUrl: String,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val syncedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "moodle_course_sections")
data class MoodleCourseSectionEntity(
    @PrimaryKey val id: String,
    val courseKey: String,
    val moodleCourseId: Long,
    val sectionIndex: Int,
    val title: String,
    val summaryText: String? = null,
    val syncedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "moodle_course_items")
data class MoodleCourseItemEntity(
    @PrimaryKey val id: String,
    val sectionId: String,
    val courseKey: String,
    val moodleCourseId: Long,
    val moodleModuleId: Long,
    val sectionIndex: Int,
    val sortOrder: Int,
    val title: String,
    val moduleType: String,
    val descriptionText: String? = null,
    val pageContentText: String? = null,
    val url: String? = null,
    val primaryFileUrl: String? = null,
    val primaryFileName: String? = null,
    val fileSizeBytes: Long? = null,
    val mimeType: String? = null,
    val attachmentsJson: String? = null,
    val postedAtMillis: Long? = null,
    val dueAtMillis: Long? = null,
    val linkedTaskId: String? = null,
    val isCompleted: Boolean = false
)

@Entity(tableName = "moodle_forum_posts")
data class MoodleForumPostEntity(
    @PrimaryKey val id: String,
    val courseKey: String,
    val moodleCourseId: Long,
    val forumId: Long,
    val forumName: String,
    val isAnnouncementForum: Boolean = false,
    val discussionId: Long,
    val subject: String,
    val messageText: String? = null,
    val authorName: String? = null,
    val pinned: Boolean = false,
    val createdAtMillis: Long = 0L,
    val url: String? = null
)
