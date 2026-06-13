package com.iambest1.steamstore.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iambest1.steamstore.data.api.SteamApiService
import com.iambest1.steamstore.data.api.model.EditionInfo
import com.iambest1.steamstore.data.api.model.GameInfo
import com.iambest1.steamstore.data.api.model.NewsResponse
import com.iambest1.steamstore.data.api.model.PlayerCountResponse
import com.iambest1.steamstore.data.api.model.SteamNewsItem
import com.iambest1.steamstore.data.api.model.Review
import com.iambest1.steamstore.data.api.model.ReviewSummary
import com.iambest1.steamstore.data.repository.CartRepository
import com.iambest1.steamstore.data.repository.GameRepository
import com.iambest1.steamstore.data.repository.LibraryRepository
import com.iambest1.steamstore.data.repository.RefundResult
import com.iambest1.steamstore.data.repository.StoreRepository
import com.iambest1.steamstore.data.repository.UserRepository
import com.iambest1.steamstore.data.repository.WishlistRepository
import com.iambest1.steamstore.ui.components.UiState
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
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
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers

@HiltViewModel
class GameDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val gameRepository: GameRepository,
    private val libraryRepository: LibraryRepository,
    private val cartRepository: CartRepository,
    private val userRepository: UserRepository,
    private val wishlistRepository: WishlistRepository,
    private val storeRepository: StoreRepository,
    private val apiService: SteamApiService,
    private val okHttpClient: OkHttpClient
) : ViewModel() {

    private val appId: Int = savedStateHandle["appId"] ?: 0

    private val _uiState = MutableStateFlow<UiState<GameInfo>>(UiState.Loading)
    val uiState: StateFlow<UiState<GameInfo>> = _uiState

    @OptIn(ExperimentalCoroutinesApi::class)
    val isOwned: StateFlow<Boolean> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) libraryRepository.isOwnedFlow(userId, appId) else flowOf(false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val isInCart: StateFlow<Boolean> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) cartRepository.isInCart(userId, appId) else flowOf(false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val isInWishlist: StateFlow<Boolean> = userRepository.currentUserId.flatMapLatest { userId ->
        if (userId != null) wishlistRepository.isInWishlist(userId, appId) else flowOf(false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message

    private val _refundResult = MutableSharedFlow<RefundResult>()
    val refundResult: SharedFlow<RefundResult> = _refundResult

    val isActionProcessing = MutableStateFlow(false)

    private val _reviewSummary = MutableStateFlow<ReviewSummary?>(null)
    val reviewSummary: StateFlow<ReviewSummary?> = _reviewSummary

    private val _reviews = MutableStateFlow<List<Review>>(emptyList())
    val reviews: StateFlow<List<Review>> = _reviews

    private val _helpfulReviews = MutableStateFlow<List<Review>>(emptyList())
    val helpfulReviews: StateFlow<List<Review>> = _helpfulReviews

    private val _userTags = MutableStateFlow<List<String>>(emptyList())
    val userTags: StateFlow<List<String>> = _userTags

    private val _ownedEditionIds = MutableStateFlow<Set<Int>>(emptySet())
    val ownedEditionIds: StateFlow<Set<Int>> = _ownedEditionIds

    private val _inCartEditionIds = MutableStateFlow<Set<Int>>(emptySet())
    val inCartEditionIds: StateFlow<Set<Int>> = _inCartEditionIds

    private val _newsItems = MutableStateFlow<List<SteamNewsItem>>(emptyList())
    val newsItems: StateFlow<List<SteamNewsItem>> = _newsItems

    private val _playerCount = MutableStateFlow(0)
    val playerCount: StateFlow<Int> = _playerCount

    init {
        loadGameDetail()
        loadReviews()
        loadUserTags()
        loadNewsAndPlayers()
    }

    fun retry() {
        loadGameDetail()
    }

    fun addToCart() {
        val game = (_uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            isActionProcessing.value = true
            delay(800)
            val userId = userRepository.currentUserId.first() ?: return@launch
            val price = extractPrice(game)
            cartRepository.addToCart(userId, game.appId, game.name, game.headerImage, price)
            isActionProcessing.value = false
            _message.emit("${game.name} 已添加至购物车")
        }
    }

    fun addEditionToCart(edition: EditionInfo) {
        val game = (_uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            isActionProcessing.value = true
            delay(800)
            val userId = userRepository.currentUserId.first() ?: return@launch
            val price = edition.priceInCents / 100.0
            cartRepository.addToCart(userId, game.appId, edition.name, game.headerImage, price, edition.packageId)
            isActionProcessing.value = false
            _inCartEditionIds.value = _inCartEditionIds.value + edition.packageId
            _message.emit("已添加至购物车")
        }
    }

    fun acquireFreeGame() {
        val game = (_uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            isActionProcessing.value = true
            delay(1000)
            val userId = userRepository.currentUserId.first() ?: return@launch
            libraryRepository.purchaseGame(userId, game.appId, game.name, game.headerImage, 0.0)
            isActionProcessing.value = false
            _message.emit("${game.name} 已加入游戏库")
        }
    }

    fun toggleWishlist() {
        val game = (_uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val userId = userRepository.currentUserId.first() ?: return@launch
            if (isInWishlist.value) {
                wishlistRepository.remove(userId, appId)
                _message.emit("已从心愿单移除")
            } else {
                wishlistRepository.add(userId, game.appId, game.name, game.headerImage, game.finalPrice, game.originalPrice, game.discountPercent)
                _message.emit("${game.name} 已添加至心愿单")
            }
        }
    }

    fun requestRefund(reason: String) {
        viewModelScope.launch {
            isActionProcessing.value = true
            delay(1500)
            val userId = userRepository.currentUserId.first() ?: return@launch
            val result = libraryRepository.requestRefund(userId, appId, reason)
            isActionProcessing.value = false
            _refundResult.emit(result)
        }
    }

    private fun loadReviews() {
        viewModelScope.launch {
            try {
                val response = apiService.getReviews(appId)
                _reviewSummary.value = response.querySummary
                _reviews.value = response.reviews?.filter { !it.review.isNullOrBlank() } ?: emptyList()
            } catch (_: Exception) { }
        }
        viewModelScope.launch {
            try {
                val response = apiService.getReviews(appId, filter = "all")
                _helpfulReviews.value = response.reviews?.filter { !it.review.isNullOrBlank() } ?: emptyList()
            } catch (_: Exception) { }
        }
    }

    private fun loadNewsAndPlayers() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val newsBody = okHttpClient.newCall(
                        Request.Builder().url("https://api.steampowered.com/ISteamNews/GetNewsForApp/v2/?appid=$appId&count=10&maxlength=300&format=json").build()
                    ).execute().body?.string() ?: ""
                    val news = try { Gson().fromJson(newsBody, NewsResponse::class.java)?.appnews?.newsitems } catch (_: Exception) { null }
                    _newsItems.value = news?.filter { !it.title.isNullOrBlank() } ?: emptyList()
                }
            } catch (_: Exception) { }

            try {
                withContext(Dispatchers.IO) {
                    val body = okHttpClient.newCall(
                        Request.Builder().url("https://api.steampowered.com/ISteamUserStats/GetNumberOfCurrentPlayers/v1/?appid=$appId").build()
                    ).execute().body?.string() ?: ""
                    val count = try { Gson().fromJson(body, PlayerCountResponse::class.java)?.response?.playerCount } catch (_: Exception) { null }
                    _playerCount.value = count ?: 0
                }
            } catch (_: Exception) { }
        }
    }

    private fun loadUserTags() {
        viewModelScope.launch {
            try {
                val response = apiService.getStorePage(appId)
                val html = response.string()
                val tags = Regex("""class="app_tag"[^>]*>\s*([^<]+)\s*</a>""")
                    .findAll(html)
                    .map { it.groupValues[1].trim() }
                    .filter { it.isNotEmpty() && it != "+" }
                    .toList()
                _userTags.value = tags
            } catch (_: Exception) { }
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
            val cached = storeRepository.getCachedGame(appId)
            if (cached != null) {
                _uiState.value = UiState.Success(cached)
            } else {
                _uiState.value = UiState.Loading
            }
            try {
                val game = gameRepository.fetchGameDetail(appId)
                if (game != null) {
                    val enriched = enrichWithEnglishName(game)
                    _uiState.value = UiState.Success(enriched)
                    // Check owned editions and in-cart editions
                    val userId = userRepository.currentUserId.first() ?: return@launch
                    val ownedIds = mutableSetOf<Int>()
                    val inCartIds = mutableSetOf<Int>()
                    enriched.editions.forEach { edition ->
                        if (libraryRepository.isEditionOwned(userId, appId, edition.packageId)) {
                            ownedIds.add(edition.packageId)
                        }
                        if (cartRepository.isEditionInCart(userId, appId, edition.packageId)) {
                            inCartIds.add(edition.packageId)
                        }
                    }
                    _ownedEditionIds.value = ownedIds
                    _inCartEditionIds.value = inCartIds
                } else if (cached == null) {
                    _uiState.value = UiState.Error("无法加载游戏详情")
                }
            } catch (e: Exception) {
                if (cached == null) {
                    _uiState.value = UiState.Error(e.message ?: "未知错误")
                }
            }
        }
    }

    private suspend fun enrichWithEnglishName(game: GameInfo): GameInfo {
        return try {
            val response = apiService.getAppDetail(game.appId, language = "english")
            val englishName = response[game.appId.toString()]?.data?.name ?: ""
            if (englishName.isNotEmpty() && englishName != game.name) {
                game.copy(englishName = englishName)
            } else {
                game
            }
        } catch (_: Exception) {
            game
        }
    }
}
