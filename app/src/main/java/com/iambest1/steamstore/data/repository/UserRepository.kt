package com.iambest1.steamstore.data.repository

import com.iambest1.steamstore.data.local.SessionManager
import com.iambest1.steamstore.data.local.UserDao
import com.iambest1.steamstore.data.local.UserEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val userDao: UserDao,
    private val sessionManager: SessionManager
) {
    val currentUserId: Flow<Long?> = sessionManager.currentUserId

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUser: Flow<UserEntity?> = sessionManager.currentUserId.flatMapLatest { id ->
        if (id != null) userDao.getUserById(id) else flowOf(null)
    }

    suspend fun loginOrRegister(userName: String): Result<Long> {
        if (userName.isBlank()) return Result.failure(Exception("用户名不能为空"))
        val existing = userDao.getUserByName(userName)
        val userId = existing?.id ?: userDao.insert(UserEntity(userName = userName))
        sessionManager.setCurrentUser(userId)
        checkAndApplyTopUp(userId)
        return Result.success(userId)
    }

    suspend fun logout() {
        sessionManager.clear()
    }

    suspend fun setAvatar(url: String) {
        val userId = sessionManager.currentUserId.firstOrNull() ?: return
        userDao.updateAvatar(userId, url)
    }

    suspend fun updateTopUpSettings(amount: Double, frequency: String) {
        val userId = sessionManager.currentUserId.firstOrNull() ?: return
        userDao.updateTopUpSettings(userId, amount, frequency)
    }

    suspend fun checkAndApplyTopUp(userId: Long? = null) {
        val id = userId ?: sessionManager.currentUserId.firstOrNull() ?: return
        val user = userDao.getUserByIdOnce(id) ?: return
        if (user.autoTopUpAmount <= 0) return

        val now = System.currentTimeMillis()
        val intervalMs = when (user.autoTopUpFrequency) {
            "weekly" -> 7L * 24 * 60 * 60 * 1000
            "monthly" -> 30L * 24 * 60 * 60 * 1000
            else -> return
        }

        if (user.lastTopUpTime == 0L || now - user.lastTopUpTime >= intervalMs) {
            userDao.updateBalance(id, user.balance + user.autoTopUpAmount)
            userDao.updateLastTopUpTime(id, now)
        }
    }
}
