package com.iambest1.steamstore.ui.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.local.WishlistEntity
import com.iambest1.steamstore.data.repository.UserRepository
import com.iambest1.steamstore.data.repository.WishlistRepository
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
class WishlistViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val wishlistRepository: WishlistRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val wishlist: StateFlow<List<WishlistEntity>> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) wishlistRepository.getWishlist(userId) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun remove(appId: Int) {
        viewModelScope.launch {
            val userId = userRepository.currentUserId.first() ?: return@launch
            wishlistRepository.remove(userId, appId)
        }
    }
}
