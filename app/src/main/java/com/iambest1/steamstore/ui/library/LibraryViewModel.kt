package com.iambest1.steamstore.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.local.OwnedGameEntity
import com.iambest1.steamstore.data.repository.LibraryRepository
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
class LibraryViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val games: StateFlow<List<OwnedGameEntity>> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) libraryRepository.getOwnedGames(userId) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
