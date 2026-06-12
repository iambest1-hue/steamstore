package com.iambest1.steamstore.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.api.model.GameInfo
import com.iambest1.steamstore.data.repository.GameRepository
import com.iambest1.steamstore.ui.components.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GameDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: GameRepository
) : ViewModel() {

    private val appId: Int = savedStateHandle["appId"] ?: 0

    private val _uiState = MutableStateFlow<UiState<GameInfo>>(UiState.Loading)
    val uiState: StateFlow<UiState<GameInfo>> = _uiState

    init {
        loadGameDetail()
    }

    fun retry() {
        loadGameDetail()
    }

    private fun loadGameDetail() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val game = repository.fetchGameDetail(appId)
                if (game != null) {
                    _uiState.value = UiState.Success(game)
                } else {
                    _uiState.value = UiState.Error("无法加载游戏详情")
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "未知错误")
            }
        }
    }
}
