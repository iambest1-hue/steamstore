package com.iambest1.steamstore.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    @Insert
    suspend fun insert(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE id = :id")
    fun getUserById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserByIdOnce(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE userName = :name LIMIT 1")
    suspend fun getUserByName(name: String): UserEntity?

    @Query("UPDATE users SET balance = :balance WHERE id = :id")
    suspend fun updateBalance(id: Long, balance: Double)

    @Query("UPDATE users SET avatarUrl = :url WHERE id = :id")
    suspend fun updateAvatar(id: Long, url: String)

    @Query("UPDATE users SET autoTopUpAmount = :amount, autoTopUpFrequency = :frequency WHERE id = :id")
    suspend fun updateTopUpSettings(id: Long, amount: Double, frequency: String)

    @Query("UPDATE users SET lastTopUpTime = :time WHERE id = :id")
    suspend fun updateLastTopUpTime(id: Long, time: Long)
}
