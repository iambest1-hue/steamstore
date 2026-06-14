package com.iambest1.steamstore.data.repository

import com.iambest1.steamstore.data.local.OwnedGameDao
import com.iambest1.steamstore.data.local.PlayTimeConfig
import com.iambest1.steamstore.data.local.PlayTimeConfigManager
import com.iambest1.steamstore.data.local.PlayTimeLogDao
import com.iambest1.steamstore.data.local.PlayTimeLogEntity
import com.iambest1.steamstore.data.local.SessionManager
import kotlinx.coroutines.flow.first
import kotlin.random.Random
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlayTimeIncrementer @Inject constructor(
    private val sessionManager: SessionManager,
    private val ownedGameDao: OwnedGameDao,
    private val playTimeConfigManager: PlayTimeConfigManager,
    private val playTimeLogDao: PlayTimeLogDao
) {
    suspend fun incrementRandomGame() {
        runCatching {
            val userId = sessionManager.currentUserId.first() ?: return@runCatching
            val games = ownedGameDao.getGamesByUserOnce(userId)
            if (games.isEmpty()) return@runCatching

            val game = games.random()
            val config = playTimeConfigManager.config.first()
            val increment = if (config.maxMinutes > config.minMinutes) {
                config.minMinutes + Random.nextInt(config.maxMinutes - config.minMinutes + 1)
            } else {
                config.minMinutes
            }
            if (increment <= 0) return@runCatching

            val newMinutes = game.playTimeMinutes + increment
            ownedGameDao.updatePlayTime(userId, game.appId, newMinutes, System.currentTimeMillis())

            playTimeLogDao.insert(
                PlayTimeLogEntity(
                    userId = userId,
                    appId = game.appId,
                    addedMinutes = increment,
                    totalMinutes = newMinutes,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }
}
