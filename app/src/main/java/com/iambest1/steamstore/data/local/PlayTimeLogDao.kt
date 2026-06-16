package com.iambest1.steamstore.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayTimeLogDao {

    @Insert
    suspend fun insert(log: PlayTimeLogEntity)

    @Query("SELECT * FROM play_time_logs WHERE userId = :userId ORDER BY timestamp DESC LIMIT 1000")
    suspend fun getLogsByUser(userId: Long): List<PlayTimeLogEntity>

    @Query("SELECT * FROM play_time_logs WHERE userId = :userId ORDER BY timestamp DESC LIMIT 1000")
    fun getLogsByUserFlow(userId: Long): Flow<List<PlayTimeLogEntity>>

    @Query("SELECT * FROM play_time_logs WHERE userId = :userId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentLogsByUser(userId: Long, limit: Int): List<PlayTimeLogEntity>

    @Query("DELETE FROM play_time_logs WHERE userId = :userId AND id NOT IN (SELECT id FROM play_time_logs WHERE userId = :userId ORDER BY timestamp DESC LIMIT 1000)")
    suspend fun trimExcess(userId: Long)

    @Query("SELECT COALESCE(SUM(addedMinutes), 0) FROM play_time_logs WHERE userId = :userId AND date(timestamp / 1000, 'unixepoch') = date('now')")
    suspend fun getTodayAddedMinutes(userId: Long): Int
}
