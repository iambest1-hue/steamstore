package com.iambest1.steamstore.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WishlistDao {

    @Insert
    suspend fun insert(item: WishlistEntity)

    @Query("DELETE FROM wishlist WHERE userId = :userId AND appId = :appId")
    suspend fun delete(userId: Long, appId: Int)

    @Query("SELECT * FROM wishlist WHERE userId = :userId ORDER BY addedDate DESC")
    fun getWishlist(userId: Long): Flow<List<WishlistEntity>>

    @Query("SELECT * FROM wishlist WHERE userId = :userId")
    suspend fun getWishlistOnce(userId: Long): List<WishlistEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM wishlist WHERE userId = :userId AND appId = :appId)")
    fun isInWishlist(userId: Long, appId: Int): Flow<Boolean>
}
