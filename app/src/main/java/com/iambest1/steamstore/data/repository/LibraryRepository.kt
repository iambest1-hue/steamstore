package com.iambest1.steamstore.data.repository

import com.iambest1.steamstore.data.local.GameGroupDao
import com.iambest1.steamstore.data.local.GameGroupEntity
import com.iambest1.steamstore.data.local.OwnedGameDao
import com.iambest1.steamstore.data.local.OwnedGameEntity
import com.iambest1.steamstore.data.local.TransactionDao
import com.iambest1.steamstore.data.local.TransactionEntity
import com.iambest1.steamstore.data.local.UserDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryRepository @Inject constructor(
    private val ownedGameDao: OwnedGameDao,
    private val userDao: UserDao,
    private val transactionDao: TransactionDao,
    private val gameGroupDao: GameGroupDao
) {
    fun getOwnedGames(userId: Long): Flow<List<OwnedGameEntity>> {
        return ownedGameDao.getGamesByUser(userId)
    }

    suspend fun getOwnedGamesOnce(userId: Long): List<OwnedGameEntity> {
        return ownedGameDao.getGamesByUserOnce(userId)
    }

    suspend fun isEditionOwned(userId: Long, appId: Int, packageId: Int): Boolean {
        return ownedGameDao.isEditionOwned(userId, appId, packageId)
    }

    fun isOwnedFlow(userId: Long, appId: Int): Flow<Boolean> {
        return ownedGameDao.isOwnedFlow(userId, appId)
    }

    suspend fun purchaseGame(
        userId: Long,
        appId: Int,
        name: String,
        headerImage: String,
        price: Double
    ): PurchaseResult {
        if (ownedGameDao.isOwned(userId, appId)) {
            return PurchaseResult.AlreadyOwned
        }
        val user = userDao.getUserByIdOnce(userId) ?: return PurchaseResult.Error("用户不存在")
        if (user.balance < price) {
            return PurchaseResult.InsufficientBalance(user.balance, price)
        }
        userDao.updateBalance(userId, user.balance - price)
        ownedGameDao.insert(
            OwnedGameEntity(
                userId = userId,
                appId = appId,
                name = name,
                headerImage = headerImage,
                pricePaid = price
            )
        )
        transactionDao.insert(
            TransactionEntity(
                userId = userId, appId = appId, gameName = name,
                type = "purchase", amount = price
            )
        )
        return PurchaseResult.Success
    }

    suspend fun requestRefund(userId: Long, appId: Int, reason: String): RefundResult {
        val game = ownedGameDao.getOwnedGame(userId, appId) ?: return RefundResult.NotOwned
        val daysSincePurchase = (System.currentTimeMillis() - game.purchaseDate) / (24 * 60 * 60 * 1000)
        if (daysSincePurchase > 14) {
            return RefundResult.Expired(daysSincePurchase.toInt())
        }
        if (game.playTimeMinutes >= 120) {
            return RefundResult.PlayTimeTooLong(game.playTimeMinutes / 60.0)
        }
        val user = userDao.getUserByIdOnce(userId) ?: return RefundResult.Error("用户不存在")
        userDao.updateBalance(userId, user.balance + game.pricePaid)
        ownedGameDao.delete(userId, appId)
        transactionDao.insert(
            TransactionEntity(
                userId = userId, appId = appId, gameName = game.name,
                type = "refund", amount = game.pricePaid
            )
        )
        return RefundResult.Success(game.pricePaid)
    }

    fun getGroupsByUser(userId: Long): Flow<List<GameGroupEntity>> {
        return gameGroupDao.getGroupsByUser(userId)
    }

    suspend fun createGroup(userId: Long, name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return false
        val existing = gameGroupDao.getGroupsByUserOnce(userId).any { it.name == trimmed }
        if (existing) return false
        gameGroupDao.insertGroup(GameGroupEntity(userId = userId, name = trimmed))
        return true
    }

    suspend fun renameGroup(userId: Long, groupId: Long, name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return false
        val existing = gameGroupDao.getGroupsByUserOnce(userId).any { it.id != groupId && it.name == trimmed }
        if (existing) return false
        gameGroupDao.updateGroupName(groupId, trimmed, userId)
        return true
    }

    suspend fun deleteGroup(userId: Long, groupId: Long) {
        gameGroupDao.deleteGroup(groupId, userId)
    }

    suspend fun setGameGroups(gameId: Long, groupIds: List<Long>) {
        gameGroupDao.setGameGroups(gameId, groupIds)
    }

    suspend fun getGroupIdsForGame(gameId: Long): List<Long> {
        return gameGroupDao.getGroupIdsForGame(gameId)
    }

    suspend fun getGameIdsForGroup(groupId: Long): List<Long> {
        return gameGroupDao.getGameIdsForGroup(groupId)
    }
}

sealed class PurchaseResult {
    data object Success : PurchaseResult()
    data object AlreadyOwned : PurchaseResult()
    data class InsufficientBalance(val balance: Double, val price: Double) : PurchaseResult()
    data class Error(val message: String) : PurchaseResult()
}

sealed class RefundResult {
    data class Success(val amount: Double) : RefundResult()
    data object NotOwned : RefundResult()
    data class Expired(val daysSincePurchase: Int) : RefundResult()
    data class PlayTimeTooLong(val hours: Double) : RefundResult()
    data class Error(val message: String) : RefundResult()
}
