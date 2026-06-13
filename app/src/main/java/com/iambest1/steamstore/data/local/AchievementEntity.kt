package com.iambest1.steamstore.data.local

import androidx.room.Entity

@Entity(tableName = "achievements", primaryKeys = ["userId", "appId", "name"])
data class AchievementEntity(
    val userId: Long,
    val appId: Int,
    val name: String,
    val displayName: String = "",
    val description: String = "",
    val iconUrl: String = "",
    val globalPercent: Double = 0.0,
    val unlocked: Boolean = false,
    val unlockTime: Long = 0
)
