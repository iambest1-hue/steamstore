package com.iambest1.steamstore.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface GameGroupDao {

    @Query("SELECT * FROM game_groups WHERE userId = :userId ORDER BY createdAt")
    fun getGroupsByUser(userId: Long): Flow<List<GameGroupEntity>>

    @Query("SELECT * FROM game_groups WHERE userId = :userId ORDER BY createdAt")
    suspend fun getGroupsByUserOnce(userId: Long): List<GameGroupEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGroup(group: GameGroupEntity): Long

    @Query("UPDATE game_groups SET name = :name WHERE id = :id AND userId = :userId")
    suspend fun updateGroupName(id: Long, name: String, userId: Long)

    @Query("DELETE FROM game_groups WHERE id = :id AND userId = :userId")
    suspend fun deleteGroup(id: Long, userId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addGameToGroup(crossRef: GameGroupCrossRef)

    @Query("DELETE FROM game_group_cross_ref WHERE gameId = :gameId AND groupId = :groupId")
    suspend fun removeGameFromGroup(gameId: Long, groupId: Long)

    @Query("DELETE FROM game_group_cross_ref WHERE gameId = :gameId")
    suspend fun clearGameGroups(gameId: Long)

    @Transaction
    suspend fun setGameGroups(gameId: Long, groupIds: List<Long>) {
        clearGameGroups(gameId)
        groupIds.forEach { groupId ->
            addGameToGroup(GameGroupCrossRef(gameId, groupId))
        }
    }

    @Query("SELECT groupId FROM game_group_cross_ref WHERE gameId = :gameId")
    suspend fun getGroupIdsForGame(gameId: Long): List<Long>

    @Query("SELECT gameId FROM game_group_cross_ref WHERE groupId = :groupId")
    suspend fun getGameIdsForGroup(groupId: Long): List<Long>
}
