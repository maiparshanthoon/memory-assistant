package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    // --- Memory Notes queries ---
    @Query("SELECT * FROM memory_notes ORDER BY isPinned DESC, dateUpdated DESC")
    fun getAllNotesFlow(): Flow<List<MemoryNote>>

    @Query("SELECT * FROM memory_notes WHERE id = :id")
    suspend fun getNoteById(id: Int): MemoryNote?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: MemoryNote): Long

    @Delete
    suspend fun deleteNote(note: MemoryNote)

    @Query("DELETE FROM memory_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Int)

    // --- Todo Tasks queries ---
    @Query("SELECT * FROM todo_tasks ORDER BY isCompleted ASC, dateCreated DESC")
    fun getAllTasksFlow(): Flow<List<TodoTask>>

    @Query("SELECT * FROM todo_tasks WHERE id = :id")
    suspend fun getTaskById(id: Int): TodoTask?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TodoTask): Long

    @Delete
    suspend fun deleteTask(task: TodoTask)

    @Query("DELETE FROM todo_tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Int)
}
