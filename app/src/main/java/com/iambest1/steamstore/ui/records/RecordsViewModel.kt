package com.iambest1.steamstore.ui.records

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.local.OwnedGameDao
import com.iambest1.steamstore.data.local.PlayTimeLogDao
import com.iambest1.steamstore.data.repository.AchievementRepository
import com.iambest1.steamstore.data.repository.UnlockedAchievementRecord
import com.iambest1.steamstore.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlayTimeLogDisplay(
    val appId: Int,
    val gameName: String,
    val gameHeaderImage: String,
    val addedMinutes: Int,
    val totalMinutes: Long,
    val timestamp: Long
)

@HiltViewModel
class RecordsViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val achievementRepository: AchievementRepository,
    private val playTimeLogDao: PlayTimeLogDao,
    private val ownedGameDao: OwnedGameDao
) : ViewModel() {

    private val _playTimeLogs = MutableStateFlow<List<PlayTimeLogDisplay>>(emptyList())
    val playTimeLogs: StateFlow<List<PlayTimeLogDisplay>> = _playTimeLogs

    private val _todayAddedMinutes = MutableStateFlow(0)
    val todayAddedMinutes: StateFlow<Int> = _todayAddedMinutes

    private val _achievementRecords = MutableStateFlow<List<UnlockedAchievementRecord>>(emptyList())
    val achievementRecords: StateFlow<List<UnlockedAchievementRecord>> = _achievementRecords

    init {
        observeUserIdAndLoadRecords()
        observePlayTimeLogs()
    }

    fun refresh() {
        viewModelScope.launch {
            val userId = userRepository.currentUserId.first() ?: return@launch
            _achievementRecords.value = achievementRepository.getUnlockedRecords(userId)

            val logs = playTimeLogDao.getLogsByUser(userId)
            val games = ownedGameDao.getGamesByUserOnce(userId).associateBy { it.appId }
            _playTimeLogs.value = logs.map { log ->
                val game = games[log.appId]
                PlayTimeLogDisplay(
                    appId = log.appId,
                    gameName = game?.name ?: "未知游戏",
                    gameHeaderImage = game?.headerImage ?: "",
                    addedMinutes = log.addedMinutes,
                    totalMinutes = log.totalMinutes,
                    timestamp = log.timestamp
                )
            }
            _todayAddedMinutes.value = playTimeLogDao.getTodayAddedMinutes(userId)
        }
    }

    private fun observeUserIdAndLoadRecords() {
        viewModelScope.launch {
            userRepository.currentUserId.collect { userId ->
                if (userId != null) {
                    _achievementRecords.value = achievementRepository.getUnlockedRecords(userId)
                }
            }
        }
    }

    private fun observePlayTimeLogs() {
        viewModelScope.launch {
            val userId = userRepository.currentUserId.first() ?: return@launch
            combine(
                playTimeLogDao.getLogsByUserFlow(userId),
                ownedGameDao.getGamesByUser(userId)
            ) { logEntities, gameEntities ->
                val gameMap = gameEntities.associateBy { it.appId }
                val displays = logEntities.map { log ->
                    val game = gameMap[log.appId]
                    PlayTimeLogDisplay(
                        appId = log.appId,
                        gameName = game?.name ?: "未知游戏",
                        gameHeaderImage = game?.headerImage ?: "",
                        addedMinutes = log.addedMinutes,
                        totalMinutes = log.totalMinutes,
                        timestamp = log.timestamp
                    )
                }
                val todayMinutes = playTimeLogDao.getTodayAddedMinutes(userId)
                displays to todayMinutes
            }
                .flowOn(Dispatchers.Default)
                .collect { (displays, todayMinutes) ->
                    _playTimeLogs.value = displays
                    _todayAddedMinutes.value = todayMinutes
                }
        }
    }
}
