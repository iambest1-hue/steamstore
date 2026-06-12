package com.iambest1.steamstore.ui.store

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.api.model.GameInfo
import com.iambest1.steamstore.data.repository.GameRepository
import com.iambest1.steamstore.ui.components.UiState
import com.iambest1.steamstore.util.GameIds
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StoreData(
    val bannerGames: List<GameInfo>,
    val gridGames: List<GameInfo>
)

@HiltViewModel
class StoreViewModel @Inject constructor(
    private val repository: GameRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<StoreData>>(UiState.Loading)
    val uiState: StateFlow<UiState<StoreData>> = _uiState

    init {
        loadGames()
    }

    fun retry() {
        loadGames()
    }

    private fun loadGames() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val allGames = repository.fetchGames(GameIds.allGameIds)
                val bannerGames = allGames.filter { it.appId in GameIds.bannerGameIds }
                val gridGames = allGames.filter { it.appId in GameIds.gridGameIds }

                if (allGames.isEmpty()) {
                    _uiState.value = UiState.Error("无法获取游戏数据，请检查网络连接")
                } else {
                    _uiState.value = UiState.Success(StoreData(bannerGames, gridGames))
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "未知错误")
            }
        }
    }
}
