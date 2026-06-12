package com.iambest1.steamstore.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.local.CartEntity
import com.iambest1.steamstore.data.local.UserEntity
import com.iambest1.steamstore.data.repository.CartRepository
import com.iambest1.steamstore.data.repository.CheckoutResult
import com.iambest1.steamstore.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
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
import javax.inject.Inject

@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val cartRepository: CartRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val cartItems: StateFlow<List<CartEntity>> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) cartRepository.getCartItems(userId) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val user: StateFlow<UserEntity?> = userRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _checkoutEvent = MutableSharedFlow<CheckoutEvent>()
    val checkoutEvent: SharedFlow<CheckoutEvent> = _checkoutEvent

    val isProcessing = MutableStateFlow(false)

    fun confirmPurchase() {
        viewModelScope.launch {
            isProcessing.value = true
            delay(2000)
            val userId = userRepository.currentUserId.first() ?: return@launch
            when (val result = cartRepository.checkout(userId)) {
                is CheckoutResult.Success -> _checkoutEvent.emit(CheckoutEvent.Success(result.count, result.total))
                is CheckoutResult.InsufficientBalance -> _checkoutEvent.emit(
                    CheckoutEvent.Error("余额不足（需要 ¥%.2f，当前 ¥%.2f）".format(result.total, result.balance))
                )
                is CheckoutResult.EmptyCart -> _checkoutEvent.emit(CheckoutEvent.Error("购物车为空"))
                is CheckoutResult.Error -> _checkoutEvent.emit(CheckoutEvent.Error(result.message))
            }
            isProcessing.value = false
        }
    }
}

sealed class CheckoutEvent {
    data class Success(val count: Int, val total: Double) : CheckoutEvent()
    data class Error(val message: String) : CheckoutEvent()
}
