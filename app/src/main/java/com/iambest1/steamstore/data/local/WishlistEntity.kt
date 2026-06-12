package com.iambest1.steamstore.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wishlist")
data class WishlistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val appId: Int,
    val name: String,
    val headerImage: String,
    val price: String,
    val originalPrice: String = "",
    val discountPercent: Int = 0,
    val addedDate: Long = System.currentTimeMillis()
)
