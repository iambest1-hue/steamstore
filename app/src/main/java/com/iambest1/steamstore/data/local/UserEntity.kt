package com.iambest1.steamstore.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userName: String,
    val avatarUrl: String = "",
    val balance: Double = 10000.0,
    val autoTopUpAmount: Double = 200.0,
    val autoTopUpFrequency: String = "weekly", // "weekly" or "monthly"
    val lastTopUpTime: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)
