package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "todo_tasks")
data class TodoTask(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String = "",
    val dateCreated: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,
    val type: String, // "DAILY", "WEEKLY", "MONTHLY"
    val isCompleted: Boolean = false,
    val priority: String = "MEDIUM", // "LOW", "MEDIUM", "HIGH"
    val isRecurring: Boolean = false
)
