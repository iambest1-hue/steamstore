package com.iambest1.steamstore.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CartDao {

    @Insert
    suspend fun insert(item: CartEntity)

    @Query("DELETE FROM cart_items WHERE userId = :userId AND appId = :appId")
    suspend fun delete(userId: Long, appId: Int)

    @Query("DELETE FROM cart_items WHERE userId = :userId")
    suspend fun clearAll(userId: Long)

    @Query("SELECT * FROM cart_items WHERE userId = :userId ORDER BY addedDate DESC")
    fun getCartItems(userId: Long): Flow<List<CartEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM cart_items WHERE userId = :userId AND appId = :appId)")
    fun isInCart(userId: Long, appId: Int): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM cart_items WHERE userId = :userId AND appId = :appId AND packageId = :packageId)")
    fun isEditionInCart(userId: Long, appId: Int, packageId: Int): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM cart_items WHERE userId = :userId AND appId = :appId AND packageId = :packageId)")
    suspend fun isEditionInCartSync(userId: Long, appId: Int, packageId: Int): Boolean

    @Query("SELECT COUNT(*) FROM cart_items WHERE userId = :userId")
    fun getCartCount(userId: Long): Flow<Int>

    @Query("SELECT * FROM cart_items WHERE userId = :userId")
    suspend fun getCartItemsOnce(userId: Long): List<CartEntity>
}
