package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.File

@Entity(tableName = "storage_items")
data class StorageItem(
    @PrimaryKey val path: String,
    val name: String,
    val size: Long,
    val category: String, // "Social Media", "Duplicate", "Blurry/Shaky", "Large Cache"
    val isDuplicate: Boolean = false,
    val isBlurry: Boolean = false,
    val isCloudSynced: Boolean = false,
    val description: String = "" // For Semantic Query Search
) {
    val sizeFormatted: String
        get() {
            val kb = size / 1024.0
            return if (kb > 1024) {
                String.format("%.2f MB", kb / 1024.0)
            } else {
                String.format("%.2f KB", kb)
            }
        }
}

@Entity(tableName = "deleted_logs")
data class DeletedLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val totalReclaimed: Long,
    val fileCount: Int,
    val timestamp: Long = System.currentTimeMillis()
)
