package com.iambest1.steamstore.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "owned_games")
data class OwnedGameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val appId: Int,
    val packageId: Int = 0,
    val name: String,
    val headerImage: String,
    val pricePaid: Double,
    val purchaseDate: Long = System.currentTimeMillis(),
    val playTimeMinutes: Long = 0,
    val lastPlayTimeUpdate: Long = 0
)
