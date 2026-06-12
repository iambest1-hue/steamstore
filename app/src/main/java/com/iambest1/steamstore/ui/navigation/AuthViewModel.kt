package com.iambest1.steamstore.ui.navigation

import androidx.lifecycle.ViewModel
import com.iambest1.steamstore.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    userRepository: UserRepository
) : ViewModel() {
    val isLoggedIn: Flow<Boolean> = userRepository.currentUserId.map { it != null }
}
