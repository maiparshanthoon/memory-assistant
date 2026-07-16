package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memory_notes")
data class MemoryNote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val voiceText: String? = null,
    val audioPath: String? = null,
    val type: String, // "SMART", "PHOTO", "VOICE", "SHOPPING", "HOMEWORK"
    val category: String, // e.g., "Personal", "Study", "Shopping", "Work"
    val tags: String = "", // comma-separated tags
    val imageUrls: String = "", // comma-separated image paths
    val dateCreated: Long = System.currentTimeMillis(),
    val dateUpdated: Long = System.currentTimeMillis(),
    val reminderTime: Long? = null,
    val reminderLocation: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    val isPinned: Boolean = false,
    
    // Shopping properties
    val price: Double? = null,
    val storeName: String? = null,
    val isBought: Boolean = false,
    val priority: String = "MEDIUM", // "LOW", "MEDIUM", "HIGH"
    
    // Homework properties
    val homeworkSubject: String? = null,
    val homeworkPdfPath: String? = null
)
