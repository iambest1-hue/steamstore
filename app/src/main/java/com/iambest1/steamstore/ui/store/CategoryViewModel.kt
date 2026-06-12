package com.iambest1.steamstore.ui.store

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.iambest1.steamstore.data.repository.StoreRepository
import com.iambest1.steamstore.data.repository.StoreSection
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class CategoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    storeRepository: StoreRepository
) : ViewModel() {
    val section: StoreSection? = storeRepository.getSection(savedStateHandle["index"] ?: 0)?.let {
        it.copy(games = it.games.distinctBy { g -> g.appId })
    }
}
