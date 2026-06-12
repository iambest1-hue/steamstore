package com.iambest1.steamstore.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [UserEntity::class, OwnedGameEntity::class, CartEntity::class, WishlistEntity::class],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun ownedGameDao(): OwnedGameDao
    abstract fun cartDao(): CartDao
    abstract fun wishlistDao(): WishlistDao
}
