package com.iambest1.steamstore.data.repository

import com.iambest1.steamstore.data.local.SessionManager
import com.iambest1.steamstore.data.local.UserDao
import com.iambest1.steamstore.data.local.UserEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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

    suspend fun setAvatar(userId: Long, url: String) {
        userDao.updateAvatar(userId, url)
    }

    suspend fun updateTopUpSettings(userId: Long, amount: Double, frequency: String) {
        userDao.updateTopUpSettings(userId, amount, frequency)
    }

    suspend fun checkAndApplyTopUp(userId: Long? = null) {
        val id = userId ?: sessionManager.currentUserId.first() ?: return
        val user = userDao.getUserByIdOnce(id) ?: return
        if (user.autoTopUpAmount <= 0) return

        val now = System.currentTimeMillis()
        val intervalMs = when (user.autoTopUpFrequency) {
            "daily" -> 24L * 60 * 60 * 1000
            "weekly" -> 7L * 24 * 60 * 60 * 1000
            "monthly" -> 30L * 24 * 60 * 60 * 1000
            else -> return
        }

        if (user.lastTopUpTime == 0L) {
            // 首次：到账一个周期
            userDao.updateBalance(id, user.balance + user.autoTopUpAmount)
            userDao.updateLastTopUpTime(id, now)
        } else if (now - user.lastTopUpTime >= intervalMs) {
            // 计算间隔了多少个周期，按周期数累加到账
            val intervals = (now - user.lastTopUpTime) / intervalMs
            val totalAmount = user.autoTopUpAmount * intervals
            userDao.updateBalance(id, user.balance + totalAmount)
            // 推进到最后一个已到账周期末尾（而非 now），下次继续累积
            userDao.updateLastTopUpTime(id, user.lastTopUpTime + intervals * intervalMs)
        }
    }
}
