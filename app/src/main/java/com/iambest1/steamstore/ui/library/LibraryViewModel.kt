package com.iambest1.steamstore.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.local.OwnedGameDao
import com.iambest1.steamstore.data.local.OwnedGameEntity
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
    private val achievementRepository: AchievementRepository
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
        val now = System.currentTimeMillis()
        val oneHourMs = 60 * 60 * 1000L

        for (game in gamesList) {
            if (now - game.lastPlayTimeUpdate > oneHourMs) {
                val addMinutes = Random.nextLong(0, 601)
                val newTotal = game.playTimeMinutes + addMinutes
                ownedGameDao.updatePlayTime(userId, game.appId, newTotal, now)

                if (addMinutes > 0) {
                    achievementRepository.initAndUpdateAchievements(userId, game.appId)
                }
            }
        }
    }
}
