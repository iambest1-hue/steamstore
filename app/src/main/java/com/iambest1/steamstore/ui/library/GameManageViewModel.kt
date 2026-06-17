package com.iambest1.steamstore.ui.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.iambest1.steamstore.data.api.model.PlayerCountResponse
import com.iambest1.steamstore.data.local.AchievementEntity
import com.iambest1.steamstore.data.local.GameGroupEntity
import com.iambest1.steamstore.data.local.OwnedGameDao
import com.iambest1.steamstore.data.local.OwnedGameEntity
import com.iambest1.steamstore.data.local.PlayTimeConfigManager
import com.iambest1.steamstore.data.local.PlayTimeLogDao
import com.iambest1.steamstore.data.local.PlayTimeLogEntity
import com.iambest1.steamstore.data.repository.AchievementRepository
import com.iambest1.steamstore.data.repository.LibraryRepository
import com.iambest1.steamstore.data.repository.RefundResult
import com.iambest1.steamstore.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import kotlin.random.Random

@HiltViewModel
class GameManageViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val userRepository: UserRepository,
    private val ownedGameDao: OwnedGameDao,
    private val achievementRepository: AchievementRepository,
    private val libraryRepository: LibraryRepository,
    private val okHttpClient: OkHttpClient,
    private val playTimeLogDao: PlayTimeLogDao,
    private val playTimeConfigManager: PlayTimeConfigManager
) : ViewModel() {

    private val appId: Int = savedStateHandle["appId"] ?: 0

    @OptIn(ExperimentalCoroutinesApi::class)
    val game: StateFlow<OwnedGameEntity?> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) ownedGameDao.getGameFlow(userId, appId) else flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val achievements: StateFlow<List<AchievementEntity>> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) achievementRepository.getAchievements(userId, appId) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _playerCount = MutableStateFlow(0)
    val playerCount: StateFlow<Int> = _playerCount

    @OptIn(ExperimentalCoroutinesApi::class)
    val groups: StateFlow<List<GameGroupEntity>> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) libraryRepository.getGroupsByUser(userId) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedGroupIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedGroupIds: StateFlow<Set<Long>> = _selectedGroupIds

    init {
        viewModelScope.launch {
            val userId = userRepository.currentUserId.first() ?: return@launch
            val game = ownedGameDao.getOwnedGame(userId, appId)
            if (game != null) {
                val todayTotal = playTimeLogDao.getTodayAddedMinutes(userId)
                if (todayTotal < 60_000) {
                    val config = playTimeConfigManager.config.first()
                    val maxToday = 60_000 - todayTotal
                    val increment = if (config.maxMinutes > 0) {
                        Random.nextInt(config.maxMinutes + 1).coerceAtMost(maxToday)
                    } else {
                        0
                    }
                    if (increment > 0) {
                        val newTotal = game.playTimeMinutes + increment
                        ownedGameDao.updatePlayTime(userId, appId, newTotal, System.currentTimeMillis())
                        playTimeLogDao.insert(
                            PlayTimeLogEntity(
                                userId = userId,
                                appId = appId,
                                addedMinutes = increment,
                                totalMinutes = newTotal,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                        playTimeLogDao.trimExcess(userId)
                        achievementRepository.tryUnlockAchievements(userId, appId, newTotal)
                    }
                }
            }
            achievementRepository.initAndUpdateAchievements(userId, appId)
        }
        viewModelScope.launch { loadPlayerCount() }
    }

    fun requestRefund(reason: String) {
        viewModelScope.launch {
            val userId = userRepository.currentUserId.first() ?: return@launch
            libraryRepository.requestRefund(userId, appId, reason)
        }
    }

    fun loadGameGroupIds(gameId: Long) {
        viewModelScope.launch {
            _selectedGroupIds.value = libraryRepository.getGroupIdsForGame(gameId).toSet()
        }
    }

    fun toggleGroupSelection(groupId: Long) {
        val cur = _selectedGroupIds.value
        _selectedGroupIds.value = if (groupId in cur) cur - groupId else cur + groupId
    }

    fun saveGameGroups(gameId: Long) {
        viewModelScope.launch {
            libraryRepository.setGameGroups(gameId, _selectedGroupIds.value.toList())
        }
    }

    private suspend fun loadPlayerCount() {
        try {
            withContext(Dispatchers.IO) {
                val body = okHttpClient.newCall(
                    Request.Builder().url("https://api.steampowered.com/ISteamUserStats/GetNumberOfCurrentPlayers/v1/?appid=$appId").build()
                ).execute().body?.string() ?: ""
                _playerCount.value = Gson().fromJson(body, PlayerCountResponse::class.java)?.response?.playerCount ?: 0
            }
        } catch (_: Exception) { }
    }
}
