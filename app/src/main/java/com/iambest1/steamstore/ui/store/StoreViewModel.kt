package com.iambest1.steamstore.ui.store

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.repository.StoreHomeData
import com.iambest1.steamstore.data.repository.StoreRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StoreViewModel @Inject constructor(
    private val storeRepository: StoreRepository
) : ViewModel() {

    val homeData: StateFlow<StoreHomeData?> = storeRepository.homeData
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isLoading: StateFlow<Boolean> = storeRepository.isLoading
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val error: StateFlow<String?> = storeRepository.error
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isLoadingMore: StateFlow<Boolean> = storeRepository.isLoadingMore
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hasMoreYearlyGames: StateFlow<Boolean> = storeRepository.hasMoreYearly
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val randomRecommendations = storeRepository.randomRecommendations
    val isLoadingRandom = storeRepository.isLoadingRandom

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing

    init {
        loadStore()
    }

    fun retry() {
        loadStore()
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            storeRepository.refreshStore()
            _isRefreshing.value = false
            // Yearly data loads in background independently
        }
    }

    fun loadMoreYearly() {
        viewModelScope.launch {
            storeRepository.loadMoreYearlyGames()
        }
    }

    fun refreshRandomRecommendation() {
        viewModelScope.launch {
            storeRepository.refreshRandomRecommendations()
        }
    }

    private fun loadStore() {
        viewModelScope.launch {
            storeRepository.loadStore()
        }
    }
}
