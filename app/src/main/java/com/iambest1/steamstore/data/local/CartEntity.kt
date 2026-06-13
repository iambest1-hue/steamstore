package com.iambest1.steamstore.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cart_items")
data class CartEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val appId: Int,
    val packageId: Int = 0,
    val name: String,
    val headerImage: String,
    val price: Double,
    val addedDate: Long = System.currentTimeMillis()
)
