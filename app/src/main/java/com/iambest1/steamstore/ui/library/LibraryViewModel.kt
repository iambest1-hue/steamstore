package com.iambest1.steamstore.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.local.GameGroupEntity
import com.iambest1.steamstore.data.local.OwnedGameEntity
import com.iambest1.steamstore.data.repository.LibraryRepository
import com.iambest1.steamstore.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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

    // --- Search ---

    private var searchJob: Job? = null
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery
    private val _debouncedQuery = MutableStateFlow("")

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            _debouncedQuery.value = query
        }
    }

    // --- Groups ---

    @OptIn(ExperimentalCoroutinesApi::class)
    val groups: StateFlow<List<GameGroupEntity>> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) libraryRepository.getGroupsByUser(userId)
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedGroupId = MutableStateFlow<Long?>(null)
    val selectedGroupId: StateFlow<Long?> = _selectedGroupId

    private val _groupAssignmentsVersion = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredGames: StateFlow<List<OwnedGameEntity>> = combine(
        games, _debouncedQuery, _selectedGroupId, _groupAssignmentsVersion
    ) { g, q, id, _ -> Triple(g, q, id) }
        .flatMapLatest { (games, query, groupId) ->
            flow {
                var result = games
                if (query.isNotBlank()) {
                    result = result.filter { it.name.contains(query, ignoreCase = true) }
                }
                if (groupId != null) {
                    val ids = libraryRepository.getGameIdsForGroup(groupId).toSet()
                    result = result.filter { it.id in ids }
                }
                emit(result)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun refreshGroupAssignments() {
        _groupAssignmentsVersion.value += 1
    }

    fun onGroupSelected(groupId: Long?) {
        _selectedGroupId.value = groupId
    }

    fun createGroup(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            val userId = userRepository.currentUserId.first() ?: return@launch
            libraryRepository.createGroup(userId, trimmed)
        }
    }

    fun renameGroup(groupId: Long, name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            val userId = userRepository.currentUserId.first() ?: return@launch
            libraryRepository.renameGroup(userId, groupId, trimmed)
        }
    }

    fun deleteGroup(groupId: Long) {
        viewModelScope.launch {
            if (_selectedGroupId.value == groupId) _selectedGroupId.value = null
            val userId = userRepository.currentUserId.first() ?: return@launch
            libraryRepository.deleteGroup(userId, groupId)
        }
    }

    // --- Group assignment editing ---

    private val _editingGameGroupIds = MutableStateFlow<Set<Long>>(emptySet())
    val editingGameGroupIds: StateFlow<Set<Long>> = _editingGameGroupIds

    fun loadGameGroupsForEditing(gameId: Long) {
        viewModelScope.launch {
            _editingGameGroupIds.value = libraryRepository.getGroupIdsForGame(gameId).toSet()
        }
    }

    fun toggleGameGroup(groupId: Long) {
        val cur = _editingGameGroupIds.value
        _editingGameGroupIds.value = if (groupId in cur) cur - groupId else cur + groupId
    }

    fun setGameGroups(gameId: Long) {
        viewModelScope.launch {
            libraryRepository.setGameGroups(gameId, _editingGameGroupIds.value.toList())
            _groupAssignmentsVersion.value += 1
        }
    }
}
