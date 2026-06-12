package com.iambest1.steamstore.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val appId: Int,
    val gameName: String,
    val type: String, // "purchase" or "refund"
    val amount: Double,
    val timestamp: Long = System.currentTimeMillis()
)
