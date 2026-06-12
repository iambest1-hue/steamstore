package com.iambest1.steamstore.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.api.SteamApiService
import com.iambest1.steamstore.data.api.model.GameInfo
import com.iambest1.steamstore.data.api.model.SearchItem
import com.iambest1.steamstore.data.local.SearchHistoryManager
import com.iambest1.steamstore.data.repository.StoreRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val apiService: SteamApiService,
    private val searchHistoryManager: SearchHistoryManager,
    storeRepository: StoreRepository
) : ViewModel() {

    val query = MutableStateFlow("")

    private val _results = MutableStateFlow<List<SearchItem>>(emptyList())
    val results: StateFlow<List<SearchItem>> = _results

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching

    private val _hasSearched = MutableStateFlow(false)
    val hasSearched: StateFlow<Boolean> = _hasSearched

    val searchHistory: StateFlow<List<String>> = searchHistoryManager.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hotGames: List<GameInfo> = storeRepository.homeData.value?.sections
        ?.flatMap { it.games }
        ?.distinctBy { it.appId }
        ?.take(10)
        ?: emptyList()

    private var searchJob: Job? = null

    fun onQueryChange(newQuery: String) {
        query.value = newQuery
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            _results.value = emptyList()
            _hasSearched.value = false
            return
        }
        searchJob = viewModelScope.launch {
            delay(500)
            search(newQuery)
        }
    }

    fun removeHistory(term: String) {
        viewModelScope.launch { searchHistoryManager.removeQuery(term) }
    }

    fun clearHistory() {
        viewModelScope.launch { searchHistoryManager.clearAll() }
    }

    private suspend fun search(term: String) {
        _isSearching.value = true
        searchHistoryManager.addQuery(term)
        try {
            val response = apiService.searchGames(term)
            _results.value = response.items?.filter { it.type == "app" } ?: emptyList()
        } catch (e: Exception) {
            _results.value = emptyList()
        }
        _isSearching.value = false
        _hasSearched.value = true
    }
}
