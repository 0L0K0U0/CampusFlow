package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.CourseMaterialEntity
import com.example.data.model.MoodleCourseEntity
import com.example.data.model.MoodleCourseItemEntity
import com.example.data.model.MoodleCourseSectionEntity
import com.example.data.model.MoodleForumPostEntity
import com.example.data.model.TodoTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query("SELECT * FROM todo_tasks")
    fun observeAllTasks(): Flow<List<TodoTaskEntity>>

    @Query("SELECT * FROM todo_tasks")
    suspend fun getAllTasksOnce(): List<TodoTaskEntity>

    @Query("SELECT * FROM todo_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: String): TodoTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<TodoTaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TodoTaskEntity)

    @Query("UPDATE todo_tasks SET isCompleted = :isCompleted, completedAtMillis = :completedAtMillis, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updateCompletion(
        id: String,
        isCompleted: Boolean,
        completedAtMillis: Long?,
        updatedAtMillis: Long
    )

    @Query("DELETE FROM todo_tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM todo_tasks WHERE isCompleted = 1")
    suspend fun deleteCompletedTasks(): Int

    @Query("DELETE FROM todo_tasks WHERE id LIKE 'demo_%'")
    suspend fun deleteDemoTasks()

    @Query("DELETE FROM todo_tasks")
    suspend fun clearAll()
}

@Dao
interface CourseMaterialDao {
    @Query("SELECT * FROM course_materials ORDER BY uploadedAtMillis DESC")
    fun observeAllMaterials(): Flow<List<CourseMaterialEntity>>

    @Query("SELECT * FROM course_materials ORDER BY uploadedAtMillis DESC")
    suspend fun getAllMaterialsOnce(): List<CourseMaterialEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(materials: List<CourseMaterialEntity>)

    @Query("DELETE FROM course_materials WHERE isDemo = 1 OR id LIKE 'demo_%'")
    suspend fun deleteDemoMaterials()

    @Query("DELETE FROM course_materials")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceSyncedMaterials(materials: List<CourseMaterialEntity>) {
        clearAll()
        if (materials.isNotEmpty()) {
            upsertAll(materials)
        }
    }
}

@Dao
interface MoodleCoursePortalDao {
    @Query("SELECT * FROM moodle_courses ORDER BY fullName ASC")
    fun observeCourses(): Flow<List<MoodleCourseEntity>>

    @Query("SELECT * FROM moodle_course_sections ORDER BY sectionIndex ASC")
    fun observeSections(): Flow<List<MoodleCourseSectionEntity>>

    @Query("SELECT * FROM moodle_course_items ORDER BY sectionIndex ASC, sortOrder ASC")
    fun observeItems(): Flow<List<MoodleCourseItemEntity>>

    @Query("SELECT * FROM moodle_forum_posts ORDER BY pinned DESC, isAnnouncementForum DESC, createdAtMillis DESC")
    fun observeForumPosts(): Flow<List<MoodleForumPostEntity>>

    @Query("SELECT * FROM moodle_courses ORDER BY fullName ASC")
    suspend fun getCoursesOnce(): List<MoodleCourseEntity>

    @Query("SELECT * FROM moodle_course_sections ORDER BY sectionIndex ASC")
    suspend fun getSectionsOnce(): List<MoodleCourseSectionEntity>

    @Query("SELECT * FROM moodle_course_items ORDER BY sectionIndex ASC, sortOrder ASC")
    suspend fun getItemsOnce(): List<MoodleCourseItemEntity>

    @Query("SELECT * FROM moodle_forum_posts ORDER BY pinned DESC, isAnnouncementForum DESC, createdAtMillis DESC")
    suspend fun getForumPostsOnce(): List<MoodleForumPostEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourses(courses: List<MoodleCourseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSections(sections: List<MoodleCourseSectionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<MoodleCourseItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertForumPosts(posts: List<MoodleForumPostEntity>)

    @Query("DELETE FROM moodle_courses")
    suspend fun clearCourses()

    @Query("DELETE FROM moodle_course_sections")
    suspend fun clearSections()

    @Query("DELETE FROM moodle_course_items")
    suspend fun clearItems()

    @Query("DELETE FROM moodle_forum_posts")
    suspend fun clearForumPosts()

    @Transaction
    suspend fun replaceAllPortalData(
        courses: List<MoodleCourseEntity>,
        sections: List<MoodleCourseSectionEntity>,
        items: List<MoodleCourseItemEntity>,
        posts: List<MoodleForumPostEntity>
    ) {
        clearItems()
        clearSections()
        clearForumPosts()
        clearCourses()
        if (courses.isNotEmpty()) upsertCourses(courses)
        if (sections.isNotEmpty()) upsertSections(sections)
        if (items.isNotEmpty()) upsertItems(items)
        if (posts.isNotEmpty()) upsertForumPosts(posts)
    }
}
