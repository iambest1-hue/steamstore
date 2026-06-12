package com.iambest1.steamstore.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.local.CartEntity
import com.iambest1.steamstore.data.repository.CartRepository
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
class CartViewModel @Inject constructor(
    private val cartRepository: CartRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val cartItems: StateFlow<List<CartEntity>> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) cartRepository.getCartItems(userId) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun removeItem(appId: Int) {
        viewModelScope.launch {
            val userId = userRepository.currentUserId.first() ?: return@launch
            cartRepository.removeFromCart(userId, appId)
        }
    }
}
