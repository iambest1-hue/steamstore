package com.iambest1.steamstore.data.repository

import com.iambest1.steamstore.data.local.WishlistDao
import com.iambest1.steamstore.data.local.WishlistEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WishlistRepository @Inject constructor(
    private val wishlistDao: WishlistDao
) {
    fun getWishlist(userId: Long): Flow<List<WishlistEntity>> = wishlistDao.getWishlist(userId)

    fun isInWishlist(userId: Long, appId: Int): Flow<Boolean> = wishlistDao.isInWishlist(userId, appId)

    suspend fun add(userId: Long, appId: Int, name: String, headerImage: String, price: String, originalPrice: String, discountPercent: Int) {
        wishlistDao.insert(WishlistEntity(userId = userId, appId = appId, name = name, headerImage = headerImage, price = price, originalPrice = originalPrice, discountPercent = discountPercent))
    }

    suspend fun remove(userId: Long, appId: Int) {
        wishlistDao.delete(userId, appId)
    }
}
