package com.iambest1.steamstore.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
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
}
