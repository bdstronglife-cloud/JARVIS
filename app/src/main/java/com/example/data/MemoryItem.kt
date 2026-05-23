package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memory_items")
data class MemoryItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "preference", "business_info", "task", "goal", "routine"
    val title: String,
    val content: String,
    val completed: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
