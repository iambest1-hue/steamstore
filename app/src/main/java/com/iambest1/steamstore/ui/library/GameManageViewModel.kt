package com.iambest1.steamstore.ui.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.local.AchievementEntity
import com.iambest1.steamstore.data.local.OwnedGameDao
import com.iambest1.steamstore.data.local.OwnedGameEntity
import com.iambest1.steamstore.data.repository.AchievementRepository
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

@HiltViewModel
class GameManageViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val userRepository: UserRepository,
    private val ownedGameDao: OwnedGameDao,
    private val achievementRepository: AchievementRepository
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

    init {
        viewModelScope.launch {
            val userId = userRepository.currentUserId.first() ?: return@launch
            achievementRepository.initAndUpdateAchievements(userId, appId)
        }
    }
}
