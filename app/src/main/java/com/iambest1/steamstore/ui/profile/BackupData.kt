package com.iambest1.steamstore.ui.profile

data class BackupData(
    val version: Int = 1,
    val user: UserBackup? = null,
    val library: List<GameBackup> = emptyList(),
    val wishlist: List<WishlistBackup> = emptyList(),
    val transactions: List<TransactionBackup> = emptyList(),
    val achievements: List<AchievementBackup> = emptyList()
)

data class UserBackup(
    val userName: String,
    val avatarUrl: String,
    val balance: Double,
    val autoTopUpAmount: Double,
    val autoTopUpFrequency: String,
    val lastTopUpTime: Long,
    val createdAt: Long
)

data class GameBackup(
    val appId: Int,
    val packageId: Int,
    val name: String,
    val headerImage: String,
    val pricePaid: Double,
    val purchaseDate: Long,
    val playTimeMinutes: Long
)

data class WishlistBackup(
    val appId: Int,
    val name: String,
    val headerImage: String,
    val price: String,
    val originalPrice: String,
    val discountPercent: Int,
    val addedDate: Long
)

data class TransactionBackup(
    val appId: Int,
    val gameName: String,
    val type: String,
    val amount: Double,
    val timestamp: Long
)

data class AchievementBackup(
    val appId: Int,
    val name: String,
    val displayName: String,
    val description: String,
    val iconUrl: String,
    val globalPercent: Double,
    val unlocked: Boolean,
    val unlockTime: Long
)