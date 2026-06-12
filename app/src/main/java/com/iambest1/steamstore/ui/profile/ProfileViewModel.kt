package com.iambest1.steamstore.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.local.UserEntity
import com.iambest1.steamstore.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    val user: StateFlow<UserEntity?> = userRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch { userRepository.checkAndApplyTopUp() }
    }

    fun setAvatar(url: String) {
        viewModelScope.launch { userRepository.setAvatar(url) }
    }

    fun updateTopUpSettings(amount: Double, frequency: String) {
        viewModelScope.launch { userRepository.updateTopUpSettings(amount, frequency) }
    }

    fun logout() {
        viewModelScope.launch { userRepository.logout() }
    }
}
