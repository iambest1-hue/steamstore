package com.iambest1.steamstore.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.local.PlayTimeConfig
import com.iambest1.steamstore.data.local.PlayTimeConfigManager
import com.iambest1.steamstore.data.local.UserEntity
import com.iambest1.steamstore.data.repository.AchievementRepository
import com.iambest1.steamstore.data.repository.UnlockedAchievementRecord
import com.iambest1.steamstore.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val playTimeConfigManager: PlayTimeConfigManager,
    private val achievementRepository: AchievementRepository
) : ViewModel() {

    val user: StateFlow<UserEntity?> = userRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val playTimeConfig: StateFlow<PlayTimeConfig> = playTimeConfigManager.config
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayTimeConfig())

    private val _achievementRecords = MutableStateFlow<List<UnlockedAchievementRecord>>(emptyList())
    val achievementRecords: StateFlow<List<UnlockedAchievementRecord>> = _achievementRecords

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage

    init {
        viewModelScope.launch { userRepository.checkAndApplyTopUp() }
        observeUserIdAndLoadRecords()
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

    fun refreshAchievementRecords() {
        viewModelScope.launch {
            val userId = userRepository.currentUserId.first() ?: return@launch
            _achievementRecords.value = achievementRepository.getUnlockedRecords(userId)
        }
    }

    fun setAvatar(url: String) {
        viewModelScope.launch {
            val userId = user.value?.id ?: return@launch
            userRepository.setAvatar(userId, url)
        }
    }

    fun updateTopUpSettings(amount: Double, frequency: String) {
        viewModelScope.launch {
            val userId = user.value?.id ?: return@launch
            userRepository.updateTopUpSettings(userId, amount, frequency)
            _toastMessage.emit("设置已保存")
        }
    }

    fun updatePlayTimeConfig(min: Int, max: Int) {
        viewModelScope.launch {
            playTimeConfigManager.updateConfig(min, max)
        }
    }

    fun logout() {
        viewModelScope.launch { userRepository.logout() }
    }
}
