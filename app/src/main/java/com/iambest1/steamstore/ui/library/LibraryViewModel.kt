package com.iambest1.steamstore.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.local.OwnedGameDao
import com.iambest1.steamstore.data.local.OwnedGameEntity
import com.iambest1.steamstore.data.local.PlayTimeConfigManager
import com.iambest1.steamstore.data.local.PlayTimeLogDao
import com.iambest1.steamstore.data.local.PlayTimeLogEntity
import com.iambest1.steamstore.data.repository.AchievementRepository
import com.iambest1.steamstore.data.repository.LibraryRepository
import com.iambest1.steamstore.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val libraryRepository: LibraryRepository,
    private val ownedGameDao: OwnedGameDao,
    private val achievementRepository: AchievementRepository,
    private val playTimeLogDao: PlayTimeLogDao,
    private val playTimeConfigManager: PlayTimeConfigManager
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val games: StateFlow<List<OwnedGameEntity>> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) libraryRepository.getOwnedGames(userId) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch { updatePlayTimes() }
    }

    private suspend fun updatePlayTimes() {
        val userId = userRepository.currentUserId.first() ?: return
        val gamesList = libraryRepository.getOwnedGamesOnce(userId)
        if (gamesList.isEmpty()) return
        val now = System.currentTimeMillis()
        val config = playTimeConfigManager.config.first()

        for (game in gamesList) {
            val addMinutes = if (config.maxMinutes > config.minMinutes) {
                config.minMinutes + Random.nextInt(config.maxMinutes - config.minMinutes + 1)
            } else {
                config.minMinutes
            }
            val newTotal = game.playTimeMinutes + addMinutes
            ownedGameDao.updatePlayTime(userId, game.appId, newTotal, now)

            if (addMinutes > 0) {
                achievementRepository.initAndUpdateAchievements(userId, game.appId)
                playTimeLogDao.insert(
                    PlayTimeLogEntity(
                        userId = userId,
                        appId = game.appId,
                        addedMinutes = addMinutes,
                        totalMinutes = newTotal,
                        timestamp = now
                    )
                )
            }
        }
    }
}
