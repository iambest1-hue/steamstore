package com.iambest1.steamstore.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userName: String,
    val balance: Double = 1500.0,
    val createdAt: Long = System.currentTimeMillis()
)
