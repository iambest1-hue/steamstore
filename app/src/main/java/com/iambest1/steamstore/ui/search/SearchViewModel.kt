package com.iambest1.steamstore.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.api.SteamApiService
import com.iambest1.steamstore.data.api.model.SearchItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val apiService: SteamApiService
) : ViewModel() {

    val query = MutableStateFlow("")

    private val _results = MutableStateFlow<List<SearchItem>>(emptyList())
    val results: StateFlow<List<SearchItem>> = _results

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching

    private val _hasSearched = MutableStateFlow(false)
    val hasSearched: StateFlow<Boolean> = _hasSearched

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

    private suspend fun search(term: String) {
        _isSearching.value = true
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
