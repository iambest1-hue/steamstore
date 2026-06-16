package com.iambest1.steamstore.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AchievementDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(achievements: List<AchievementEntity>)

    @Query("SELECT * FROM achievements WHERE userId = :userId AND appId = :appId ORDER BY globalPercent DESC")
    fun getAchievements(userId: Long, appId: Int): Flow<List<AchievementEntity>>

    @Query("SELECT COUNT(*) FROM achievements WHERE userId = :userId AND appId = :appId")
    suspend fun getCount(userId: Long, appId: Int): Int

    @Query("SELECT * FROM achievements WHERE userId = :userId AND appId = :appId AND unlocked = 0")
    suspend fun getLockedAchievements(userId: Long, appId: Int): List<AchievementEntity>

    @Query("SELECT * FROM achievements WHERE userId = :userId AND appId = :appId")
    suspend fun getAllAchievements(userId: Long, appId: Int): List<AchievementEntity>

    @Query("DELETE FROM achievements WHERE userId = :userId AND appId = :appId AND name IN (:names)")
    suspend fun deleteByNames(userId: Long, appId: Int, names: List<String>)

    @Query("UPDATE achievements SET unlocked = 1, unlockTime = :time WHERE userId = :userId AND appId = :appId AND name = :name")
    suspend fun unlock(userId: Long, appId: Int, name: String, time: Long)

    @Query("SELECT * FROM achievements WHERE userId = :userId AND unlocked = 1 ORDER BY unlockTime DESC LIMIT 1000")
    suspend fun getUnlockedAchievements(userId: Long): List<AchievementEntity>

    @Query("SELECT COUNT(*) FROM achievements WHERE userId = :userId AND appId = :appId AND unlocked = 1")
    suspend fun getUnlockedCount(userId: Long, appId: Int): Int

    @Query("DELETE FROM achievements WHERE userId = :userId AND unlocked = 1 AND (appId || ':' || name) NOT IN (SELECT (appId || ':' || name) FROM achievements WHERE userId = :userId AND unlocked = 1 ORDER BY unlockTime DESC LIMIT 1000)")
    suspend fun trimExcessUnlocked(userId: Long)
}
