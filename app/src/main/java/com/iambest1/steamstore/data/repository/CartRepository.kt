package com.iambest1.steamstore.data.repository

import com.iambest1.steamstore.data.local.CartDao
import com.iambest1.steamstore.data.local.CartEntity
import com.iambest1.steamstore.data.local.OwnedGameDao
import com.iambest1.steamstore.data.local.OwnedGameEntity
import com.iambest1.steamstore.data.local.TransactionDao
import com.iambest1.steamstore.data.local.TransactionEntity
import com.iambest1.steamstore.data.local.UserDao
import com.iambest1.steamstore.data.local.WishlistDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CartRepository @Inject constructor(
    private val cartDao: CartDao,
    private val ownedGameDao: OwnedGameDao,
    private val userDao: UserDao,
    private val wishlistDao: WishlistDao,
    private val transactionDao: TransactionDao
) {
    fun getCartItems(userId: Long): Flow<List<CartEntity>> = cartDao.getCartItems(userId)

    fun isInCart(userId: Long, appId: Int): Flow<Boolean> = cartDao.isInCart(userId, appId)

    suspend fun isEditionInCart(userId: Long, appId: Int, packageId: Int): Boolean = cartDao.isEditionInCartSync(userId, appId, packageId)

    fun getCartCount(userId: Long): Flow<Int> = cartDao.getCartCount(userId)

    suspend fun addToCart(userId: Long, appId: Int, name: String, headerImage: String, price: Double, packageId: Int = 0) {
        cartDao.insert(CartEntity(userId = userId, appId = appId, packageId = packageId, name = name, headerImage = headerImage, price = price))
    }

    suspend fun removeFromCart(userId: Long, appId: Int) {
        cartDao.delete(userId, appId)
    }

    suspend fun checkout(userId: Long): CheckoutResult {
        val items = cartDao.getCartItemsOnce(userId)
        if (items.isEmpty()) return CheckoutResult.EmptyCart

        val total = items.sumOf { it.price }
        val user = userDao.getUserByIdOnce(userId) ?: return CheckoutResult.Error("用户不存在")

        if (user.balance < total) {
            return CheckoutResult.InsufficientBalance(user.balance, total)
        }

        userDao.updateBalance(userId, user.balance - total)
        items.forEach { item ->
            ownedGameDao.insert(
                OwnedGameEntity(
                    userId = userId, appId = item.appId, packageId = item.packageId,
                    name = item.name, headerImage = item.headerImage, pricePaid = item.price
                )
            )
            transactionDao.insert(
                TransactionEntity(
                    userId = userId, appId = item.appId, gameName = item.name,
                    type = "purchase", amount = item.price
                )
            )
            wishlistDao.delete(userId, item.appId)
        }
        cartDao.clearAll(userId)
        return CheckoutResult.Success(items.size, total)
    }
}

sealed class CheckoutResult {
    data class Success(val count: Int, val total: Double) : CheckoutResult()
    data object EmptyCart : CheckoutResult()
    data class InsufficientBalance(val balance: Double, val total: Double) : CheckoutResult()
    data class Error(val message: String) : CheckoutResult()
}
