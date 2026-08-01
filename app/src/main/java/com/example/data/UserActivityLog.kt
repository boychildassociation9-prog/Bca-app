package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_activity_logs")
data class UserActivityLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val url: String,
    val title: String,
    val timestamp: Long = System.currentTimeMillis(),
    val actionType: String, // PAGE_VISIT, OFFLINE_QUEUE, AUTO_RECONNECT, SYNC_TRIGGERED
    val isSynced: Boolean = true,
    val details: String = ""
)

@Entity(tableName = "app_state")
data class AppStateEntity(
    @PrimaryKey
    val key: String,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis()
)
