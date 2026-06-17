package com.iambest1.steamstore.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "game_groups",
    indices = [Index(value = ["userId", "name"], unique = true)]
)
data class GameGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)
