package com.iambest1.steamstore.data.repository

import com.iambest1.steamstore.data.api.SteamApiService
import com.iambest1.steamstore.data.api.model.FeaturedGame
import com.iambest1.steamstore.data.api.model.GameInfo
import com.iambest1.steamstore.util.GameIds
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class StoreSection(
    val title: String,
    val games: List<GameInfo>
)

data class StoreHomeData(
    val bannerGames: List<GameInfo>,
    val sections: List<StoreSection>
)

@Singleton
class StoreRepository @Inject constructor(
    private val apiService: SteamApiService,
    private val gameRepository: GameRepository
) {
    private val _homeData = MutableStateFlow<StoreHomeData?>(null)
    val homeData: StateFlow<StoreHomeData?> = _homeData

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val gameCache = mutableMapOf<Int, GameInfo>()

    fun getCachedGame(appId: Int): GameInfo? = gameCache[appId]

    private fun cacheGames(games: List<GameInfo>) {
        games.forEach { gameCache[it.appId] = it }
    }

    suspend fun loadStore() {
        _isLoading.value = true
        _error.value = null

        val hardcodedGames = gameRepository.fetchGames(GameIds.allGameIds)
        if (hardcodedGames.isNotEmpty()) {
            cacheGames(hardcodedGames)
            _homeData.value = buildFromHardcoded(hardcodedGames)
        }

        try {
            val freshData = fetchFreshData()
            if (freshData != null) {
                cacheGames(freshData.bannerGames)
                freshData.sections.forEach { cacheGames(it.games) }
                _homeData.value = freshData
            }
        } catch (_: Exception) {
            if (_homeData.value == null) {
                _error.value = "无法加载商店数据，请检查网络连接"
            }
        }
        _isLoading.value = false
    }

    private fun buildFromHardcoded(games: List<GameInfo>): StoreHomeData {
        val banner = games.filter { it.appId in GameIds.bannerGameIds }
        val grid = games.filter { it.appId in GameIds.gridGameIds }
        return StoreHomeData(
            bannerGames = banner,
            sections = listOf(StoreSection("热销商品", grid))
        )
    }

    private suspend fun fetchFreshData(): StoreHomeData? = coroutineScope {
        val featuredDeferred = async {
            try { apiService.getFeatured() } catch (_: Exception) { null }
        }
        val categoriesDeferred = async {
            try { apiService.getFeaturedCategories() } catch (_: Exception) { null }
        }

        val featured = featuredDeferred.await()
        val categories = categoriesDeferred.await()

        if (featured == null && categories == null) return@coroutineScope null

        val bannerGames = featured?.largeCapsules?.take(5)?.mapNotNull { it.toGameInfo() }
            ?: featured?.featuredWin?.take(5)?.mapNotNull { it.toGameInfo() }
            ?: emptyList()

        val sections = mutableListOf<StoreSection>()

        featured?.featuredWin?.mapNotNull { it.toGameInfo() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { sections.add(StoreSection("精选和推荐", it)) }

        categories?.specials?.items?.mapNotNull { it.toGameInfo() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { sections.add(StoreSection("折扣特惠", it)) }

        categories?.newReleases?.items?.mapNotNull { it.toGameInfo() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { sections.add(StoreSection("热门新品", it)) }

        categories?.topSellers?.items?.mapNotNull { it.toGameInfo() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { sections.add(StoreSection("热销商品", it)) }

        categories?.comingSoon?.items?.mapNotNull { it.toGameInfo() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { sections.add(StoreSection("即将推出", it)) }

        StoreHomeData(
            bannerGames = bannerGames.ifEmpty {
                sections.firstOrNull()?.games?.take(3) ?: emptyList()
            },
            sections = sections
        )
    }
}

private fun FeaturedGame.toGameInfo(): GameInfo? {
    if (name == null || headerImage == null) return null
    val isFree = (finalPrice == null || finalPrice == 0) && (discountPercent == null || discountPercent == 0)
    return GameInfo(
        appId = id,
        name = name,
        shortDescription = "",
        headerImage = headerImage,
        isFree = isFree,
        originalPrice = if (originalPrice != null && originalPrice > 0) "¥ %.2f".format(originalPrice / 100.0) else "",
        finalPrice = when {
            isFree -> "免费开玩"
            finalPrice != null && finalPrice > 0 -> "¥ %.2f".format(finalPrice / 100.0)
            else -> ""
        },
        discountPercent = discountPercent ?: 0,
        screenshots = emptyList(),
        publishers = emptyList(),
        releaseDate = ""
    )
}
