package com.iambest1.steamstore.data.repository

import com.iambest1.steamstore.data.local.OwnedGameDao
import com.iambest1.steamstore.data.local.OwnedGameEntity
import com.iambest1.steamstore.data.local.UserDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryRepository @Inject constructor(
    private val ownedGameDao: OwnedGameDao,
    private val userDao: UserDao
) {
    fun getOwnedGames(userId: Long): Flow<List<OwnedGameEntity>> {
        return ownedGameDao.getGamesByUser(userId)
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
        return PurchaseResult.Success
    }
}

sealed class PurchaseResult {
    data object Success : PurchaseResult()
    data object AlreadyOwned : PurchaseResult()
    data class InsufficientBalance(val balance: Double, val price: Double) : PurchaseResult()
    data class Error(val message: String) : PurchaseResult()
}
