package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.CourseMaterialEntity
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
