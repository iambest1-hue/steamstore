package com.iambest1.steamstore.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [UserEntity::class, OwnedGameEntity::class, CartEntity::class, WishlistEntity::class, TransactionEntity::class, AchievementEntity::class, PlayTimeLogEntity::class, GameGroupEntity::class, GameGroupCrossRef::class],
    version = 13,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun ownedGameDao(): OwnedGameDao
    abstract fun cartDao(): CartDao
    abstract fun wishlistDao(): WishlistDao
    abstract fun transactionDao(): TransactionDao
    abstract fun achievementDao(): AchievementDao
    abstract fun playTimeLogDao(): PlayTimeLogDao
    abstract fun gameGroupDao(): GameGroupDao
}
