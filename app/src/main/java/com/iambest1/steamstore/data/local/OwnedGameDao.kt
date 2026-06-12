package com.iambest1.steamstore.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OwnedGameDao {

    @Insert
    suspend fun insert(game: OwnedGameEntity)

    @Query("SELECT * FROM owned_games WHERE userId = :userId ORDER BY purchaseDate DESC")
    fun getGamesByUser(userId: Long): Flow<List<OwnedGameEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM owned_games WHERE userId = :userId AND appId = :appId)")
    suspend fun isOwned(userId: Long, appId: Int): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM owned_games WHERE userId = :userId AND appId = :appId)")
    fun isOwnedFlow(userId: Long, appId: Int): Flow<Boolean>

    @Query("DELETE FROM owned_games WHERE userId = :userId AND appId = :appId")
    suspend fun delete(userId: Long, appId: Int)

    @Query("SELECT * FROM owned_games WHERE userId = :userId AND appId = :appId LIMIT 1")
    suspend fun getOwnedGame(userId: Long, appId: Int): OwnedGameEntity?
}
