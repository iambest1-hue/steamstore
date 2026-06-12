package com.iambest1.steamstore.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.api.model.GameInfo
import com.iambest1.steamstore.data.repository.GameRepository
import com.iambest1.steamstore.data.repository.LibraryRepository
import com.iambest1.steamstore.data.repository.PurchaseResult
import com.iambest1.steamstore.data.repository.UserRepository
import com.iambest1.steamstore.ui.components.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class GameDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val gameRepository: GameRepository,
    private val libraryRepository: LibraryRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val appId: Int = savedStateHandle["appId"] ?: 0

    private val _uiState = MutableStateFlow<UiState<GameInfo>>(UiState.Loading)
    val uiState: StateFlow<UiState<GameInfo>> = _uiState

    @OptIn(ExperimentalCoroutinesApi::class)
    val isOwned: StateFlow<Boolean> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) libraryRepository.isOwnedFlow(userId, appId) else flowOf(false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _purchaseMessage = MutableSharedFlow<String>()
    val purchaseMessage: SharedFlow<String> = _purchaseMessage

    init {
        loadGameDetail()
    }

    fun retry() {
        loadGameDetail()
    }

    fun purchase() {
        val game = (_uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val userId = userRepository.currentUserId.first() ?: return@launch
            val price = extractPrice(game)
            val result = libraryRepository.purchaseGame(
                userId = userId,
                appId = game.appId,
                name = game.name,
                headerImage = game.headerImage,
                price = price
            )
            when (result) {
                is PurchaseResult.Success -> _purchaseMessage.emit("购买成功！${game.name} 已加入游戏库")
                is PurchaseResult.AlreadyOwned -> _purchaseMessage.emit("你已拥有此游戏")
                is PurchaseResult.InsufficientBalance -> _purchaseMessage.emit(
                    "余额不足（需要 ¥%.2f，当前 ¥%.2f）".format(result.price, result.balance)
                )
                is PurchaseResult.Error -> _purchaseMessage.emit(result.message)
            }
        }
    }

    private fun extractPrice(game: GameInfo): Double {
        if (game.isFree) return 0.0
        val priceText = game.finalPrice
            .replace("¥", "")
            .replace("￥", "")
            .replace(" ", "")
            .trim()
        return priceText.toDoubleOrNull() ?: 0.0
    }

    private fun loadGameDetail() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val game = gameRepository.fetchGameDetail(appId)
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
