package com.iambest1.steamstore.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.repository.CartRepository
import com.iambest1.steamstore.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class CartFabViewModel @Inject constructor(
    userRepository: UserRepository,
    cartRepository: CartRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val cartCount: StateFlow<Int> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) cartRepository.getCartCount(userId) else flowOf(0)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
}
