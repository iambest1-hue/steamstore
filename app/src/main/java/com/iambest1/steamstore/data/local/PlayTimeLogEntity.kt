package com.iambest1.steamstore.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "play_time_logs")
data class PlayTimeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val appId: Int,
    val addedMinutes: Int,
    val totalMinutes: Long,
    val timestamp: Long
)
